package ServiciosSer;

import java.util.ArrayList;
import java.util.Date;

import CapaDAOSer.GeneralDAO;
import CapaDAOSer.ParametrosDAO;
import CapaDAOSer.PedidoDAO;
import CapaDAOSer.RedSeguridadPedidoDAO;
import ControladorSer.PedidoCtrl;
import ModeloSer.CasoPedidoSinLlegar;
import ModeloSer.Correo;
import ModeloSer.CorreoElectronico;
import ModeloSer.Pedido;
import utilidadesSer.ControladorEnvioCorreo;
import utilidadesSer.CorreoRedSeguridad;

/**
 * La red de seguridad de los pedidos que no llegaron a la tienda.
 *
 * POR QUE EXISTE
 *
 * Habia red para el contact center (origen 'C'), para RAPPI y para la tienda
 * virtual vieja ('T'), cada una en su propio proceso con su SQL escrito a mano.
 * Para DIDI, para el bot (CRM) y para GloriaFood (TK) no habia ninguna.
 *
 * Medido del 9-nov al 9-dic de 2026: 37 pedidos quedaron finalizados y nunca se
 * mandaron, $1.904.900. De esos, 29 ($1.494.500) fueron en Envigado entre el 9 y
 * el 22 de noviembre, trece dias seguidos sin que nadie se enterara. Y aparte,
 * 11 pedidos por $1.609.590 se PAGARON y la cocina nunca los vio.
 *
 * NO REEMPLAZA A LAS TRES REDES VIEJAS
 *
 * Cubre solo los canales que no tenian ninguna. Las tres que ya corren siguen
 * igual: tocarlas seria arriesgar lo unico que hoy funciona (de origen 'C' no se
 * perdio ni uno en el mes medido).
 *
 * LAS DOS COSAS QUE MIRA, Y POR QUE SE TRATAN DISTINTO
 *
 * 1. NUNCA SE INTENTO (enviadopixel = 0): se reintenta. La tienda no lo tiene,
 *    no hay forma de duplicar.
 * 2. PAGADO Y SIN NUMERO DE TIENDA: NO se reintenta nunca. Puede ser que la
 *    tienda si lo haya insertado y lo que fallo fue el aviso de vuelta; mandarlo
 *    otra vez sacaria dos veces la misma pizza. Se avisa y una persona decide.
 *
 * EL SEGURO MAS IMPORTANTE: NO RESUCITAR PEDIDOS VIEJOS
 *
 * Un pedido de hace tres horas NO se reenvia solo, por mucho que falte. Si una
 * tienda estuvo caida media tarde y vuelve, soltarle de golpe todo lo represado
 * a la cocina es peor que el problema: el cliente ya se fue. Pasado
 * REDSEGMAXMINUTOS el caso solo se avisa. Esa es la razon de que el reintento y
 * el aviso sean dos cosas separadas aqui.
 *
 * SI NO HAY NADA QUE CONTAR, NO MANDA CORREO.
 */
public class RedSeguridadPedidos {

	/** Si el parametro no esta, estos son los canales y su espera en minutos. */
	private static final String CANALES_POR_DEFECTO = "CRM:5,DID:5,TK:15,APP:15";

	/** Pasado esto un pedido ya no se reenvia solo. Ver el comentario de arriba. */
	private static final int MAX_MINUTOS_POR_DEFECTO = 60;

	/** Minutos desde el pago para avisar que el pedido no esta en la tienda. */
	private static final int MINUTOS_PAGADO_POR_DEFECTO = 10;

	/** Cuantas veces se avisa el mismo pedido antes de callar. */
	private static final int VECES_AVISO_POR_DEFECTO = 3;

	/**
	 * Hasta cuantos dias atras se mira. Dos, no uno: las cuatro consultas viejas
	 * filtran fechapedido = hoy y por eso un pedido de las 23:55 deja de existir
	 * para ellas a la medianoche.
	 */
	private static final int DIAS_VENTANA = 2;

	/** Marca en pedidos_pendiente para no repetir el mismo aviso. */
	private static final String TIPO_NO_ENVIADO = "R";
	private static final String TIPO_PAGADO = "G";

	/**
	 * Modo de prueba: mira, arma el correo y lo escribe en un archivo, pero NO
	 * reenvia nada ni manda correo. Es la unica forma de ver como queda el
	 * informe sin despertar a cinco personas, y de revisar que esta viendo la
	 * red despues de cambiarle los minutos a un canal.
	 *
	 *   java -jar RedSeguridadPedidos.jar --prueba C:/ruta/salida.html
	 */
	public static void main(final String[] args) {
		if (args != null && args.length > 0 && "--prueba".equalsIgnoreCase(args[0])) {
			ejecutar(true, args.length > 1 ? args[1] : "red_seguridad_pedidos.html");
			return;
		}
		ejecutar();
	}

	public static void ejecutar() {
		ejecutar(false, null);
	}

	private static void ejecutar(final boolean prueba, final String archivoSalida) {
		final String canales = texto("REDSEGCANALES", CANALES_POR_DEFECTO);
		final int maxMinutos = numero("REDSEGMAXMINUTOS", MAX_MINUTOS_POR_DEFECTO);
		final int minutosPagado = numero("REDSEGPAGADOMIN", MINUTOS_PAGADO_POR_DEFECTO);
		final int vecesAviso = numero("REDSEGVECESAVISO", VECES_AVISO_POR_DEFECTO);
		//Como esta configurado, que es lo que cuenta el correo...
		final boolean reenvioConfigurado = "S".equalsIgnoreCase(texto("REDSEGREENVIAR", "S"));
		//...y lo que de verdad se hace en esta corrida: en prueba nunca se manda
		//nada, diga lo que diga el parametro.
		final boolean reenviar = !prueba && reenvioConfigurado;

		final ArrayList<CasoPedidoSinLlegar> noEnviados = new ArrayList<CasoPedidoSinLlegar>();
		for (final String trozo : canales.split(",")) {
			final String[] partes = trozo.trim().split(":");
			if (partes.length != 2) {
				//Un canal mal escrito no puede tumbar los demas.
				System.out.println("RedSeguridadPedidos: canal ignorado por mal formato '" + trozo + "'");
				continue;
			}
			final String origen = partes[0].trim();
			int minutos;
			try {
				minutos = Integer.parseInt(partes[1].trim());
			} catch (final Exception e) {
				System.out.println("RedSeguridadPedidos: minutos invalidos en '" + trozo + "'");
				continue;
			}
			noEnviados.addAll(RedSeguridadPedidoDAO.obtenerNoEnviados(origen, minutos, DIAS_VENTANA));
		}

		final ArrayList<CasoPedidoSinLlegar> pagados =
				RedSeguridadPedidoDAO.obtenerPagadosSinLlegar(minutosPagado, DIAS_VENTANA);

		//Los dos grupos se atienden igual. Lo que cambia es el reloj con el que
		//se seleccionan -uno cuenta desde que se creo el pedido, el otro desde
		//que entro la plata- y lo grave que es, no lo que hay que hacer.
		for (int i = 0; i < noEnviados.size(); i++) {
			atender(noEnviados.get(i), reenviar, maxMinutos, false, prueba);
		}
		for (int i = 0; i < pagados.size(); i++) {
			atender(pagados.get(i), reenviar, maxMinutos, true, prueba);
		}

		System.out.println("RedSeguridadPedidos: " + noEnviados.size() + " sin enviar, "
				+ pagados.size() + " pagados sin llegar.");

		//Lo resuelto se cuenta pero no se filtra: el proximo barrido ya no lo ve
		//porque tiene numero de tienda, asi que aparece una sola vez.
		final ArrayList<CasoPedidoSinLlegar> paraCorreo = new ArrayList<CasoPedidoSinLlegar>();
		for (int i = 0; i < noEnviados.size(); i++) {
			final CasoPedidoSinLlegar c = noEnviados.get(i);
			if (prueba || !c.sigueSinLlegar() || sePuedeAvisar(c, TIPO_NO_ENVIADO, vecesAviso)) {
				paraCorreo.add(c);
			}
		}
		final ArrayList<CasoPedidoSinLlegar> pagadosCorreo = new ArrayList<CasoPedidoSinLlegar>();
		for (int i = 0; i < pagados.size(); i++) {
			//En prueba no se consume el cupo de avisos: seDebeReportar ESCRIBE.
			if (prueba || sePuedeAvisar(pagados.get(i), TIPO_PAGADO, vecesAviso)) {
				pagadosCorreo.add(pagados.get(i));
			}
		}

		if (paraCorreo.isEmpty() && pagadosCorreo.isEmpty()) {
			System.out.println("Nada nuevo que avisar, no se manda correo.");
			return;
		}

		final String cuerpo = CorreoRedSeguridad.armar(paraCorreo, pagadosCorreo, maxMinutos,
				reenvioConfigurado);
		if (prueba) {
			escribir(archivoSalida, cuerpo);
			return;
		}
		enviarCorreo(cuerpo, pagadosCorreo.size());
	}

	/**
	 * Decide que hacer con un caso, y lo hace.
	 *
	 * EL ORDEN DE LAS PREGUNTAS IMPORTA, y es lo unico delicado de toda la clase:
	 *
	 * 1. ¿Esta encendido el reenvio? Si no, solo se avisa.
	 * 2. ¿Esta muy viejo? Pasado el limite no se manda solo. El cliente de hace
	 *    tres horas ya no esta esperando y meterle eso a la cocina es peor.
	 * 3. ¿ALGUIEN LO INTENTO YA? Esta es la que evita el duplicado. Si la marca
	 *    de turno esta puesta, alguien empezo un envio que nunca se confirmo, y
	 *    desde el central NO HAY FORMA de saber si la tienda alcanzo a insertarlo
	 *    (ver CasoPedidoSinLlegar.seIntentoAntes: la tienda no guarda ninguna
	 *    referencia al pedido del central). Ante la duda no se manda: un pedido
	 *    perdido se arregla llamando al cliente; uno duplicado ya se horneo.
	 * 4. Solo se reenvia solo lo que NADIE intento nunca, que no puede estar en
	 *    la tienda. Y despues se vuelve a leer la base, porque reenviarPedidoJava
	 *    decia que si aunque la tienda contestara numerofactura = 0.
	 */
	private static void atender(final CasoPedidoSinLlegar caso, final boolean reenviar,
			final int maxMinutos, final boolean pagado, final boolean simular) {
		if (pagado) {
			caso.setResultado(CasoPedidoSinLlegar.PAGADO_SIN_LLEGAR);
		}
		if (!reenviar && !simular) {
			caso.setNota("El reenvío automático está apagado (REDSEGREENVIAR): hay que mandarlo a mano.");
			return;
		}
		if (caso.getMinutosEsperando() > maxMinutos) {
			caso.setNota("Lleva " + caso.getMinutosEsperando() + " minutos. No se manda solo pasados "
					+ maxMinutos + ": a esta altura toca decidir si se hace o se devuelve la plata.");
			return;
		}
		final Pedido pedido = caso.getPedido();

		if (caso.seIntentoAntes()) {
			caso.setResultado(CasoPedidoSinLlegar.YA_SE_INTENTO);
			caso.setNota("Ya se había intentado mandar y no se confirmó. No se reenvía solo:"
					+ " desde aquí no se puede saber si la tienda alcanzó a recibirlo."
					+ " Hay que mirarlo en la tienda.");
			return;
		}

		if (simular) {
			//Prueba: se pasaron todas las validaciones, asi que en una corrida
			//de verdad este si saldria. Se dice y no se manda nada.
			caso.setNota("En una corrida real ESTE SÍ SE REENVIARÍA.");
			return;
		}

		try {
			final String urlContact = ParametrosDAO.retornarValorAlfanumericoLocal("URLCONTACTCENTER");
			//tiendakuno = S solo apaga la validacion de direccion, que para los
			//canales digitales la puso el cliente y no hay quien la corrija.
			final String tiendaKuno = "C".equals(pedido.getOrigen()) ? "N" : "S";
			new PedidoCtrl().reenviarPedidoJava(pedido, urlContact, tiendaKuno);
		} catch (final Exception e) {
			caso.setNota("El reintento se cayó: " + e.toString());
		}
		if (RedSeguridadPedidoDAO.numeroEnTienda(pedido.getIdpedido()) > 0) {
			caso.setResultado(CasoPedidoSinLlegar.RESUELTO);
			caso.setNota("");
		} else {
			caso.setResultado(pagado ? CasoPedidoSinLlegar.PAGADO_SIN_LLEGAR
					: CasoPedidoSinLlegar.FALLO);
			if (caso.getNota().isEmpty()) {
				caso.setNota("Se reintentó y la tienda no le dio número.");
			}
		}
	}

	/** Un pedido no se avisa indefinidamente: ver REDSEGVECESAVISO. */
	private static boolean sePuedeAvisar(final CasoPedidoSinLlegar caso, final String tipo,
			final int veces) {
		try {
			return (PedidoDAO.seDebeReportar(caso.getPedido().getIdpedido(), tipo, veces));
		} catch (final Exception e) {
			//Ante la duda se avisa: un correo de mas es mejor que un pedido perdido.
			System.out.println("RedSeguridadPedidos.sePuedeAvisar: " + e.toString());
			return (true);
		}
	}

	private static void enviarCorreo(final String cuerpo, final int cuantosPagados) {
		@SuppressWarnings("rawtypes")
		final ArrayList correos = GeneralDAO.obtenerCorreosParametro("REDSEGURIDADPEDIDO");
		if (correos == null || correos.isEmpty()) {
			System.out.println("No hay destinatarios en REDSEGURIDADPEDIDO: no se manda el correo.");
			return;
		}
		final CorreoElectronico infoCorreo = ControladorEnvioCorreo.recuperarCorreo(
				"CUENTACORREOREPORTES", "CLAVECORREOREPORTE");
		final Correo correo = new Correo();
		//El asunto dice de una si hay plata cobrada de por medio, que es lo que
		//cambia si esto se abre ya o despues del almuerzo.
		correo.setAsunto((cuantosPagados > 0 ? "URGENTE - hay pedidos PAGADOS sin llegar a la tienda"
				: "Pedidos que no llegaron a la tienda") + " - " + new Date().toString());
		correo.setUsuarioCorreo(infoCorreo.getCuentaCorreo());
		correo.setContrasena(infoCorreo.getClaveCorreo());
		correo.setMensaje(cuerpo);
		new ControladorEnvioCorreo(correo, correos).enviarCorreoHTML();
		System.out.println("Correo enviado a " + correos.size() + " destinatario(s).");
	}

	/** Solo para el modo de prueba: deja el correo en un archivo para mirarlo. */
	private static void escribir(final String ruta, final String cuerpo) {
		java.io.Writer w = null;
		try {
			w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(ruta), "UTF-8");
			w.write(cuerpo);
			System.out.println("PRUEBA: el correo quedo en " + new java.io.File(ruta).getAbsolutePath()
					+ ". No se reenvio ni se mando nada.");
		} catch (final Exception e) {
			System.out.println("No se pudo escribir " + ruta + ": " + e.toString());
		} finally {
			try {
				if (w != null) {
					w.close();
				}
			} catch (final Exception e) {
				System.out.println("No cerro el archivo: " + e.toString());
			}
		}
	}

	private static String texto(final String parametro, final String porDefecto) {
		try {
			final String v = ParametrosDAO.retornarValorAlfanumericoLocal(parametro);
			return (v == null || v.trim().isEmpty() ? porDefecto : v.trim());
		} catch (final Exception e) {
			return (porDefecto);
		}
	}

	private static int numero(final String parametro, final int porDefecto) {
		try {
			final int v = ParametrosDAO.retornarValorNumericoLocal(parametro);
			return (v <= 0 ? porDefecto : v);
		} catch (final Exception e) {
			return (porDefecto);
		}
	}
}
