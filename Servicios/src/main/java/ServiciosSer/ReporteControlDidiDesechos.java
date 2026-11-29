package ServiciosSer;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;

import CapaDAOSer.GeneralDAO;
import CapaDAOSer.ParametrosDAO;
import CapaDAOSer.PedidoDAO;
import CapaDAOSer.TiendaDAO;
import ModeloSer.Correo;
import ModeloSer.CorreoElectronico;
import ModeloSer.NovedadDidi;
import capaControladorINV.InventarioCtrl;
import capaDAOINV.DesechoTiendaDAO;
import capaControladorCC.DidiEntregaTiendaCtrl;
import capaControladorCC.RappiConsultaOrdenCtrl;
import capaModeloCC.EstadoOrdenPlataforma;
import capaModeloCC.Tienda;
import capaModeloINV.DesechoTienda;
import utilidadesSer.ControladorEnvioCorreo;

public class ReporteControlDidiDesechos {
	
	public static void main( String[] args )
	{

		// 1. Recuperamos la fecha actual del sistema con la fecha apertura
		String fechaActual = "";
		//Creamos el objeto calendario
		Calendar calendarioActual = Calendar.getInstance();
		SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
		SimpleDateFormat dateFormatHora = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		//Formato para mostrar las cantidades
		DecimalFormat formatea = new DecimalFormat("###,###");
		//Obtenemos la fecha Actual
		try
		{
			//OJO
			fechaActual = dateFormat.format(calendarioActual.getTime());
			//fechaActual = "2025-10-30";
		}catch(Exception exc)
		{
			System.out.println(exc.toString());
		}
		
		// 2. Recuperamos las tiendas de manera tendremos el listado para consultar la informaci�n de cada una.
		//Comenzamos por obtener todas las tiendas y realizar un recorrido de cada una
		ArrayList<Tienda> tiendas = capaDAOCC.TiendaDAO.obtenerTiendas();
		//Variables para la labor de cada tienda
		Tienda tiendaTemp;
		
		//3. Comenzamos el procesamiento para generar el HTML que se enviar� el correo recorriendo cada tienda y generando una tabla 
		// con la informaci�n de los desechos
		String respuesta = "";
		Double valorDesechoTienda;
		for(int j = 0; j < tiendas.size(); j++)
		{
			tiendaTemp = tiendas.get(j);
			respuesta = respuesta + "<table border='2'> <tr> <td colspan='10'> REPORTE DESECHOS " + tiendaTemp.getNombreTienda()+ "</td></tr>";
			respuesta = respuesta + "<tr>"
					+  "<th width='50' ><strong>Id Desecho</strong></td>"
					+  "<th width='70'><strong>Numero Desecho</strong></td>"
					+  "<th width='80'><strong>Fecha</strong></td>"
					+  "<th width='200'><strong>Descripci�n</strong></td>"
					+  "<th width='200'><strong>Motivo</strong></td>"
					+  "<th width='130'><strong>Desecho</strong></td>"
					+  "<th width='50'><strong>Gramos</strong></td>"
					+  "<th width='50'><strong>Cantidad</strong></td>"
					+  "<th width='80'><strong>Costo</strong></td>"
					+  "<th width='80'><strong>Usuario</strong></td>"
					+  "</tr>";
			InventarioCtrl invCtrl = new InventarioCtrl();
			ArrayList<DesechoTienda> desechos = invCtrl.obtenerDesechosTiendaFechas(fechaActual, fechaActual, tiendaTemp.getIdTienda());
			valorDesechoTienda = 0.0;
			DesechoTienda desTiendaTemp;
			for(int k = 0; k < desechos.size(); k++)
			{
				desTiendaTemp = desechos.get(k);
				if(desTiendaTemp.getGramos() > 0 && desTiendaTemp.getCantidad() == 0)
				{
					valorDesechoTienda = valorDesechoTienda + (desTiendaTemp.getGramos()* desTiendaTemp.getCosto());
					respuesta = respuesta + "<tr><td width='50'>" + desTiendaTemp.getIdDesechoTienda() +  "</td><td width='70'>" + desTiendaTemp.getNumeroDesecho()+ "</td><td width='80'>" + desTiendaTemp.getFecha() + "</td><td width='200'>" + desTiendaTemp.getDescripcion() + "</td><td width='200'>" + desTiendaTemp.getMotivo() + "</td><td width='130'>" + desTiendaTemp.getDescripcionDesecho() + "</td><td width='50'>" + formatea.format(desTiendaTemp.getGramos()) + "</td><td width='50'>" + " " + "</td><td width='80'>" + formatea.format((desTiendaTemp.getGramos()* desTiendaTemp.getCosto())) + "</td><td width='80'>" + desTiendaTemp.getUsuario() + "</td></tr>";
					
				}else
				{
					valorDesechoTienda = valorDesechoTienda + (desTiendaTemp.getCosto()*desTiendaTemp.getCantidad());
					respuesta = respuesta + "<tr><td width='50'>" + desTiendaTemp.getIdDesechoTienda() +  "</td><td width='70'>" + desTiendaTemp.getNumeroDesecho()+ "</td><td width='50'>" + desTiendaTemp.getFecha() + "</td><td width='200'>" + desTiendaTemp.getDescripcion() + "</td><td width='200'>" + desTiendaTemp.getMotivo() + "</td><td width='130'>" + desTiendaTemp.getDescripcionDesecho() + "</td><td width='50'>" + " " + "</td><td width='50'>" + desTiendaTemp.getCantidad() + "</td><td width='80'>" + formatea.format((desTiendaTemp.getCosto()*desTiendaTemp.getCantidad())) + "</td><td width='80'>" + desTiendaTemp.getUsuario() + "</td></tr>";
					
				}
			}
			respuesta = respuesta + "<tr><td width='600' COLSPAN='5'>TOTAL TIENDA </td><td width='390' COLSPAN='5'>" + formatea.format(valorDesechoTienda) + " </td></tr></table> <br/>";
			
		}

		// ---------------------------------------------------------------------------------
		// NOVEDADES DE PLATAFORMA: que pedidos hubo que avanzar a mano, y por que
		// ---------------------------------------------------------------------------------
		//
		// QUE CAMBIO Y POR QUE
		//
		// Antes esta seccion listaba el id del pedido y el texto de la novedad, nada mas. Con
		// eso no se podia saber lo unico que importa: si el avance manual solo tapo un aviso
		// que la plataforma nunca mando (benigno) o si la tienda cerro como entregado un
		// pedido que la plataforma tiene CANCELADO (plata por conciliar).
		//
		// Medido en Manrique Piloto del 15 al 28 de noviembre de 2026: de 16 pedidos avanzados
		// a mano, 5 estaban entregados en DiDi y 11 estaban cancelados, los once como
		// "Entregado" con valor completo en la tienda. Son casos opuestos y antes se veian
		// iguales.
		//
		// Ahora, por cada novedad, se cruza contra didi_estado_pendiente (que eventos nos
		// mando la plataforma y si alcanzamos a avisarle a la tienda) y se le PREGUNTA A DIDI
		// como quedo la orden. La consulta es de solo lectura y no cambia nada alla.
		//
		// El correo ya no sale todos los dias: solo cuando hay casos graves o cuando el total
		// pasa del umbral. Un correo que llega siempre deja de leerse, que es justo lo que le
		// paso al que se mandaba desde el POS por cada pedido.

		int umbralCasos = ParametrosDAO.retornarValorNumerico("UMBRALNOVEDADESPLATAFORMA");
		if (umbralCasos <= 0) {
			umbralCasos = 5;
		}

		String detalle = "";
		int totalNovedades = 0;
		int totalCanceladosEnPlataforma = 0;
		int totalEntregadosEnPlataforma = 0;
		int totalSinConsultar = 0;
		double valorPorConciliar = 0.0;
		String resumen = "<table border='2'><tr><td colspan='6'><strong>RESUMEN DE NOVEDADES DE PLATAFORMA "
				+ fechaActual + "</strong></td></tr>"
				+ "<tr><th width='180'><strong>Tienda</strong></th>"
				+ "<th width='70'><strong>Novedades</strong></th>"
				+ "<th width='90'><strong>Cancelados en la plataforma</strong></th>"
				+ "<th width='90'><strong>Entregados en la plataforma</strong></th>"
				+ "<th width='80'><strong>Sin consultar</strong></th>"
				+ "<th width='110'><strong>Valor por conciliar</strong></th></tr>";

		for (int j = 0; j < tiendas.size(); j++)
		{
			tiendaTemp = tiendas.get(j);
			ArrayList<NovedadDidi> novedades = PedidoDAO.obtenerNovedadesDidi(fechaActual, tiendaTemp.getHosbd());
			if (novedades == null || novedades.isEmpty()) {
				continue;
			}
			//Primero lo que ya sabemos en casa (es gratis), y solo despues se sale a la API.
			PedidoDAO.completarTrazabilidadDidi(novedades, tiendaTemp.getIdTienda());

			int cancelados = 0;
			int entregados = 0;
			int sinConsultar = 0;
			double valorTienda = 0.0;
			String filasTienda = "";

			for (int k = 0; k < novedades.size(); k++)
			{
				NovedadDidi nov = novedades.get(k);
				totalNovedades++;

				if (nov.getIdOrdenComercio() != null && !nov.getIdOrdenComercio().isEmpty()) {
					//Cada plataforma se pregunta a su manera: DiDi devuelve un estado, Rappi
					//devuelve la lista de eventos. El resultado llega en el mismo objeto para
					//que de aqui en adelante el informe no tenga que saber cual es cual.
					EstadoOrdenPlataforma est;
					if ("RAP".equalsIgnoreCase(nov.getPlataforma())) {
						est = RappiConsultaOrdenCtrl.consultarEstadoOrden(nov.getIdOrdenComercio());
					} else {
						est = DidiEntregaTiendaCtrl.consultarEstadoOrden(
								tiendaTemp.getIdTienda(), nov.getIdOrdenComercio());
					}
					if (est.isConsultaOk()) {
						nov.setEstadoPlataforma(est.getEstado());
						nov.setEstadoPlataformaDescripcion(est.getDescripcion());
						nov.setEntregadoEnPlataforma(est.isEntregadoEnPlataforma());
						nov.setCanceladoEnPlataforma(est.isCanceladoEnPlataforma());
						if (est.getCompleteTime() > 0) {
							nov.setFechaCierrePlataforma(
									dateFormatHora.format(new Date(est.getCompleteTime() * 1000L)));
						} else {
							//Rappi la manda ya escrita, no como numero.
							nov.setFechaCierrePlataforma(est.getFechaCierreTexto());
						}
					} else {
						nov.setEstadoPlataformaDescripcion(est.getError());
					}
				}

				if (nov.isCanceladoEnPlataforma()) {
					cancelados++;
					//Solo cuenta como plata por conciliar lo que la tienda cobro y la
					//plataforma no reconoce. Lo anulado y lo descontado ya salio de la venta.
					valorTienda = valorTienda
							+ (nov.getValorTotal() - nov.getValorAnulacion() - nov.getValorDescuento());
				} else if (nov.isEntregadoEnPlataforma()) {
					entregados++;
				} else if (nov.getEstadoPlataforma() <= 0) {
					sinConsultar++;
				}

				String color = nov.isCanceladoEnPlataforma() ? " bgcolor='#F8D7DA'" : "";
				filasTienda = filasTienda + "<tr" + color + "><td>" + nov.getIdPedidoTienda() + "</td><td>"
						+ nov.getNombrePlataforma() + "</td><td>"
						+ nov.getNovedad() + "</td><td>" + nov.getEventosRecibidos() + "</td><td>"
						+ (nov.getEstadoPlataforma() > 0 ? String.valueOf(nov.getEstadoPlataforma()) : "-")
						+ "</td><td>" + nov.getEstadoPlataformaDescripcion() + "</td><td>"
						+ nov.getFechaCierrePlataforma() + "</td><td>"
						+ formatea.format(nov.getValorTotal()) + "</td><td>"
						+ formatea.format(nov.getValorAnulacion()) + "</td><td>"
						+ formatea.format(nov.getValorDescuento()) + "</td><td><strong>"
						+ nov.getLectura() + "</strong></td></tr>";
			}

			totalCanceladosEnPlataforma = totalCanceladosEnPlataforma + cancelados;
			totalEntregadosEnPlataforma = totalEntregadosEnPlataforma + entregados;
			totalSinConsultar = totalSinConsultar + sinConsultar;
			valorPorConciliar = valorPorConciliar + valorTienda;

			resumen = resumen + "<tr><td>" + tiendaTemp.getNombreTienda() + "</td><td align='center'>"
					+ novedades.size() + "</td><td align='center'>"
					+ (cancelados > 0 ? "<strong>" + cancelados + "</strong>" : "0")
					+ "</td><td align='center'>" + entregados + "</td><td align='center'>" + sinConsultar
					+ "</td><td align='right'>" + formatea.format(valorTienda) + "</td></tr>";

			detalle = detalle + "<table border='2'><tr><td colspan='11'><strong>NOVEDADES DE PLATAFORMA "
					+ tiendaTemp.getNombreTienda() + "</strong></td></tr>"
					+ "<tr><th><strong>Pedido</strong></th><th><strong>Plataforma</strong></th><th><strong>Novedad</strong></th>"
					+ "<th><strong>Eventos que nos mando</strong></th><th><strong>Estado</strong></th>"
					+ "<th><strong>Que dice la plataforma</strong></th><th><strong>Cierre alla</strong></th>"
					+ "<th><strong>Total pedido</strong></th><th><strong>Anulado</strong></th>"
					+ "<th><strong>Descuento</strong></th><th><strong>Lectura</strong></th></tr>"
					+ filasTienda + "</table><br/>";
		}

		resumen = resumen + "<tr><td><strong>TOTAL</strong></td><td align='center'><strong>" + totalNovedades
				+ "</strong></td><td align='center'><strong>" + totalCanceladosEnPlataforma
				+ "</strong></td><td align='center'><strong>" + totalEntregadosEnPlataforma
				+ "</strong></td><td align='center'><strong>" + totalSinConsultar
				+ "</strong></td><td align='right'><strong>" + formatea.format(valorPorConciliar)
				+ "</strong></td></tr></table><br/>";

		// ---------------------------------------------------------------------------------
		// El correo: solo si hay algo que valga la pena mirar
		// ---------------------------------------------------------------------------------
		// Un pedido cancelado en la plataforma y cobrado en la tienda se avisa SIEMPRE, asi
		// sea uno solo: es plata. Lo demas solo cuando pasa del umbral, para que el correo no
		// se vuelva paisaje, que es lo que le paso al anterior.
		boolean hayGraves = totalCanceladosEnPlataforma > 0;
		boolean pasaUmbral = totalNovedades >= umbralCasos;

		if (!hayGraves && !pasaUmbral) {
			System.out.println("Novedades de plataforma " + fechaActual + ": " + totalNovedades
					+ " caso(s), ninguno cancelado en la plataforma. Por debajo del umbral ("
					+ umbralCasos + "), no se envia correo.");
			return;
		}

		String encabezado = "<p>Novedades de plataforma del " + fechaActual + ".</p>";
		if (hayGraves) {
			encabezado = encabezado + "<p><strong>Hay " + totalCanceladosEnPlataforma
					+ " pedido(s) que la tienda cerro como entregados y la plataforma tiene CANCELADOS, por "
					+ formatea.format(valorPorConciliar)
					+ ". Son los de fondo rojo en el detalle.</strong></p>";
		} else {
			encabezado = encabezado + "<p>Ninguno quedo cancelado en la plataforma. Se envia porque "
					+ totalNovedades + " novedades pasan el umbral de " + umbralCasos + ".</p>";
		}

		Correo correo = new Correo();
		CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
				"CLAVECORREOREPORTE");
		correo.setAsunto((hayGraves ? "OJO - " : "") + "NOVEDADES DE PLATAFORMA Y DESECHOS " + fechaActual);
		correo.setContrasena(infoCorreo.getClaveCorreo());
		ArrayList correos = GeneralDAO.obtenerCorreosParametro("REPORTEDESECHOSDIDI");
		correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
		correo.setMensaje(encabezado + resumen + detalle + respuesta);
		ControladorEnvioCorreo contro = new ControladorEnvioCorreo(correo, correos);
		contro.enviarCorreoHTML();
	}

}
