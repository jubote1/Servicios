package utilidadesSer;

import java.util.ArrayList;

import ModeloSer.ReenvioPedido;

/**
 * El correo diario de reenvios de pago virtual.
 *
 * La idea del correo es que se pueda leer en veinte segundos y que deje claro lo
 * unico que importa: de los pedidos que salieron a la tienda sin que existiera el
 * pago, en cuales aparecio la plata despues y en cuales no.
 *
 * Reemplaza al correo de "Antifraude" que salia uno por reenvio, disparaba en el
 * 93,6% de los casos y no decia nada que se pudiera accionar.
 *
 * Primero va el bloque de los casos sin rastro -que es donde hay que mirar- y
 * despues el resto, como respaldo. Si no hay ningun caso de riesgo el correo
 * tampoco se manda: ver ReporteDiarioReenvioPagoVirtual.
 */
public final class CorreoReenvioPagoVirtual {

	private CorreoReenvioPagoVirtual() {
	}

	public static String armarReporte(final String fecha, final ArrayList<ReenvioPedido> reenvios) {
		return (armarReporte(fecha, reenvios, new ArrayList<ReenvioPedido>()));
	}

	/**
	 * `arrastre` son los casos de dias anteriores que SIGUEN sin rastro de pago (o
	 * cuya tienda no habia contestado). Van al final, para que un caso no se pierda
	 * solo porque el dia que salio nadie alcanzo a mirar el correo.
	 */
	public static String armarReporte(final String fecha, final ArrayList<ReenvioPedido> reenvios,
			final ArrayList<ReenvioPedido> arrastre) {

		int riesgo = 0;
		int sinRastro = 0;
		int concilia = 0;
		int sinDato = 0;
		double valorSinRastro = 0;
		double valorRiesgo = 0;
		for (int i = 0; i < reenvios.size(); i++) {
			final ReenvioPedido r = reenvios.get(i);
			if (!r.isDeRiesgo()) {
				continue;
			}
			riesgo++;
			valorRiesgo += r.getValor();
			final String v = r.getVeredicto();
			if (ReenvioPedido.VEREDICTO_SIN_RASTRO.equals(v)) {
				sinRastro++;
				valorSinRastro += r.getValor();
			} else if (ReenvioPedido.VEREDICTO_CONCILIA.equals(v)) {
				concilia++;
			} else if (ReenvioPedido.VEREDICTO_SIN_DATO.equals(v)) {
				sinDato++;
			}
		}

		final StringBuilder sb = new StringBuilder();
		sb.append(CorreoHtml.abrir("REENVIOS DE PAGO VIRTUAL",
				"Pedidos que salieron a la tienda sin pago registrado", 900));

		sb.append("<div style=\"background:#f8fafc;border:1px solid #e2e8f0;border-left:4px solid ")
				.append(CorreoHtml.AZUL)
				.append(";border-radius:6px;padding:12px 16px;margin-bottom:20px;font-size:13px;color:#334155;\">");
		sb.append("Dia revisado: <strong>").append(CorreoHtml.h(fecha)).append("</strong>");
		sb.append(" &nbsp;&middot;&nbsp; ").append(reenvios.size()).append(" reenvio(s) en total, ")
				.append(riesgo).append(" de ellos a la tienda con pago virtual sin pagar.");
		sb.append("</div>");

		// Las cuatro cifras que resumen el dia.
		sb.append("<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" ")
				.append("style=\"border-collapse:separate;border-spacing:8px 0;margin-bottom:22px;\"><tr>");
		sb.append(tarjeta("A revisar", String.valueOf(riesgo), CorreoHtml.pesos(valorRiesgo), CorreoHtml.AZUL));
		sb.append(tarjeta("Sin rastro de pago", String.valueOf(sinRastro), CorreoHtml.pesos(valorSinRastro),
				CorreoHtml.ROJO));
		sb.append(tarjeta("Concilia", String.valueOf(concilia), "el dinero aparecio", "#1b7f3b"));
		sb.append(tarjeta("Falta dato", String.valueOf(sinDato), "tienda sin responder", CorreoHtml.GRIS));
		sb.append("</tr></table>");

		if (sinRastro > 0) {
			sb.append(CorreoHtml.aviso("Hay " + sinRastro + " pedido(s) por " + CorreoHtml.pesos(valorSinRastro)
					+ " que salieron a la tienda, se cerraron como pago virtual y no tienen ningun rastro de "
					+ "cobro: ni evento de la pasarela, ni pago en el central, ni otra forma de pago en la "
					+ "tienda. Son los que hay que preguntar."));
		}

		sb.append(tabla("Pedidos a revisar (fueron a la tienda con pago virtual sin pagar)", reenvios, true));
		sb.append(tabla("Los demas reenvios del dia", reenvios, false));

		if (arrastre != null && !arrastre.isEmpty()) {
			double valorArrastre = 0;
			for (int i = 0; i < arrastre.size(); i++) {
				valorArrastre += arrastre.get(i).getValor();
			}
			sb.append("<div style=\"border-left:5px solid ").append(CorreoHtml.AMARILLO)
					.append(";background:#fff8e1;color:#6b5600;padding:12px 14px;font-size:13px;")
					.append("margin:4px 0 14px;\">")
					.append("Vienen de dias anteriores y todavia no aparece el pago: ")
					.append(arrastre.size()).append(" pedido(s) por ")
					.append(CorreoHtml.h(CorreoHtml.pesos(valorArrastre)))
					.append(". Se vuelven a mirar cada dia hasta que concilien.")
					.append("</div>");
			sb.append(tabla("Pendientes de dias anteriores", arrastre, true));
		}

		// Texto plano: CorreoHtml.cerrar escapa lo que recibe, asi que una entidad
		// HTML aqui saldria escrita tal cual en el pie del correo.
		sb.append(CorreoHtml.cerrar("Informe automatico diario - Servicios Pizza Americana"));
		return (sb.toString());
	}

	/**
	 * La tabla del cuerpo. `soloRiesgo` separa los dos bloques: arriba los que
	 * importan, abajo el resto para poder mirar quien reenvia y cuanto.
	 */
	private static String tabla(final String titulo, final ArrayList<ReenvioPedido> reenvios,
			final boolean soloRiesgo) {

		final ArrayList<ReenvioPedido> filas = new ArrayList<ReenvioPedido>();
		for (int i = 0; i < reenvios.size(); i++) {
			if (reenvios.get(i).isDeRiesgo() == soloRiesgo) {
				filas.add(reenvios.get(i));
			}
		}
		if (filas.isEmpty()) {
			return ("<div style=\"font-size:13px;color:#64748b;margin:18px 0 26px;\">"
					+ CorreoHtml.h(titulo) + ": ninguno.</div>");
		}

		// La tabla se arma aqui y no con CorreoHtml.abrirTabla/fila porque esas
		// escapan cada celda (no dejarian poner el sello de color ni el numero de la
		// tienda en segunda linea) y alinean a la derecha todo menos la primera
		// columna, que para una explicacion escrita a mano se lee pesimo.
		final String[] encabezados = { "Pedido", "Tienda", "Hora", "Asesor", "Valor",
				soloRiesgo ? "Que explico el asesor" : "Explicacion", "Que se encontro", "Veredicto" };
		final String[] alineacion = { "left", "left", "left", "left", "right", "left", "left", "left" };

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

		for (int i = 0; i < filas.size(); i++) {
			final ReenvioPedido r = filas.get(i);
			final String explicacion = r.getExplicacion().isEmpty()
					? "<span style=\"color:#94a3b8;\">(no se pidio)</span>"
					: CorreoHtml.h(r.getExplicacion());
			String pedido = CorreoHtml.h(String.valueOf(r.getIdPedido()));
			if (r.getIdPedidoTienda() > 0) {
				pedido = pedido + "<br><span style=\"font-size:11px;color:#64748b;\">tienda "
						+ r.getIdPedidoTienda() + "</span>";
			}
			final String[] celdas = { pedido, CorreoHtml.h(r.getNombreTienda()), CorreoHtml.h(r.getCuando()),
					CorreoHtml.h(r.getUsuario()), CorreoHtml.pesos(r.getValor()), explicacion,
					"<span style=\"font-size:12px;color:#475569;\">" + CorreoHtml.h(r.getRastro()) + "</span>",
					sello(r.getVeredicto()) };
			sb.append("<tr>");
			for (int c = 0; c < celdas.length; c++) {
				sb.append("<td style=\"padding:8px 12px;border-bottom:1px solid #e7e9ee;vertical-align:top;")
						.append("text-align:").append(alineacion[c]).append(";\">").append(celdas[c])
						.append("</td>");
			}
			sb.append("</tr>");
		}
		sb.append("</table><div style=\"height:20px;line-height:20px;\">&nbsp;</div>");
		return (sb.toString());
	}

	private static String sello(final String veredicto) {
		String fondo = "#eef2f7";
		String letra = CorreoHtml.GRIS;
		if (ReenvioPedido.VEREDICTO_SIN_RASTRO.equals(veredicto)) {
			fondo = "#fdeceb";
			letra = "#8a1c1f";
		} else if (ReenvioPedido.VEREDICTO_CONCILIA.equals(veredicto)) {
			fondo = "#e8f6ec";
			letra = "#1b7f3b";
		} else if (ReenvioPedido.VEREDICTO_ANULADO.equals(veredicto)) {
			fondo = "#fff8e1";
			letra = "#8a6d00";
		}
		return ("<span style=\"display:inline-block;background:" + fondo + ";color:" + letra
				+ ";font-size:11px;font-weight:700;padding:4px 8px;border-radius:10px;white-space:nowrap;\">"
				+ CorreoHtml.h(veredicto) + "</span>");
	}

	private static String tarjeta(final String rotulo, final String numero, final String pie, final String color) {
		final StringBuilder sb = new StringBuilder();
		sb.append("<td width=\"25%\" style=\"background:#ffffff;border:1px solid #e2e8f0;border-top:3px solid ")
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
