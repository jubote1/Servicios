package ModeloSer;

public class NovedadDidi {
	
	private int idPedidoTienda;
	private String novedad;
	private double valorAnulacion;
	private double valorDescuento;
	private double valorTotal;
	public int getIdPedidoTienda() {
		return idPedidoTienda;
	}
	public void setIdPedidoTienda(int idPedidoTienda) {
		this.idPedidoTienda = idPedidoTienda;
	}
	public String getNovedad() {
		return novedad;
	}
	public void setNovedad(String novedad) {
		this.novedad = novedad;
	}
	public double getValorAnulacion() {
		return valorAnulacion;
	}
	public void setValorAnulacion(double valorAnulacion) {
		this.valorAnulacion = valorAnulacion;
	}
	public double getValorDescuento() {
		return valorDescuento;
	}
	public void setValorDescuento(double valorDescuento) {
		this.valorDescuento = valorDescuento;
	}
	public double getValorTotal() {
		return valorTotal;
	}
	public void setValorTotal(double valorTotal) {
		this.valorTotal = valorTotal;
	}
	public NovedadDidi() {
		super();
	}
	public NovedadDidi(int idPedidoTienda, String novedad, double valorAnulacion, double valorDescuento,
			double valorTotal) {
		super();
		this.idPedidoTienda = idPedidoTienda;
		this.novedad = novedad;
		this.valorAnulacion = valorAnulacion;
		this.valorDescuento = valorDescuento;
		this.valorTotal = valorTotal;
	}


	// -------------------------------------------------------------------------------
	// Trazabilidad: que paso de verdad con este pedido
	// -------------------------------------------------------------------------------
	// Antes la novedad era solo "idpedidotienda + texto", y con eso no se podia saber si
	// el avance manual tapo un aviso que no llego o cerro como entregado algo que la
	// plataforma tiene cancelado. Estos campos guardan las dos respuestas: que nos mando
	// la plataforma (eventos) y que dice ella cuando se le pregunta (estadoPlataforma).

	/** DID o RAP, como lo guarda pedido.origen en el central. */
	private String plataforma = "";
	private String idOrdenComercio = "";
	/** Los delivery_status que la plataforma nos mando, p.ej. "140" o "140,160". */
	private String eventosRecibidos = "";
	/** True si algun cambio que intentamos llevarle a la tienda nunca llego. */
	private boolean falloEnvioATienda;
	private int estadoPlataforma = -1;
	private String estadoPlataformaDescripcion = "";
	private boolean entregadoEnPlataforma;
	private boolean canceladoEnPlataforma;
	private String fechaCierrePlataforma = "";

	// Como quedo en la TIENDA. Sin esto el informe daba por hecho que un cancelado en la
	// plataforma estaba cobrado en la tienda, sin haberlo mirado.
	private String nombreTienda = "";
	private String estadoTienda = "";
	private boolean anuladoEnTienda;

	public String getNombreTienda() {
		return nombreTienda;
	}

	public void setNombreTienda(String nombreTienda) {
		this.nombreTienda = nombreTienda == null ? "" : nombreTienda;
	}

	public String getEstadoTienda() {
		return estadoTienda;
	}

	public void setEstadoTienda(String estadoTienda) {
		this.estadoTienda = estadoTienda == null ? "" : estadoTienda;
	}

	public boolean isAnuladoEnTienda() {
		return anuladoEnTienda;
	}

	public void setAnuladoEnTienda(boolean anuladoEnTienda) {
		this.anuladoEnTienda = anuladoEnTienda;
	}

	/** Como quedo en la tienda, en palabras. */
	public String getAnuladoEnTiendaTexto() {
		if (anuladoEnTienda) {
			return "Anulado";
		}
		return estadoTienda.isEmpty() ? "Sin estado" : estadoTienda;
	}

	/** True cuando la plataforma contesto como quedo la orden. */
	public boolean isVerificado() {
		return estadoPlataforma > 0;
	}

	/**
	 * La plata que hay que cruzar con la plataforma: cancelada alla y vendida aca.
	 *
	 * total_neto YA viene con el descuento restado y sin lo anulado (el POS guarda
	 * total_neto = valor - descuento). Antes se le volvian a restar los dos y la cifra
	 * salia por debajo.
	 */
	public double getValorPorConciliar() {
		return canceladoEnPlataforma && !anuladoEnTienda ? valorTotal : 0;
	}

	public String getPlataforma() {
		return plataforma;
	}

	public void setPlataforma(String plataforma) {
		this.plataforma = plataforma;
	}

	/** Como se llama la plataforma en el informe. */
	public String getNombrePlataforma() {
		if ("DID".equalsIgnoreCase(plataforma)) {
			return "DiDi";
		}
		if ("RAP".equalsIgnoreCase(plataforma)) {
			return "Rappi";
		}
		return plataforma == null || plataforma.isEmpty() ? "(sin identificar)" : plataforma;
	}

	public String getIdOrdenComercio() {
		return idOrdenComercio;
	}

	public void setIdOrdenComercio(String idOrdenComercio) {
		this.idOrdenComercio = idOrdenComercio;
	}

	public String getEventosRecibidos() {
		return eventosRecibidos;
	}

	public void setEventosRecibidos(String eventosRecibidos) {
		this.eventosRecibidos = eventosRecibidos;
	}

	public boolean isFalloEnvioATienda() {
		return falloEnvioATienda;
	}

	public void setFalloEnvioATienda(boolean falloEnvioATienda) {
		this.falloEnvioATienda = falloEnvioATienda;
	}

	public int getEstadoPlataforma() {
		return estadoPlataforma;
	}

	public void setEstadoPlataforma(int estadoPlataforma) {
		this.estadoPlataforma = estadoPlataforma;
	}

	public String getEstadoPlataformaDescripcion() {
		return estadoPlataformaDescripcion;
	}

	public void setEstadoPlataformaDescripcion(String estadoPlataformaDescripcion) {
		this.estadoPlataformaDescripcion = estadoPlataformaDescripcion;
	}

	public boolean isEntregadoEnPlataforma() {
		return entregadoEnPlataforma;
	}

	public void setEntregadoEnPlataforma(boolean entregadoEnPlataforma) {
		this.entregadoEnPlataforma = entregadoEnPlataforma;
	}

	public boolean isCanceladoEnPlataforma() {
		return canceladoEnPlataforma;
	}

	public void setCanceladoEnPlataforma(boolean canceladoEnPlataforma) {
		this.canceladoEnPlataforma = canceladoEnPlataforma;
	}

	public String getFechaCierrePlataforma() {
		return fechaCierrePlataforma;
	}

	public void setFechaCierrePlataforma(String fechaCierrePlataforma) {
		this.fechaCierrePlataforma = fechaCierrePlataforma;
	}

	/**
	 * Que hacer con el caso, en una frase. Es lo que va en el informe: el lector no tiene
	 * por que cruzar columnas para entender que paso.
	 *
	 * El orden importa. Lo mas grave primero: cancelado en la plataforma y vendido en la
	 * tienda es plata por conciliar. Cancelado NO es lo mismo que no pagado: eso se
	 * confirma con la liquidacion de la plataforma.
	 */
	public String getLectura() {
		if (canceladoEnPlataforma) {
			return anuladoEnTienda ? "Cancelado y tambien anulado en la tienda: cuadra"
					: "Vendido en la tienda y cancelado en la plataforma: revisar si lo pagan";
		}
		if (entregadoEnPlataforma) {
			return anuladoEnTienda ? "La plataforma lo entregó y la tienda lo anuló: revisar"
					: "Sin acción: solo faltó el aviso de la plataforma";
		}
		if (estadoPlataforma > 0) {
			return "Sigue abierto en la plataforma: revisar más tarde";
		}
		if (idOrdenComercio == null || idOrdenComercio.isEmpty()) {
			return "El central no tiene el número de orden de la plataforma";
		}
		return estadoPlataformaDescripcion.isEmpty() ? "No se pudo consultar en la plataforma"
				: estadoPlataformaDescripcion;
	}
}
