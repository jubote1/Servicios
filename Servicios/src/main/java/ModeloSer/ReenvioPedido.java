package ModeloSer;

/**
 * Un reenvio de pedido, con todo lo que se pudo averiguar despues sobre el.
 *
 * El central guarda el reenvio en el momento en que pasa (quien, cuando, como
 * estaba el pedido, que explico el asesor). Lo que vino DESPUES -si entro el pago,
 * como lo cerro la tienda- se busca al dia siguiente y se cuelga aqui.
 *
 * El veredicto no se guarda en la base a proposito: se calcula cada vez que se mira,
 * porque un pedido que hoy no tiene rastro de pago puede tenerlo manana.
 */
public class ReenvioPedido {

	/** Lo que mas importa: fue a la tienda, con pago virtual, y nadie ha visto la plata. */
	public static final String VEREDICTO_SIN_RASTRO = "SIN RASTRO DE PAGO";
	/** El dinero aparecio: Wompi, o el central lo marco pago, o la tienda cobro de otra forma. */
	public static final String VEREDICTO_CONCILIA = "CONCILIA";
	/** El pedido no existe como venta: se anulo en la tienda. */
	public static final String VEREDICTO_ANULADO = "ANULADO EN TIENDA";
	/** No era un reenvio de los que preocupan (no fue a la tienda, o no era virtual, o ya estaba pago). */
	public static final String VEREDICTO_NORMAL = "REENVIO NORMAL";
	/** La tienda no contesto: no se puede juzgar todavia. */
	public static final String VEREDICTO_SIN_DATO = "FALTA DATO DE TIENDA";

	private long id;
	private int idPedido;
	private int idTienda;
	private String nombreTienda = "";
	private int idPedidoTienda;
	private String cuando = "";
	private String usuario = "";
	private boolean envioTienda;
	private boolean pagoVirtual;
	private boolean pagadoAlReenvio;
	private double valor;
	private String idLink = "";
	private String explicacion = "";

	// Lo que se averigua despues
	private int eventosWompi;
	private int eventosWompiAprobados;
	private String ultimoWompi = "";
	private boolean pagadoHoy;
	private String cuandoPago = "";
	private boolean datosTienda;
	private String formasPagoTienda = "";
	private String estadoTienda = "";
	private boolean anuladoEnTienda;
	private String notaTienda = "";
	/** Todos los links de pago que ha tenido el pedido. */
	private final java.util.LinkedHashSet<String> links = new java.util.LinkedHashSet<String>();
	/** False si no se pudo mirar la pasarela: no se puede afirmar que no haya pago. */
	private boolean wompiConsultado = true;

	public java.util.LinkedHashSet<String> getLinks() {
		return (links);
	}

	public boolean isWompiConsultado() {
		return (wompiConsultado);
	}

	public void setWompiConsultado(final boolean wompiConsultado) {
		this.wompiConsultado = wompiConsultado;
	}

	/** Conserva los links y las explicaciones de un envio anterior del mismo pedido. */
	public void sumarEnvioAnterior(final ReenvioPedido anterior) {
		links.addAll(anterior.links);
		if (!anterior.explicacion.isEmpty() && !anterior.explicacion.equals(explicacion)) {
			explicacion = explicacion.isEmpty() ? anterior.explicacion : anterior.explicacion + " / " + explicacion;
		}
	}

	public long getId() {
		return (id);
	}

	public void setId(final long id) {
		this.id = id;
	}

	public int getIdPedido() {
		return (idPedido);
	}

	public void setIdPedido(final int idPedido) {
		this.idPedido = idPedido;
	}

	public int getIdTienda() {
		return (idTienda);
	}

	public void setIdTienda(final int idTienda) {
		this.idTienda = idTienda;
	}

	public String getNombreTienda() {
		return (nombreTienda);
	}

	public void setNombreTienda(final String nombreTienda) {
		this.nombreTienda = nombreTienda == null ? "" : nombreTienda;
	}

	public int getIdPedidoTienda() {
		return (idPedidoTienda);
	}

	public void setIdPedidoTienda(final int idPedidoTienda) {
		this.idPedidoTienda = idPedidoTienda;
	}

	public String getCuando() {
		return (cuando);
	}

	public void setCuando(final String cuando) {
		this.cuando = cuando == null ? "" : cuando;
	}

	public String getUsuario() {
		return (usuario);
	}

	public void setUsuario(final String usuario) {
		this.usuario = usuario == null ? "" : usuario;
	}

	public boolean isEnvioTienda() {
		return (envioTienda);
	}

	public void setEnvioTienda(final boolean envioTienda) {
		this.envioTienda = envioTienda;
	}

	public boolean isPagoVirtual() {
		return (pagoVirtual);
	}

	public void setPagoVirtual(final boolean pagoVirtual) {
		this.pagoVirtual = pagoVirtual;
	}

	public boolean isPagadoAlReenvio() {
		return (pagadoAlReenvio);
	}

	public void setPagadoAlReenvio(final boolean pagadoAlReenvio) {
		this.pagadoAlReenvio = pagadoAlReenvio;
	}

	public double getValor() {
		return (valor);
	}

	public void setValor(final double valor) {
		this.valor = valor;
	}

	public String getIdLink() {
		return (idLink);
	}

	public void setIdLink(final String idLink) {
		this.idLink = idLink == null ? "" : idLink;
	}

	public String getExplicacion() {
		return (explicacion);
	}

	public void setExplicacion(final String explicacion) {
		this.explicacion = explicacion == null ? "" : explicacion.trim();
	}

	public int getEventosWompi() {
		return (eventosWompi);
	}

	public void setEventosWompi(final int eventosWompi) {
		this.eventosWompi = eventosWompi;
	}

	public int getEventosWompiAprobados() {
		return (eventosWompiAprobados);
	}

	public void setEventosWompiAprobados(final int eventosWompiAprobados) {
		this.eventosWompiAprobados = eventosWompiAprobados;
	}

	public String getUltimoWompi() {
		return (ultimoWompi);
	}

	public void setUltimoWompi(final String ultimoWompi) {
		this.ultimoWompi = ultimoWompi == null ? "" : ultimoWompi;
	}

	public boolean isPagadoHoy() {
		return (pagadoHoy);
	}

	public void setPagadoHoy(final boolean pagadoHoy) {
		this.pagadoHoy = pagadoHoy;
	}

	public String getCuandoPago() {
		return (cuandoPago);
	}

	public void setCuandoPago(final String cuandoPago) {
		this.cuandoPago = cuandoPago == null ? "" : cuandoPago;
	}

	public boolean isDatosTienda() {
		return (datosTienda);
	}

	public void setDatosTienda(final boolean datosTienda) {
		this.datosTienda = datosTienda;
	}

	public String getFormasPagoTienda() {
		return (formasPagoTienda);
	}

	public void setFormasPagoTienda(final String formasPagoTienda) {
		this.formasPagoTienda = formasPagoTienda == null ? "" : formasPagoTienda;
	}

	public String getEstadoTienda() {
		return (estadoTienda);
	}

	public void setEstadoTienda(final String estadoTienda) {
		this.estadoTienda = estadoTienda == null ? "" : estadoTienda;
	}

	public boolean isAnuladoEnTienda() {
		return (anuladoEnTienda);
	}

	public void setAnuladoEnTienda(final boolean anuladoEnTienda) {
		this.anuladoEnTienda = anuladoEnTienda;
	}

	public String getNotaTienda() {
		return (notaTienda);
	}

	public void setNotaTienda(final String notaTienda) {
		this.notaTienda = notaTienda == null ? "" : notaTienda;
	}

	/**
	 * Si este reenvio es de los que hay que mirar: fue a la tienda, con pago virtual
	 * y sin pago en el momento. Es el mismo criterio con el que el central le pidio
	 * la explicacion al asesor (PedidoReenvioDAO.exigeExplicacion).
	 */
	public boolean isDeRiesgo() {
		return (envioTienda && pagoVirtual && !pagadoAlReenvio);
	}

	/**
	 * Hubo cobro, visto desde donde sea.
	 *
	 * Tres puertas distintas y cualquiera basta: un evento APROBADO de Wompi, el
	 * central marcado como pago, o la tienda cerrando el pedido con una forma de pago
	 * que NO es la virtual, que significa que el dinero se recogio en la puerta
	 * aunque el link nunca se usara. Esa tercera es la que explica la mayoria de los
	 * casos y la que el correo viejo no sabia mirar.
	 *
	 * OJO con Wompi: tener eventos NO es tener pago. Entre el 1-sep y el 28-nov de
	 * 2026 hubo 2.394 eventos DECLINED y 81 ERROR contra 10.827 APPROVED. Un intento
	 * rechazado es exactamente lo contrario de un cobro, asi que solo cuentan los
	 * APPROVED.
	 */
	private boolean hayCobro() {
		if (pagadoHoy || eventosWompiAprobados > 0) {
			return (true);
		}
		if (!datosTienda || formasPagoTienda.isEmpty()) {
			return (false);
		}
		// "PAG-VIRTUAL" es la forma virtual; si aparece OTRA cosa, alguien cobro.
		final String formas = formasPagoTienda.toUpperCase();
		return (formas.replace("PAG-VIRTUAL", "").replaceAll("[^A-Z]", "").length() > 0);
	}

	public String getVeredicto() {
		if (anuladoEnTienda) {
			return (VEREDICTO_ANULADO);
		}
		if (!isDeRiesgo()) {
			return (VEREDICTO_NORMAL);
		}
		if (hayCobro()) {
			return (VEREDICTO_CONCILIA);
		}
		if (!datosTienda || !wompiConsultado) {
			return (VEREDICTO_SIN_DATO);
		}
		return (VEREDICTO_SIN_RASTRO);
	}

	/** En una linea, por donde aparecio el dinero (o por que se dice que no aparecio). */
	public String getRastro() {
		final StringBuilder sb = new StringBuilder();
		if (pagadoHoy) {
			sb.append("Central lo marco pago").append(cuandoPago.isEmpty() ? "" : " el " + cuandoPago);
		}
		if (!wompiConsultado) {
			sb.append(sb.length() == 0 ? "" : " - ").append("no se pudo consultar Wompi");
		} else if (eventosWompi > 0) {
			sb.append(sb.length() == 0 ? "" : " - ").append("Wompi: ").append(ultimoWompi);
			if (eventosWompiAprobados == 0) {
				sb.append(" (ninguno aprobado)");
			}
		} else {
			sb.append(sb.length() == 0 ? "" : " - ").append("sin eventos de Wompi")
					.append(links.size() > 1 ? " en sus " + links.size() + " links" : "");
		}
		if (!envioTienda) {
			sb.append(" - no se envio a la tienda");
			return (sb.toString());
		}
		if (datosTienda) {
			if (!formasPagoTienda.isEmpty()) {
				sb.append(" - Tienda cerro con ").append(formasPagoTienda);
			} else {
				sb.append(" - la tienda no registra forma de pago");
			}
		} else {
			sb.append(" - ").append(notaTienda.isEmpty() ? "sin datos de la tienda" : notaTienda);
		}
		return (sb.toString());
	}
}
