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
	 * Como se debe leer el caso, en una frase. Es lo que va en el informe: el lector no
	 * tiene por que cruzar columnas para entender que paso.
	 *
	 * El orden importa. Lo mas grave primero: que la plataforma lo tenga cancelado
	 * mientras la tienda lo cerro como entregado es plata por conciliar. Que este
	 * entregado alla es solo un aviso que no llego, y es benigno.
	 */
	public String getLectura() {
		if (canceladoEnPlataforma) {
			return "OJO: la tienda lo cerro como entregado y la plataforma lo tiene CANCELADO";
		}
		if (entregadoEnPlataforma) {
			return "Quedo bien: la plataforma lo tiene entregado; solo no nos llego el aviso";
		}
		if (estadoPlataforma > 0) {
			return "Sigue abierto en la plataforma: " + estadoPlataformaDescripcion;
		}
		if (falloEnvioATienda) {
			return "No pudimos avisarle a la tienda del cambio de estado";
		}
		return "No se pudo consultar en la plataforma";
	}
}
