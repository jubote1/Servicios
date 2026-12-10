package ModeloSer;

/**
 * Un pedido que debio estar en la cocina y no esta, con lo que se hizo por el.
 *
 * El Pedido va adentro en vez de heredar porque ControladorSer.PedidoCtrl
 * .reenviarPedidoJava recibe un Pedido y no hay por que tocarlo: aqui solo se
 * le cuelga al lado lo que la red de seguridad averigua -cuanto lleva esperando,
 * si se reintento y si el reintento sirvio-.
 */
public class CasoPedidoSinLlegar {

	/** No se intento mandar: el reenvio esta apagado o el pedido ya esta muy viejo. */
	public static final String NO_REINTENTADO = "NO SE REINTENTO";
	/** Se reintento y la tienda le dio numero. Caso cerrado. */
	public static final String RESUELTO = "LLEGO EN EL REINTENTO";
	/** Se reintento y sigue sin numero de tienda. Hay que mirarlo a mano. */
	public static final String FALLO = "EL REINTENTO FALLO";
	/** Pagado y sin numero de tienda. Lo mas grave: hay plata cobrada. */
	public static final String PAGADO_SIN_LLEGAR = "PAGADO Y NO ESTA EN LA TIENDA";
	/**
	 * Alguien ya intento mandarlo y no se confirmo. No se reenvia solo porque
	 * no se puede descartar que la tienda si lo tenga: ver seIntentoAntes().
	 * Toca mirarlo en la tienda.
	 */
	public static final String YA_SE_INTENTO = "SE INTENTO Y NO SE CONFIRMO";

	private final Pedido pedido;
	private final int minutosEsperando;
	/** Ver seIntentoAntes(). */
	private final boolean turnoPendiente;
	private String resultado = NO_REINTENTADO;
	private String nota = "";

	public CasoPedidoSinLlegar(final Pedido pedido, final int minutosEsperando,
			final boolean turnoPendiente) {
		this.pedido = pedido;
		this.minutosEsperando = minutosEsperando;
		this.turnoPendiente = turnoPendiente;
	}

	/**
	 * Si alguien YA intento mandar este pedido a la tienda alguna vez.
	 *
	 * Sale de `pedido.envio_tienda_en_curso`, la marca de turno de
	 * EnvioTiendaDAO. Se pone al empezar un envio y SOLO se borra cuando la
	 * tienda confirma y se guarda el numero. Entonces, con numposheader en
	 * cero:
	 *
	 *   marca vacia  -> nadie lo intento nunca -> la tienda NO PUEDE tenerlo
	 *   marca puesta -> alguien lo intento y no se confirmo -> no se sabe
	 *
	 * Es la unica forma de saberlo, porque por el otro lado no hay camino: la
	 * tabla `pedido` de las tiendas tiene la columna `idpedidocontact` pero
	 * NADIE la llena, esta en cero en los 973 pedidos de diciembre de Calasanz.
	 * O sea que la tienda no guarda ninguna referencia al pedido del central y
	 * no se le puede preguntar "¿tienes el pedido 2433637?".
	 */
	public boolean seIntentoAntes() {
		return (turnoPendiente);
	}

	public Pedido getPedido() {
		return (pedido);
	}

	public int getMinutosEsperando() {
		return (minutosEsperando);
	}

	public String getResultado() {
		return (resultado);
	}

	public void setResultado(final String resultado) {
		this.resultado = resultado == null ? "" : resultado;
	}

	public String getNota() {
		return (nota);
	}

	public void setNota(final String nota) {
		this.nota = nota == null ? "" : nota;
	}

	/**
	 * El central no tiene numero de tienda para este pedido, y eso es todo lo
	 * que se puede afirmar. YA_SE_INTENTO cuenta aqui: lo mas probable es que
	 * este perdido -asi se perdieron los 29 de Envigado- y dejarlo por fuera
	 * del conteo haria ver el dia mejor de lo que esta.
	 */
	public boolean sigueSinLlegar() {
		return (!RESUELTO.equals(resultado));
	}

	/** Si ya no hay nada que hacerle: llego y el central se entero. */
	public boolean estaResuelto() {
		return (RESUELTO.equals(resultado));
	}
}
