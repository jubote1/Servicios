package ServiciosSer;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;

import CapaDAOSer.GeneralDAO;
import CapaDAOSer.ReenvioPedidoDAO;
import ModeloSer.Correo;
import ModeloSer.CorreoElectronico;
import ModeloSer.ReenvioPedido;
import utilidadesSer.ControladorEnvioCorreo;
import utilidadesSer.CorreoReenvioPagoVirtual;

/**
 * Informe diario de los pedidos de pago virtual que se reenviaron a la tienda.
 *
 * QUE REEMPLAZA
 *
 * Cada vez que el Contact Center reenviaba a la tienda un pedido de pago virtual
 * sin pago, el central mandaba un correo de "Antifraude" a un Gmail quemado en
 * `PedidoDAO.finalizarPedidoReenvioPOSPM`. Ese correo disparaba en el 93,6% de los
 * reenvios (486 de 519 entre el 1-sep y el 28-nov de 2026), llegaba suelto, no
 * distinguia nada y nadie hacia nada con el. Se quito.
 *
 * QUE HACE ESTE
 *
 * Una vez al dia mira los pedidos de AYER que salieron a la tienda con pago virtual sin
 * pagar, y para cada uno va a buscar si la plata aparecio: en la pasarela
 * (log_evento_wompi), en el central (fechapagovirtual) o en la tienda (que el
 * cajero lo haya cerrado con efectivo o tarjeta, que es lo que mas pasa).
 *
 * Al lado de cada caso queda lo que el asesor escribio cuando lo reenvio, porque
 * el central ya no lo deja pasar sin explicacion. Asi se puede comparar lo que se
 * dijo con lo que se encontro, que es justamente lo que el correo viejo no permitia.
 *
 * CUANDO CORRE
 *
 * A las 18:30 del dia siguiente, por crontab. Tiene que ser cuando las tiendas ya
 * estan encendidas, que es lo que hace falta para poder preguntarles como cerraron el
 * pedido.
 *
 * SI NO HAY NADA QUE CONTAR, NO MANDA CORREO. Es la leccion del correo anterior:
 * un informe que llega todos los dias con lo mismo deja de leerse.
 *
 * Para mirar un dia pasado: ReporteDiarioReenvioPagoVirtualReproceso.
 */
public class ReporteDiarioReenvioPagoVirtual {

	public static void main(final String[] args) {
		final SimpleDateFormat formatoFecha = new SimpleDateFormat("yyyy-MM-dd");
		final Calendar calendario = Calendar.getInstance();
		calendario.setTime(new Date());
		calendario.add(Calendar.DAY_OF_YEAR, -1);
		final String fecha = formatoFecha.format(calendario.getTime());

		ejecutar(fecha);
	}

	/**
	 * El cuerpo del proceso, aparte del main para que el reproceso lo pueda llamar
	 * con otra fecha sin copiar nada.
	 */
	/** Cuantos dias hacia atras se arrastran los casos que no han conciliado. */
	private static final int DIAS_ARRASTRE = 7;

	public static void ejecutar(final String fecha) {
		final ArrayList<ReenvioPedido> reenvios = ReenvioPedidoDAO.obtenerReenviosDelDia(fecha);

		final ArrayList<ReenvioPedido> arrastre = pendientesAnteriores(fecha, reenvios);
		final ArrayList<ReenvioPedidoDAO.ReemplazoPagoInfo> reemplazos = ReenvioPedidoDAO.obtenerReemplazosDelDia(fecha);

		System.out.println("Pagos virtuales enviados sin pago el " + fecha + ": " + reenvios.size()
				+ ", pendientes de dias anteriores: " + arrastre.size()
				+ ", reemplazos validados: " + reemplazos.size());

		if (reenvios.isEmpty() && arrastre.isEmpty() && reemplazos.isEmpty()) {
			System.out.println("No hay nada que reportar, no se manda correo.");
			return;
		}

		final String cuerpo = CorreoReenvioPagoVirtual.armarReporte(fecha, reenvios, arrastre, reemplazos);

		@SuppressWarnings("rawtypes")
		final ArrayList correos = GeneralDAO.obtenerCorreosParametro("REENVIOPAGOVIRTUAL");
		if (correos == null || correos.isEmpty()) {
			System.out.println("No hay destinatarios en REENVIOPAGOVIRTUAL: no se manda el correo.");
			return;
		}

		final CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
				"CLAVECORREOREPORTE");
		final Correo correo = new Correo();
		correo.setAsunto("Pagos virtuales sin pagar enviados a tienda - " + fecha);
		correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
		correo.setContrasena(infoCorreo.getClaveCorreo());
		correo.setMensaje(cuerpo);

		final ControladorEnvioCorreo controlador = new ControladorEnvioCorreo(correo, correos);
		controlador.enviarCorreoHTML();
		System.out.println("Correo enviado a " + correos.size() + " destinatario(s).");
	}

	/**
	 * Los casos de los dias anteriores que todavia no tienen rastro de pago.
	 *
	 * Un caso puede resolverse despues: el pago entra tarde, o la tienda estaba
	 * apagada cuando se miro. Por eso se vuelven a evaluar cada dia, con lo que se ve
	 * HOY, y solo sigue apareciendo el que de verdad continua sin aparecer. Asi un
	 * pedido no se pierde porque el dia que salio nadie abrio el correo.
	 *
	 * Se arrastran {@value #DIAS_ARRASTRE} dias: pasado ese tiempo el caso ya no es
	 * un pendiente del dia a dia sino algo que toca revisar aparte.
	 */
	private static ArrayList<ReenvioPedido> pendientesAnteriores(final String fecha,
			final ArrayList<ReenvioPedido> delDia) {
		final ArrayList<ReenvioPedido> pendientes = new ArrayList<ReenvioPedido>();
		try {
			final SimpleDateFormat formatoFecha = new SimpleDateFormat("yyyy-MM-dd");
			final Calendar calendario = Calendar.getInstance();
			calendario.setTime(formatoFecha.parse(fecha));
			calendario.add(Calendar.DAY_OF_YEAR, -1);
			final String hasta = formatoFecha.format(calendario.getTime());
			calendario.add(Calendar.DAY_OF_YEAR, -(DIAS_ARRASTRE - 1));
			final String desde = formatoFecha.format(calendario.getTime());

			final ArrayList<ReenvioPedido> anteriores = ReenvioPedidoDAO.obtenerReenviosEntre(desde, hasta);
			for (int i = 0; i < anteriores.size(); i++) {
				final ReenvioPedido r = anteriores.get(i);
				// Si se volvio a enviar el dia revisado ya sale arriba: no se repite.
				if (!r.isDeRiesgo() || estaEn(delDia, r.getIdPedido())) {
					continue;
				}
				final String veredicto = r.getVeredicto();
				if (ReenvioPedido.VEREDICTO_SIN_RASTRO.equals(veredicto)
						|| ReenvioPedido.VEREDICTO_SIN_DATO.equals(veredicto)) {
					pendientes.add(r);
				}
			}
		} catch (final Exception e) {
			// El arrastre es un extra: si falla, el informe del dia sale igual.
			System.out.println("No se pudieron traer los pendientes anteriores: " + e.toString());
		}
		return (pendientes);
	}

	private static boolean estaEn(final ArrayList<ReenvioPedido> lista, final int idPedido) {
		for (int i = 0; i < lista.size(); i++) {
			if (lista.get(i).getIdPedido() == idPedido) {
				return (true);
			}
		}
		return (false);
	}
}
