package utilidadesSer;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import ModeloSer.NovedadDidi;
import capaModeloINV.DesechoTienda;

/**
 * El correo diario de novedades de plataforma y desechos.
 *
 * Solo arma HTML a partir de lo que ya se averiguo: no consulta nada ni envia nada. Por
 * eso se puede generar una vista previa en un archivo sin tocar las tiendas.
 *
 * El orden del correo es el orden de lo que hay que hacer: primero lo que no se pudo
 * revisar (para que un informe incompleto no parezca uno limpio), despues los pedidos que
 * requieren gestion, y al final lo que esta bien y los desechos.
 */
public final class CorreoNovedadesPlataforma {

	private static final String VERDE = "#1b7f3b";
	private static final String NARANJA = "#9a6700";

	private CorreoNovedadesPlataforma() {
	}

	/** Cancelado alla y vendido aca. */
	private static boolean esCanceladoVendido(final NovedadDidi n) {
		return n.isCanceladoEnPlataforma() && !n.isAnuladoEnTienda();
	}

	/** Los que no se arreglan solos: alguien tiene que mirarlos. */
	private static boolean requiereGestion(final NovedadDidi n) {
		if (!n.isVerificado()) {
			return true;
		}
		if (n.isCanceladoEnPlataforma()) {
			return !n.isAnuladoEnTienda();
		}
		if (n.isEntregadoEnPlataforma()) {
			return n.isAnuladoEnTienda();
		}
		return true;
	}

	private static int gravedad(final NovedadDidi n) {
		if (esCanceladoVendido(n)) {
			return 0;
		}
		if (n.isEntregadoEnPlataforma() && n.isAnuladoEnTienda()) {
			return 1;
		}
		return n.isVerificado() ? 2 : 3;
	}

	public static String armar(final String fecha, final ArrayList<NovedadDidi> novedades,
			final List<String> tiendasSinRespuesta, final String errorCruce,
			final LinkedHashMap<String, ArrayList<DesechoTienda>> desechos) {

		int cancelados = 0;
		int canceladosVendidos = 0;
		int entregados = 0;
		int sinVerificar = 0;
		int abiertos = 0;
		double porConciliar = 0;
		for (final NovedadDidi n : novedades) {
			if (n.isCanceladoEnPlataforma()) {
				cancelados++;
				if (esCanceladoVendido(n)) {
					canceladosVendidos++;
				}
				porConciliar += n.getValorPorConciliar();
			} else if (n.isEntregadoEnPlataforma()) {
				entregados++;
			} else if (n.isVerificado()) {
				abiertos++;
			} else {
				sinVerificar++;
			}
		}

		final StringBuilder sb = new StringBuilder();
		sb.append(CorreoHtml.abrir("NOVEDADES DE PLATAFORMA",
				fechaLarga(fecha) + " - Pedidos que la tienda tuvo que avanzar a mano", 900));

		// Lo que NO se reviso va arriba: sin esto un informe incompleto parece limpio.
		if (errorCruce != null && !errorCruce.isEmpty()) {
			sb.append(CorreoHtml.aviso("No se pudo leer el central para identificar la plataforma de algunos pedidos,"
					+ " así que no se consultaron en Rappi ni en DiDi. Detalle: " + errorCruce));
		}
		if (tiendasSinRespuesta != null && !tiendasSinRespuesta.isEmpty()) {
			sb.append("<div style=\"border-left:5px solid ").append(CorreoHtml.AMARILLO)
					.append(";background:#fff8e1;color:#6b5600;padding:12px 14px;font-size:13px;margin-bottom:18px;\">")
					.append("<b>Informe incompleto.</b> No contestaron y no se revisaron: <b>")
					.append(CorreoHtml.h(String.join(", ", tiendasSinRespuesta))).append("</b>.</div>");
		}

		sb.append("<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"")
				.append(" style=\"border-collapse:separate;border-spacing:8px 0;margin-bottom:20px;\"><tr>");
		sb.append(tarjeta("Pedidos con novedad", String.valueOf(novedades.size()), "avanzados a mano",
				CorreoHtml.AZUL));
		sb.append(tarjeta("Cancelados en plataforma", String.valueOf(cancelados),
				canceladosVendidos + " vendidos en tienda", cancelados > 0 ? CorreoHtml.ROJO : CorreoHtml.GRIS));
		sb.append(tarjeta("Por conciliar", CorreoHtml.pesos(porConciliar), "cancelado allá, vendido acá",
				porConciliar > 0 ? CorreoHtml.ROJO : CorreoHtml.GRIS));
		sb.append(tarjeta("Entregados", String.valueOf(entregados), "confirmado por la plataforma", VERDE));
		sb.append(tarjeta("Abiertos o sin verificar", String.valueOf(abiertos + sinVerificar),
				sinVerificar + " sin respuesta", abiertos + sinVerificar > 0 ? NARANJA : CorreoHtml.GRIS));
		sb.append("</tr></table>");

		if (canceladosVendidos > 0) {
			sb.append(CorreoHtml.aviso(canceladosVendidos + " pedido(s) por " + CorreoHtml.pesos(porConciliar)
					+ " están vendidos en la tienda y CANCELADOS en la plataforma. Cancelado no siempre es no pagado:"
					+ " confirmarlo contra la liquidación de cada plataforma."));
		}

		if (!novedades.isEmpty()) {
			resumenPorTienda(sb, novedades);

			final ArrayList<NovedadDidi> gestion = new ArrayList<NovedadDidi>();
			final ArrayList<NovedadDidi> bien = new ArrayList<NovedadDidi>();
			for (final NovedadDidi n : novedades) {
				(requiereGestion(n) ? gestion : bien).add(n);
			}
			Collections.sort(gestion, new Comparator<NovedadDidi>() {
				@Override
				public int compare(final NovedadDidi a, final NovedadDidi b) {
					return Integer.compare(gravedad(a), gravedad(b));
				}
			});
			detalle(sb, "Para revisar", gestion, fecha);
			detalle(sb, "Sin acción", bien, fecha);
		} else {
			sb.append("<div style=\"font-size:13px;color:#64748b;margin-bottom:20px;\">")
					.append("No hay pedidos de plataforma avanzados a mano en las tiendas que contestaron.</div>");
		}

		seccionDesechos(sb, desechos);

		sb.append(CorreoHtml.cerrar("Informe automático diario - Servicios Pizza Americana"));
		return sb.toString();
	}

	private static void resumenPorTienda(final StringBuilder sb, final List<NovedadDidi> novedades) {
		final LinkedHashMap<String, double[]> porTienda = new LinkedHashMap<String, double[]>();
		for (final NovedadDidi n : novedades) {
			double[] c = porTienda.get(n.getNombreTienda());
			if (c == null) {
				c = new double[7];
				porTienda.put(n.getNombreTienda(), c);
			}
			c[0]++;
			if ("RAP".equalsIgnoreCase(n.getPlataforma())) {
				c[1]++;
			} else if ("DID".equalsIgnoreCase(n.getPlataforma())) {
				c[2]++;
			}
			if (n.isCanceladoEnPlataforma()) {
				c[3]++;
			} else if (n.isEntregadoEnPlataforma()) {
				c[4]++;
			} else {
				c[5]++;
			}
			c[6] += n.getValorPorConciliar();
		}
		sb.append(CorreoHtml.abrirTabla("Resumen por tienda", "Tienda", "Pedidos", "Rappi", "DiDi", "Cancelados",
				"Entregados", "Abiertos / sin verificar", "Por conciliar"));
		final double[] total = new double[7];
		for (final Map.Entry<String, double[]> e : porTienda.entrySet()) {
			final double[] c = e.getValue();
			for (int i = 0; i < total.length; i++) {
				total[i] += c[i];
			}
			sb.append(CorreoHtml.fila(e.getKey(), num(c[0]), num(c[1]), num(c[2]), num(c[3]), num(c[4]), num(c[5]),
					CorreoHtml.pesos(c[6])));
		}
		sb.append(CorreoHtml.filaTotal("TOTAL", num(total[0]), num(total[1]), num(total[2]), num(total[3]),
				num(total[4]), num(total[5]), CorreoHtml.pesos(total[6])));
		sb.append(CorreoHtml.cerrarTabla());
	}

	private static void detalle(final StringBuilder sb, final String titulo, final List<NovedadDidi> filas,
			final String fecha) {
		if (filas.isEmpty()) {
			return;
		}
		abrirTablaTexto(sb, titulo + " (" + filas.size() + ")",
				new String[] { "Pedido", "Plataforma", "En la tienda", "En la plataforma", "Valor", "Qué hacer" }, 4);
		for (final NovedadDidi n : filas) {
			final String fondo = esCanceladoVendido(n) ? "background:#fff5f5;" : "";
			sb.append("<tr>");
			celda(sb, fondo, "left", "<b>" + n.getIdPedidoTienda() + "</b>" + menor(n.getNombreTienda()));

			String plataforma;
			if ("RAP".equalsIgnoreCase(n.getPlataforma())) {
				plataforma = sello("Rappi", "#e8432e", "#ffffff");
			} else if ("DID".equalsIgnoreCase(n.getPlataforma())) {
				plataforma = sello("DiDi", "#f28c00", "#ffffff");
			} else {
				plataforma = sello("Sin identificar", "#eef2f7", CorreoHtml.GRIS);
			}
			if (n.getIdOrdenComercio() != null && !n.getIdOrdenComercio().isEmpty()) {
				plataforma += menor("orden " + n.getIdOrdenComercio());
			}
			celda(sb, fondo, "left", plataforma);

			String tienda = CorreoHtml.h(n.getAnuladoEnTiendaTexto());
			tienda += menor(avisos(n.getNovedad()));
			celda(sb, fondo, "left", tienda);

			String alla;
			if (n.isCanceladoEnPlataforma()) {
				alla = sello("Cancelado", "#fdeceb", "#8a1c1f");
			} else if (n.isEntregadoEnPlataforma()) {
				alla = sello("Entregado", "#e8f6ec", VERDE);
			} else if (n.isVerificado()) {
				alla = sello("Abierto", "#fff8e1", NARANJA);
			} else {
				alla = sello("Sin verificar", "#eef2f7", CorreoHtml.GRIS);
			}
			if (n.isVerificado()) {
				alla += menor(n.getEstadoPlataformaDescripcion()
						+ (n.getEstadoPlataforma() >= 900 && "DID".equalsIgnoreCase(n.getPlataforma())
								? " (" + n.getEstadoPlataforma() + ")"
								: ""));
				final String hora = hora(n.getFechaCierrePlataforma(), fecha);
				if (!hora.isEmpty()) {
					alla += menor(hora);
				}
			}
			celda(sb, fondo, "left", alla);

			celda(sb, fondo, "right", CorreoHtml.h(CorreoHtml.pesos(n.getValorTotal())));
			celda(sb, fondo + (esCanceladoVendido(n) ? "color:#8a1c1f;font-weight:bold;" : ""), "left",
					CorreoHtml.h(n.getLectura()));
			sb.append("</tr>");
		}
		sb.append(CorreoHtml.cerrarTabla());
	}

	private static void seccionDesechos(final StringBuilder sb,
			final LinkedHashMap<String, ArrayList<DesechoTienda>> desechos) {
		if (desechos == null || desechos.isEmpty()) {
			return;
		}
		sb.append("<div style=\"margin:10px 0 14px;padding:10px 14px;background:").append(CorreoHtml.AZUL)
				.append(";color:#ffffff;font-size:17px;font-weight:bold;border-radius:6px;\">Desechos del día</div>");

		final ArrayList<String> sinDesechos = new ArrayList<String>();
		double total = 0;
		sb.append(CorreoHtml.abrirTabla("Costo por tienda", "Tienda", "Registros", "Costo"));
		for (final Map.Entry<String, ArrayList<DesechoTienda>> e : desechos.entrySet()) {
			if (e.getValue().isEmpty()) {
				sinDesechos.add(e.getKey());
				continue;
			}
			double costo = 0;
			for (final DesechoTienda d : e.getValue()) {
				costo += costo(d);
			}
			total += costo;
			sb.append(CorreoHtml.fila(e.getKey(), String.valueOf(e.getValue().size()), CorreoHtml.pesos(costo)));
		}
		sb.append(CorreoHtml.filaTotal("TOTAL", "", CorreoHtml.pesos(total)));
		sb.append("</table>");
		if (!sinDesechos.isEmpty()) {
			sb.append("<div style=\"font-size:12px;color:#64748b;margin-top:8px;\">Sin desechos registrados: ")
					.append(CorreoHtml.h(String.join(", ", sinDesechos))).append(".</div>");
		}
		sb.append("<div style=\"height:20px;line-height:20px;\">&nbsp;</div>");

		for (final Map.Entry<String, ArrayList<DesechoTienda>> e : desechos.entrySet()) {
			if (e.getValue().isEmpty()) {
				continue;
			}
			abrirTablaTexto(sb, e.getKey(),
					new String[] { "Id", "Qué se desechó", "Motivo", "Cantidad", "Costo", "Usuario" }, -1);
			for (final DesechoTienda d : e.getValue()) {
				final boolean porGramos = d.getGramos() > 0 && d.getCantidad() == 0;
				sb.append("<tr>");
				celda(sb, "", "left", String.valueOf(d.getIdDesechoTienda()));
				celda(sb, "", "left",
						CorreoHtml.h(d.getDescripcionDesecho()) + menor(d.getDescripcion()));
				celda(sb, "", "left", CorreoHtml.h(d.getMotivo()));
				celda(sb, "", "right", CorreoHtml.h(porGramos ? cantidad(d.getGramos()) + " g"
						: cantidad(d.getCantidad()) + " und"));
				celda(sb, "", "right", CorreoHtml.h(CorreoHtml.pesos(costo(d))));
				celda(sb, "", "left", CorreoHtml.h(d.getUsuario()));
				sb.append("</tr>");
			}
			sb.append(CorreoHtml.cerrarTabla());
		}
	}

	/** El costo es por gramo cuando se desecha por peso y por unidad en los demas. */
	private static double costo(final DesechoTienda d) {
		return d.getGramos() > 0 && d.getCantidad() == 0 ? d.getGramos() * d.getCosto()
				: d.getCosto() * d.getCantidad();
	}

	private static String cantidad(final double valor) {
		return valor == Math.rint(valor) ? CorreoHtml.entero((long) valor) : CorreoHtml.decimales(valor);
	}

	private static String num(final double valor) {
		return String.valueOf((long) valor);
	}

	/** Las dos novedades del POS, en corto. */
	private static String avisos(final String novedad) {
		if (novedad == null) {
			return "";
		}
		final ArrayList<String> partes = new ArrayList<String>();
		for (final String una : novedad.split("\\|")) {
			if (una.contains("ESTADO ESPERA")) {
				partes.add("se quedó en espera");
			} else if (una.contains("SIN ENTREGAR POR DOMICILIARIO")) {
				partes.add("sin entrega del domiciliario");
			} else {
				partes.add(una);
			}
		}
		return String.join(" y ", partes);
	}

	/** DiDi y Rappi mandan la hora distinto; aqui solo se muestra HH:mm (y el dia si no es el mismo). */
	private static String hora(final String cierre, final String fecha) {
		if (cierre == null || cierre.length() < 16) {
			return "";
		}
		final String dia = cierre.substring(0, 10);
		final String hora = cierre.substring(11, 16);
		return "cierre " + (dia.equals(fecha) ? "" : dia + " ") + hora;
	}

	private static String fechaLarga(final String fecha) {
		try {
			return new SimpleDateFormat("d 'de' MMMM 'de' yyyy", new Locale("es", "CO"))
					.format(new SimpleDateFormat("yyyy-MM-dd").parse(fecha));
		} catch (final Exception e) {
			return fecha;
		}
	}

	private static void abrirTablaTexto(final StringBuilder sb, final String titulo, final String[] encabezados,
			final int columnaDerecha) {
		sb.append("<div style=\"font-size:15px;font-weight:bold;color:").append(CorreoHtml.AZUL)
				.append(";margin:0 0 8px;\">").append(CorreoHtml.h(titulo)).append("</div>");
		sb.append("<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"")
				.append(" style=\"border-collapse:collapse;font-size:13px;\"><tr>");
		for (int i = 0; i < encabezados.length; i++) {
			sb.append("<td style=\"background:#eef1f8;color:").append(CorreoHtml.AZUL)
					.append(";font-weight:bold;padding:8px 8px;text-align:")
					.append(i == columnaDerecha ? "right" : "left").append(";\">")
					.append(CorreoHtml.h(encabezados[i])).append("</td>");
		}
		sb.append("</tr>");
	}

	private static void celda(final StringBuilder sb, final String extra, final String alineacion, final String html) {
		sb.append("<td style=\"padding:8px 8px;border-bottom:1px solid #e7e9ee;vertical-align:top;text-align:")
				.append(alineacion).append(';').append(extra).append("\">").append(html).append("</td>");
	}

	private static String menor(final String texto) {
		return "<div style=\"font-size:11px;color:#64748b;margin-top:3px;font-weight:normal;\">"
				+ CorreoHtml.h(texto) + "</div>";
	}

	private static String sello(final String texto, final String fondo, final String letra) {
		return "<span style=\"display:inline-block;background:" + fondo + ";color:" + letra
				+ ";font-size:11px;font-weight:700;padding:3px 9px;border-radius:10px;white-space:nowrap;\">"
				+ CorreoHtml.h(texto) + "</span>";
	}

	private static String tarjeta(final String rotulo, final String numero, final String pie, final String color) {
		return "<td width=\"20%\" style=\"background:#ffffff;border:1px solid #e2e8f0;border-top:3px solid " + color
				+ ";border-radius:8px;padding:12px 8px;text-align:center;vertical-align:top;\">"
				+ "<div style=\"font-size:10px;font-weight:700;color:#64748b;text-transform:uppercase;\">"
				+ CorreoHtml.h(rotulo) + "</div><div style=\"font-size:21px;font-weight:800;color:" + color
				+ ";margin:6px 0 2px 0;\">" + CorreoHtml.h(numero) + "</div>"
				+ "<div style=\"font-size:11px;color:#64748b;\">" + CorreoHtml.h(pie) + "</div></td>";
	}
}
