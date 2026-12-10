package utilidadesSer;

import java.util.ArrayList;

import ModeloSer.CasoPedidoSinLlegar;
import ModeloSer.Pedido;

/**
 * El correo de la red de seguridad.
 *
 * La regla de este correo es la leccion del correo de "Antifraude" que se quito
 * en noviembre: una alerta que llega todos los dias con lo mismo deja de
 * leerse. Por eso el proceso no lo manda si no hay nada, y por eso lo PAGADO va
 * arriba de todo: es lo unico que obliga a levantarse de la silla.
 *
 * Las tablas se arman a mano y no con CorreoHtml.abrirTabla porque ese ayudante
 * escapa cada celda -no dejaria poner el sello de color- y alinea a la derecha
 * todo menos la primera columna, que para una nota escrita en español se lee
 * pesimo.
 */
public final class CorreoRedSeguridad {

	private CorreoRedSeguridad() {
	}

	public static String armar(final ArrayList<CasoPedidoSinLlegar> noEnviados,
			final ArrayList<CasoPedidoSinLlegar> pagados, final int maxMinutos,
			final boolean reenvioEncendido) {

		int resueltos = 0;
		int pendientes = 0;
		int enTiendaSinAviso = 0;
		double valorPendiente = 0;
		final ArrayList<CasoPedidoSinLlegar> todos = new ArrayList<CasoPedidoSinLlegar>();
		todos.addAll(noEnviados);
		todos.addAll(pagados);
		for (int i = 0; i < todos.size(); i++) {
			final CasoPedidoSinLlegar c = todos.get(i);
			if (c.estaResuelto()) {
				resueltos++;
				continue;
			}
			pendientes++;
			valorPendiente += c.getPedido().getTotal_neto();
			if (CasoPedidoSinLlegar.YA_SE_INTENTO.equals(c.getResultado())) {
				enTiendaSinAviso++;
			}
		}
		double valorPagado = 0;
		int pagadosPendientes = 0;
		for (int i = 0; i < pagados.size(); i++) {
			if (pagados.get(i).sigueSinLlegar()) {
				pagadosPendientes++;
				valorPagado += pagados.get(i).getPedido().getTotal_neto();
			}
		}

		final StringBuilder sb = new StringBuilder();
		sb.append(CorreoHtml.abrir("PEDIDOS QUE NO LLEGARON A LA TIENDA",
				"Red de seguridad de los canales que no tenian ninguna: bot, DIDI y tienda virtual", 980));

		sb.append("<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" ")
				.append("style=\"border-collapse:separate;border-spacing:8px 0;margin-bottom:22px;\"><tr>");
		sb.append(tarjeta("Pagados sin llegar", String.valueOf(pagadosPendientes),
				CorreoHtml.pesos(valorPagado), CorreoHtml.ROJO));
		sb.append(tarjeta("Siguen sin llegar", String.valueOf(pendientes),
				CorreoHtml.pesos(valorPendiente), CorreoHtml.AMARILLO));
		sb.append(tarjeta("Los salvó el reintento", String.valueOf(resueltos),
				"ya están en cocina", "#1b7f3b"));
		sb.append("</tr></table>");

		if (enTiendaSinAviso > 0) {
			sb.append("<div style=\"border-left:5px solid ").append(CorreoHtml.AMARILLO)
					.append(";background:#fff8e1;color:#6b5600;padding:12px 14px;font-size:13px;")
					.append("margin:4px 0 14px;\">")
					.append("A ").append(enTiendaSinAviso)
					.append(" pedido(s) YA se les había intentado el envío y no se confirmó, así que")
					.append(" no se reenviaron solos: desde el central no hay forma de saber si la")
					.append(" tienda alcanzó a recibirlos, y mandarlos otra vez podría sacar dos veces")
					.append(" la misma pizza. <strong>Hay que mirarlos en la tienda</strong>: si no")
					.append(" están, se reenvían desde la pantalla de consulta de pedidos.")
					.append("</div>");
		}

		if (pagadosPendientes > 0) {
			sb.append(CorreoHtml.aviso("El cliente YA PAGÓ " + CorreoHtml.pesos(valorPagado)
					+ " y la cocina no tiene el pedido. Es lo más grave que mira esta red: hay plata "
					+ "cobrada. Si no se alcanza a hacer, hay que devolverla."));
		}
		if (!pagados.isEmpty()) {
			sb.append(tabla("Pagados y sin llegar a la tienda", pagados, true));
		}

		if (!noEnviados.isEmpty()) {
			sb.append(tabla("Finalizados que nadie empujó a la tienda", noEnviados, false));
		}

		sb.append("<div style=\"font-size:12px;color:#64748b;margin:6px 0 16px;\">")
				.append(reenvioEncendido
						? "El reintento automático está encendido y solo actúa sobre pedidos de menos de "
								+ maxMinutos + " minutos. Más viejos que eso se avisan pero no se mandan "
								+ "solos: soltarle a la cocina de golpe lo represado de una tienda que "
								+ "estuvo caída es peor que el problema."
						: "OJO: el reintento automático está APAGADO (parámetro REDSEGREENVIAR). "
								+ "Estos pedidos hay que mandarlos a mano.")
				.append("</div>");

		sb.append(CorreoHtml.cerrar("Red de seguridad de pedidos - Servicios Pizza Americana"));
		return (sb.toString());
	}

	private static String tabla(final String titulo, final ArrayList<CasoPedidoSinLlegar> casos,
			final boolean mostrarPago) {
		if (casos.isEmpty()) {
			return ("");
		}
		final String[] encabezados = mostrarPago
				? new String[] { "Pedido", "Canal", "Tienda", "Cliente", "Valor", "Pagó hace", "Qué pasó" }
				: new String[] { "Pedido", "Canal", "Tienda", "Cliente", "Valor", "Esperando", "Qué pasó" };
		final String[] alineacion = { "left", "left", "left", "left", "right", "right", "left" };

		final StringBuilder sb = new StringBuilder();
		sb.append("<div style=\"font-size:15px;font-weight:bold;color:").append(CorreoHtml.AZUL)
				.append(";margin:0 0 8px;\">").append(CorreoHtml.h(titulo)).append("</div>");
		sb.append("<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"")
				.append(" style=\"border-collapse:collapse;font-size:13px;\"><tr>");
		for (int i = 0; i < encabezados.length; i++) {
			sb.append("<td style=\"background:#eef1f8;color:").append(CorreoHtml.AZUL)
					.append(";font-weight:bold;padding:9px 12px;text-align:").append(alineacion[i])
					.append(";\">").append(CorreoHtml.h(encabezados[i])).append("</td>");
		}
		sb.append("</tr>");

		for (int i = 0; i < casos.size(); i++) {
			final CasoPedidoSinLlegar c = casos.get(i);
			final Pedido p = c.getPedido();
			final String quePaso = sello(c.getResultado())
					+ (c.getNota().isEmpty() ? ""
							: "<div style=\"font-size:11px;color:#64748b;margin-top:3px;\">"
									+ CorreoHtml.h(c.getNota()) + "</div>");
			final String[] celdas = { CorreoHtml.h(String.valueOf(p.getIdpedido())),
					CorreoHtml.h(p.getOrigen()), CorreoHtml.h(p.getNombretienda()),
					CorreoHtml.h(p.getNombrecliente()), CorreoHtml.pesos(p.getTotal_neto()),
					tiempo(c.getMinutosEsperando()), quePaso };
			sb.append("<tr>");
			for (int j = 0; j < celdas.length; j++) {
				sb.append("<td style=\"padding:8px 12px;border-bottom:1px solid #e7e9ee;vertical-align:top;")
						.append("text-align:").append(alineacion[j]).append(";\">").append(celdas[j])
						.append("</td>");
			}
			sb.append("</tr>");
		}
		sb.append("</table><div style=\"height:20px;line-height:20px;\">&nbsp;</div>");
		return (sb.toString());
	}

	/**
	 * "489 min" no dice nada de un vistazo; "8 h 9 min" si. Y la diferencia
	 * entre media hora y ocho horas es justo lo que decide si esto se atiende
	 * ya o se archiva.
	 */
	private static String tiempo(final int minutos) {
		if (minutos < 60) {
			return (minutos + " min");
		}
		final int horas = minutos / 60;
		final int resto = minutos % 60;
		return (resto == 0 ? horas + " h" : horas + " h " + resto + " min");
	}

	private static String sello(final String resultado) {
		String fondo = "#eef2f7";
		String letra = CorreoHtml.GRIS;
		if (CasoPedidoSinLlegar.RESUELTO.equals(resultado)) {
			fondo = "#e8f6ec";
			letra = "#1b7f3b";
		} else if (CasoPedidoSinLlegar.PAGADO_SIN_LLEGAR.equals(resultado)
				|| CasoPedidoSinLlegar.FALLO.equals(resultado)) {
			fondo = "#fdeceb";
			letra = "#8a1c1f";
		} else if (CasoPedidoSinLlegar.YA_SE_INTENTO.equals(resultado)
				|| CasoPedidoSinLlegar.NO_REINTENTADO.equals(resultado)) {
			fondo = "#fff8e1";
			letra = "#8a6d00";
		}
		return ("<span style=\"display:inline-block;background:" + fondo + ";color:" + letra
				+ ";font-size:11px;font-weight:700;padding:4px 8px;border-radius:10px;white-space:nowrap;\">"
				+ CorreoHtml.h(resultado) + "</span>");
	}

	private static String tarjeta(final String rotulo, final String numero, final String pie,
			final String color) {
		final StringBuilder sb = new StringBuilder();
		sb.append("<td width=\"33%\" style=\"background:#ffffff;border:1px solid #e2e8f0;border-top:3px solid ")
				.append(color).append(";border-radius:8px;padding:14px 12px;text-align:center;\">");
		sb.append("<div style=\"font-size:11px;font-weight:700;color:#64748b;text-transform:uppercase;")
				.append("letter-spacing:0.5px;\">").append(CorreoHtml.h(rotulo)).append("</div>");
		sb.append("<div style=\"font-size:22px;font-weight:800;color:").append(color)
				.append(";margin:6px 0 2px 0;\">").append(CorreoHtml.h(numero)).append("</div>");
		sb.append("<div style=\"font-size:11px;color:#64748b;\">").append(CorreoHtml.h(pie)).append("</div>");
		sb.append("</td>");
		return (sb.toString());
	}
}
