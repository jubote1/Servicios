package ServiciosSer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.TimeZone;

import CapaDAOSer.GeneralDAO;
import CapaDAOSer.ParametrosDAO;
import CapaDAOSer.PedidoDAO;
import ModeloSer.Correo;
import ModeloSer.CorreoElectronico;
import ModeloSer.NovedadDidi;
import capaControladorINV.InventarioCtrl;
import capaControladorCC.DidiEntregaTiendaCtrl;
import capaControladorCC.RappiConsultaOrdenCtrl;
import capaModeloCC.EstadoOrdenPlataforma;
import capaModeloCC.Tienda;
import capaModeloINV.DesechoTienda;
import utilidadesSer.ControladorEnvioCorreo;
import utilidadesSer.CorreoNovedadesPlataforma;

/**
 * Informe diario de novedades de plataforma y desechos.
 *
 * Por cada pedido de plataforma que la tienda tuvo que avanzar a mano, busca en el central
 * de que plataforma es y su numero de orden, y le PREGUNTA a Rappi o a DiDi como quedo.
 * Las dos consultas son de solo lectura.
 *
 * El correo sale cuando hay un pedido vendido en la tienda y cancelado en la plataforma
 * (asi sea uno solo: es plata), cuando los pedidos con novedad llegan al umbral
 * UMBRALNOVEDADESPLATAFORMA, cuando no se pudo hacer el cruce con el central o cuando alguna
 * tienda no contesto (sin eso, "no llego correo" se leeria como "no hubo novedades").
 *
 * Argumentos, ambos opcionales:
 *   2026-11-30              reprocesa esa fecha (sin esto, el dia de hoy)
 *   --archivo=ruta.html     deja el correo en un archivo y NO lo envia
 */
public class ReporteControlDidiDesechos {

	public static void main(String[] args) {
		String fecha = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
		String archivo = "";
		for (String argumento : args) {
			if (argumento.startsWith("--archivo=")) {
				archivo = argumento.substring("--archivo=".length());
			} else if (argumento.matches("\\d{4}-\\d{2}-\\d{2}")) {
				fecha = argumento;
			} else {
				System.out.println("Argumento no reconocido: " + argumento);
				return;
			}
		}

		ArrayList<Tienda> tiendas = capaDAOCC.TiendaDAO.obtenerTiendas();
		LinkedHashMap<String, ArrayList<DesechoTienda>> desechos = new LinkedHashMap<String, ArrayList<DesechoTienda>>();
		ArrayList<NovedadDidi> novedades = new ArrayList<NovedadDidi>();
		ArrayList<String> sinRespuesta = new ArrayList<String>();
		String errorCruce = "";

		for (Tienda tienda : tiendas) {
			desechos.put(tienda.getNombreTienda(), new InventarioCtrl().obtenerDesechosTiendaFechas(fecha, fecha,
					tienda.getIdTienda()));

			// La bodega y los registros sin servidor no venden por plataforma.
			if (tienda.getHosbd() == null || tienda.getHosbd().trim().isEmpty()
					|| "Bodega".equalsIgnoreCase(tienda.getNombreTienda())) {
				continue;
			}
			ArrayList<NovedadDidi> deLaTienda = PedidoDAO.obtenerNovedadesDidi(fecha, tienda.getHosbd());
			if (deLaTienda == null) {
				sinRespuesta.add(tienda.getNombreTienda());
				continue;
			}
			if (deLaTienda.isEmpty()) {
				continue;
			}
			String error = consultarPlataformas(deLaTienda, tienda.getIdTienda(), tienda.getNombreTienda(), fecha);
			if (!error.isEmpty()) {
				errorCruce = error;
			}
			novedades.addAll(deLaTienda);
		}

		int vendidosCancelados = 0;
		for (NovedadDidi n : novedades) {
			if (n.getValorPorConciliar() > 0) {
				vendidosCancelados++;
			}
		}

		String cuerpo = CorreoNovedadesPlataforma.armar(fecha, novedades, sinRespuesta, errorCruce, desechos);
		System.out.println("Novedades de plataforma " + fecha + ": " + novedades.size() + " pedido(s), "
				+ vendidosCancelados + " vendidos y cancelados en la plataforma, tiendas sin respuesta: "
				+ sinRespuesta);

		if (!archivo.isEmpty()) {
			try {
				Files.write(Paths.get(archivo), cuerpo.getBytes(StandardCharsets.UTF_8));
				System.out.println("Vista previa en " + archivo + ". No se envio correo.");
			} catch (Exception e) {
				System.out.println("No se pudo escribir la vista previa: " + e.toString());
			}
			return;
		}

		int umbral = ParametrosDAO.retornarValorNumerico("UMBRALNOVEDADESPLATAFORMA");
		if (umbral <= 0) {
			umbral = 5;
		}
		if (vendidosCancelados == 0 && novedades.size() < umbral && errorCruce.isEmpty() && sinRespuesta.isEmpty()) {
			System.out.println("Nada que reportar: por debajo del umbral (" + umbral + "), no se envia correo.");
			return;
		}

		Correo correo = new Correo();
		CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
				"CLAVECORREOREPORTE");
		correo.setAsunto((vendidosCancelados > 0 ? "OJO - " : "") + "NOVEDADES DE PLATAFORMA Y DESECHOS " + fecha);
		correo.setContrasena(infoCorreo.getClaveCorreo());
		ArrayList correos = GeneralDAO.obtenerCorreosParametro("REPORTEDESECHOSDIDI");
		correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
		correo.setMensaje(cuerpo);
		new ControladorEnvioCorreo(correo, correos).enviarCorreoHTML();
	}

	/**
	 * Completa cada novedad con lo del central y con lo que contesta la plataforma.
	 *
	 * @return vacio si el cruce con el central funciono; si no, el error
	 */
	static String consultarPlataformas(ArrayList<NovedadDidi> novedades, int idTienda, String nombreTienda,
			String fecha) {
		for (NovedadDidi nov : novedades) {
			nov.setNombreTienda(nombreTienda);
		}
		// Primero lo que ya sabemos en casa, y solo despues se sale a las APIs.
		String error = PedidoDAO.completarTrazabilidadDidi(novedades, idTienda, fecha);

		SimpleDateFormat horaColombia = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		horaColombia.setTimeZone(TimeZone.getTimeZone("America/Bogota"));

		for (NovedadDidi nov : novedades) {
			if (nov.getIdOrdenComercio() == null || nov.getIdOrdenComercio().isEmpty()) {
				continue;
			}
			// Cada plataforma se pregunta a su manera: DiDi devuelve un estado y Rappi la
			// lista de eventos. El resultado llega en el mismo objeto.
			EstadoOrdenPlataforma est;
			if ("RAP".equalsIgnoreCase(nov.getPlataforma())) {
				est = RappiConsultaOrdenCtrl.consultarEstadoOrden(nov.getIdOrdenComercio());
			} else if ("DID".equalsIgnoreCase(nov.getPlataforma())) {
				est = DidiEntregaTiendaCtrl.consultarEstadoOrden(idTienda, nov.getIdOrdenComercio());
			} else {
				continue;
			}
			if (est.isConsultaOk()) {
				nov.setEstadoPlataforma(est.getEstado());
				nov.setEstadoPlataformaDescripcion(est.getDescripcion());
				nov.setEntregadoEnPlataforma(est.isEntregadoEnPlataforma());
				nov.setCanceladoEnPlataforma(est.isCanceladoEnPlataforma());
				// DiDi manda la hora como numero; Rappi la manda ya escrita.
				nov.setFechaCierrePlataforma(est.getCompleteTime() > 0
						? horaColombia.format(new Date(est.getCompleteTime() * 1000L))
						: est.getFechaCierreTexto());
			} else {
				// El token viaja en la direccion de DiDi: que nunca llegue al correo.
				nov.setEstadoPlataformaDescripcion(
						est.getError().replaceAll("auth_token=[^&\\s]+", "auth_token=***"));
			}
		}
		return error;
	}
}
