package ServiciosSer;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

/**
 * El mismo informe de ReporteDiarioReenvioPagoVirtual, pero para un dia que se pida.
 *
 * Sirve para volver a mirar un dia que no llego, o para revisar hacia atras cuando
 * aparece un descuadre. Corre exactamente la misma logica: aqui solo se decide la
 * fecha.
 *
 * Uso: java ServiciosSer.ReporteDiarioReenvioPagoVirtualReproceso 2026-11-28
 *
 * Sin argumento toma el dia de ayer, igual que el proceso normal.
 *
 * OJO: el veredicto se calcula con lo que se ve HOY, no con lo que se veia ese dia.
 * Un pedido que entonces no tenia rastro de pago puede aparecer conciliado ahora si
 * el dinero entro despues. Es a proposito: la pregunta que interesa es si la plata
 * llego, no si habia llegado a las 11:30.
 */
public class ReporteDiarioReenvioPagoVirtualReproceso {

	public static void main(final String[] args) {
		String fecha;
		if (args != null && args.length > 0 && args[0] != null && args[0].trim().length() == 10) {
			fecha = args[0].trim();
		} else {
			final SimpleDateFormat formatoFecha = new SimpleDateFormat("yyyy-MM-dd");
			final Calendar calendario = Calendar.getInstance();
			calendario.setTime(new Date());
			calendario.add(Calendar.DAY_OF_YEAR, -1);
			fecha = formatoFecha.format(calendario.getTime());
			System.out.println("Sin fecha en los argumentos: se toma " + fecha);
		}

		ReporteDiarioReenvioPagoVirtual.ejecutar(fecha);
	}
}
