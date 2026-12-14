package CapaDAOSer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import ConexionSer.ConexionBaseDatos;
import ModeloSer.PedidoSinFactura;

/**
 * Lo que RevisionFacturacionElectronica lee de cada tienda (solo lee) y lo que guarda en el datamart del central.
 */
public class RevisionFacturacionDAO {

	/** Las respuestas en las que el proveedor rechazo la solicitud: de esas es seguro que no quedo factura. */
	private static final String RECHAZOS = ",400,401,403,422,500,";

	/** Como esta la facturacion de una tienda en las ultimas 24 horas. */
	public static class EstadoTienda {
		/** Intentos fallidos seguidos desde la ultima factura que si salio. */
		public int fallosSeguidos;
		public String primerFallo = "";
		public String ultimoMotivo = "";
		/** Pedidos esperando en la cola de facturacion. */
		public int enCola;
		/** Minutos desde el ultimo intento de facturar; -1 si no hay ninguno. */
		public int minutosSinIntentar = -1;
	}

	public static Connection conectarTienda(final String host) {
		return new ConexionBaseDatos().obtenerConexionBDTiendaRemota(host);
	}

	/**
	 * Los pedidos desde una fecha que la tienda intento facturar y siguen sin factura. No incluye los que estan en la
	 * cola (todavia se van a intentar), los anulados ni los de valor cero.
	 */
	public static List<PedidoSinFactura> pendientes(final Connection tienda, final String desde) throws SQLException {
		final List<PedidoSinFactura> lista = new ArrayList<PedidoSinFactura>();
		final String sql = "SELECT p.idpedidotienda, p.fechapedido, p.total_neto, l.estado, "
				+ "IFNULL(l.mensaje_excepcion, '') excepcion, IFNULL(l.cuerpo_respuesta, '') respuesta, l.fecha_hora, "
				// Si algun intento de ese pedido dio tiempo de espera o respondio bien, puede que si haya quedado
				// facturado en el proveedor.
				+ "(SELECT COUNT(*) FROM log_facturacion_electronica x WHERE x.idpedidotienda = p.idpedidotienda "
				+ "AND (x.estado = 200 OR x.mensaje_excepcion LIKE '%timeout%' OR x.mensaje_excepcion LIKE '%timed out%')) "
				+ "dudoso FROM (SELECT idpedidotienda, MAX(idlog) idlog FROM log_facturacion_electronica "
				+ "WHERE fecha_hora >= ? GROUP BY idpedidotienda) u "
				+ "JOIN log_facturacion_electronica l ON l.idlog = u.idlog "
				+ "JOIN pedido p ON p.idpedidotienda = u.idpedidotienda "
				+ "WHERE p.fechapedido >= ? AND p.total_neto > 0 AND p.idmotivoanulacion IS NULL "
				+ "AND NOT EXISTS (SELECT 1 FROM factura_electronica_generada f WHERE f.idpedidotienda = p.idpedidotienda) "
				+ "AND NOT EXISTS (SELECT 1 FROM cola_factura_electronica c WHERE c.idpedidotienda = p.idpedidotienda)";
		try (PreparedStatement ps = tienda.prepareStatement(sql)) {
			ps.setString(1, desde);
			ps.setString(2, desde);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					final String excepcion = rs.getString("excepcion");
					if (excepcion.contains("valor total cero")) {
						continue;
					}
					final PedidoSinFactura p = new PedidoSinFactura();
					p.idPedidoTienda = rs.getInt("idpedidotienda");
					p.fechaPedido = rs.getString("fechapedido");
					p.valor = rs.getDouble("total_neto");
					p.codigo = rs.getInt("estado");
					p.ultimoIntento = rs.getTimestamp("fecha_hora");
					p.motivo = motivo(p.codigo, excepcion, rs.getString("respuesta"));
					p.reintentable = rs.getInt("dudoso") == 0
							// El proveedor a veces responde 500 diciendo que no sabe si quedo: eso no es un rechazo.
							&& !rs.getString("respuesta").contains("respuesta definitiva")
							&& (RECHAZOS.contains("," + p.codigo + ",") || excepcion.contains("nombre del cliente"));
					lista.add(p);
				}
			}
		}
		return lista;
	}

	/**
	 * Lleva al datamart las facturas que la tienda guardo DESPUES de que la replica copio su dia: las que se
	 * recuperan en el cierre cuando el proveedor respondio tarde. La replica no vuelve sobre un dia que ya tiene, asi
	 * que solo se completan esos dias; los que no estan los copia ella.
	 *
	 * @return cuantas facturas faltaban
	 */
	public static int completarFacturas(final Connection tienda, final int idTienda, final String desde)
			throws SQLException {
		final String columnas = "idsolicitud, idpedidotienda, prefijo, numerodocumento, cufe, validacion_dian, fecha, "
				+ "hora, valor_sin_impuestos, valor_impuesto, valor_total";
		int nuevas = 0;
		try (Connection dm = new ConexionBaseDatos().obtenerConexionBDDatamartLocal()) {
			final java.util.Set<String> dias = new java.util.HashSet<String>();
			try (PreparedStatement ps = dm.prepareStatement("SELECT DISTINCT fecha FROM factura_electronica_generada "
					+ "WHERE idtienda = ? AND fecha >= ? AND fecha < DATE_FORMAT(CURDATE(), '%Y-%m-%d')")) {
				ps.setInt(1, idTienda);
				ps.setString(2, desde);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						dias.add(rs.getString(1));
					}
				}
			}
			try (PreparedStatement leer = tienda.prepareStatement(
					"SELECT " + columnas + " FROM factura_electronica_generada WHERE fecha >= ?");
					PreparedStatement guardar = dm.prepareStatement("INSERT IGNORE INTO factura_electronica_generada ("
							+ columnas + ", idtienda) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)")) {
				leer.setString(1, desde);
				try (ResultSet rs = leer.executeQuery()) {
					while (rs.next()) {
						if (!dias.contains(rs.getString("fecha"))) {
							continue;
						}
						for (int i = 1; i <= 11; i++) {
							guardar.setObject(i, rs.getObject(i));
						}
						guardar.setInt(12, idTienda);
						nuevas += guardar.executeUpdate();
					}
				}
			}
		}
		return nuevas;
	}

	/** El motivo en palabras que entienda quien lo va a tramitar. */
	public static String motivo(final int codigo, final String excepcion, final String respuesta) {
		String texto;
		if (respuesta != null && respuesta.contains("ya se encuentra validado")) {
			texto = "El número de factura ya estaba usado en el proveedor.";
		} else if (codigo == 401 || codigo == 403) {
			texto = "El proveedor rechazó la credencial (token).";
		} else if (codigo >= 400) {
			texto = "El proveedor rechazó la factura (error " + codigo + "). " + mensajeDe(respuesta);
		} else if (codigo == 200) {
			texto = "El proveedor la aceptó y la tienda no la guardó: revisar en el proveedor.";
		} else {
			texto = excepcion == null || excepcion.isEmpty() ? "No hubo respuesta del proveedor."
					: excepcion.replaceFirst("^Error: *", "");
			if (texto.toLowerCase().contains("timeout") || texto.toLowerCase().contains("timed out")) {
				texto = "El proveedor no respondió a tiempo: revisar allá si quedó facturado.";
			}
		}
		return texto.length() > 300 ? texto.substring(0, 300) : texto;
	}

	private static String mensajeDe(final String respuesta) {
		if (respuesta == null) {
			return "";
		}
		final java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"message\"\\s*:\\s*\"([^\"]{0,200})")
				.matcher(respuesta);
		if (!m.find()) {
			return "";
		}
		// El JSON trae las tildes escapadas.
		final java.util.regex.Matcher u = java.util.regex.Pattern.compile("\\\\u([0-9a-fA-F]{4})").matcher(m.group(1));
		final StringBuffer sb = new StringBuffer();
		while (u.find()) {
			u.appendReplacement(sb, String.valueOf((char) Integer.parseInt(u.group(1), 16)));
		}
		u.appendTail(sb);
		return sb.toString();
	}

	public static EstadoTienda estado(final Connection tienda) throws SQLException {
		final EstadoTienda e = new EstadoTienda();
		try (PreparedStatement ps = tienda.prepareStatement("SELECT estado, IFNULL(mensaje_excepcion, ''), "
				+ "IFNULL(cuerpo_respuesta, ''), DATE_FORMAT(fecha_hora, '%d/%m %H:%i') FROM log_facturacion_electronica "
				+ "WHERE fecha_hora >= NOW() - INTERVAL 24 HOUR ORDER BY idlog DESC LIMIT 500");
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				final int codigo = rs.getInt(1);
				if (codigo == 200) {
					break;
				}
				if (rs.getString(2).contains("valor total cero")) {
					continue;
				}
				if (e.fallosSeguidos == 0) {
					e.ultimoMotivo = motivo(codigo, rs.getString(2), rs.getString(3));
				}
				e.fallosSeguidos++;
				e.primerFallo = rs.getString(4);
			}
		}
		try (PreparedStatement ps = tienda.prepareStatement("SELECT (SELECT COUNT(*) FROM cola_factura_electronica), "
				+ "(SELECT TIMESTAMPDIFF(MINUTE, MAX(fecha_hora), NOW()) FROM log_facturacion_electronica)");
				ResultSet rs = ps.executeQuery()) {
			if (rs.next()) {
				e.enCola = rs.getInt(1);
				final int minutos = rs.getInt(2);
				e.minutosSinIntentar = rs.wasNull() ? -1 : minutos;
			}
		}
		return e;
	}

	/** Deja en el datamart los pendientes de una tienda: agrega y actualiza los que hay y quita los ya resueltos. */
	public static void guardarPendientes(final int idTienda, final String desde, final List<PedidoSinFactura> lista)
			throws SQLException {
		final Connection cn = new ConexionBaseDatos().obtenerConexionBDDatamartLocal();
		if (cn == null) {
			throw new SQLException("No hay conexion con el datamart");
		}
		try {
			cn.setAutoCommit(false);
			final StringBuilder quedan = new StringBuilder("0");
			try (PreparedStatement ps = cn.prepareStatement("INSERT INTO facturacion_pendiente (idtienda, "
					+ "idpedidotienda, fecha_pedido, valor, codigo, motivo, reintentable, ultimo_intento) "
					+ "VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE valor = ?, codigo = ?, motivo = ?, "
					+ "reintentable = ?, ultimo_intento = ?")) {
				for (final PedidoSinFactura p : lista) {
					final String reintentable = p.reintentable ? "S" : "N";
					final Timestamp intento = p.ultimoIntento;
					ps.setInt(1, idTienda);
					ps.setInt(2, p.idPedidoTienda);
					ps.setString(3, p.fechaPedido);
					ps.setDouble(4, p.valor);
					ps.setInt(5, p.codigo);
					ps.setString(6, p.motivo);
					ps.setString(7, reintentable);
					ps.setTimestamp(8, intento);
					ps.setDouble(9, p.valor);
					ps.setInt(10, p.codigo);
					ps.setString(11, p.motivo);
					ps.setString(12, reintentable);
					ps.setTimestamp(13, intento);
					ps.addBatch();
					quedan.append(',').append(p.idPedidoTienda);
				}
				ps.executeBatch();
			}
			// Los numeros son enteros armados aqui: no hay texto de afuera en la consulta.
			try (PreparedStatement ps = cn.prepareStatement("DELETE FROM facturacion_pendiente WHERE idtienda = ? "
					+ "AND fecha_pedido >= ? AND idpedidotienda NOT IN (" + quedan + ")")) {
				ps.setInt(1, idTienda);
				ps.setString(2, desde);
				ps.executeUpdate();
			}
			cn.commit();
		} catch (final SQLException e) {
			cn.rollback();
			throw e;
		} finally {
			cn.close();
		}
	}

	/** Si hoy ya se aviso de este problema en esta tienda. */
	public static boolean yaAvisado(final int idTienda, final String tipo) {
		try (Connection cn = new ConexionBaseDatos().obtenerConexionBDDatamartLocal();
				PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM facturacion_alerta "
						+ "WHERE idtienda = ? AND tipo = ? AND fecha = CURDATE()")) {
			ps.setInt(1, idTienda);
			ps.setString(2, tipo);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		} catch (final Exception e) {
			// Ante la duda se avisa: un correo de mas es mejor que una tienda sin facturar.
			System.out.println("yaAvisado: " + e);
			return false;
		}
	}

	public static void marcarAvisado(final int idTienda, final String tipo) {
		try (Connection cn = new ConexionBaseDatos().obtenerConexionBDDatamartLocal();
				PreparedStatement ps = cn.prepareStatement(
						"INSERT IGNORE INTO facturacion_alerta (idtienda, tipo, fecha) VALUES (?, ?, CURDATE())")) {
			ps.setInt(1, idTienda);
			ps.setString(2, tipo);
			ps.executeUpdate();
		} catch (final Exception e) {
			System.out.println("marcarAvisado: " + e);
		}
	}
}
