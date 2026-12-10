package CapaDAOSer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;

import ConexionSer.ConexionBaseDatos;
import ModeloSer.CasoPedidoSinLlegar;
import ModeloSer.Pedido;

/**
 * Las consultas de la red de seguridad: pedidos que debieron llegar a la tienda
 * y no llegaron.
 *
 * POR QUE EXISTE
 *
 * Habia red para el contact center (ReportePedidosPendientes, origen 'C'), para
 * RAPPI y para la tienda virtual vieja (origen 'T'). Para DIDI, para el bot y
 * para GloriaFood NO habia ninguna. Entre el 9 y el 22 de noviembre de 2026
 * Envigado dejo de recibir y se perdieron 29 pedidos por $1.494.500 -16 de DIDI,
 * 7 de RAPPI y 6 del bot- sin que nadie se enterara. El resto del mes se
 * perdieron 8 mas, uno cada dos dias, repartidos entre tiendas.
 *
 * QUE MIRA
 *
 * Dos cosas distintas, que no se arreglan igual:
 *
 * 1. NUNCA SE INTENTO (enviadopixel = 0). El pedido quedo finalizado y nadie lo
 *    empujo. Aqui si se puede reintentar: la tienda no lo tiene, no hay riesgo
 *    de duplicar.
 *
 * 2. SE INTENTO Y NO HAY NUMERO DE TIENDA (enviadopixel 1 o 2, numposheader 0),
 *    con el pago ya hecho. Aqui NO se reintenta: puede ser que la tienda si lo
 *    haya insertado y lo que fallo fue el ActualizarNumeroPedidoPixel de vuelta.
 *    Reenviarlo sacaria dos veces la misma pizza. Se avisa y una persona decide.
 *
 * LO QUE NUNCA SE TOCA
 *
 * enviadopixel = 3 es un pedido RETENIDO a proposito (se esta editando, o esta
 * esperando su hora). Las consultas piden valores exactos, asi que el 3 les
 * queda invisible sin tener que acordarse de excluirlo.
 */
public class RedSeguridadPedidoDAO {

	/**
	 * Las columnas que necesita reenviarPedidoJava para rearmar el pedido. Es la
	 * misma lista de ConsultarPedidosPendientes: si se cambia aqui hay que
	 * cambiarla alla, porque las dos alimentan el mismo metodo de envio.
	 */
	private static final String COLUMNAS =
			" a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto,"
			+ " concat(c.nombre,'-',c.apellido) nombrecliente, c.direccion, c.telefono,"
			+ " d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader,"
			+ " b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido,"
			+ " e.nombre formapago, e.idforma_pago, a.tiempopedido, f.valorformapago,"
			+ " a.descuento, c.memcode, a.hora_programado, a.origen, a.fechapagovirtual,"
			+ " a.idlink, a.envio_tienda_en_curso, TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) minutos,"
			//Los dos relojes. Para el que nunca se intento el que importa es
			//desde que se creo; para el pagado, desde que entro la plata.
			+ " TIMESTAMPDIFF(MINUTE, IFNULL(a.fechapagovirtual, a.fechainsercion), NOW()) minutospago ";

	private static final String TABLAS =
			" from pedido a, tienda b, cliente c, estado_pedido d, forma_pago e, pedido_forma_pago f"
			+ " where a.idtienda = b.idtienda and a.idcliente = c.idcliente"
			+ "   and a.idestadopedido = d.idestadopedido and e.idforma_pago = f.idforma_pago"
			+ "   and f.idpedido = a.idpedido ";

	/**
	 * Pedidos de un canal que quedaron finalizados y nunca se intentaron mandar.
	 *
	 * @param origen        el canal, tal como esta en pedido.origen (CRM, DID, TK, APP...).
	 * @param minutos       cuanto hay que esperar antes de considerarlo perdido.
	 *                      Tiene que ser mas de lo que tarda el envio normal del
	 *                      canal, o la red se pelea con el envio que va en camino.
	 * @param diasVentana   hasta cuantos dias atras se mira. Dos, para que un
	 *                      pedido de las 23:55 no desaparezca a la medianoche:
	 *                      las cuatro consultas viejas filtran fechapedido = hoy
	 *                      y por ahi se les escapan.
	 */
	public static ArrayList<CasoPedidoSinLlegar> obtenerNoEnviados(final String origen, final int minutos,
			final int diasVentana) {
		final String sql = "select " + COLUMNAS + TABLAS
				+ " and a.fechapedido >= CURDATE() - INTERVAL ? DAY"
				+ " and a.idestadopedido = 2"
				+ " and IFNULL(a.enviadopixel,0) = 0"
				+ " and IFNULL(a.numposheader,0) = 0"
				+ " and a.origen = ?"
				+ " and TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) >= ?"
				+ " order by a.fechainsercion";
		return (consultar(sql, diasVentana, origen, minutos, false));
	}

	/**
	 * Pedidos con el pago ya registrado y sin numero de tienda.
	 *
	 * Es el caso mas grave de todos: el cliente pago y la cocina no tiene nada.
	 * Entre el 9-nov y el 9-dic de 2026 fueron 11 pedidos por $1.609.590 y no
	 * existia ninguna alerta.
	 *
	 * Se excluyen los cancelados (3 y 4) y los retenidos (enviadopixel 3).
	 *
	 * @param minutos desde el PAGO, no desde la insercion: el reloj que importa
	 *                aqui empieza cuando entro la plata.
	 */
	public static ArrayList<CasoPedidoSinLlegar> obtenerPagadosSinLlegar(final int minutos, final int diasVentana) {
		final String sql = "select " + COLUMNAS + TABLAS
				+ " and a.fechapedido >= CURDATE() - INTERVAL ? DAY"
				+ " and a.idestadopedido not in (3,4)"
				+ " and a.fechapagovirtual is not null"
				+ " and IFNULL(a.numposheader,0) = 0"
				+ " and IFNULL(a.enviadopixel,0) in (1,2)"
				+ " and TIMESTAMPDIFF(MINUTE, a.fechapagovirtual, NOW()) >= ?"
				+ " order by a.fechapagovirtual";
		return (consultar(sql, diasVentana, null, minutos, true));
	}

	/**
	 * El numero que tiene el pedido en la tienda, leido otra vez de la base.
	 *
	 * Despues de reenviar hay que preguntarle a la base, no creerle al metodo de
	 * envio: ControladorSer.PedidoCtrl.reenviarPedidoJava devolvia true mientras
	 * no se lanzara una excepcion, aunque la tienda hubiera contestado
	 * numerofactura = 0. La base es la unica que sabe si el pedido llego.
	 */
	public static int numeroEnTienda(final int idPedido) {
		Connection cn = null;
		try {
			cn = new ConexionBaseDatos().obtenerConexionBDContactLocal();
			final PreparedStatement ps = cn.prepareStatement(
					"select IFNULL(numposheader,0) n from pedido where idpedido = ?");
			ps.setInt(1, idPedido);
			final ResultSet rs = ps.executeQuery();
			int n = 0;
			if (rs.next()) {
				n = rs.getInt("n");
			}
			rs.close();
			ps.close();
			return (n);
		} catch (final Exception e) {
			System.out.println("RedSeguridadPedidoDAO.numeroEnTienda " + idPedido + ": " + e.toString());
			return (0);
		} finally {
			cerrar(cn);
		}
	}

	/** El armado del Pedido, igual para las dos consultas. */
	private static ArrayList<CasoPedidoSinLlegar> consultar(final String sql, final int diasVentana,
			final String origen, final int minutos, final boolean relojDesdeElPago) {
		final ArrayList<CasoPedidoSinLlegar> casos = new ArrayList<CasoPedidoSinLlegar>();
		Connection cn = null;
		try {
			cn = new ConexionBaseDatos().obtenerConexionBDContactLocal();
			final PreparedStatement ps = cn.prepareStatement(sql);
			int i = 1;
			ps.setInt(i++, diasVentana);
			if (origen != null) {
				ps.setString(i++, origen);
			}
			ps.setInt(i++, minutos);
			final ResultSet rs = ps.executeQuery();
			while (rs.next()) {
				final Pedido p = new Pedido(rs.getInt("idpedido"), rs.getString("nombre"),
						rs.getDouble("total_bruto"), rs.getDouble("impuesto"), rs.getDouble("total_neto"),
						rs.getString("descripcion"), rs.getString("fechapedido"),
						rs.getString("nombrecliente"), rs.getInt("idcliente"), rs.getInt("enviadopixel"),
						rs.getInt("numposheader"), null, rs.getString("stringpixel"),
						rs.getString("fechainsercion"), rs.getString("usuariopedido"),
						rs.getString("direccion"), rs.getString("telefono"), rs.getString("formapago"),
						rs.getInt("idforma_pago"), rs.getDouble("tiempopedido"),
						rs.getDouble("valorformapago"), rs.getDouble("descuento"), "",
						rs.getInt("memcode"));
				p.setIdtienda(rs.getInt("idtienda"));
				p.setOrigen(rs.getString("origen"));
				//Nunca null: viaja pegado a una URL y el literal "null" hace que
				//FinalizarPedido marque el pedido como PROGRAMADO.
				final String hora = rs.getString("hora_programado");
				p.setHoraProgramado(hora == null ? "" : hora);
				p.setFechaPagoVirtual(rs.getString("fechapagovirtual"));
				p.setIdLink(rs.getString("idlink"));
				casos.add(new CasoPedidoSinLlegar(p,
						rs.getInt(relojDesdeElPago ? "minutospago" : "minutos"),
						rs.getString("envio_tienda_en_curso") != null));
			}
			rs.close();
			ps.close();
		} catch (final Exception e) {
			//Si una consulta falla, el proceso sigue con las demas: media red es
			//mejor que ninguna.
			System.out.println("RedSeguridadPedidoDAO.consultar: " + e.toString());
		} finally {
			cerrar(cn);
		}
		return (casos);
	}

	private static void cerrar(final Connection cn) {
		try {
			if (cn != null) {
				cn.close();
			}
		} catch (final Exception e) {
			System.out.println("RedSeguridadPedidoDAO: no cerro la conexion, " + e.toString());
		}
	}
}
