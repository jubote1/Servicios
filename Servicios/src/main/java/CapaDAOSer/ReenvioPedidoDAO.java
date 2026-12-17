package CapaDAOSer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ConexionSer.ConexionBaseDatos;
import ModeloSer.ReenvioPedido;

/**
 * Los pagos virtuales que salieron a la tienda sin estar pagos en un dia, y la busqueda
 * de que paso con cada uno.
 *
 * `pedido_reenvio` anota TODO envio manual -incluido el primer envio de los pedidos en
 * efectivo de la tienda virtual y la app-, asi que aqui solo se leen los de pago virtual
 * enviados sin pago: lo demas no es novedad.
 *
 * POR QUE EXISTE ESTE PROCESO
 *
 * Antes, cada vez que el Contact Center reenviaba a la tienda un pedido de pago
 * virtual sin pago, el central mandaba un correo de "Antifraude" a un Gmail
 * personal. Ese correo disparaba en el 93,6% de los reenvios (486 de 519 entre el
 * 1-sep y el 28-nov de 2026), no distinguia nada y nadie actuaba sobre el.
 *
 * Lo que si hay debajo, medido el 2026-11-29 sobre esos mismos tres meses: 112
 * pedidos de pago virtual se reenviaron A LA TIENDA sin pago ($7.211.430), y 109
 * de ellos ($7.043.680) no tienen un solo evento en log_evento_wompi. En la tienda
 * se cerraron como PAG-VIRTUAL, es decir contados como cobrados.
 *
 * Ahora el asesor tiene que escribir por que lo esta reenviando (el central no lo
 * deja pasar sin eso) y al dia siguiente este proceso va a buscar si esa plata
 * aparecio. El correo deja juntas las dos cosas: lo que el asesor dijo y lo que de
 * verdad paso.
 *
 * DE DONDE SALE CADA COSA
 *
 * 1. `pedido_reenvio` (central): el reenvio tal como ocurrio, con la explicacion.
 * 2. `log_evento_wompi` (central): si la pasarela vio algo con ese link.
 * 3. `pedido` (central): si quedo marcado como pago despues.
 * 4. La base de la TIENDA: con que forma de pago se cerro de verdad, y si se anulo.
 *    Esta es la que distingue el caso sano (se cobro en efectivo en la puerta) del
 *    caso que preocupa (se cerro como PAG-VIRTUAL sin que exista el pago), y es
 *    justo lo que el central no puede ver solo.
 *
 * Si una tienda esta apagada, sus pedidos quedan marcados sin dato y el informe
 * sale igual. Ver [[pos-bases-de-datos]].
 */
public class ReenvioPedidoDAO {

	/** La forma de pago virtual en la tienda; el resto significa que alguien cobro. */
	private static final String FORMA_VIRTUAL = "PAG-VIRTUAL";

	/** El link compartido del datafono virtual: un APPROVED alli no dice nada de un pedido. */
	private static final String LINK_COMPARTIDO = "VPOS_MmLnoT";

	/**
	 * Reemplazos de pago virtual heredado registrados en el dia (aaaa-MM-dd),
	 * para dar visibilidad contable entre tienda origen y tienda destino.
	 */
	public static class ReemplazoPagoInfo {
		public int idPedidoNuevo;
		public String tiendaNueva = "";
		public int idPedidoOrigen;
		public String tiendaOrigen = "";
		public String idLinkOrigen = "";
		public double valor;
		public String motivo = "";
		public String usuario = "";
		public String hora = "";
	}

	public static ArrayList<ReemplazoPagoInfo> obtenerReemplazosDelDia(final String fecha) {
		final ArrayList<ReemplazoPagoInfo> lista = new ArrayList<ReemplazoPagoInfo>();
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = null;
		try {
			con1 = con.obtenerConexionBDContactLocal();
			if (con1 == null) {
				return lista;
			}
			final String sql = "SELECT r.idpedido_nuevo, IFNULL(tn.nombre, '') AS tienda_nueva, "
					+ "r.idpedido_origen, IFNULL(to2.nombre, '') AS tienda_origen, "
					+ "IFNULL(r.idlink_origen, '') AS idlink_origen, r.valor_nuevo, "
					+ "IFNULL(r.motivo, '') AS motivo, IFNULL(r.usuario, '') AS usuario, "
					+ "DATE_FORMAT(r.fecha_hora, '%d/%m %H:%i') AS hora "
					+ "FROM pizzaamericana.pedido_reemplazo_pago_virtual r "
					+ "LEFT JOIN pizzaamericana.tienda tn ON tn.idtienda = r.idtienda_nueva "
					+ "LEFT JOIN pizzaamericana.tienda to2 ON to2.idtienda = r.idtienda_origen "
					+ "WHERE r.fecha_hora >= ? AND r.fecha_hora < DATE_ADD(?, INTERVAL 1 DAY) "
					+ "ORDER BY r.fecha_hora ASC, r.id ASC";
			final PreparedStatement pst = con1.prepareStatement(sql);
			pst.setString(1, fecha);
			pst.setString(2, fecha);
			final ResultSet rs = pst.executeQuery();
			while (rs.next()) {
				final ReemplazoPagoInfo info = new ReemplazoPagoInfo();
				info.idPedidoNuevo = rs.getInt("idpedido_nuevo");
				info.tiendaNueva = rs.getString("tienda_nueva");
				info.idPedidoOrigen = rs.getInt("idpedido_origen");
				info.tiendaOrigen = rs.getString("tienda_origen");
				info.idLinkOrigen = rs.getString("idlink_origen");
				info.valor = rs.getDouble("valor_nuevo");
				info.motivo = rs.getString("motivo");
				info.usuario = rs.getString("usuario");
				info.hora = rs.getString("hora");
				lista.add(info);
			}
			rs.close();
			pst.close();
			con1.close();
		} catch (final Exception e) {
			System.out.println("Info ReemplazoPagoVirtual en reporte diario: " + e.getMessage());
			cerrar(con1);
		}
		return lista;
	}

	/**
	 * Los pagos virtuales enviados sin pago en un dia, ya con el rastro de pago buscado.
	 * Una sola entrada por pedido, aunque se haya enviado varias veces.
	 *
	 * La fecha llega en aaaa-MM-dd.
	 */
	public static ArrayList<ReenvioPedido> obtenerReenviosDelDia(final String fecha) {
		return (obtenerReenviosEntre(fecha, fecha));
	}

	/**
	 * Lo mismo para un rango de dias, con las dos puntas incluidas.
	 *
	 * Se usa para arrastrar los casos viejos que siguen sin resolverse: uno que ayer
	 * quedo sin rastro puede conciliar hoy (el pago entro tarde) y uno que quedo sin
	 * dato porque la tienda estaba apagada no se puede perder. Sin esto, un caso que
	 * no se mira el mismo dia no se mira nunca.
	 */
	public static ArrayList<ReenvioPedido> obtenerReenviosEntre(final String desde, final String hasta) {
		final ArrayList<ReenvioPedido> lista = cargarDelCentral(desde, hasta);
		cargarCierreEnTiendas(lista);
		return (lista);
	}

	/**
	 * La parte que se resuelve sin salir del central.
	 *
	 * El pago se busca en TODOS los links del pedido y no solo en el que tenia al enviarlo:
	 * al renotificar al cliente se genera un link nuevo, y quien pago por otro quedaba
	 * como "sin rastro". Los links salen de `pedido_reenvio`, de `pedido` y del historial
	 * `pedido_idlink`.
	 *
	 * Se juntan aqui y se le preguntan a Wompi como parametros, y no con un JOIN, porque
	 * `pedido.idlink` es utf8mb3_general_ci y `log_evento_wompi.id_link` es
	 * utf8mb3_unicode_ci: MySQL rechaza el `=` entre columnas. Con parametros usa el
	 * indice sin CONVERT(). Ver [[collation-idlink-wompi]].
	 */
	private static ArrayList<ReenvioPedido> cargarDelCentral(final String desde, final String hasta) {
		final LinkedHashMap<Integer, ReenvioPedido> porPedido = new LinkedHashMap<Integer, ReenvioPedido>();
		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = null;
		try {
			con1 = con.obtenerConexionBDContactLocal();

			final String consulta = "SELECT r.id, r.idpedido, r.idtienda, r.usuario, r.envio_tienda,"
					+ " r.pago_virtual, r.pagado_al_reenvio, r.valor, r.explicacion,"
					+ " DATE_FORMAT(r.fecha_hora, '%d/%m %H:%i') AS cuando,"
					+ " IFNULL(t.nombre,'') AS tienda,"
					+ " IFNULL(p.numposheader,0) AS numposheader,"
					+ " r.idlink, IFNULL(p.idlink,'') AS link_actual,"
					+ " (p.fechapagovirtual IS NOT NULL) AS pagado_hoy,"
					+ " IFNULL(DATE_FORMAT(p.fechapagovirtual,'%d/%m %H:%i'),'') AS cuando_pago"
					+ " FROM pedido_reenvio r"
					+ " INNER JOIN pedido p ON p.idpedido = r.idpedido"
					+ " LEFT JOIN tienda t ON t.idtienda = r.idtienda"
					+ " WHERE r.fecha_hora >= ? AND r.fecha_hora < DATE_ADD(?, INTERVAL 1 DAY)"
					+ " AND r.envio_tienda = 'S' AND r.pago_virtual = 'S' AND r.pagado_al_reenvio = 'N'"
					+ " ORDER BY r.fecha_hora, r.id";

			final PreparedStatement pst = con1.prepareStatement(consulta);
			pst.setString(1, desde);
			pst.setString(2, hasta);
			final ResultSet rs = pst.executeQuery();
			while (rs.next()) {
				final ReenvioPedido r = new ReenvioPedido();
				r.setId(rs.getLong("id"));
				r.setIdPedido(rs.getInt("idpedido"));
				r.setIdTienda(rs.getInt("idtienda"));
				r.setNombreTienda(rs.getString("tienda"));
				r.setIdPedidoTienda(rs.getInt("numposheader"));
				r.setCuando(rs.getString("cuando"));
				r.setUsuario(rs.getString("usuario"));
				r.setEnvioTienda("S".equals(rs.getString("envio_tienda")));
				r.setPagoVirtual("S".equals(rs.getString("pago_virtual")));
				r.setPagadoAlReenvio("S".equals(rs.getString("pagado_al_reenvio")));
				r.setValor(rs.getDouble("valor"));
				r.setIdLink(rs.getString("idlink"));
				r.setExplicacion(rs.getString("explicacion"));
				r.setPagadoHoy(rs.getInt("pagado_hoy") == 1);
				r.setCuandoPago(rs.getString("cuando_pago"));
				agregarLink(r, rs.getString("idlink"));
				agregarLink(r, rs.getString("link_actual"));

				// Un pedido enviado dos veces es UN caso: queda el ultimo envio, con lo
				// explicado en todos. Contarlo dos veces sumaba dos veces la misma plata.
				final ReenvioPedido anterior = porPedido.put(Integer.valueOf(r.getIdPedido()), r);
				if (anterior != null) {
					r.sumarEnvioAnterior(anterior);
				}
			}
			rs.close();
			pst.close();

			for (final ReenvioPedido r : porPedido.values()) {
				buscarEnWompi(con1, r);
			}
			con1.close();
		} catch (final Exception e) {
			System.out.println("Error leyendo los reenvios del dia: " + e.toString());
			cerrar(con1);
		}
		return (new ArrayList<ReenvioPedido>(porPedido.values()));
	}

	private static void agregarLink(final ReenvioPedido r, final String link) {
		if (link == null) {
			return;
		}
		final String limpio = link.trim();
		if (limpio.length() == 0 || "0".equals(limpio) || LINK_COMPARTIDO.equals(limpio)) {
			return;
		}
		r.getLinks().add(limpio);
	}

	/**
	 * Lo que la pasarela vio con cualquiera de los links del pedido.
	 *
	 * Solo los APPROVED son cobro (un DECLINED es justo lo contrario, y de esos hay miles).
	 * Si la consulta falla se marca: no es lo mismo "no hay pago" que "no se pudo mirar".
	 */
	private static void buscarEnWompi(final Connection con1, final ReenvioPedido r) {
		try {
			final PreparedStatement historial = con1.prepareStatement(
					"SELECT idlink FROM pedido_idlink WHERE idpedido = ?");
			historial.setInt(1, r.getIdPedido());
			final ResultSet rsHistorial = historial.executeQuery();
			while (rsHistorial.next()) {
				agregarLink(r, rsHistorial.getString("idlink"));
			}
			rsHistorial.close();
			historial.close();

			if (r.getLinks().isEmpty()) {
				return;
			}
			final StringBuilder marcas = new StringBuilder();
			for (int i = 0; i < r.getLinks().size(); i++) {
				marcas.append(i == 0 ? "?" : ",?");
			}
			final PreparedStatement eventos = con1.prepareStatement(
					"SELECT evento, estado, DATE_FORMAT(fecha_hora,'%d/%m %H:%i') AS cuando"
							+ " FROM log_evento_wompi WHERE id_link IN (" + marcas.toString() + ")"
							+ " ORDER BY fecha_hora, idlog_evento_wompi");
			int posicion = 1;
			for (final String link : r.getLinks()) {
				eventos.setString(posicion++, link);
			}
			final ResultSet rs = eventos.executeQuery();
			int total = 0;
			int aprobados = 0;
			String ultimo = "";
			String ultimoAprobado = "";
			while (rs.next()) {
				total++;
				ultimo = rs.getString("evento") + " / " + rs.getString("estado") + " / " + rs.getString("cuando");
				if ("APPROVED".equalsIgnoreCase(rs.getString("estado"))) {
					aprobados++;
					ultimoAprobado = ultimo;
				}
			}
			rs.close();
			eventos.close();
			r.setEventosWompi(total);
			r.setEventosWompiAprobados(aprobados);
			r.setUltimoWompi(aprobados > 0 ? ultimoAprobado : ultimo);
		} catch (final Exception e) {
			System.out.println("No se pudo mirar Wompi para el pedido " + r.getIdPedido() + ": " + e.toString());
			r.setWompiConsultado(false);
		}
	}

	/**
	 * Agrupa por tienda y va a preguntarle a cada una como cerro sus pedidos.
	 *
	 * Solo se le pregunta por los que de verdad llegaron a la tienda y tienen numero
	 * alla: un reenvio marcado sin enviar no tiene nada que buscar.
	 */
	private static void cargarCierreEnTiendas(final List<ReenvioPedido> lista) {
		if (lista == null || lista.isEmpty()) {
			return;
		}
		final Map<Integer, List<ReenvioPedido>> porTienda = new HashMap<Integer, List<ReenvioPedido>>();
		for (int i = 0; i < lista.size(); i++) {
			final ReenvioPedido r = lista.get(i);
			if (!r.isEnvioTienda() || r.getIdPedidoTienda() <= 0) {
				continue;
			}
			final Integer llave = Integer.valueOf(r.getIdTienda());
			if (!porTienda.containsKey(llave)) {
				porTienda.put(llave, new ArrayList<ReenvioPedido>());
			}
			porTienda.get(llave).add(r);
		}
		for (final Map.Entry<Integer, List<ReenvioPedido>> entrada : porTienda.entrySet()) {
			cargarCierreDeUnaTienda(entrada.getKey().intValue(), entrada.getValue());
		}
	}

	/**
	 * Le pregunta a UNA tienda como quedaron sus pedidos.
	 *
	 * La forma de pago vive en `pedido_forma_pago`; un pedido puede tener varias
	 * (mitad efectivo, mitad tarjeta), por eso se concatenan todas. Lo que importa
	 * para el veredicto no es cual sino si hay alguna distinta de PAG-VIRTUAL.
	 *
	 * `pedido_pago_virtual` casi siempre viene vacia, pero cuando trae algo es la
	 * respuesta mas directa de todas, asi que se lee igual.
	 *
	 * Si la tienda no contesta se marca y se sigue: un informe incompleto sirve, uno
	 * que no sale no sirve de nada.
	 */
	private static void cargarCierreDeUnaTienda(final int idTienda, final List<ReenvioPedido> pedidos) {
		if (pedidos == null || pedidos.isEmpty()) {
			return;
		}

		final ModeloSer.Tienda tienda = TiendaDAO.obtenerTienda(idTienda);
		final String hostBD = tienda == null ? null : tienda.getHostBD();
		if (hostBD == null || hostBD.trim().isEmpty()) {
			marcarSinDatos(pedidos, "no se conoce el servidor de la tienda");
			return;
		}

		// Los numeros salen de la base como enteros; aun asi se arma desde el int.
		final StringBuilder enLista = new StringBuilder();
		for (int i = 0; i < pedidos.size(); i++) {
			enLista.append(i == 0 ? "" : ",").append(pedidos.get(i).getIdPedidoTienda());
		}

		final ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = null;
		try {
			con1 = con.obtenerConexionBDTiendaRemota(hostBD);
			if (con1 == null) {
				marcarSinDatos(pedidos, "la tienda no contesto");
				return;
			}

			final String sql = "SELECT p.idpedidotienda, IFNULL(p.idmotivoanulacion,0) AS anulado,"
					+ " IFNULL(e.descripcion,'') AS estado,"
					+ " IFNULL(GROUP_CONCAT(DISTINCT f.nombre ORDER BY f.nombre SEPARATOR ' + '),'') AS formas,"
					+ " IFNULL(MAX(v.estado),'') AS estado_virtual"
					+ " FROM pedido p"
					+ " LEFT JOIN estado e ON e.idestado = p.idestado"
					+ " LEFT JOIN pedido_forma_pago pf ON pf.idpedidotienda = p.idpedidotienda"
					+ " LEFT JOIN forma_pago f ON f.idforma_pago = pf.idforma_pago"
					+ " LEFT JOIN pedido_pago_virtual v ON v.idpedidotienda = p.idpedidotienda"
					+ " WHERE p.idpedidotienda IN (" + enLista.toString() + ")"
					+ " GROUP BY p.idpedidotienda, p.idmotivoanulacion, e.descripcion";

			final Statement stm = con1.createStatement();
			final ResultSet rs = stm.executeQuery(sql);

			// La tienda contesto: todos sus pedidos pasan a tener dato, aunque alguno
			// no aparezca (nunca llego, que ya es una respuesta).
			for (int i = 0; i < pedidos.size(); i++) {
				pedidos.get(i).setDatosTienda(true);
				pedidos.get(i).setNotaTienda("el pedido no esta en la tienda");
			}

			while (rs.next()) {
				final int numero = rs.getInt("idpedidotienda");
				for (int i = 0; i < pedidos.size(); i++) {
					final ReenvioPedido r = pedidos.get(i);
					if (r.getIdPedidoTienda() != numero) {
						continue;
					}
					r.setNotaTienda("");
					r.setEstadoTienda(rs.getString("estado"));
					r.setAnuladoEnTienda(rs.getInt("anulado") > 0);
					String formas = rs.getString("formas");
					final String estadoVirtual = rs.getString("estado_virtual");
					if (estadoVirtual != null && !estadoVirtual.trim().isEmpty()) {
						formas = formas.isEmpty() ? FORMA_VIRTUAL + " (" + estadoVirtual + ")"
								: formas + " (" + estadoVirtual + ")";
					}
					r.setFormasPagoTienda(formas);
				}
			}
			rs.close();
			stm.close();
			con1.close();
		} catch (final Exception e) {
			System.out.println("Error consultando el cierre en la tienda " + idTienda + ": " + e.toString());
			marcarSinDatos(pedidos, "la tienda no contesto");
			cerrar(con1);
		}
	}

	private static void marcarSinDatos(final List<ReenvioPedido> pedidos, final String nota) {
		for (int i = 0; i < pedidos.size(); i++) {
			pedidos.get(i).setDatosTienda(false);
			pedidos.get(i).setNotaTienda(nota);
		}
	}

	private static void cerrar(final Connection con1) {
		try {
			if (con1 != null && !con1.isClosed()) {
				con1.close();
			}
		} catch (final Exception e) {
		}
	}
}
