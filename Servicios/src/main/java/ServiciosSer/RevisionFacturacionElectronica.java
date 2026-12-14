package ServiciosSer;

import java.io.OutputStreamWriter;
import java.io.Writer;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

import CapaDAOSer.GeneralDAO;
import CapaDAOSer.ParametrosDAO;
import CapaDAOSer.RevisionFacturacionDAO;
import CapaDAOSer.TiendaDAO;
import ModeloSer.Correo;
import ModeloSer.CorreoElectronico;
import ModeloSer.PedidoSinFactura;
import ModeloSer.Tienda;
import utilidadesSer.ControladorEnvioCorreo;

/**
 * Revisa la facturacion electronica de cada tienda. Se programa cada hora en el central.
 *
 * POR QUE EXISTE
 *
 * Del 3 al 9 de noviembre de 2026 cuatro tiendas no pudieron facturar (el numero siguiente ya estaba usado en el
 * proveedor) y del 11 al 14 otra (credencial rechazada). El servicio de la tienda intenta una vez, falla, saca el
 * pedido de la cola y no avisa: unos 101 millones quedaron sin factura y nadie se entero.
 *
 * QUE HACE
 *
 * 1. Deja en datamart.facturacion_pendiente los pedidos que se intentaron facturar y no tienen factura, para
 *    tramitarlos en la pantalla de Facturacion Electronica.
 * 2. Avisa por correo, una vez al dia por tienda, si hay varios fallos seguidos, o si hay pedidos en la cola y el
 *    servicio de la tienda no los esta procesando.
 *
 * 3. Copia al datamart las facturas que una tienda guardo despues de que la replica copio ese dia.
 *
 * En las tiendas SOLO LEE.
 *
 *   java -jar RevisionFacturacionElectronica.jar
 *   java -jar RevisionFacturacionElectronica.jar --prueba salida.html   (no guarda nada ni manda correo)
 */
public class RevisionFacturacionElectronica {

	/** FACTELECDESDE: octubre ya se concilio a mano. */
	private static final String DESDE_POR_DEFECTO = "2026-11-01";

	/** FACTELECFALLOS: fallos seguidos que disparan el aviso. */
	private static final int FALLOS_POR_DEFECTO = 5;

	/** Con pedidos en cola y este tiempo sin un solo intento, el servicio de la tienda esta detenido. */
	private static final int MINUTOS_COLA_QUIETA = 30;

	/** Hasta donde se mira hacia atras por facturas recuperadas despues de la replica. */
	private static final int DIAS_A_COMPLETAR = 10;

	/** Un aviso: la tienda, el tipo (para no repetirlo en el dia) y lo que se dice. */
	private static final class Aviso {
		final int idTienda;
		final String tipo;
		final String fila;

		Aviso(final int idTienda, final String tipo, final String fila) {
			this.idTienda = idTienda;
			this.tipo = tipo;
			this.fila = fila;
		}
	}

	public static void main(final String[] args) {
		final boolean prueba = args != null && args.length > 0 && "--prueba".equalsIgnoreCase(args[0]);
		final String salida = prueba && args.length > 1 ? args[1] : "revision_facturacion.html";
		final String desde = texto("FACTELECDESDE", DESDE_POR_DEFECTO);
		final int maxFallos = numero("FACTELECFALLOS", FALLOS_POR_DEFECTO);

		final List<Aviso> avisos = new ArrayList<Aviso>();
		final StringBuilder resumen = new StringBuilder();
		for (final Tienda t : TiendaDAO.obtenerTiendasLocalSinBodega()) {
			if (t.getHostBD() == null || t.getHostBD().trim().isEmpty()) {
				continue;
			}
			// Una tienda apagada o con un problema no puede dejar sin revisar a las demas.
			try (Connection cn = RevisionFacturacionDAO.conectarTienda(t.getHostBD().trim())) {
				if (cn == null) {
					System.out.println(t.getNombreTienda() + ": sin conexion, no se reviso.");
					continue;
				}
				final RevisionFacturacionDAO.EstadoTienda estado = RevisionFacturacionDAO.estado(cn);
				final List<PedidoSinFactura> pendientes = RevisionFacturacionDAO.pendientes(cn, desde);
				double valor = 0;
				int reintentables = 0;
				for (final PedidoSinFactura p : pendientes) {
					valor += p.valor;
					reintentables += p.reintentable ? 1 : 0;
				}
				final String linea = t.getNombreTienda() + ": " + pendientes.size() + " pedido(s) sin factura por $"
						+ pesos(valor) + " (" + reintentables + " se pueden facturar de nuevo), "
						+ estado.fallosSeguidos + " fallo(s) seguidos, " + estado.enCola + " en cola.";
				System.out.println(linea);
				resumen.append("<li>").append(html(linea)).append("</li>");
				if (!prueba) {
					// Antes de los pendientes: una factura recuperada deja de ser un pendiente.
					final int recuperadas = RevisionFacturacionDAO.completarFacturas(cn, t.getIdTienda(), hace(DIAS_A_COMPLETAR));
					if (recuperadas > 0) {
						System.out.println(t.getNombreTienda() + ": " + recuperadas + " factura(s) que faltaban en el central.");
					}
					RevisionFacturacionDAO.guardarPendientes(t.getIdTienda(), desde, pendientes);
				}
				if (estado.fallosSeguidos >= maxFallos) {
					avisos.add(new Aviso(t.getIdTienda(), "FALLOS", fila(t.getNombreTienda(),
							estado.fallosSeguidos + " intentos fallidos seguidos desde el " + estado.primerFallo,
							estado.ultimoMotivo)));
				}
				if (estado.enCola >= maxFallos && (estado.minutosSinIntentar < 0
						|| estado.minutosSinIntentar >= MINUTOS_COLA_QUIETA)) {
					avisos.add(new Aviso(t.getIdTienda(), "COLA", fila(t.getNombreTienda(),
							estado.enCola + " pedidos esperando factura y nadie los está procesando",
							"Revisar el servicio de facturación electrónica en el equipo de la tienda.")));
				}
			} catch (final Exception e) {
				System.out.println(t.getNombreTienda() + ": no se pudo revisar: " + e);
			}
		}

		if (prueba) {
			escribir(salida, armar(avisos) + "<h3>Resumen de la revisión</h3><ul>" + resumen + "</ul>");
			return;
		}
		final List<Aviso> nuevos = new ArrayList<Aviso>();
		for (final Aviso a : avisos) {
			if (!RevisionFacturacionDAO.yaAvisado(a.idTienda, a.tipo)) {
				nuevos.add(a);
			}
		}
		if (!nuevos.isEmpty() && enviar(armar(nuevos))) {
			for (final Aviso a : nuevos) {
				RevisionFacturacionDAO.marcarAvisado(a.idTienda, a.tipo);
			}
		}
	}

	private static String hace(final int dias) {
		return java.time.LocalDate.now().minusDays(dias).toString();
	}

	private static String fila(final String tienda, final String que, final String motivo) {
		return "<tr><td><strong>" + html(tienda) + "</strong></td><td>" + html(que) + "</td><td>" + html(motivo)
				+ "</td></tr>";
	}

	private static String armar(final List<Aviso> avisos) {
		final StringBuilder sb = new StringBuilder("<h2>Facturación electrónica: tiendas con problemas</h2>");
		if (avisos.isEmpty()) {
			return sb.append("<p>Ninguna tienda tiene fallos que avisar.</p>").toString();
		}
		sb.append("<table border=\"1\" cellpadding=\"6\" style=\"border-collapse:collapse\">")
				.append("<tr><th>Tienda</th><th>Qué pasa</th><th>Motivo</th></tr>");
		for (final Aviso a : avisos) {
			sb.append(a.fila);
		}
		return sb.append("</table><p>Los pedidos sin factura se tramitan en el sistema, en Facturación Electrónica, ")
				.append("sección \"Errores por tramitar\".</p>").toString();
	}

	private static boolean enviar(final String cuerpo) {
		@SuppressWarnings("rawtypes")
		final ArrayList correos = GeneralDAO.obtenerCorreosParametro("FACTURACIONELECTRONICA");
		if (correos == null || correos.isEmpty()) {
			System.out.println("No hay destinatarios en FACTURACIONELECTRONICA: no se manda el correo.");
			return false;
		}
		final CorreoElectronico cuenta = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
				"CLAVECORREOREPORTE");
		final Correo correo = new Correo();
		correo.setAsunto("URGENTE - hay tiendas sin poder facturar electrónicamente");
		correo.setUsuarioCorreo(cuenta.getCuentaCorreo());
		correo.setContrasena(cuenta.getClaveCorreo());
		correo.setMensaje(cuerpo);
		return new ControladorEnvioCorreo(correo, correos).enviarCorreoHTML();
	}

	private static void escribir(final String ruta, final String cuerpo) {
		try (Writer w = new OutputStreamWriter(new java.io.FileOutputStream(ruta), "UTF-8")) {
			w.write("<meta charset=\"utf-8\">" + cuerpo);
			System.out.println("PRUEBA: quedo en " + new java.io.File(ruta).getAbsolutePath()
					+ ". No se guardo nada ni se mando correo.");
		} catch (final Exception e) {
			System.out.println("No se pudo escribir " + ruta + ": " + e);
		}
	}

	private static String html(final String texto) {
		return texto == null ? "" : texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	private static String pesos(final double valor) {
		return String.format(java.util.Locale.US, "%,.0f", valor).replace(',', '.');
	}

	private static String texto(final String parametro, final String porDefecto) {
		try {
			final String v = ParametrosDAO.retornarValorAlfanumericoLocal(parametro);
			return v == null || v.trim().isEmpty() ? porDefecto : v.trim();
		} catch (final Exception e) {
			return porDefecto;
		}
	}

	private static int numero(final String parametro, final int porDefecto) {
		try {
			final int v = ParametrosDAO.retornarValorNumericoLocal(parametro);
			return v <= 0 ? porDefecto : v;
		} catch (final Exception e) {
			return porDefecto;
		}
	}
}
