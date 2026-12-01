package CapaDAOSer;

import java.lang.reflect.Type;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.apache.log4j.Logger;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mysql.cj.jdbc.result.ResultSetMetaData;

import CapaDAOSer.TiendaDAO;
import ConexionSer.ConexionBaseDatos;
import ModeloSer.ClienteCampana;
import ModeloSer.ClienteFiel;
import ModeloSer.NovedadDidi;
import ModeloSer.Pedido;
import ModeloSer.PedidoAll;
import ModeloSer.PedidoAnulado;
import ModeloSer.PedidoPlanFidelizacion;
import ModeloSer.Tienda;
import capaModeloPOS.PedidoFactElectronica;
import java.sql.Types;

public class PedidoDAO {
	
	/**
	 * M�todo que permite la consulta de pedidos de acuerdo a los par�metros enviados para la consulta, esta consulta es exclusiva para los 
	 * productos que son registrados dentro del sistema contact center.
	 * @param fechainicial Fecha inicial de los pedidos a consultar.
	 * @param fechafinal Fecha final de los pedidos a consultar.
	 * @param tienda nombre de la tienda que se desea filtrar para la consulta de los pedidos.
	 * @param numeropedido En caso de desearlo se puede filtrar por un n�mero de pedido en espec�fico.
	 * @return Se retorna un ArrayList con objetos de tipo pedido con la informaci�n de los pedidos consultados.
	 */
	public static ArrayList<Pedido> ConsultaIntegradaPedidos(int idTienda)
	{
		ArrayList <Pedido> consultaPedidos = new ArrayList();
		String consulta = "";
		String fechaPed = "";
		Date fechaTemporal = new Date();
		DateFormat formatoFinal = new SimpleDateFormat("yyyy-MM-dd");
		fechaPed = formatoFinal.format(fechaTemporal);
		consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente,"
				+ " c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, "
				+ "a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, "
				+ "e.nombre formapago, e.idforma_pago, a.tiempopedido from pedido a, tienda b, cliente c, "
				+ "estado_pedido d, forma_pago e, pedido_forma_pago f "
				+ "where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido "
				+ "and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido =  '" + fechaPed +"' "
						+ " and a.idtienda =" + idTienda ;
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDContact();
		System.out.println(" consulta contact " + consulta);
		try
		{
			Statement stm = con1.createStatement();
			ResultSet rs = stm.executeQuery(consulta);
			int idpedido;
			String nombreTienda;
			double totalBruto;
			double impuesto;
			double totalNeto;
			String nombreCliente;
			String estadoPedido;
			String fechaPedido;
			int idcliente;
			int enviadopixel;
			int numposheader;
			String url;
			String stringpixel;
			String fechainsercion;
			String usuariopedido;
			String telefono;
			String direccion;
			String formapago;
			int idformapago;
			double tiempopedido;
			while(rs.next())
			{
				idpedido = rs.getInt("idpedido");
				nombreTienda = rs.getString("nombre");
				totalBruto = rs.getDouble("total_bruto");
				impuesto = rs.getDouble("impuesto");
				totalNeto = rs.getDouble("total_neto");
				nombreCliente = rs.getString("nombrecliente");
				estadoPedido = rs.getString("descripcion");
				fechaPedido = rs.getString("fechapedido");
				idcliente = rs.getInt("idcliente");
				enviadopixel = rs.getInt("enviadopixel");
				numposheader = rs.getInt("numposheader");
				stringpixel = rs.getString("stringpixel");
				fechainsercion = rs.getString("fechainsercion");
				usuariopedido = rs.getString("usuariopedido");
				direccion = rs.getString("direccion");
				telefono = rs.getString("telefono");
				url = rs.getString("url");
				formapago = rs.getString("formapago");
				idformapago = rs.getInt("idforma_pago");
				tiempopedido = rs.getDouble("tiempopedido");
				Tienda tiendapedido = new Tienda(idTienda, nombreTienda, "", url, 0);
				Pedido cadaPedido = new Pedido(idpedido,  nombreTienda,totalBruto, impuesto, totalNeto,
						estadoPedido, fechaPedido, nombreCliente, idcliente, enviadopixel,numposheader, tiendapedido, stringpixel, fechainsercion, usuariopedido, direccion, telefono, formapago, idformapago, tiempopedido,0,0,"",0);
				cadaPedido.setIdtienda(idTienda);
				consultaPedidos.add(cadaPedido);
			}
			rs.close();
			stm.close();
			con1.close();

		}catch(Exception e){
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			
		}
		return(consultaPedidos);
	}
	
	public static ArrayList<Pedido> ConsultaDomiciosCOMSemana(int idTienda, int idMarcador)
	{
		String fechaActual = "";
		//Variables donde manejaremos la fecha anerior con el fin realizar los c�lculos de ventas
		Date datFechaAnterior;
		String fechaAnterior = "";
		//Creamos el objeto calendario
		Calendar calendarioActual = Calendar.getInstance();
		SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
		//Obtenemos la fecha Actual
		try
		{
			//OJO
			fechaActual = dateFormat.format(calendarioActual.getTime());
			//fechaActual = "2019-01-20";
		}catch(Exception exc)
		{
			System.out.println(exc.toString());
		}
		try
		{
			//Al objeto calendario le fijamos la fecha actual del sitema
			calendarioActual.setTime(dateFormat.parse(fechaActual));
			
		}catch(Exception e)
		{
			System.out.println(e.toString());
		}
		//Retormanos el d�a de la semana actual segun la fecha del calendario
		//OJO
		//int diaActual = 1;
		int diaActual = calendarioActual.get(Calendar.DAY_OF_WEEK);
		
		//Domingo
		if(diaActual == 1)
		{
			calendarioActual.add(Calendar.DAY_OF_YEAR, -6);
		}
		else if(diaActual == 2)
		{
			calendarioActual.add(Calendar.DAY_OF_YEAR, -7);
			//Si es lunes no se hace nada
		}
		else if(diaActual == 3)
		{
			//Si es martes se resta uno solo
			calendarioActual.add(Calendar.DAY_OF_YEAR, -1);
		}
		else if(diaActual == 4)
		{
			//Si es miercoles se resta dos
			calendarioActual.add(Calendar.DAY_OF_YEAR, -2);
		}
		else if(diaActual == 5)
		{
			//Si es jueves se resta tres
			calendarioActual.add(Calendar.DAY_OF_YEAR, -3);
		}
		else if(diaActual == 6)
		{
			//Si es viernes se resta cuatro
			calendarioActual.add(Calendar.DAY_OF_YEAR, -4);
		}
		else if(diaActual == 7)
		{
			//Si es sabado se resta cinco
			calendarioActual.add(Calendar.DAY_OF_YEAR, -5);
		}
		//Llevamos a un string la fecha anterior para el c�lculo de la venta
		datFechaAnterior = calendarioActual.getTime();
		fechaAnterior = dateFormat.format(datFechaAnterior);
		//Teniendo el rango de rechas ejecutamos la consulta que se encargar� de retornar los pedidos con 
		//estas caracter�sticas de domicilios.com
		
		//Luego de construidas las fechas realizamos limpieza de las tablas de anulaci�n y cambio para las fechas en cuesti�n
		
		ArrayList <Pedido> consultaPedidos = new ArrayList();
		String consulta = "";
		consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente,"
				+ " c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, "
				+ "a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, "
				+ "e.nombre formapago, e.idforma_pago, a.tiempopedido, g.observacion from pedido a, tienda b, cliente c, "
				+ "estado_pedido d, forma_pago e, pedido_forma_pago f, marcacion_pedido g "
				+ "where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido "
				+ "and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido >=  '" + fechaAnterior +"' and a.fechapedido <=  '"+ fechaActual +"'"
						+ " and a.idtienda =" + idTienda + " and a.idpedido = g.idpedido and g.idmarcacion = " + idMarcador;
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDContact();
		try
		{
			Statement stm = con1.createStatement();
			ResultSet rs = stm.executeQuery(consulta);
			int idpedido;
			String nombreTienda;
			double totalBruto;
			double impuesto;
			double totalNeto;
			String nombreCliente;
			String estadoPedido;
			String fechaPedido;
			int idcliente;
			int enviadopixel;
			int numposheader;
			String url;
			String stringpixel;
			String fechainsercion;
			String usuariopedido;
			String telefono;
			String direccion;
			String formapago;
			int idformapago;
			double tiempopedido;
			String obsMarcacion;
			while(rs.next())
			{
				idpedido = rs.getInt("idpedido");
				nombreTienda = rs.getString("nombre");
				totalBruto = rs.getDouble("total_bruto");
				impuesto = rs.getDouble("impuesto");
				totalNeto = rs.getDouble("total_neto");
				nombreCliente = rs.getString("nombrecliente");
				estadoPedido = rs.getString("descripcion");
				fechaPedido = rs.getString("fechapedido");
				idcliente = rs.getInt("idcliente");
				enviadopixel = rs.getInt("enviadopixel");
				numposheader = rs.getInt("numposheader");
				stringpixel = rs.getString("stringpixel");
				fechainsercion = rs.getString("fechainsercion");
				usuariopedido = rs.getString("usuariopedido");
				direccion = rs.getString("direccion");
				telefono = rs.getString("telefono");
				url = rs.getString("url");
				formapago = rs.getString("formapago");
				idformapago = rs.getInt("idforma_pago");
				tiempopedido = rs.getDouble("tiempopedido");
				obsMarcacion = rs.getString("observacion");
				Tienda tiendapedido = new Tienda(idTienda, nombreTienda, "", url, 0);
				Pedido cadaPedido = new Pedido(idpedido,  nombreTienda,totalBruto, impuesto, totalNeto,
						estadoPedido, fechaPedido, nombreCliente, idcliente, enviadopixel,numposheader, tiendapedido, stringpixel, fechainsercion, usuariopedido, direccion, telefono, formapago, idformapago, tiempopedido,0,0,"",0);
				cadaPedido.setObsMarcacion(obsMarcacion);
				consultaPedidos.add(cadaPedido);
			}
			rs.close();
			stm.close();
			con1.close();

		}catch(Exception e){
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			
		}
		return(consultaPedidos);
	}
	
	/**
	 * M�todo que se encargar� de consultar los pedidos pendientes dada una fecha determinada, con el fin de alertar posteriormente en correo electr�nico
	 * @param fechaPed
	 * @return
	 */
	public static ArrayList<Pedido> ConsultarPedidosPendientes(String fechaPed)
	{
		ArrayList <Pedido> consultaPedidos = new ArrayList();
		int idtienda = 0;
		String consulta = "";
		//consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente, c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, e.nombre formapago, e.idforma_pago, a.tiempopedido, f.valorformapago, a.descuento, c.memcode, a.idtienda, a.origen from pedido a, tienda b, cliente c, estado_pedido d, forma_pago e, pedido_forma_pago f where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido = '" + fechaPed + "' and a.idestadopedido = 2 and a.origen IN ('C','TK') and a.enviadopixel = 0 AND TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) > 5 and b.alertarpedidos = 1";
		consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente, c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, e.nombre formapago, e.idforma_pago, a.tiempopedido, f.valorformapago, a.descuento, c.memcode, a.idtienda, a.hora_programado, a.origen from pedido a, tienda b, cliente c, estado_pedido d, forma_pago e, pedido_forma_pago f where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido = '" + fechaPed + "' and a.idestadopedido = 2 and a.origen = 'C' and a.enviadopixel = 0 AND TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) > 5 and b.alertarpedidos = 1";
		ConexionBaseDatos con = new ConexionBaseDatos();
		//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
		Connection con1 = con.obtenerConexionBDContactLocal();
		try
		{
			Statement stm = con1.createStatement();
			ResultSet rs = stm.executeQuery(consulta);
			int idpedido;
			String nombreTienda;
			double totalBruto;
			double impuesto;
			double totalNeto;
			String nombreCliente;
			String estadoPedido;
			String fechaPedido;
			int idcliente;
			int enviadopixel;
			int numposheader;
			String url;
			String stringpixel;
			String fechainsercion;
			String usuariopedido;
			String telefono;
			String direccion;
			String formapago;
			int idformapago;
			double tiempopedido;
			double valorFormaPago;
			double descuento;
			String motivoDescuento;
			int memcode;
			int idTienda;
			String origen = "";
			String horaProgramado = "";
			while(rs.next())
			{
				idpedido = rs.getInt("idpedido");
				nombreTienda = rs.getString("nombre");
				totalBruto = rs.getDouble("total_bruto");
				impuesto = rs.getDouble("impuesto");
				totalNeto = rs.getDouble("total_neto");
				nombreCliente = rs.getString("nombrecliente");
				estadoPedido = rs.getString("descripcion");
				fechaPedido = rs.getString("fechapedido");
				idcliente = rs.getInt("idcliente");
				enviadopixel = rs.getInt("enviadopixel");
				numposheader = rs.getInt("numposheader");
				stringpixel = rs.getString("stringpixel");
				fechainsercion = rs.getString("fechainsercion");
				usuariopedido = rs.getString("usuariopedido");
				direccion = rs.getString("direccion");
				telefono = rs.getString("telefono");
				url = rs.getString("url");
				formapago = rs.getString("formapago");
				idformapago = rs.getInt("idforma_pago");
				tiempopedido = rs.getDouble("tiempopedido");
				valorFormaPago = rs.getDouble("valorformapago");
				descuento = rs.getDouble("descuento");
				motivoDescuento = "";
				memcode = rs.getInt("memcode");
				idTienda = rs.getInt("idtienda");
				origen = rs.getString("origen");
				horaProgramado = rs.getString("hora_programado");
				Pedido cadaPedido = new Pedido(idpedido,  nombreTienda,totalBruto, impuesto, totalNeto,
						estadoPedido, fechaPedido, nombreCliente, idcliente, enviadopixel,numposheader, null, stringpixel, fechainsercion, usuariopedido, direccion, telefono, formapago, idformapago, tiempopedido,valorFormaPago, descuento, motivoDescuento, memcode);
				cadaPedido.setIdtienda(idTienda);
				cadaPedido.setOrigen(origen);
				cadaPedido.setHoraProgramado(horaProgramado);
				consultaPedidos.add(cadaPedido);
			}
			rs.close();
			stm.close();
			con1.close();

		}catch(Exception e){
			System.out.println(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			
		}
		return(consultaPedidos);
	}
	
	public static ArrayList<Pedido> ConsultarPedidosPendientesRAPPI(String fechaPed)
	{
		ArrayList <Pedido> consultaPedidos = new ArrayList();
		int idtienda = 0;
		String consulta = "";
		//consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente, c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, e.nombre formapago, e.idforma_pago, a.tiempopedido, f.valorformapago, a.descuento, c.memcode, a.idtienda, a.origen from pedido a, tienda b, cliente c, estado_pedido d, forma_pago e, pedido_forma_pago f where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido = '" + fechaPed + "' and a.idestadopedido = 2 and a.origen IN ('C','TK') and a.enviadopixel = 0 AND TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) > 5 and b.alertarpedidos = 1";
		consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente, c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, e.nombre formapago, e.idforma_pago, a.tiempopedido, f.valorformapago, a.descuento, c.memcode, a.idtienda, a.hora_programado, a.origen from pedido a, tienda b, cliente c, estado_pedido d, forma_pago e, pedido_forma_pago f where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido = '" + fechaPed + "' and a.idestadopedido = 2 and a.origen = 'RAP' and a.enviadopixel = 0 AND TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) > 2";
		ConexionBaseDatos con = new ConexionBaseDatos();
		//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
		Connection con1 = con.obtenerConexionBDContactLocal();
		try
		{
			Statement stm = con1.createStatement();
			ResultSet rs = stm.executeQuery(consulta);
			int idpedido;
			String nombreTienda;
			double totalBruto;
			double impuesto;
			double totalNeto;
			String nombreCliente;
			String estadoPedido;
			String fechaPedido;
			int idcliente;
			int enviadopixel;
			int numposheader;
			String url;
			String stringpixel;
			String fechainsercion;
			String usuariopedido;
			String telefono;
			String direccion;
			String formapago;
			int idformapago;
			double tiempopedido;
			double valorFormaPago;
			double descuento;
			String motivoDescuento;
			int memcode;
			int idTienda;
			String origen = "";
			String horaProgramado = "";
			while(rs.next())
			{
				idpedido = rs.getInt("idpedido");
				nombreTienda = rs.getString("nombre");
				totalBruto = rs.getDouble("total_bruto");
				impuesto = rs.getDouble("impuesto");
				totalNeto = rs.getDouble("total_neto");
				nombreCliente = rs.getString("nombrecliente");
				estadoPedido = rs.getString("descripcion");
				fechaPedido = rs.getString("fechapedido");
				idcliente = rs.getInt("idcliente");
				enviadopixel = rs.getInt("enviadopixel");
				numposheader = rs.getInt("numposheader");
				stringpixel = rs.getString("stringpixel");
				fechainsercion = rs.getString("fechainsercion");
				usuariopedido = rs.getString("usuariopedido");
				direccion = rs.getString("direccion");
				telefono = rs.getString("telefono");
				url = rs.getString("url");
				formapago = rs.getString("formapago");
				idformapago = rs.getInt("idforma_pago");
				tiempopedido = rs.getDouble("tiempopedido");
				valorFormaPago = rs.getDouble("valorformapago");
				descuento = rs.getDouble("descuento");
				motivoDescuento = "";
				memcode = rs.getInt("memcode");
				idTienda = rs.getInt("idtienda");
				origen = rs.getString("origen");
				horaProgramado = rs.getString("hora_programado");
				Pedido cadaPedido = new Pedido(idpedido,  nombreTienda,totalBruto, impuesto, totalNeto,
						estadoPedido, fechaPedido, nombreCliente, idcliente, enviadopixel,numposheader, null, stringpixel, fechainsercion, usuariopedido, direccion, telefono, formapago, idformapago, tiempopedido,valorFormaPago, descuento, motivoDescuento, memcode);
				cadaPedido.setIdtienda(idTienda);
				cadaPedido.setOrigen(origen);
				cadaPedido.setHoraProgramado(horaProgramado);
				consultaPedidos.add(cadaPedido);
			}
			rs.close();
			stm.close();
			con1.close();

		}catch(Exception e){
			System.out.println(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			
		}
		return(consultaPedidos);
	}
	
	/**
	 * M�todo que se encargar� de consultar los pedidos pendientes dada una fecha determinada y con origen de la tienda virtual, con el fin de alertar posteriormente en correo electr�nico
	 * @param fechaPed
	 * @return
	 */
	public static ArrayList<Pedido> ConsultarPedidosPendientesVirtual(String fechaPed)
	{
		ArrayList <Pedido> consultaPedidos = new ArrayList();
		int idtienda = 0;
		String consulta = "";
		consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente, c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, e.nombre formapago, e.idforma_pago, a.tiempopedido, f.valorformapago, a.descuento, c.memcode, a.idtienda from pedido a, tienda b, cliente c, estado_pedido d, forma_pago e, pedido_forma_pago f where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido = '" + fechaPed + "' and a.idestadopedido = 2 and a.origen = 'T' and a.enviadopixel = 0 AND TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) > 5 and b.alertarpedidos = 1";
		ConexionBaseDatos con = new ConexionBaseDatos();
		//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
		Connection con1 = con.obtenerConexionBDContactLocal();
		try
		{
			Statement stm = con1.createStatement();
			ResultSet rs = stm.executeQuery(consulta);
			int idpedido;
			String nombreTienda;
			double totalBruto;
			double impuesto;
			double totalNeto;
			String nombreCliente;
			String estadoPedido;
			String fechaPedido;
			int idcliente;
			int enviadopixel;
			int numposheader;
			String url;
			String stringpixel;
			String fechainsercion;
			String usuariopedido;
			String telefono;
			String direccion;
			String formapago;
			int idformapago;
			double tiempopedido;
			double valorFormaPago;
			double descuento;
			String motivoDescuento;
			int memcode;
			int idTienda;
			while(rs.next())
			{
				idpedido = rs.getInt("idpedido");
				nombreTienda = rs.getString("nombre");
				totalBruto = rs.getDouble("total_bruto");
				impuesto = rs.getDouble("impuesto");
				totalNeto = rs.getDouble("total_neto");
				nombreCliente = rs.getString("nombrecliente");
				estadoPedido = rs.getString("descripcion");
				fechaPedido = rs.getString("fechapedido");
				idcliente = rs.getInt("idcliente");
				enviadopixel = rs.getInt("enviadopixel");
				numposheader = rs.getInt("numposheader");
				stringpixel = rs.getString("stringpixel");
				fechainsercion = rs.getString("fechainsercion");
				usuariopedido = rs.getString("usuariopedido");
				direccion = rs.getString("direccion");
				telefono = rs.getString("telefono");
				url = rs.getString("url");
				formapago = rs.getString("formapago");
				idformapago = rs.getInt("idforma_pago");
				tiempopedido = rs.getDouble("tiempopedido");
				valorFormaPago = rs.getDouble("valorformapago");
				descuento = rs.getDouble("descuento");
				motivoDescuento = "";
				memcode = rs.getInt("memcode");
				idTienda = rs.getInt("idtienda");
				Pedido cadaPedido = new Pedido(idpedido,  nombreTienda,totalBruto, impuesto, totalNeto,
						estadoPedido, fechaPedido, nombreCliente, idcliente, enviadopixel,numposheader, null, stringpixel, fechainsercion, usuariopedido, direccion, telefono, formapago, idformapago, tiempopedido,valorFormaPago, descuento, motivoDescuento, memcode);
				cadaPedido.setIdtienda(idTienda);
				consultaPedidos.add(cadaPedido);
			}
			rs.close();
			stm.close();
			con1.close();

		}catch(Exception e){
			System.out.println(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			
		}
		return(consultaPedidos);
	}
	
	
	/**
	 * M�todo que se encargar� de traer los posibles pedidos duplicados que se alertar�n de manera temprana con el fin de 
	 * @param fechaPed
	 * @return
	 */
	public static ArrayList ConsultarPosiblesPedidosDuplicados(String fechaPed)
	{
		ArrayList duplicadosClientes = new ArrayList();
		int idtienda = 0;
		String consulta = "";
		consulta = "SELECT COUNT(*), b.telefono, b.idcliente FROM pedido a, cliente b WHERE a.idcliente = b.idcliente AND a.idestadopedido = 2 AND fechapedido = '" + fechaPed + "' GROUP BY b.telefono, b.idcliente HAVING COUNT(*) >= 2;";
		ConexionBaseDatos con = new ConexionBaseDatos();
		//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
		Connection con1 = con.obtenerConexionBDContactLocal();
		try
		{
			Statement stm = con1.createStatement();
			ResultSet rs = stm.executeQuery(consulta);
			ResultSetMetaData rsMd = (ResultSetMetaData) rs.getMetaData();
			int numeroColumnas = rsMd.getColumnCount();
			while(rs.next()){
				String [] fila = new String[numeroColumnas];
				for(int y = 0; y < numeroColumnas; y++)
				{
					fila[y] = rs.getString(y+1);
				}
				duplicadosClientes.add(fila);
			}
			rs.close();
			stm.close();
			con1.close();

		}catch(Exception e){
			System.out.println(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			
		}
		return(duplicadosClientes);
	}
	
	/**
	 * M�todo que devuelve los pagos virtuales que ya fueron realizados en la fecha y que est�n en el estado PENDIENTE PAGO VIRTUAL
	 * @param fechaPed
	 * @return
	 */
	public static ArrayList<Pedido> ConsultarPedidosVirtualRealizados(String fechaPed)
	{
		ArrayList <Pedido> consultaPedidos = new ArrayList();
		int idtienda = 0;
		String consulta = "";
		consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente, c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, e.nombre formapago, e.idforma_pago, a.tiempopedido, f.valorformapago, a.descuento, c.memcode, a.idtienda, a.idlink, a.hora_programado, a.origen, a.fechapagovirtual from pedido a, tienda b, cliente c, estado_pedido d, forma_pago e, pedido_forma_pago f where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido = '" + fechaPed + "' and a.idestadopedido = 2 and a.enviadopixel = 2 and a.fechapagovirtual IS NOT NULL ";
		ConexionBaseDatos con = new ConexionBaseDatos();
		//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
		Connection con1 = con.obtenerConexionBDContactLocal();
		try
		{
			Statement stm = con1.createStatement();
			ResultSet rs = stm.executeQuery(consulta);
			int idpedido;
			String nombreTienda;
			double totalBruto;
			double impuesto;
			double totalNeto;
			String nombreCliente;
			String estadoPedido;
			String fechaPedido;
			int idcliente;
			int enviadopixel;
			int numposheader;
			String url;
			String stringpixel;
			String fechainsercion;
			String fechaPagoVirtual;
			String usuariopedido;
			String telefono;
			String direccion;
			String formapago;
			int idformapago;
			double tiempopedido;
			double valorFormaPago;
			double descuento;
			String motivoDescuento;
			int memcode;
			int idTienda;
			String idLink;
			String horaProgramado;
			String origen;
			while(rs.next())
			{
				idpedido = rs.getInt("idpedido");
				nombreTienda = rs.getString("nombre");
				totalBruto = rs.getDouble("total_bruto");
				impuesto = rs.getDouble("impuesto");
				totalNeto = rs.getDouble("total_neto");
				nombreCliente = rs.getString("nombrecliente");
				estadoPedido = rs.getString("descripcion");
				fechaPedido = rs.getString("fechapedido");
				idcliente = rs.getInt("idcliente");
				enviadopixel = rs.getInt("enviadopixel");
				numposheader = rs.getInt("numposheader");
				stringpixel = rs.getString("stringpixel");
				fechainsercion = rs.getString("fechainsercion");
				fechaPagoVirtual = rs.getString("fechapagovirtual");
				usuariopedido = rs.getString("usuariopedido");
				direccion = rs.getString("direccion");
				telefono = rs.getString("telefono");
				url = rs.getString("url");
				formapago = rs.getString("formapago");
				idformapago = rs.getInt("idforma_pago");
				tiempopedido = rs.getDouble("tiempopedido");
				valorFormaPago = rs.getDouble("valorformapago");
				descuento = rs.getDouble("descuento");
				motivoDescuento = "";
				memcode = rs.getInt("memcode");
				idTienda = rs.getInt("idtienda");
				idLink = rs.getString("idlink");
				horaProgramado = rs.getString("hora_programado");
				origen = rs.getString("origen");
				Pedido cadaPedido = new Pedido(idpedido,  nombreTienda,totalBruto, impuesto, totalNeto,
						estadoPedido, fechaPedido, nombreCliente, idcliente, enviadopixel,numposheader, null, stringpixel, fechainsercion, usuariopedido, direccion, telefono, formapago, idformapago, tiempopedido,valorFormaPago, descuento, motivoDescuento, memcode);
				cadaPedido.setIdtienda(idTienda);
				cadaPedido.setIdLink(idLink);
				cadaPedido.setHoraProgramado(horaProgramado);
				cadaPedido.setOrigen(origen);
				cadaPedido.setFechaPagoVirtual(fechaPagoVirtual);
				consultaPedidos.add(cadaPedido);
			}
			rs.close();
			stm.close();
			con1.close();

		}catch(Exception e){
			System.out.println(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			
		}
		return(consultaPedidos);
	}
	
	
	/**
	 * M�todo que se encarga de retornar los pedidos virtuales que llevan un tiempo de 15 minutos o m�s y no han sido realizados.
	 * @param fechaPed
	 * @return
	 */
	public static ArrayList<Pedido> ConsultarPagosVirtualSinPagar(String fechaPed, int minutos)
	{
		ArrayList <Pedido> consultaPedidos = new ArrayList();
		int idtienda = 0;
		String consulta = "";
		consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente, c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, e.nombre formapago, e.idforma_pago, a.tiempopedido, f.valorformapago, a.descuento, c.memcode, a.idtienda, a.idlink from pedido a, tienda b, cliente c, estado_pedido d, forma_pago e, pedido_forma_pago f where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido = '" + fechaPed + "' and a.idestadopedido = 2 and a.enviadopixel = 2 AND TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) >= " + minutos + " and a.fechapagovirtual IS NULL";
		ConexionBaseDatos con = new ConexionBaseDatos();
		//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
		Connection con1 = con.obtenerConexionBDContactLocal();
		try
		{
			Statement stm = con1.createStatement();
			ResultSet rs = stm.executeQuery(consulta);
			int idpedido;
			String nombreTienda;
			double totalBruto;
			double impuesto;
			double totalNeto;
			String nombreCliente;
			String estadoPedido;
			String fechaPedido;
			int idcliente;
			int enviadopixel;
			int numposheader;
			String url;
			String stringpixel;
			String fechainsercion;
			String usuariopedido;
			String telefono;
			String direccion;
			String formapago;
			int idformapago;
			double tiempopedido;
			double valorFormaPago;
			double descuento;
			String motivoDescuento;
			int memcode;
			int idTienda;
			String idLink;
			while(rs.next())
			{
				idpedido = rs.getInt("idpedido");
				nombreTienda = rs.getString("nombre");
				totalBruto = rs.getDouble("total_bruto");
				impuesto = rs.getDouble("impuesto");
				totalNeto = rs.getDouble("total_neto");
				nombreCliente = rs.getString("nombrecliente");
				estadoPedido = rs.getString("descripcion");
				fechaPedido = rs.getString("fechapedido");
				idcliente = rs.getInt("idcliente");
				enviadopixel = rs.getInt("enviadopixel");
				numposheader = rs.getInt("numposheader");
				stringpixel = rs.getString("stringpixel");
				fechainsercion = rs.getString("fechainsercion");
				usuariopedido = rs.getString("usuariopedido");
				direccion = rs.getString("direccion");
				telefono = rs.getString("telefono");
				url = rs.getString("url");
				formapago = rs.getString("formapago");
				idformapago = rs.getInt("idforma_pago");
				tiempopedido = rs.getDouble("tiempopedido");
				valorFormaPago = rs.getDouble("valorformapago");
				descuento = rs.getDouble("descuento");
				motivoDescuento = "";
				memcode = rs.getInt("memcode");
				idTienda = rs.getInt("idtienda");
				idLink = rs.getString("idlink");
				Pedido cadaPedido = new Pedido(idpedido,  nombreTienda,totalBruto, impuesto, totalNeto,
						estadoPedido, fechaPedido, nombreCliente, idcliente, enviadopixel,numposheader, null, stringpixel, fechainsercion, usuariopedido, direccion, telefono, formapago, idformapago, tiempopedido,valorFormaPago, descuento, motivoDescuento, memcode);
				cadaPedido.setIdtienda(idTienda);
				cadaPedido.setIdLink(idLink);
				consultaPedidos.add(cadaPedido);
			}
			rs.close();
			stm.close();
			con1.close();

		}catch(Exception e){
			System.out.println(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			
		}
		return(consultaPedidos);
	}
	
	public static ArrayList<Pedido> ConsultarPagosVirtualSinPagarEspecial(String fechaPed, int minutos)
	{
		ArrayList <Pedido> consultaPedidos = new ArrayList();
		int idtienda = 0;
		String consulta = "";
		consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente, c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, e.nombre formapago, e.idforma_pago, a.tiempopedido, f.valorformapago, a.descuento, c.memcode, a.idtienda, a.idlink from pedido a, tienda b, cliente c, estado_pedido d, forma_pago e, pedido_forma_pago f where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido = '" + fechaPed + "' and a.idestadopedido = 2 and a.enviadopixel = 2 AND TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) >= " + minutos + " and a.fechapagovirtual IS NULL and a.origen NOT IN ('APP','TK') and a.programado != 'S'";
		ConexionBaseDatos con = new ConexionBaseDatos();
		//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
		Connection con1 = con.obtenerConexionBDContactLocal();
		try
		{
			Statement stm = con1.createStatement();
			ResultSet rs = stm.executeQuery(consulta);
			int idpedido;
			String nombreTienda;
			double totalBruto;
			double impuesto;
			double totalNeto;
			String nombreCliente;
			String estadoPedido;
			String fechaPedido;
			int idcliente;
			int enviadopixel;
			int numposheader;
			String url;
			String stringpixel;
			String fechainsercion;
			String usuariopedido;
			String telefono;
			String direccion;
			String formapago;
			int idformapago;
			double tiempopedido;
			double valorFormaPago;
			double descuento;
			String motivoDescuento;
			int memcode;
			int idTienda;
			String idLink;
			while(rs.next())
			{
				idpedido = rs.getInt("idpedido");
				nombreTienda = rs.getString("nombre");
				totalBruto = rs.getDouble("total_bruto");
				impuesto = rs.getDouble("impuesto");
				totalNeto = rs.getDouble("total_neto");
				nombreCliente = rs.getString("nombrecliente");
				estadoPedido = rs.getString("descripcion");
				fechaPedido = rs.getString("fechapedido");
				idcliente = rs.getInt("idcliente");
				enviadopixel = rs.getInt("enviadopixel");
				numposheader = rs.getInt("numposheader");
				stringpixel = rs.getString("stringpixel");
				fechainsercion = rs.getString("fechainsercion");
				usuariopedido = rs.getString("usuariopedido");
				direccion = rs.getString("direccion");
				telefono = rs.getString("telefono");
				url = rs.getString("url");
				formapago = rs.getString("formapago");
				idformapago = rs.getInt("idforma_pago");
				tiempopedido = rs.getDouble("tiempopedido");
				valorFormaPago = rs.getDouble("valorformapago");
				descuento = rs.getDouble("descuento");
				motivoDescuento = "";
				memcode = rs.getInt("memcode");
				idTienda = rs.getInt("idtienda");
				idLink = rs.getString("idlink");
				Pedido cadaPedido = new Pedido(idpedido,  nombreTienda,totalBruto, impuesto, totalNeto,
						estadoPedido, fechaPedido, nombreCliente, idcliente, enviadopixel,numposheader, null, stringpixel, fechainsercion, usuariopedido, direccion, telefono, formapago, idformapago, tiempopedido,valorFormaPago, descuento, motivoDescuento, memcode);
				cadaPedido.setIdtienda(idTienda);
				cadaPedido.setIdLink(idLink);
				consultaPedidos.add(cadaPedido);
			}
			rs.close();
			stm.close();
			con1.close();

		}catch(Exception e){
			System.out.println(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			
		}
		return(consultaPedidos);
	}
	
	
	
	public static ArrayList<Pedido> ConsultarPagosVirtualSinPagarRango(String fechaPed, int minutos, int minutosSuperior)
	{
		ArrayList <Pedido> consultaPedidos = new ArrayList();
		int idtienda = 0;
		String consulta = "";
		consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente, c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, e.nombre formapago, e.idforma_pago, a.tiempopedido, f.valorformapago, a.descuento, c.memcode, a.idtienda, a.idlink from pedido a, tienda b, cliente c, estado_pedido d, forma_pago e, pedido_forma_pago f where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido = '" + fechaPed + "' and a.idestadopedido = 2 and a.enviadopixel = 2 AND TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) >= " + minutos + " AND TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) <=" + minutosSuperior + " and a.fechapagovirtual IS NULL";
		ConexionBaseDatos con = new ConexionBaseDatos();
		//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
		Connection con1 = con.obtenerConexionBDContactLocal();
		try
		{
			Statement stm = con1.createStatement();
			ResultSet rs = stm.executeQuery(consulta);
			int idpedido;
			String nombreTienda;
			double totalBruto;
			double impuesto;
			double totalNeto;
			String nombreCliente;
			String estadoPedido;
			String fechaPedido;
			int idcliente;
			int enviadopixel;
			int numposheader;
			String url;
			String stringpixel;
			String fechainsercion;
			String usuariopedido;
			String telefono;
			String direccion;
			String formapago;
			int idformapago;
			double tiempopedido;
			double valorFormaPago;
			double descuento;
			String motivoDescuento;
			int memcode;
			int idTienda;
			String idLink;
			while(rs.next())
			{
				idpedido = rs.getInt("idpedido");
				nombreTienda = rs.getString("nombre");
				totalBruto = rs.getDouble("total_bruto");
				impuesto = rs.getDouble("impuesto");
				totalNeto = rs.getDouble("total_neto");
				nombreCliente = rs.getString("nombrecliente");
				estadoPedido = rs.getString("descripcion");
				fechaPedido = rs.getString("fechapedido");
				idcliente = rs.getInt("idcliente");
				enviadopixel = rs.getInt("enviadopixel");
				numposheader = rs.getInt("numposheader");
				stringpixel = rs.getString("stringpixel");
				fechainsercion = rs.getString("fechainsercion");
				usuariopedido = rs.getString("usuariopedido");
				direccion = rs.getString("direccion");
				telefono = rs.getString("telefono");
				url = rs.getString("url");
				formapago = rs.getString("formapago");
				idformapago = rs.getInt("idforma_pago");
				tiempopedido = rs.getDouble("tiempopedido");
				valorFormaPago = rs.getDouble("valorformapago");
				descuento = rs.getDouble("descuento");
				motivoDescuento = "";
				memcode = rs.getInt("memcode");
				idTienda = rs.getInt("idtienda");
				idLink = rs.getString("idlink");
				Pedido cadaPedido = new Pedido(idpedido,  nombreTienda,totalBruto, impuesto, totalNeto,
						estadoPedido, fechaPedido, nombreCliente, idcliente, enviadopixel,numposheader, null, stringpixel, fechainsercion, usuariopedido, direccion, telefono, formapago, idformapago, tiempopedido,valorFormaPago, descuento, motivoDescuento, memcode);
				cadaPedido.setIdtienda(idTienda);
				cadaPedido.setIdLink(idLink);
				consultaPedidos.add(cadaPedido);
			}
			rs.close();
			stm.close();
			con1.close();

		}catch(Exception e){
			System.out.println(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			
		}
		return(consultaPedidos);
	}
	
	
	/**
	 * M�todo que se encarga de retornar los pedidos virtuales que llevan un tiempo de 15 minutos o m�s y no han sido realizados.
	 * @param fechaPed
	 * @return
	 */
	public static ArrayList<Pedido> ConsultarPagosVirtualSinLink(String fechaPed)
	{
		ArrayList <Pedido> consultaPedidos = new ArrayList();
		int idtienda = 0;
		String consulta = "";
		consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente, c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, e.nombre formapago, e.idforma_pago, a.tiempopedido, f.valorformapago, a.descuento, c.memcode, a.idtienda, a.idlink from pedido a, tienda b, cliente c, estado_pedido d, forma_pago e, pedido_forma_pago f where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido = '" + fechaPed + "' and a.idestadopedido = 2 and a.enviadopixel = 2 AND e.virtual = 'S' AND TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) > 7 and a.fechapagovirtual IS NULL and a.idlink = ''";
		ConexionBaseDatos con = new ConexionBaseDatos();
		//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
		Connection con1 = con.obtenerConexionBDContactLocal();
		try
		{
			Statement stm = con1.createStatement();
			ResultSet rs = stm.executeQuery(consulta);
			int idpedido;
			String nombreTienda;
			double totalBruto;
			double impuesto;
			double totalNeto;
			String nombreCliente;
			String estadoPedido;
			String fechaPedido;
			int idcliente;
			int enviadopixel;
			int numposheader;
			String url;
			String stringpixel;
			String fechainsercion;
			String usuariopedido;
			String telefono;
			String direccion;
			String formapago;
			int idformapago;
			double tiempopedido;
			double valorFormaPago;
			double descuento;
			String motivoDescuento;
			int memcode;
			int idTienda;
			String idLink;
			while(rs.next())
			{
				idpedido = rs.getInt("idpedido");
				nombreTienda = rs.getString("nombre");
				totalBruto = rs.getDouble("total_bruto");
				impuesto = rs.getDouble("impuesto");
				totalNeto = rs.getDouble("total_neto");
				nombreCliente = rs.getString("nombrecliente");
				estadoPedido = rs.getString("descripcion");
				fechaPedido = rs.getString("fechapedido");
				idcliente = rs.getInt("idcliente");
				enviadopixel = rs.getInt("enviadopixel");
				numposheader = rs.getInt("numposheader");
				stringpixel = rs.getString("stringpixel");
				fechainsercion = rs.getString("fechainsercion");
				usuariopedido = rs.getString("usuariopedido");
				direccion = rs.getString("direccion");
				telefono = rs.getString("telefono");
				url = rs.getString("url");
				formapago = rs.getString("formapago");
				idformapago = rs.getInt("idforma_pago");
				tiempopedido = rs.getDouble("tiempopedido");
				valorFormaPago = rs.getDouble("valorformapago");
				descuento = rs.getDouble("descuento");
				motivoDescuento = "";
				memcode = rs.getInt("memcode");
				idTienda = rs.getInt("idtienda");
				idLink = rs.getString("idlink");
				Pedido cadaPedido = new Pedido(idpedido,  nombreTienda,totalBruto, impuesto, totalNeto,
						estadoPedido, fechaPedido, nombreCliente, idcliente, enviadopixel,numposheader, null, stringpixel, fechainsercion, usuariopedido, direccion, telefono, formapago, idformapago, tiempopedido,valorFormaPago, descuento, motivoDescuento, memcode);
				cadaPedido.setIdtienda(idTienda);
				cadaPedido.setIdLink(idLink);
				consultaPedidos.add(cadaPedido);
			}
			rs.close();
			stm.close();
			con1.close();

		}catch(Exception e){
			System.out.println(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			
		}
		return(consultaPedidos);
	}
	
	
	public static ArrayList<Pedido> ConsultarPedidosEnCurso(String fechaPed)
	{
		ArrayList <Pedido> consultaPedidos = new ArrayList();
		int idtienda = 0;
		String consulta = "";
		consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente, c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, a.tiempopedido from pedido a, tienda b, cliente c, estado_pedido d where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido and a.fechapedido = '" + fechaPed + "' and a.idestadopedido = 1 and a.enviadopixel = 0 AND TIMESTAMPDIFF(MINUTE, a.fechainsercion, NOW()) > 7 and b.alertarpedidos = 1";
		ConexionBaseDatos con = new ConexionBaseDatos();
		//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
		Connection con1 = con.obtenerConexionBDContactLocal();
		try
		{
			Statement stm = con1.createStatement();
			ResultSet rs = stm.executeQuery(consulta);
			int idpedido;
			String nombreTienda;
			double totalBruto;
			double impuesto;
			double totalNeto;
			String nombreCliente;
			String estadoPedido;
			String fechaPedido;
			int idcliente;
			int enviadopixel;
			int numposheader;
			String url;
			String stringpixel;
			String fechainsercion;
			String usuariopedido;
			String telefono;
			String direccion;
			String formapago;
			int idformapago;
			double tiempopedido;
			while(rs.next())
			{
				idpedido = rs.getInt("idpedido");
				nombreTienda = rs.getString("nombre");
				totalBruto = rs.getDouble("total_bruto");
				impuesto = rs.getDouble("impuesto");
				totalNeto = rs.getDouble("total_neto");
				nombreCliente = rs.getString("nombrecliente");
				estadoPedido = rs.getString("descripcion");
				fechaPedido = rs.getString("fechapedido");
				idcliente = rs.getInt("idcliente");
				enviadopixel = rs.getInt("enviadopixel");
				numposheader = rs.getInt("numposheader");
				stringpixel = rs.getString("stringpixel");
				fechainsercion = rs.getString("fechainsercion");
				usuariopedido = rs.getString("usuariopedido");
				direccion = rs.getString("direccion");
				telefono = rs.getString("telefono");
				url = rs.getString("url");
				formapago = "";
				idformapago = 0;
				tiempopedido = rs.getDouble("tiempopedido");
				Pedido cadaPedido = new Pedido(idpedido,  nombreTienda,totalBruto, impuesto, totalNeto,
						estadoPedido, fechaPedido, nombreCliente, idcliente, enviadopixel,numposheader, null, stringpixel, fechainsercion, usuariopedido, direccion, telefono, formapago, idformapago, tiempopedido,0,0,"",0);
				consultaPedidos.add(cadaPedido);
			}
			rs.close();
			stm.close();
			con1.close();

		}catch(Exception e){
			System.out.println(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			
		}
		return(consultaPedidos);
	}
	
	/**
	 * Los tipos de pedidos recibidos ser�n C en curso y F finalizado.
	 * @param idpedido
	 * @param tipo
	 * @param maxAlertas
	 * @return
	 */
	public static boolean seDebeReportar(int idpedido, String tipo ,int maxAlertas)
	{
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDContactLocal();
		boolean seDebeReportar = false;
		boolean existeRegistro = false;
		int vecesReportado = 0;
		try
		{
			Statement stm = con1.createStatement();
			Statement stm1 = con1.createStatement();
			// Actualizamos la tabla pedido con el numero pedido pixel y le ponemos estado al pedido = 1, indicando que ya fue enviado a la tienda.
			String select = "select veces_reportado from pedidos_pendiente where idpedido =" + idpedido + " and tipo = '" + tipo + "'";
			ResultSet rs = stm.executeQuery(select);
			while(rs.next())
			{
				vecesReportado = rs.getInt("veces_reportado");
				if(vecesReportado == maxAlertas)
				{
					seDebeReportar = false;
				}
				else
				{
					seDebeReportar = true;
					vecesReportado++;
					String update = "update pedidos_pendiente set veces_reportado = " + vecesReportado + " where idpedido = " + idpedido + " and tipo ='" + tipo + "'";
					System.out.println("update " + update);
					stm1.executeUpdate(update);
				}
				existeRegistro = true;
			}
			if(!existeRegistro)
			{
				seDebeReportar = true;
				vecesReportado = 1;
				String insert = "insert into pedidos_pendiente (idpedido, veces_reportado, tipo) values(" + idpedido + "," + vecesReportado + " , '" + tipo + "')";
				System.out.println("insert " + insert);
				stm1.executeUpdate(insert);
			}
			stm.close();
			con1.close();
		}
		catch (Exception e){
			System.out.println(e.getMessage());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			return(false);
		}
		return(seDebeReportar);
	}
	
	/**
	 * M�todo que nos indicar� si debo o no reportar un pedido que lleva 20 minutos sin hacerse el pago, la idea es reportarlo una sola vez 
	 * y por esto se realiza el control conrrespondiente
	 * @param idpedido
	 * @return
	 */
	public static boolean seDebeReportarPagoVirtual(int idpedido)
	{
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDContactLocal();
		boolean seDebeReportar = false;
		try
		{
			Statement stm = con1.createStatement();
			Statement stm1 = con1.createStatement();
			// Actualizamos la tabla pedido con el numero pedido pixel y le ponemos estado al pedido = 1, indicando que ya fue enviado a la tienda.
			String select = "select * from pedidos_pendiente_pago_virtual where idpedido =" + idpedido;
			ResultSet rs = stm.executeQuery(select);
			boolean reportado = false;
			while(rs.next())
			{
				reportado = true;
				break;	
			}
			if(!reportado)
			{
				seDebeReportar = true;
				String insert = "insert into pedidos_pendiente_pago_virtual (idpedido) values(" + idpedido + ")";
				System.out.println("insert " + insert);
				stm1.executeUpdate(insert);
			}
			stm.close();
			con1.close();
		}
		catch (Exception e){
			System.out.println(e.getMessage());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			return(false);
		}
		return(seDebeReportar);
	}
	
	public static boolean seDebeReportarPagoWhatsApp(int idpedido)
	{
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDContactLocal();
		boolean seDebeReportar = false;
		try
		{
			Statement stm = con1.createStatement();
			Statement stm1 = con1.createStatement();
			// Actualizamos la tabla pedido con el numero pedido pixel y le ponemos estado al pedido = 1, indicando que ya fue enviado a la tienda.
			String select = "select * from pedidos_pendiente_whatsapp where idpedido =" + idpedido;
			ResultSet rs = stm.executeQuery(select);
			boolean reportado = false;
			while(rs.next())
			{
				reportado = true;
				break;	
			}
			if(!reportado)
			{
				seDebeReportar = true;
				String insert = "insert pedidos_pendiente_whatsapp (idpedido) values(" + idpedido + ")";
				System.out.println("insert " + insert);
				stm1.executeUpdate(insert);
			}
			stm.close();
			con1.close();
		}
		catch (Exception e){
			System.out.println(e.getMessage());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
			return(false);
		}
		return(seDebeReportar);
	}
	
	//M�todo que retona totales por tama�o de pizzas en un d�a determinado
	public static ArrayList obtenerTotalPizzasFechas(String fechaInicial, String fechaFinal, String url)
	{
		ConexionBaseDatos con = new ConexionBaseDatos();
		Connection con1 = con.obtenerConexionBDTiendaRemota(url);
		ArrayList pedidos = new ArrayList();
		
		try
		{
			Statement stm = con1.createStatement();
			//En esta consulta incluimos los pedidos anulados como se puede ver no tiene la condici�n idmotivoanulacion IS NULL
			String consulta = "SELECT c.tamano, COUNT(*) FROM pedido a, detalle_pedido b , producto c WHERE a.idpedidotienda = b.idpedidotienda AND b.idproducto = c.idproducto AND c.tamano IN ('MD', 'GD', 'XL', 'PZ') AND a.fechapedido >= '" + fechaInicial + "' and a.fechapedido <= '" + fechaFinal + "' GROUP BY tamano";
			System.out.println(consulta);
			ResultSet rs = stm.executeQuery(consulta);
			ResultSetMetaData rsMd = (ResultSetMetaData) rs.getMetaData();
			int numeroColumnas = rsMd.getColumnCount();
			while(rs.next()){
				String [] fila = new String[numeroColumnas];
				for(int y = 0; y < numeroColumnas; y++)
				{
					fila[y] = rs.getString(y+1);
				}
				pedidos.add(fila);
			}
			rs.close();
			stm.close();
			con1.close();
		}catch (Exception e){
			System.out.println(e.toString());
			try
			{
				con1.close();
			}catch(Exception e1)
			{
			}
		}
		return(pedidos);
		
	}
	
	//M�todo que retona totales por especialidades de pizzas en un d�a determinado
		public static ArrayList obtenerTotalTipoFechas(String fechaInicial, String fechaFinal, String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			ArrayList pedidos = new ArrayList();
			
			try
			{
				Statement stm = con1.createStatement();
				//En esta consulta incluimos los pedidos anulados como se puede ver no tiene la condici�n idmotivoanulacion IS NULL
				String consulta = "SELECT c.descripcion, COUNT(*) cantidad, SUM(b.valortotal) total, c.tamano FROM pedido a, detalle_pedido b , producto c WHERE a.idpedidotienda = b.idpedidotienda AND b.idproducto = c.idproducto AND b.iddetalle_pedido_master = 0 and c.tamano IN ('MD', 'GD', 'XL', 'PZ','LASAG MIXTA', 'NUGGETS', 'DEDITOS','MADURITO','ADI','BURGER') AND a.fechapedido >= '" + fechaInicial + "' and a.fechapedido <= '" + fechaFinal +"' GROUP BY c.descripcion, c.tamano";
				System.out.println(consulta);
				ResultSet rs = stm.executeQuery(consulta);
				ResultSetMetaData rsMd = (ResultSetMetaData) rs.getMetaData();
				int numeroColumnas = rsMd.getColumnCount();
				while(rs.next()){
					String [] fila = new String[numeroColumnas];
					for(int y = 0; y < numeroColumnas; y++)
					{
						fila[y] = rs.getString(y+1);
					}
					pedidos.add(fila);
				}
				rs.close();
				stm.close();
				con1.close();
			}catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
			}
			return(pedidos);
			
		}
		
		public static double obtenerTotalesPedidosSemana(String fechaAnterior, String fechaPosterior , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double totalVenta = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select SUM(d.total_neto) - (select IFNULL(SUM(b.valortotal),0) AS  total_neto FROM pedido a, detalle_pedido b, producto c WHERE a.idpedidotienda = b.idpedidotienda AND b.idproducto = c.idproducto AND a.fechapedido >= '"+ fechaAnterior +"' AND a.fechapedido <=  '" + fechaPosterior + "'  AND a.idmotivoanulacion IS NULL AND c.no_venta = 1) AS total_neto FROM pedido d WHERE d.fechapedido >= '" + fechaAnterior + "' AND d.fechapedido <=  '" + fechaPosterior +"'  AND d.idmotivoanulacion IS NULL"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					totalVenta = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(totalVenta);
		}
		
		/**
		 * La venta de la semana de una tienda, con el conteo de pedidos al lado.
		 *
		 * Es la MISMA consulta de obtenerTotalesPedidosSemana -misma formula,
		 * mismo filtro, mismo rango- con el numero de pedidos agregado.
		 *
		 * POR QUE EXISTE APARTE
		 *
		 * Quien ESCRIBE venta_semanal_tienda necesita distinguir tres cosas que
		 * el metodo viejo devuelve iguales:
		 *
		 *   la tienda no contesto     -> no se puede saber
		 *   la tienda no tuvo pedidos -> cero de verdad
		 *   la tienda vendio          -> el valor
		 *
		 * El metodo viejo devuelve 0 en los tres casos, porque su catch hace
		 * return(0). Ese cero se guardaba como si fuera venta. Asi es como
		 * Manrique quedo con la semana del 19 de julio de 2026 en cero teniendo
		 * 879 pedidos y 38.296.162 pesos, y con el costo de insumos de esa misma
		 * semana si cargado: la tienda aparecio con 43% de comida en vez de 35%.
		 *
		 * No se cambio el metodo viejo porque lo llaman otros once procesos
		 * -ventas diarias, resumen mensual, factura electronica- y cambiarle el
		 * valor de retorno a ciegas es mover reportes que hoy funcionan. Esos
		 * tienen la misma trampa y se revisan aparte.
		 *
		 * @return arreglo [venta, pedidos], o null si no se pudo preguntar
		 */
		public static double[] obtenerVentaSemanaTienda(String fechaAnterior, String fechaPosterior , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select SUM(d.total_neto) - (select IFNULL(SUM(b.valortotal),0) AS  total_neto FROM pedido a, detalle_pedido b, producto c WHERE a.idpedidotienda = b.idpedidotienda AND b.idproducto = c.idproducto AND a.fechapedido >= '"+ fechaAnterior +"' AND a.fechapedido <=  '" + fechaPosterior + "'  AND a.idmotivoanulacion IS NULL AND c.no_venta = 1) AS total_neto, COUNT(*) AS pedidos FROM pedido d WHERE d.fechapedido >= '" + fechaAnterior + "' AND d.fechapedido <=  '" + fechaPosterior +"'  AND d.idmotivoanulacion IS NULL";
				ResultSet rs = stm.executeQuery(consulta);
				double[] resultado = null;
				while(rs.next()){
					resultado = new double[]{ rs.getDouble(1), rs.getDouble(2) };
					break;
				}
				rs.close();
				stm.close();
				con1.close();
				return(resultado);
			}
			catch (Exception e){
				System.out.println("PedidoDAO.obtenerVentaSemanaTienda " + url + ": " + e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				//null y no cero: un fallo no es una venta de cero pesos.
				return(null);
			}
		}
		
		public static double obtenerTotalesPedidosSemanaFE(String fechaAnterior, String fechaPosterior , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double totalVenta = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select SUM(d.total_neto) - (select IFNULL(SUM(b.valortotal),0) AS  total_neto FROM pedido a, detalle_pedido b, producto c WHERE a.idpedidotienda = b.idpedidotienda AND b.idproducto = c.idproducto AND a.fechapedido >= '"+ fechaAnterior +"' AND a.fechapedido <=  '" + fechaPosterior + "'  AND a.idmotivoanulacion IS NULL AND c.no_venta = 1) AS total_neto FROM pedido d WHERE d.fechapedido >= '" + fechaAnterior + "' AND d.fechapedido <=  '" + fechaPosterior +"'  AND d.idmotivoanulacion IS NULL and d.factura_generada = 1"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					totalVenta = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(totalVenta);
		}
		
		public static int obtenerCantFacturas(String fechaAnterior, String fechaPosterior , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			int cantidad = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select count(*) from pedido where fechapedido >= '" + fechaAnterior + "' and fechapedido <=  '" + fechaPosterior + "'  and idmotivoanulacion IS NULL"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					cantidad  = rs.getInt(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(cantidad);
		}
		
		//Comenzamos a generar una consulta por cada promoci�n
		
		/**
		 * M�todo que nos trae la cantidad de promociones vendida para una fecha en espec�fica con base en la fecha y el 
		 * String de conexi�n de la tienda
		 * @param fecha
		 * @param url
		 * @return
		 */
		public static double obtenerTotalesPromoMediana(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT \r\n" + 
						"(SELECT SUM(dp.valorunitario) /17495\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%Combo 2 Medianas%')) AS MdDobleOnline\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "'\r\n" + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					total = total / 2;
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		/**
		 * M�todo que nos trae la cantidad de promociones vendida para una fecha en espec�fica con base en la fecha y el 
		 * String de conexi�n de la tienda
		 * @param fecha
		 * @param url
		 * @return
		 */
		public static double obtenerTotalesPromoMediana20(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT \r\n" + 
						"(SELECT SUM(dp.valorunitario) /19990\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%MD SUPER DOMICILIO%')) AS MdDobleOnline\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "'\r\n" + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		/**
		 * Cantidad de promociones para el Mejor Combo 19900
		 * @param fecha
		 * @param url
		 * @return
		 */
		public static double obtenerTotalesPromoMDPizzaton(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT \r\n" + 
						"(SELECT SUM(dp.valorunitario) /21990\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%Promo mediana plus%')) AS MdDobleOnline\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "'\r\n" + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		

		public static double obtenerTotalesPromoMejorCombo(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT \r\n" + 
						"(SELECT SUM(dp.valorunitario) /31990\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%Combo Deli Grande%')) AS MdDobleOnline\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "'\r\n" + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		public static double obtenerTotalesEstofada(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT \r\n" + 
						"(SELECT count(*)\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%Estofada%')) AS MdDobleOnline\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "'\r\n" + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		public static double obtenerTotalesCodigoFlash(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT \r\n" + 
						"(SELECT SUM(dp.valorunitario) /9900\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%GD c�digo flash%')) AS MdDobleOnline\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "'\r\n" + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		public static double obtenerTotalesPromoMediana19(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT \r\n" + 
						"(SELECT SUM(dp.valorunitario) /19900\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%Mediana Al Mejor Precio%')) AS MdDobleOnline\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "'\r\n" + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		
		public static double obtenerTotalesPromoPizzeta20(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT \r\n" + 
						"(SELECT SUM(dp.valorunitario) /9995\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%PZ 2 x19.990%')) AS MdDobleOnline\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "'\r\n" + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					total = total / 2;
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		
		/**
		 * M�todo que nos trae la cantidad de promociones vendida para una fecha en espec�fica con base en la fecha y el 
		 * String de conexi�n de la tienda
		 * @param fecha
		 * @param url
		 * @return
		 */
		public static double obtenerTotalesPromoVolante(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT " + 
						"(SELECT COUNT(*) " + 
						"FROM detalle_pedido dp, producto pr , pedido pe " + 
						"WHERE pr.idproducto = dp.idproducto " + 
						"AND pe.idpedidotienda = dp.idpedidotienda " + 
						"AND pe.fechapedido = tabla.dia " + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE " + 
						"pr.descripcion like '%Prom mediana Vol 2ING%')) AS pizzavolante " + 
						"FROM " + 
						"( " + 
						"SELECT pe.fechapedido as dia " + 
						"FROM pedido pe " + 
						"WHERE pe.fechapedido = '" + fecha + "' " + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		/**
		 * M�todo que nos trae la cantidad de promociones vendida para una fecha en espec�fica con base en la fecha y el 
		 * String de conexi�n de la tienda
		 * @param fecha
		 * @param url
		 * @return
		 */
		public static double obtenerTotalesPromoRappi(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT " + 
						"(SELECT COUNT(*) " + 
						"FROM detalle_pedido dp, producto pr , pedido pe " + 
						"WHERE pr.idproducto = dp.idproducto " + 
						"AND pe.idpedidotienda = dp.idpedidotienda " + 
						"AND pe.fechapedido = tabla.dia " + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE " + 
						"pr.descripcion like '%Rappi%')) AS pizzavolante " + 
						"FROM " + 
						"( " + 
						"SELECT pe.fechapedido as dia " + 
						"FROM pedido pe " + 
						"WHERE pe.fechapedido = '" + fecha + "' " + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		/**
		 * M�todo gen�rico que nos entrega la informaci�n por promoci�n, origen del canal y fecha.
		 * @param fecha
		 * @param idExcepcion
		 * @param origen
		 * @return
		 */
		public static double obtenerTotalesPromo(String fecha, int idExcepcion, String origen)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDContactLocal();
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT COUNT(*) FROM pedido a, detalle_pedido b WHERE a.idpedido = b.idpedido AND " + 
						" a.origen = '" + origen + "' AND fechapedido = '" + fecha +"' AND b.idexcepcion = " + idExcepcion; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					if(idExcepcion == 20 || idExcepcion == 26)
					{
						total = total / 2;
					}
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		public static double obtenerTotalesPromoTienda(String fecha, int idExcepcion, String origen, int idTienda)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDContactLocal();
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT COUNT(*) FROM pedido a, detalle_pedido b WHERE a.idpedido = b.idpedido AND " + 
						" a.origen = '" + origen + "' AND fechapedido = '" + fecha +"' AND b.idexcepcion = " + idExcepcion + " AND a.idtienda = " + idTienda; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					if(idExcepcion == 20 || idExcepcion == 26)
					{
						total = total / 2;
					}
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		/**
		 * M�todo que retorna la cantidad de productos vendido por canal para un determinado producto
		 * @param fecha
		 * @param idProducto
		 * @param origen
		 * @param idTienda
		 * @return
		 */
		public static double obtenerTotalesProductoTienda(String fecha, int idProducto1,int idProducto2, String origen, int idTienda)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDContactLocal();
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "";
				if(idProducto1 > 0 && idProducto2 == 0)
				{
					consulta = "SELECT COUNT(*) FROM pedido a, detalle_pedido b WHERE a.idpedido = b.idpedido AND " + 
							" a.origen = '" + origen + "' AND fechapedido = '" + fecha +"' AND b.idproducto = " + idProducto1 + " AND a.idtienda = " + idTienda;
				}
				else
				{
					consulta = "SELECT COUNT(*) FROM pedido a, detalle_pedido b WHERE a.idpedido = b.idpedido AND " + 
							" a.origen = '" + origen + "' AND fechapedido = '" + fecha +"' AND b.idproducto IN ( " + idProducto1 + "," + idProducto2 + ") AND a.idtienda = " + idTienda;
				}
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		/**
		 * M�todo que nos trae la cantidad de promociones vendida para una fecha en espec�fica con base en la fecha y el 
		 * String de conexi�n de la tienda
		 * @param fecha
		 * @param url
		 * @return
		 */
		public static double obtenerTotalesPromoGrandeDomicilios(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT " + 
						"(SELECT SUM(dp.valorunitario) /26500\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%GD Promo Domi.com%')) AS GDaPrecioMD\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "' \r\n" + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		/**
		 * M�todo que nos trae la cantidad de promociones vendida para una fecha en espec�fica con base en la fecha y el 
		 * String de conexi�n de la tienda
		 * @param fecha
		 * @param url
		 * @return
		 */
		public static double obtenerTotalesPromoXLDeditos(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT \r\n" + 
						"(SELECT SUM(dp.valorunitario)/34900\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%XL Promo Deditos%')) AS XLPromoDeditos\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "'\r\n " + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		public static double obtenerTotalesPromoFamiliar(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT \r\n" + 
						"(SELECT SUM(dp.valorunitario)/49990\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%XL Combo para todos%')) AS XLPromoDeditos\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "'\r\n " + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		public static double obtenerTotales40K(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT \r\n" + 
						"(SELECT SUM(dp.valorunitario)/49990\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%XL Combo salva una vida%')) AS XLPromoDeditos\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "'\r\n " + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		
		public static double obtenerTotalesComboInse(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT \r\n" + 
						"(SELECT SUM(dp.valorunitario)/9900\r\n" + 
						"FROM detalle_pedido dp, producto pr , pedido pe\r\n" + 
						"WHERE pr.idproducto = dp.idproducto\r\n" + 
						"AND pe.idpedidotienda = dp.idpedidotienda\r\n" + 
						"AND pe.fechapedido = tabla.dia\r\n" + 
						"AND dp.idproducto IN(SELECT pr.idproducto FROM producto pr WHERE\r\n" + 
						"pr.descripcion like '%Pizzeta Combo Insep%')) AS XLPromoDeditos\r\n" + 
						"FROM\r\n" + 
						"(\r\n" + 
						"SELECT pe.fechapedido as dia\r\n" + 
						"FROM pedido pe\r\n" + 
						"WHERE pe.fechapedido = '" + fecha + "'\r\n " + 
						"GROUP BY pe.fechapedido) as tabla"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		/**
		 * M�todo que no retornar� la cantidad de c�digos promocionales redimidos en la fecha determinada
		 * @param fecha
		 * @return
		 */
		public static ArrayList consultarUsoCodigosPromocionales(String fecha)
		{
			ArrayList<String[]> codigosRedimidos = new ArrayList();
			String consulta = "";
			consulta = "SELECT COUNT(*), c.nombre  FROM oferta_cliente a, cliente b, tienda c WHERE a.idcliente = b.idcliente and b.idtienda = c.idtienda and a.uso_oferta >= '" + fecha +" 00:00:00' AND " + 
					"a.uso_oferta <= '" + fecha + " 23:59:00' group by c.nombre";
			ConexionBaseDatos con = new ConexionBaseDatos();
			//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
			Connection con1 = con.obtenerConexionBDContactLocal();
			try
			{
				Statement stm = con1.createStatement();
				ResultSet rs = stm.executeQuery(consulta);

				while(rs.next())
				{
					String[] filaTemp = new String[2];
					filaTemp[0] = Integer.toString(rs.getInt(1));
					filaTemp[1] = rs.getString(2);
					codigosRedimidos.add(filaTemp);
				}
				rs.close();
				stm.close();
				con1.close();

			}catch(Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				
			}
			return(codigosRedimidos);
		}
		
		
		/**
		 * M�todo que no retornar� la cantidad de pedidos domicilios.com en la fecha determinada
		 * @param fecha
		 * @return
		 */
		public static int consultarPedidosDomicilios(String fecha)
		{
			int cantidad = 0;
			String consulta = "";
			consulta = "SELECT COUNT(*) FROM pedido a, detalle_pedido b WHERE a.idpedido = b.idpedido AND b.idexcepcion = 23 " + 
					"AND a.fechapedido = '" + fecha + "'";
			ConexionBaseDatos con = new ConexionBaseDatos();
			//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
			Connection con1 = con.obtenerConexionBDContactLocal();
			try
			{
				Statement stm = con1.createStatement();
				ResultSet rs = stm.executeQuery(consulta);

				while(rs.next())
				{
					
					cantidad = rs.getInt(1);
				}
				rs.close();
				stm.close();
				con1.close();

			}catch(Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				
			}
			return(cantidad);
		}
		
		
		public static int consultarPedidosDirectorioPublicar(String fecha)
		{
			int cantidad = 0;
			String consulta = "";
			consulta = "SELECT COUNT(*) FROM pedido a, detalle_pedido b WHERE a.idpedido = b.idpedido AND b.idexcepcion in (2, 4, 5) " + 
					"AND a.fechapedido = '" + fecha + "'";
			ConexionBaseDatos con = new ConexionBaseDatos();
			//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
			Connection con1 = con.obtenerConexionBDContactLocal();
			try
			{
				Statement stm = con1.createStatement();
				ResultSet rs = stm.executeQuery(consulta);

				while(rs.next())
				{
					
					cantidad = rs.getInt(1);
				}
				rs.close();
				stm.close();
				con1.close();

			}catch(Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				
			}
			return(cantidad);
		}
		
		public static ArrayList obtenerPedidosDomiciliosCOM(int idRazon,String fechaAnterior, String fechaActual)
		{
			ArrayList pedidosDomCOM = new ArrayList();
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDContactLocal();
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select b.nombre, a.total_neto, a.fechapedido, a.idpedido, a.numposheader, f.observacion, g.idforma_pago, f.descuento, f.motivo from pedido a, tienda b, razon_x_tienda e, marcacion_pedido f, pedido_forma_pago g "
						+"where a.idtienda = b.idtienda and b.idtienda = e.idtienda and e.idrazon = " + idRazon +"  and a.idpedido = f.idpedido "
						+"and f.idmarcacion = 1 and a.fechapedido >= '" + fechaAnterior + "' and a.fechapedido <= '" + fechaActual + "' and a.idpedido = g.idpedido order by b.nombre, fechapedido";
				ResultSet rs = stm.executeQuery(consulta);
				System.out.println(consulta);
				String[] resTemp = new String[9];
				while(rs.next()){
					resTemp = new String[9];
					resTemp[0] = rs.getString("nombre");
					resTemp[1] = rs.getString("total_neto");
					resTemp[2] = rs.getString("fechapedido");
					resTemp[3] = rs.getString("idpedido");
					resTemp[4] = rs.getString("numposheader");
					resTemp[5] = rs.getString("observacion");
					resTemp[6] = rs.getString("idforma_pago");
					resTemp[7] = rs.getString("descuento");
					resTemp[8] = rs.getString("motivo");
					pedidosDomCOM.add(resTemp);
				}
				rs.close();
				stm.close();
				con1.close();
			}catch (Exception e){
				System.out.println("falle lanzando la consulta de domicilios.com");
				try
				{
					con1.close();
				}catch(Exception e1)
				{
					System.out.println("falle cerrando la conexion");
				}
			}
			return(pedidosDomCOM);
		}
		
		
		/**
		 * M�todo que se encargar�a tener la cantidad de pedidos en un estado determinado para una fecha determinada
		 * @param fechaSistema
		 * @param idEstado
		 * @param url
		 * @return
		 */
		public static int obtenerCantidadPedidoPorEstado(String fechaSistema, int idEstado , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			int cantPedidos = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select count(*) from pedido where fechapedido = '" + fechaSistema  + "'  and idmotivoanulacion IS NULL and idestado = " + idEstado; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					cantPedidos = rs.getInt(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(cantPedidos);
		}
		
		public static int obtenerCantidadPedidoCocina(String fechaSistema, String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			int cantPedidoEnEspera = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select count(*) from pedido a, estado b where a.fechapedido  = '" + fechaSistema  + "'  and a.idmotivoanulacion IS NULL and a.idestado = b.idestado and b.estado_cocina = 1 ";
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					 cantPedidoEnEspera = rs.getInt(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(cantPedidoEnEspera);
		}
		
		/**
		 * M�todoq que se encarga desde la capa DAO de obtener la cantidad de pedidos desde la �ltima hora
		 * @param fechaSistema
		 * @param fechaHora
		 * @param url
		 * @return
		 */
		public static int obtenerCantidadPedidoDespuesHoraDomicilio(String fechaSistema, String fechaHora, String url, int idTipoDomicilio)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			int cantPedidos = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select count(*) from pedido where fechapedido = '" + fechaSistema  +"' and fechainsercion >= '" + fechaHora +"' and idmotivoanulacion IS NULL and total_neto > 10000 and idtipopedido =" + idTipoDomicilio; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					cantPedidos = rs.getInt(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(cantPedidos);
		}
		
		/*
		 * M�todo que retorna la cantidad de pedidos no domicilio que se tienen despues de una hora determinaada
		 * 
		 */
		public static int obtenerCantidadPedidoDespuesHoraNoDomicilio(String fechaSistema, String fechaHora, String url , int idTipoDomicilio)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			int cantPedidos = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select count(*) from pedido where fechapedido = '" + fechaSistema  +"' and fechainsercion >= '" + fechaHora +"' and idmotivoanulacion IS NULL and total_neto > 10000 and idtipopedido != " + idTipoDomicilio; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					cantPedidos = rs.getInt(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(cantPedidos);
		}
		
		/**
		 * M�todo que se encarga de obtener el tiempo en minutos del pedido m�s antiguo en el estado y fecha enviada como par�metros
		 * @param fechaSistema
		 * @param fechaHora
		 * @param idEstado
		 * @param url
		 * @return
		 */
		public static String obtenerTiempoUltimoPedidoEstado(String fechaSistema,  int idEstado, String pedidosProg, String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd H:m:s");
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			int cantidadMinutos = 0;
			int idPedido = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "";
				if(pedidosProg.equals(new String("()")))
				{
					consulta = "select * from pedido where fechapedido = '" + fechaSistema  +"' and idmotivoanulacion IS NULL and idestado = " + idEstado + " order by idpedidotienda asc limit 1"; 
				}else
				{
					consulta = "select * from pedido where fechapedido = '" + fechaSistema  +"' and idmotivoanulacion IS NULL and idestado = " + idEstado + " and idpedidotienda not in " + pedidosProg + " order by idpedidotienda asc limit 1"; 
				}
				ResultSet rs = stm.executeQuery(consulta);
				String fechaInsercion = "";
				Date datFechaInsercion = new Date();
				
				while(rs.next()){
					idPedido = rs.getInt("idpedidotienda");
					fechaInsercion = rs.getString("fechainsercion");
					datFechaInsercion = dateFormat.parse(fechaInsercion);
					break;
				}
				//Con la fecha capturada, vamos a realizar los c�lculos correspondientes
				Date fechaActual = new Date();
				int difTiempo =(int) (fechaActual.getTime() - datFechaInsercion.getTime());
				cantidadMinutos = (int)TimeUnit.MILLISECONDS.toMinutes(difTiempo );
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return("0");
			}
			return(Integer.toString(cantidadMinutos) + " min - Ped:" + Integer.toString(idPedido) );
		}
		
		public static double obtenerTotalesPedidosSemanaTarjeta(String fechaAnterior, String fechaPosterior , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double totalVenta = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select sum(a.total_neto) from pedido a, pedido_forma_pago b, forma_pago c where a.idpedidotienda = b.idpedidotienda and b.idforma_pago = c.idforma_pago and a.fechapedido >= '" + fechaAnterior + "' and a.fechapedido <=  '" + fechaPosterior + "'  and a.idmotivoanulacion IS NULL and c.tipoformapago = 'TARJETA'"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					totalVenta = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(totalVenta);
		}
		
		
		public static ArrayList obtenerPedidosProgramadosTienda(int idTienda)
		{
			ArrayList pedidosProgramados = new ArrayList();
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDContactLocal();
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select a.idpedido, a.total_neto, a.hora_programado, a.numposheader from pedido a "
						+"where a.idtienda = " + idTienda 
						+" and a.fechapedido = CURDATE() and a.programado = 'S' AND HOUR(NOW()) <= (CAST(SUBSTR(a.hora_programado, 1,2) AS UNSIGNED)) and a.numposheader > 0";
				ResultSet rs = stm.executeQuery(consulta);
				System.out.println(consulta);
				String[] resTemp = new String[9];
				while(rs.next()){
					resTemp = new String[4];
					resTemp[0] = rs.getString("idpedido");
					resTemp[1] = rs.getString("numposheader");
					resTemp[2] = rs.getString("total_neto");
					resTemp[3] = rs.getString("hora_programado");
					pedidosProgramados.add(resTemp);
				}
				rs.close();
				stm.close();
				con1.close();
			}catch (Exception e){
				System.out.println("falle lanzando la consulta de pedidos posfechados");
				try
				{
					con1.close();
				}catch(Exception e1)
				{
					System.out.println("falle cerrando la conexion");
				}
			}
			return(pedidosProgramados);
		}
		
		/**
		 * M�todo que se encargar� de retornar los clientes a los que les aplicar�a el c�digo promocional para su env�o seg�n
		 * los par�metros enviados para su ejecuci�n.
		 * @param idTienda
		 * @param fechaInicial
		 * @param fechaFinal
		 * @param cantidad
		 * @return
		 */
		public static ArrayList obtenerClientesCodPromoTienda(int idTienda, String fechaInicial, String fechaFinal, int cantidad)
		{
			ArrayList clientesCodPromo = new ArrayList();
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDContactLocal();
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "	SELECT idcliente, telefono, telefono_celular FROM cliente a WHERE a.idtienda = " + idTienda + " AND (SUBSTR(a.telefono, 1, 1) = '3' OR LENGTH(telefono_celular) > 0) AND  a.idcliente IN (SELECT b.idcliente FROM pedido b WHERE fechapedido >= '" + fechaInicial + "' AND fechapedido <= '" + fechaFinal + "') and a.idcliente not in(select idcliente from oferta_cliente) limit " + cantidad;
				ResultSet rs = stm.executeQuery(consulta);
				System.out.println(consulta);
				String[] resTemp = new String[9];
				while(rs.next()){
					resTemp = new String[3];
					resTemp[0] = rs.getString("idcliente");
					resTemp[1] = rs.getString("telefono");
					resTemp[2] = rs.getString("telefono_celular");
					if(resTemp[2] == null)
					{
						resTemp[2] = "";
					}
					clientesCodPromo.add(resTemp);
				}
				rs.close();
				stm.close();
				con1.close();
			}catch (Exception e){
				System.out.println("falle lanzando la consulta de cod promo para clientes");
				try
				{
					con1.close();
				}catch(Exception e1)
				{
					System.out.println("falle cerrando la conexion");
				}
			}
			return(clientesCodPromo);
		}
		
		public static ArrayList<ClienteCampana> obtenerClientesCampana(String consulta)
		{
			ArrayList<ClienteCampana> clientesCampana = new ArrayList();
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDContactLocal();
			ClienteCampana clienteCampana = new ClienteCampana(0,"", "", "", "", "");
			try
			{
				Statement stm = con1.createStatement();
				ResultSet rs = stm.executeQuery(consulta);
				String[] resTemp = new String[9];
				int idCliente;
				String nombres;
				String apellidos;
				String telefono;
				String telefonoCelular;
				String email;
				while(rs.next()){
					resTemp = new String[6];
					//idpersona
					idCliente = Integer.parseInt(rs.getString(1));
					//nombre
					nombres = rs.getString(2);
					//apellidos
					apellidos = rs.getString(3);
					//telefono
					telefono = rs.getString(4);
					//telefono_celular
					telefonoCelular = rs.getString(5);
					//correo
					email = rs.getString(6);
					clienteCampana = new ClienteCampana(idCliente, nombres, apellidos, telefono, telefonoCelular, email);
					clientesCampana.add(clienteCampana);
				}
				rs.close();
				stm.close();
				con1.close();
			}catch (Exception e){
				System.out.println("falle lanzando la consulta de cod promo para clientes " + e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
					System.out.println("falle cerrando la conexion");
				}
			}
			return(clientesCampana);
		}
		
		/**
		 * M�todo que retorna los domicilios que llevo un domiciliario determinado en un rango de fechas
		 * @param fechaInicial
		 * @param fechaFinal
		 * @param idDomiciliario
		 * @param BDRemota
		 * @return
		 */
		/**
		 * Cuantos domicilios llevo un domiciliario. Lo usa el correo semanal de
		 * personal temporal, que es con el que SE LES PAGA.
		 *
		 * DELEGA EN ConteoDomiciliosDAO, el unico sitio donde se decide que
		 * cuenta como un domicilio. Lo que hacia antes:
		 *
		 *     select count(*) from pedido
		 *      where fechainsercion between <hora ingreso> and <hora salida>
		 *        and iddomiciliario = ?
		 *
		 * y por que cambio, todo medido del 31-oct al 6-nov de 2026:
		 *
		 *   - Cortaba por fechainsercion DENTRO de la jornada, asi que un pedido
		 *     tomado diez minutos antes de que el marcara ingreso, y que el si
		 *     llevo, no se le pagaba. Ahora se cuenta por DIA.
		 *   - Si el pedido se reasigno, el que lo saco perdia el credito: 55
		 *     pedidos en la semana en las once tiendas, 17 solo en Itagui. Ahora
		 *     se le cuenta a los dos.
		 *   - Contaba los pedidos del usuario "Caja", que no es un domiciliario
		 *     (101 en Manrique en esa semana).
		 *
		 * OJO: los parametros siguen llegando con la hora pegada porque asi los
		 * manda ReporteSemEmplTemporalExcel, pero ConteoDomiciliosDAO las
		 * recorta. El conteo es POR DIA: a un domiciliario que entro dos veces
		 * el mismo dia no se le puede preguntar dos veces por ese dia o se
		 * cuenta doble.
		 */
		public static int obtenerPedidosEntregados(String fechaInicial, String fechaFinal, int idDomiciliario, String BDRemota)
		{
			return(ConteoDomiciliosDAO.contar(fechaInicial, fechaFinal, idDomiciliario, BDRemota));
		}
		

		public static ArrayList<ClienteFiel> obtenerClientesFielesPedido(int diasPedido, int cantidadPedidos)
		{
			Logger logger = Logger.getLogger("log_file");
			ArrayList<ClienteFiel> clientesFieles = new ArrayList<>();
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDContactLocal();
			Date fechaTemporal = new Date();
			DateFormat formatoFinal = new SimpleDateFormat("yyyy-MM-dd");
			Calendar calendar = Calendar.getInstance();
			calendar.setTime(fechaTemporal);
			calendar.add(Calendar.DAY_OF_YEAR, (-1* diasPedido));
			fechaTemporal = calendar.getTime();
			String fecha="";
			try
			{
				fecha = formatoFinal.format(fechaTemporal);
				
			}catch(Exception e){
				System.out.println("Problema transformando la fecha actual " + e.toString());
			}
			int idCliente;
			String nombreCliente;
			int numeroPedidos;
			String fechaMaxima;
			String fechaMinima;
			String telefono;
			String nombreTienda;
			int ofertas;
			int ofertasvigentes;
			String correo;
			ClienteFiel clienteInf = new ClienteFiel(0, "", 0, "", "", "", "",0,0,"");
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select b.idcliente, CONCAT(b.nombre ,'-',b.apellido,'-',b.nombrecompania) as nombre , b.telefono, c.nombre nombretienda, count(*) numeropedidos, max(a.fechapedido) fechamaxima, min(a.fechapedido) fechaminima,"
						+ "(select count(1) from oferta_cliente d where d.idcliente = b.idcliente ) as ofertas ," 
						+ "(select count(1) from oferta_cliente d where d.idcliente = b.idcliente and d.utilizada = 'N' ) as ofertasvigentes, b.email "
						+ " from pedido a, cliente b, tienda c where a.total_neto > 0 and a.idcliente = b.idcliente and b.idtienda = c.idtienda and fechapedido >= '" + fecha + "' " + 
						" group by b.idcliente, b.nombre, b.telefono, c.nombre, b.email " +
						 " having count(*) > " + cantidadPedidos;
				
				logger.info(consulta);
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					idCliente = rs.getInt("idcliente");
					nombreCliente = rs.getString("nombre");
					numeroPedidos = rs.getInt("numeropedidos");
					fechaMaxima = rs.getString("fechamaxima");
					fechaMinima = rs.getString("fechaminima");
					telefono = rs.getString("telefono");
					nombreTienda = rs.getString("nombretienda");
					ofertas = rs.getInt("ofertas");
					ofertasvigentes = rs.getInt("ofertasvigentes");
					correo = rs.getString("email");
					clienteInf = new ClienteFiel(idCliente, nombreCliente, numeroPedidos, fechaMaxima, fechaMinima, telefono, nombreTienda,ofertas, ofertasvigentes, correo);
					clientesFieles.add(clienteInf);
				}
				rs.close();
				stm.close();
				con1.close();
			}catch (Exception e){
				logger.info(e.toString());
				System.out.println("falle consultando tiendas");
				try
				{
					con1.close();
				}catch(Exception e1)
				{
					logger.info(e1.toString());
					System.out.println("falle consultando tiendas");
				}
			}
			return(clientesFieles);
			
		}
		
		
		public static ArrayList<ClienteFiel> obtenerClientesNoFieles(int diasNoPedido, int diasNoPedidoInferior)
		{
			Logger logger = Logger.getLogger("log_file");
			ArrayList<ClienteFiel> clientesFieles = new ArrayList<>();
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDContactLocal();
			Date fechaTemporal = new Date();
			DateFormat formatoFinal = new SimpleDateFormat("yyyy-MM-dd");
			Calendar calendar = Calendar.getInstance();
			Calendar calendar2 = Calendar.getInstance();
			calendar.setTime(fechaTemporal);
			calendar2.setTime(fechaTemporal);
			calendar.add(Calendar.DAY_OF_YEAR, (-1* diasNoPedido));
			calendar2.add(Calendar.DAY_OF_YEAR, (-1* diasNoPedidoInferior));
			fechaTemporal = calendar.getTime();
			String fecha="";
			String fechaInferior = "";
			try
			{
				fecha = formatoFinal.format(fechaTemporal);
				
			}catch(Exception e){
				System.out.println("Problema transformando la fecha final de la consulta " + e.toString());
			}
			fechaTemporal = calendar2.getTime();
			try
			{
				fechaInferior = formatoFinal.format(fechaTemporal);
				
			}catch(Exception e){
				System.out.println("Problema transformando la fecha Inferior de la consulta " + e.toString());
			}
			int idCliente;
			String nombreCliente;
			int numeroPedidos;
			String fechaMaxima;
			String fechaMinima;
			String telefono;
			String nombreTienda;
			int ofertas;
			int ofertasvigentes;
			String correo;
			ClienteFiel clienteInf = new ClienteFiel(0, "", 0, "", "", "", "",0,0,"");
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "select b.idcliente, CONCAT(b.nombre ,'-',b.apellido,'-',b.nombrecompania) as nombre , b.telefono, c.nombre nombretienda, count(*) numeropedidos, max(a.fechapedido) fechamaxima, min(a.fechapedido) fechaminima, "
						+ "(select count(1) from oferta_cliente d where d.idcliente = b.idcliente ) as ofertas ," 
						+ "(select count(1) from oferta_cliente d where d.idcliente = b.idcliente and d.utilizada = 'N' ) as ofertasvigentes, b.email "
						+ " from pedido a, cliente b, tienda c where a.idcliente = b.idcliente and b.idtienda = c.idtienda  and fechapedido > '" + fechaInferior + "' " +
						" group by b.idcliente, b.nombre, b.telefono, c.nombre, b.email " +
						 " having max(fechapedido) < '" + fecha +"' and max(fechapedido) > '" + fechaInferior + "'";
				
				logger.info(consulta);
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					idCliente = rs.getInt("idcliente");
					nombreCliente = rs.getString("nombre");
					numeroPedidos = rs.getInt("numeropedidos");
					fechaMaxima = rs.getString("fechamaxima");
					fechaMinima = rs.getString("fechaminima");
					telefono = rs.getString("telefono");
					nombreTienda = rs.getString("nombretienda");
					ofertas = rs.getInt("ofertas");
					ofertasvigentes = rs.getInt("ofertasvigentes");
					correo = rs.getString("email");
					clienteInf = new ClienteFiel(idCliente, nombreCliente, numeroPedidos, fechaMaxima, fechaMinima, telefono, nombreTienda,ofertas, ofertasvigentes,correo);
					clientesFieles.add(clienteInf);
				}
				rs.close();
				stm.close();
				con1.close();
			}catch (Exception e){
				logger.info(e.toString());
				System.out.println("falle consultando tiendas");
				try
				{
					con1.close();
				}catch(Exception e1)
				{
					logger.info(e1.toString());
					System.out.println("falle consultando tiendas");
				}
			}
			return(clientesFieles);
			
		}
		
		
		public static boolean actualizarPedidosPayu(String fechaInicial)
		{
			boolean respuesta = false;
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDContactLocal();
			try
			{
				Statement stm = con1.createStatement();
				String update = "UPDATE pedido SET tipopago = 'CARD' WHERE idpedido IN ( SELECT * from(SELECT a.idpedido FROM pedido a, pedido_forma_pago b  WHERE a.idpedido = b.idpedido AND b.idforma_pago = 6 AND a.fechapedido >= '" + fechaInicial +"')tbltemp);";
				stm.executeUpdate(update);
				respuesta = true;
				stm.close();
				con1.close();
			}catch (Exception e){
				System.out.println("Actualizaci�n de pagos con PAYU");
				try
				{
					con1.close();
				}catch(Exception e1)
				{
					System.out.println("falle cerrando la conexion");
				}
			}
			return(respuesta);
		}
		
		
		public static ArrayList<Pedido> ConsultarPedidosProgramados(String fechaPed)
		{
			ArrayList <Pedido> consultaPedidos = new ArrayList();
			int idtienda = 0;
			String consulta = "";
			consulta = "select a.idpedido, b.nombre, a.total_bruto, a.impuesto, a.total_neto, concat (c.nombre , '-' , c.apellido) nombrecliente, c.direccion, c.telefono, d.descripcion, a.fechapedido, c.idcliente, a.enviadopixel, a.numposheader, b.idtienda, b.url, a.stringpixel, a.fechainsercion, a.usuariopedido, e.nombre formapago, e.idforma_pago, a.tiempopedido, f.valorformapago, a.descuento, c.memcode, a.idtienda, a.hora_programado, a.fechapagovirtual, (SELECT GROUP_CONCAT(CONCAT('(',g.cantidad,'-',h.nombre,')') SEPARATOR ',') FROM detalle_pedido g, producto h WHERE g.idproducto = h.idproducto AND g.idpedido = a.idpedido AND h.tipo = 'PIZZA') AS detalle from pedido a, tienda b, cliente c, estado_pedido d, forma_pago e, pedido_forma_pago f where a.idtienda = b.idtienda and a.idcliente = c.idcliente and a.idestadopedido = d.idestadopedido and e.idforma_pago = f.idforma_pago and f.idpedido = a.idpedido and a.fechapedido = '" + fechaPed + "' and a.programado = 'S'";
			ConexionBaseDatos con = new ConexionBaseDatos();
			//Llamamos metodo de conexi�n asumiendo que corremos en el servidor de aplicaciones de manera local
			Connection con1 = con.obtenerConexionBDContactLocal();
			try
			{
				Statement stm = con1.createStatement();
				ResultSet rs = stm.executeQuery(consulta);
				int idpedido;
				String nombreTienda;
				double totalBruto;
				double impuesto;
				double totalNeto;
				String nombreCliente;
				String estadoPedido;
				String fechaPedido;
				int idcliente;
				int enviadopixel;
				int numposheader;
				String url;
				String stringpixel;
				String fechainsercion;
				String usuariopedido;
				String telefono;
				String direccion;
				String formapago;
				int idformapago;
				double tiempopedido;
				double valorFormaPago;
				double descuento;
				String motivoDescuento;
				int memcode;
				int idTienda;
				String horaProgramado;
				String fechaPagoVirtual;
				String detalle;
				while(rs.next())
				{
					idpedido = rs.getInt("idpedido");
					nombreTienda = rs.getString("nombre");
					totalBruto = rs.getDouble("total_bruto");
					impuesto = rs.getDouble("impuesto");
					totalNeto = rs.getDouble("total_neto");
					nombreCliente = rs.getString("nombrecliente");
					estadoPedido = rs.getString("descripcion");
					fechaPedido = rs.getString("fechapedido");
					idcliente = rs.getInt("idcliente");
					enviadopixel = rs.getInt("enviadopixel");
					numposheader = rs.getInt("numposheader");
					stringpixel = rs.getString("stringpixel");
					fechainsercion = rs.getString("fechainsercion");
					usuariopedido = rs.getString("usuariopedido");
					direccion = rs.getString("direccion");
					telefono = rs.getString("telefono");
					url = rs.getString("url");
					formapago = rs.getString("formapago");
					idformapago = rs.getInt("idforma_pago");
					tiempopedido = rs.getDouble("tiempopedido");
					valorFormaPago = rs.getDouble("valorformapago");
					descuento = rs.getDouble("descuento");
					motivoDescuento = "";
					memcode = rs.getInt("memcode");
					idTienda = rs.getInt("idtienda");
					horaProgramado = rs.getString("hora_programado");
					fechaPagoVirtual = rs.getString("fechapagovirtual");
					detalle = rs.getString("detalle");
					Pedido cadaPedido = new Pedido(idpedido,  nombreTienda,totalBruto, impuesto, totalNeto,
							estadoPedido, fechaPedido, nombreCliente, idcliente, enviadopixel,numposheader, null, stringpixel, fechainsercion, usuariopedido, direccion, telefono, formapago, idformapago, tiempopedido,valorFormaPago, descuento, motivoDescuento, memcode);
					cadaPedido.setIdtienda(idTienda);
					cadaPedido.setHoraProgramado(horaProgramado);
					cadaPedido.setFechaPagoVirtual(fechaPagoVirtual);
					cadaPedido.setDetalle(detalle);
					consultaPedidos.add(cadaPedido);
				}
				rs.close();
				stm.close();
				con1.close();

			}catch(Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				
			}
			return(consultaPedidos);
		}
		
		/**
		 * M�todo que retorna la cantidad de pedidos cumplidos dentro del rango de fechas usando log�stica.
		 * @param fechaAnterior
		 * @param fechaPosterior
		 * @param url
		 * @return
		 */
		public static double obtenerTotalPedidosNoCumplidos(String fechaAnterior, String fechaPosterior , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double noCumplidos = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT COUNT(*) FROM (SELECT  round(TIME_TO_SEC(TIMEDIFF((SELECT b.fechacambio FROM cambios_estado_pedido b WHERE b.idpedidotienda = a.idpedidotienda AND b.idestadoposterior = 8 ORDER BY idcambioestado DESC LIMIT 1), a.fechainsercion))/60) as tiempo_real, a.tiempopedido AS tiempo_dado FROM pedido a, usuario c WHERE a.iddomiciliario = c.id and a.fechapedido >= '"+ fechaAnterior +"' AND a.fechapedido <= '" + fechaPosterior +"' AND a.idtipopedido = 1 AND a.logistica = 1 AND  a.tiempopedido != 0 AND a.programado = 'N' AND a.estacion NOT LIKE 'DIDI%') AS notiempo WHERE tiempo_real > (tiempo_dado+5)"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					noCumplidos = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(noCumplidos);
		}
		
		/**
		 * M�todo que retorna la cantidad de pedidos no cumplidos dentro del rango de fechas usando log�stica.
		 * @param fechaAnterior
		 * @param fechaPosterior
		 * @param url
		 * @return
		 */
		public static double obtenerTotalPedidosCumplidos(String fechaAnterior, String fechaPosterior , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double cumplidos = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT COUNT(*) FROM (SELECT  round(TIME_TO_SEC(TIMEDIFF((SELECT b.fechacambio FROM cambios_estado_pedido b WHERE b.idpedidotienda = a.idpedidotienda AND b.idestadoposterior = 8 ORDER BY idcambioestado DESC LIMIT 1), a.fechainsercion))/60) as tiempo_real, a.tiempopedido AS tiempo_dado FROM pedido a, usuario c WHERE a.iddomiciliario = c.id and a.fechapedido >= '"+ fechaAnterior +"' AND a.fechapedido <= '" + fechaPosterior +"' AND a.idtipopedido = 1 AND a.logistica = 1 AND  a.tiempopedido != 0 AND a.programado = 'N' AND a.estacion NOT LIKE 'DIDI%') AS notiempo WHERE tiempo_real <= (tiempo_dado+5)"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					cumplidos = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(cumplidos);
		}
		
		public static double obtenerTotalesPromoDeditosLocos(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			double total = 0;
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT count(*) FROM pedido a, detalle_pedido b WHERE a.idpedidotienda = b.idpedidotienda AND a.fechapedido = '"+ fecha +"' AND b.idproducto IN (480,481,482)"; 
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					total = rs.getDouble(1);
					break;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return(0);
			}
			return(total);
		}
		
		
		/**
		 * M�todo que retorna el valor del descuento asumido por las plataformas.
		 * @param fechaInicial
		 * @param fechaFinal
		 * @param idTienda
		 * @return
		 */
		public static double obtenerTotalDescuentosReembolsables(String fechaInicial, String fechaFinal, int idTienda)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDContactLocal();
			double totalDescuento = 0;
			
			try
			{
				Statement stm = con1.createStatement();
				//En esta consulta incluimos los pedidos anulados como se puede ver no tiene la condici�n idmotivoanulacion IS NULL
				String consulta = "SELECT SUM(b.descuento_plataforma) FROM pedido a, marcacion_pedido b WHERE a.idpedido = b.idpedido AND a.fechapedido>= '" + fechaInicial + "' AND a.fechapedido <= '" + fechaFinal + "' AND idtienda =" + idTienda;
				System.out.println(consulta);
				ResultSet rs = stm.executeQuery(consulta);
				while(rs.next()){
					totalDescuento = rs.getDouble(1);
				}
				rs.close();
				stm.close();
				con1.close();
			}catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
			}
			return(totalDescuento);
			
		}
		
		public static ArrayList<PedidoFactElectronica> obtenerPedidosValidarFactElectronica( String fechaAnterior, String fechaPosterior, String hostBD) {
			 
			Logger logger = Logger.getLogger("log_file");
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con2 = con.obtenerConexionBDTiendaRemota(hostBD);
			ArrayList<PedidoFactElectronica> pedidos = new ArrayList();
			boolean esPlataforma = false;
			try {
				 Statement stm = con2.createStatement();
				 String consulta = "SELECT a.idpedidotienda, b.cuerpo_solicitud, b.idlog  FROM pedido a, log_facturacion_electronica b WHERE a.idpedidotienda = b.idpedidotienda and a.fechapedido >= '" + fechaAnterior + "' AND a.fechapedido <= '" + fechaPosterior + "' AND !(a.estacion LIKE '%DIDI%' OR a.estacion LIKE '%RAPPI%') AND (a.factura_generada IS NULL OR a.factura_generada = 0)";
				 ResultSet rs = stm.executeQuery(consulta);
				 int idPedido = 0;
				 String cuerpoJSON;
				 int idLog = 0;
				 while(rs.next()) {
					idPedido = rs.getInt(1);
					cuerpoJSON = rs.getString(2);
					idLog = rs.getInt(3);
					try
					{
						Gson gson = new Gson();
		                Type type = new TypeToken<Map<String, Object>>() {}.getType();
		                Map<String, Object> map = gson.fromJson(cuerpoJSON, type);
		                String documentNumber = (String) map.get("document_number");
		                String prefix = (String) map.get("prefix");
		                pedidos.add(new PedidoFactElectronica(idPedido, prefix, documentNumber, idLog));
					}catch(Exception e)
					{
						System.out.println(e.toString());
					}
					
				}
				rs.close();
				stm.close();
				con2.close();
			} catch ( Exception e) {
				logger.error((Object) e.toString());
				try {
					con2.close();
				} catch ( Exception ex) {
				}
			}
			return pedidos;
		}
		
		
		public static boolean ActualizarPedidoFacturado( int idPedido, boolean factura_generada, String hostBD) {
			 Logger logger = Logger.getLogger("log_file");
			 ConexionBaseDatos con = new ConexionBaseDatos();
			 Connection con2 = con.obtenerConexionBDTiendaRemota(hostBD);
			try {
				 Statement stm = con2.createStatement();
				 String update = "update pedido set factura_generada =" + factura_generada + " where idpedidotienda= " + idPedido;
				stm.executeUpdate(update);
				stm.close();
				con2.close();
			} catch ( Exception e) {
				logger.error((Object) e.toString());
				System.out.println(e.toString());
				try {
					con2.close();
				} catch ( Exception ex) {
				}
				return false;
			}
			return true;
		}
		
		/**
		 * Método que retorna los pedidos que están pendientes de generación de factura electrónica
		 * @param fechaAnterior
		 * @param fechaPosterior
		 * @param hostBD
		 * @return
		 */
		public static int obtenerPedidosPendientesFacturar(String hostBD) {
			 
			Logger logger = Logger.getLogger("log_file");
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con2 = con.obtenerConexionBDTiendaRemota(hostBD);
			int cantidad = 0;

			try {
				 Statement stm = con2.createStatement();
				 String consulta = "SELECT COUNT(*) FROM cola_factura_electronica";
				 ResultSet rs = stm.executeQuery(consulta);
				 while(rs.next()) {
					try
					{
						cantidad = rs.getInt(1);
					}catch(Exception e)
					{
						cantidad = 0;
						System.out.println(e.toString());
					}
					break;
					
				}
				rs.close();
				stm.close();
				con2.close();
			} catch ( Exception e) {
				System.out.println(e.toString());
				cantidad = 0;
				logger.error((Object) e.toString());
				try {
					con2.close();
				} catch ( Exception ex) {
				}
			}
			return cantidad;
		}
		
		/**
		 * Método que retornará los pedidos a los cuales hay que hacer seguimiento para verificar si están en el plan de fidelización
		 * @param fecha
		 * @param url
		 * @return
		 */
		public static ArrayList<PedidoPlanFidelizacion> obtenerPedidosValidarFidelizacion(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			ArrayList<PedidoPlanFidelizacion> pedidos = new ArrayList();
			PedidoPlanFidelizacion pedidoTemp = new PedidoPlanFidelizacion();
			try
			{
				Statement stm = con1.createStatement();
				String consulta = "SELECT a.idtienda, a.idpedidotienda, a.fechapedido, b.email, a.total_neto, concat(b.nombre,' ', b.apellido) as nombres, a.fechainsercion, a.usuariopedido  FROM pedido a, cliente b where a.idcliente = b.idcliente and a.fechapedido = '" + fecha + "' AND b.email != '' and b.email != 'integration@rappi.com' and b.email != 'NO TIENE' and b.email IS NOT NULL"; 
				ResultSet rs = stm.executeQuery(consulta);
				String correo = "";
				int idTienda = 0;
				int idPedidoTienda = 0;
				double valorNeto = 0;
				String nombres;
				String fechaInsercion;
				String usuarioPedido;
				while(rs.next()){
					correo = rs.getString("email");
					idTienda = rs.getInt("idtienda");
					idPedidoTienda = rs.getInt("idpedidotienda");
					valorNeto = rs.getDouble("total_neto");
					nombres= rs.getString("nombres");
					fechaInsercion = rs.getString("fechainsercion");
					usuarioPedido = rs.getString("usuariopedido");
					pedidoTemp = new PedidoPlanFidelizacion(fecha,correo,idTienda, idPedidoTienda, valorNeto,nombres,fechaInsercion,usuarioPedido);
					pedidos.add(pedidoTemp);
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println(e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
			}
			return(pedidos);
		}
		
		
		/**
		 * Método que retorna las novedades de DIDI de una fecha determinada
		 * @param fecha
		 * @param url
		 * @return
		 */
		/**
		 * Las novedades de plataforma del dia en una tienda.
		 *
		 * OJO: antes esto filtraba solo 'SE QUEDO EN ESTADO ESPERA' y dejaba por fuera
		 * 'SIN ENTREGAR POR DOMICILIARIO', que el POS guarda desde siempre y resulta ser la
		 * MAS frecuente (15 contra 7 en Manrique Piloto, 14 dias de noviembre de 2026). O sea
		 * que el informe estaba ciego a mas de la mitad de los casos. Ahora trae las dos.
		 */
		public static ArrayList<NovedadDidi> obtenerNovedadesDidi(String fecha , String url)
		{
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDTiendaRemota(url);
			// NULL y lista vacia NO son lo mismo: null es "la tienda no contesto" y el informe
			// tiene que decirlo. Antes una tienda apagada se veia igual que una sin novedades.
			if (con1 == null) {
				return null;
			}
			ArrayList<NovedadDidi> novedades = new ArrayList<NovedadDidi>();
			try
			{
				// UNA fila por pedido: un pedido puede tener las dos novedades, y listarlo dos
				// veces inflaba los totales y sumaba dos veces la misma plata.
				String consulta = "SELECT a.idpedidotienda, "
						+ " GROUP_CONCAT(DISTINCT a.novedad ORDER BY a.novedad SEPARATOR '|') AS novedad, "
						+ " IFNULL((SELECT SUM(b.valortotal) FROM detalle_pedido b WHERE b.idpedidotienda = a.idpedidotienda AND b.idmotivoanulacion IS NOT NULL),0) AS anulacion, "
						+ " IFNULL((SELECT SUM(d.descuentopesos) FROM pedido_descuento d WHERE d.idpedido = a.idpedidotienda),0) AS descuento, "
						+ " z.total_neto AS total_pedido, IFNULL(e.descripcion,'') AS estado_tienda, "
						+ " IFNULL(z.idmotivoanulacion,0) AS motivo_anulacion "
						+ " FROM pedido_novedad_plataforma a "
						+ " INNER JOIN pedido z ON z.idpedidotienda = a.idpedidotienda "
						+ " LEFT JOIN estado e ON e.idestado = z.idestado "
						+ " WHERE a.novedad IN ('PEDIDO DE PLATAFORMA SE QUEDO EN ESTADO ESPERA','PEDIDO DE PLATAFORMA SIN ENTREGAR POR DOMICILIARIO') "
						+ " AND z.fechapedido = ? "
						+ " GROUP BY a.idpedidotienda, z.total_neto, e.descripcion, z.idmotivoanulacion "
						+ " ORDER BY a.idpedidotienda";
				PreparedStatement pst = con1.prepareStatement(consulta);
				pst.setString(1, fecha);
				ResultSet rs = pst.executeQuery();
				while(rs.next()){
					NovedadDidi novedadTemp = new NovedadDidi(rs.getInt("idpedidotienda"), rs.getString("novedad"),
							rs.getDouble("anulacion"), rs.getDouble("descuento"), rs.getDouble("total_pedido"));
					novedadTemp.setEstadoTienda(rs.getString("estado_tienda"));
					novedadTemp.setAnuladoEnTienda(rs.getInt("motivo_anulacion") > 0 || rs.getDouble("total_pedido") <= 0);
					novedades.add(novedadTemp);
				}
				rs.close();
				pst.close();
				con1.close();
			}
			catch (Exception e){
				System.out.println("Error leyendo novedades en " + url + ": " + e.toString());
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
				return null;
			}
			return(novedades);
		}
		
		
		/**
		 * Pedidos que están anulados en una fecha determinada en una tienda
		 * @param fecha
		 * @param hostBD
		 * @return
		 */
		public static ArrayList<PedidoAnulado> obtenerPedidoAnulado( String fecha, String hostBD) {
			 Logger logger = Logger.getLogger("log_file");
			 ConexionBaseDatos con = new ConexionBaseDatos();
			 Connection con2 = con.obtenerConexionBDTiendaRemota(hostBD);
			 ArrayList <PedidoAnulado> pedidos = new ArrayList();
			 PedidoAnulado pedTemp;
			 int idPedidoTienda, idTienda;
			try {
				 Statement stm = con2.createStatement();
				 String select  = "SELECT a.idpedidotienda, a.idtienda FROM pedido a , detalle_pedido b WHERE a.idpedidotienda = b.idpedidotienda AND a.fechapedido >= '" + fecha +"' AND b.idmotivoanulacion IS NOT NULL AND a.total_neto = 0 GROUP by a.idpedidotienda, a.idtienda";
				ResultSet rs = stm.executeQuery(select);
				while(rs.next())
				{
					idPedidoTienda = rs.getInt("idpedidotienda");
					idTienda = rs.getInt("idtienda");
					pedTemp = new PedidoAnulado(idPedidoTienda, idTienda);
					pedidos.add(pedTemp);
				}
				rs.close();
				stm.close();
				con2.close();
			} catch ( Exception e) {
				logger.error((Object) e.toString());
				System.out.println(e.toString());
				try {
					con2.close();
				} catch ( Exception ex) {
				}
			}
			return (pedidos);
		}
		
		
		/**
		 * Método construido para captar la información de las tiendas la cual se insertará de manera centralizada
		 * @param fecha
		 * @param hostBD
		 * @return
		 */
		public static ArrayList<PedidoAll> recuperarPedidosPorFecha(String fecha, String hostBD) {
	        ArrayList<PedidoAll> lista = new ArrayList<>();
	        String sql = "SELECT * FROM pedido WHERE fechapedido = ?";
	        ConexionSer.ConexionBaseDatos con = new ConexionSer.ConexionBaseDatos();
	        
	        try (Connection conn = con.obtenerConexionBDTiendaRemota(hostBD);
	             PreparedStatement ps = conn.prepareStatement(sql)) {
	            
	            ps.setString(1, fecha);
	            
	            try (ResultSet rs = ps.executeQuery()) {
	                while (rs.next()) {
	                    PedidoAll p = new PedidoAll();
	                    p.setIdPedidoTienda(rs.getInt("idpedidotienda"));
	                    p.setIdTienda(rs.getInt("idtienda"));
	                    p.setTotalBruto(rs.getDouble("total_bruto"));
	                    p.setTotalImpuesto(rs.getDouble("impuesto"));
	                    p.setTotalNeto(rs.getDouble("total_neto"));
	                    p.setIdCliente(rs.getInt("idcliente"));
	                    p.setFechaPedido(rs.getDate("fechapedido"));
	                    p.setIdPedidoContact(rs.getInt("idpedidocontact"));
	                    p.setFechaInsercion(rs.getTimestamp("fechainsercion"));
	                    p.setUsuarioPedido(rs.getString("usuariopedido"));
	                    p.setTiempoPedido(rs.getInt("tiempopedido"));
	                    p.setIdTipoPedido(rs.getInt("idtipopedido"));
	                    p.setIdEstado(rs.getInt("idestado"));
	                    p.setIdMotivoAnulacion(rs.getObject("idmotivoanulacion") != null ? rs.getInt("idmotivoanulacion") : null);
	                    p.setUsuarioAutAnulacion(rs.getString("usuario_aut_anulacion"));
	                    p.setObsAnulacion(rs.getString("obs_anulacion"));
	                    p.setIdDomiciliario(rs.getObject("iddomiciliario") != null ? rs.getInt("iddomiciliario") : null);
	                    p.setObsDomiciliario(rs.getString("obs_domiciliario"));
	                    p.setEstacion(rs.getString("estacion"));
	                    p.setIdPedidoAlt(rs.getString("idpedidoalt"));
	                    p.setImpreso(rs.getBytes("impreso"));
	                    p.setObservacion(rs.getString("observacion"));
	                    p.setObsClienteGenerico(rs.getString("obs_cliente_generico"));
	                    p.setLogistica(rs.getBytes("logistica"));
	                    p.setProgramado(rs.getString("programado"));
	                    p.setHoraProgramado(rs.getString("hora_programado"));
	                    p.setIdEmpleado(rs.getObject("idempleado") != null ? rs.getInt("idempleado") : null);
	                    p.setNombreEmpleado(rs.getString("nombreempleado"));
	                    p.setFacturaGenerada(rs.getBoolean("factura_generada"));
	                    p.setEncuesta(rs.getString("encuesta"));
	                    p.setNumeroPulsador(rs.getInt("numero_pulsador"));
	                    
	                    lista.add(p);
	                }
	            }
	            conn.close();
	        } catch (SQLException e) {
	            System.err.println("Error en PedidoDAO: " + e.getMessage());
	        }
	        return lista;
	    }

		/**
		 * Método que se encargará de la inserción de manera centralizada en el datamart de la información de la tabla pedido
		 * @param pedidos
		 * @param connCentral
		 */
		public static void insertarLotePedidos(ArrayList<PedidoAll> pedidos) {
	        String sql = "INSERT INTO pedido (idpedidotienda, idtienda, total_bruto, impuesto, total_neto, " +
	                     "idcliente, fechapedido, idpedidocontact, fechainsercion, usuariopedido, tiempopedido, " +
	                     "idtipopedido, idestado, idmotivoanulacion, usuario_aut_anulacion, obs_anulacion, " +
	                     "iddomiciliario, obs_domiciliario, estacion, idpedidoalt, impreso, observacion, " +
	                     "obs_cliente_generico, logistica, programado, hora_programado, idempleado, " +
	                     "nombreempleado, factura_generada, encuesta, numero_pulsador) " +
	                     "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

	        ConexionSer.ConexionBaseDatos con = new ConexionSer.ConexionBaseDatos();
	        Connection conn = con.obtenerConexionBDDatamartLocal();
	        try (PreparedStatement ps = conn.prepareStatement(sql)) {
	        	conn.setAutoCommit(false); // Iniciamos transacción manual

	            for (PedidoAll p : pedidos) {
	                ps.setInt(1, p.getIdPedidoTienda());
	                ps.setInt(2, p.getIdTienda());
	                ps.setDouble(3, p.getTotalBruto());
	                ps.setDouble(4, p.getTotalImpuesto());
	                ps.setDouble(5, p.getTotalNeto());
	                ps.setInt(6, p.getIdCliente());
	                ps.setDate(7, p.getFechaPedido());
	                ps.setInt(8, p.getIdPedidoContact());
	                ps.setTimestamp(9, p.getFechaInsercion());
	                ps.setString(10, p.getUsuarioPedido());
	                ps.setInt(11, p.getTiempoPedido());
	                ps.setInt(12, p.getIdTipoPedido());
	                ps.setInt(13, p.getIdEstado());
	                
	                // Manejo de nulos (usando setObject para valores opcionales)
	                if (p.getIdMotivoAnulacion() != null) ps.setInt(14, p.getIdMotivoAnulacion()); else ps.setNull(14, Types.INTEGER);
	                
	                ps.setString(15, p.getUsuarioAutAnulacion());
	                ps.setString(16, p.getObsAnulacion());
	                
	                if (p.getIdDomiciliario() != null) ps.setInt(17, p.getIdDomiciliario()); else ps.setNull(17, Types.INTEGER);
	                
	                ps.setString(18, p.getObsDomiciliario());
	                ps.setString(19, p.getEstacion());
	                ps.setString(20, p.getIdPedidoAlt());
	                ps.setBytes(21, p.getImpreso());
	                ps.setString(22, p.getObservacion());
	                ps.setString(23, p.getObsClienteGenerico());
	                ps.setBytes(24, p.getLogistica());
	                ps.setString(25, p.getProgramado());
	                ps.setString(26, p.getHoraProgramado());
	                
	                if (p.getIdEmpleado() != null) ps.setInt(27, p.getIdEmpleado()); else ps.setNull(27, Types.INTEGER);
	                
	                ps.setString(28, p.getNombreEmpleado());
	                ps.setBoolean(29, p.getFacturaGenerada());
	                ps.setString(30, p.getEncuesta());
	                ps.setInt(31, p.getNumeroPulsador());

	                ps.addBatch(); // Acumulamos en buffer
	            }

	            ps.executeBatch(); // Ejecutamos todos los insert de una vez
	            conn.commit(); // Confirmamos los cambios en BD
	            conn.close();
	            
	        } catch (SQLException e) {
	            try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
	            System.err.println("Error en Batch Insert: " + e.getMessage());
	        } finally {
	            try { conn.setAutoCommit(true); } catch (SQLException e) { e.printStackTrace(); }
	        }
	    }
		
		
		public static boolean existePedidosFecha(String fecha, int idTienda)
		{
			
			ConexionBaseDatos con = new ConexionBaseDatos();
			Connection con1 = con.obtenerConexionBDDatamartLocal();
			boolean resultado = false;
			try
			{
				Statement stm = con1.createStatement();
				String select = "select * from pedido where fechapedido = '" + fecha +"' and idtienda = " + idTienda ;
				ResultSet rs = stm.executeQuery(select);
				resultado = false;
				while(rs.next())
				{
					resultado = true;
				}
				rs.close();
				stm.close();
				con1.close();
			}
			catch (Exception e){
				resultado = false;
				try
				{
					con1.close();
				}catch(Exception e1)
				{
				}
			}
			return(resultado);
		}
			

	/**
	 * Le pega a cada novedad de que plataforma es, su numero de orden, que eventos nos mando
	 * la plataforma y si algun cambio no alcanzo a llegarle a la tienda.
	 *
	 * POR QUE: la novedad la escribe el POS en la tienda y solo dice "a este pedido hubo que
	 * avanzarlo a mano". El por que vive en el central. Sin este cruce no hay forma de
	 * distinguir un aviso que no llego de un pedido que la plataforma tiene cancelado, que es
	 * toda la gracia del informe.
	 *
	 * DE DONDE SALE EL NUMERO DE ORDEN, Y POR QUE CAMBIO
	 *
	 * Antes se sacaba de didi_estado_pendiente, y eso tenia dos problemas. Uno: esa tabla es
	 * SOLO de DiDi, asi que las novedades de Rappi -que son como el 20% y el POS las guarda
	 * igual, porque la estacion 'DOMI-Plat' cubre las dos plataformas- quedaban sin consultar.
	 * Dos: alli solo hay fila si la plataforma nos mando un cambio de estado, asi que un
	 * pedido del que DiDi nunca aviso tampoco aparecia.
	 *
	 * Ahora sale de `pedido` del central, que tiene `idordencomercio` y `origen` para las dos
	 * plataformas. didi_estado_pendiente se sigue consultando, pero solo para lo que de verdad
	 * es suyo: que eventos llegaron y si pudimos avisarle a la tienda.
	 *
	 * OJO con el cruce: `numposheader` NO es unico entre tiendas -el mismo numero existe en
	 * varias-, asi que SIEMPRE se filtra tambien por idtienda. Sin eso se mezclan pedidos de
	 * tiendas distintas.
	 */
	public static String completarTrazabilidadDidi(ArrayList<NovedadDidi> novedades, int idTienda, String fecha)
	{
		if (novedades == null || novedades.isEmpty()) {
			return "";
		}
		StringBuilder ids = new StringBuilder();
		for (int i = 0; i < novedades.size(); i++) {
			if (ids.length() > 0) {
				ids.append(",");
			}
			ids.append(novedades.get(i).getIdPedidoTienda());
		}
		ConexionBaseDatos con = new ConexionBaseDatos();
		// OJO: tiene que ser la conexion LOCAL. obtenerConexionBDContact() apunta a una IP
		// vieja (192.168.0.25) que no responde, y con eso TODAS las novedades salian "sin
		// identificar" y nunca se llegaba a preguntarle a DiDi ni a Rappi.
		Connection con1 = con.obtenerConexionBDContactLocal();
		try
		{
			// 1. De que plataforma es y cual es su numero de orden alla.
			String consultaPedido = "SELECT numposheader, MAX(idordencomercio) idorden, MAX(origen) origen "
					+ " FROM pedido WHERE idtienda = " + idTienda
					+ " AND numposheader IN (" + ids.toString() + ")"
					// Con la fecha para no cruzar con un numero igual de otra epoca.
					+ " AND fechapedido BETWEEN DATE_SUB('" + fecha + "', INTERVAL 1 DAY) AND DATE_ADD('" + fecha + "', INTERVAL 1 DAY)"
					+ " GROUP BY numposheader";
			Statement stmPedido = con1.createStatement();
			ResultSet rsPedido = stmPedido.executeQuery(consultaPedido);
			java.util.HashMap<Integer, String[]> datosPedido = new java.util.HashMap<Integer, String[]>();
			while (rsPedido.next()) {
				datosPedido.put(Integer.valueOf(rsPedido.getInt("numposheader")),
						new String[] { rsPedido.getString("idorden"), rsPedido.getString("origen") });
			}
			rsPedido.close();
			stmPedido.close();

			// 2. Que eventos nos mando DiDi y si le llegaron a la tienda. Esto es solo de DiDi.
			String consultaEventos = "SELECT numposheader, "
					+ " GROUP_CONCAT(DISTINCT delivery_status ORDER BY delivery_status) eventos, "
					+ " MAX(CASE WHEN entregado = 0 THEN 1 ELSE 0 END) fallo "
					+ " FROM didi_estado_pendiente WHERE idtienda = " + idTienda
					+ " AND numposheader IN (" + ids.toString() + ") GROUP BY numposheader";
			Statement stmEventos = con1.createStatement();
			ResultSet rsEventos = stmEventos.executeQuery(consultaEventos);
			java.util.HashMap<Integer, String[]> datosEventos = new java.util.HashMap<Integer, String[]>();
			while (rsEventos.next()) {
				datosEventos.put(Integer.valueOf(rsEventos.getInt("numposheader")),
						new String[] { rsEventos.getString("eventos"), String.valueOf(rsEventos.getInt("fallo")) });
			}
			rsEventos.close();
			stmEventos.close();
			con1.close();

			for (int i = 0; i < novedades.size(); i++) {
				NovedadDidi nov = novedades.get(i);
				Integer llave = Integer.valueOf(nov.getIdPedidoTienda());

				String[] ped = datosPedido.get(llave);
				if (ped != null) {
					// idordencomercio vale 0 cuando no hay orden de plataforma.
					nov.setIdOrdenComercio(ped[0] == null || "0".equals(ped[0]) ? "" : ped[0]);
					nov.setPlataforma(ped[1] == null ? "" : ped[1].trim());
				}

				String[] eve = datosEventos.get(llave);
				if (eve == null) {
					//Que no haya fila es informacion, no un vacio: quiere decir que la
					//plataforma nunca nos mando un cambio de estado para ese pedido. En Rappi
					//es lo normal, porque esa tabla no es suya.
					nov.setEventosRecibidos("ninguno");
				} else {
					nov.setEventosRecibidos(eve[0] == null ? "ninguno" : eve[0]);
					nov.setFalloEnvioATienda("1".equals(eve[1]));
				}
			}
		}
		catch (Exception e){
			System.out.println("Error-completarTrazabilidadDidi: " + e.toString());
			try { con1.close(); } catch (Exception ex) {}
			// Se devuelve el error para que el correo lo diga, en vez de callarlo.
			return e.toString();
		}
		return "";
	}
}
