package ModeloSer;

import java.util.ArrayList;
import java.util.List;

/**
 * Un pedido de un caso sospechoso del plan de fidelización, con lo que llevaba.
 *
 * Existe porque ver la lista de números de pedido no alcanza para juzgar un caso:
 * cinco gaseosas en un día no dicen nada, cuatro pizzas y una gaseosa sí. Quien
 * revisa el correo necesita ver QUÉ se llevó, sin tener que abrir otra pantalla.
 *
 * El detalle NO está en el central. `fidelizacion_transaccion` guarda el id LOCAL
 * del pedido (`idpedidotienda`), y el 45% de esos pedidos son de mostrador: solo
 * existen en la base de la tienda. Por eso el DAO sale a cada tienda a buscarlos,
 * y por eso esta clase tiene `detalleDisponible`: los equipos de tienda se apagan,
 * y cuando uno no contesta el pedido se muestra igual con su número y una nota, en
 * vez de tumbar el reporte entero.
 */
public class PedidoFidelizacionDetalle {

	/** Un renglón del pedido. Solo los principales: los modificadores viajan aparte y con valor 0. */
	public static class Linea {

		private double cantidad = 0.0;
		private String descripcion = "";
		private String tipoProducto = "";
		private double valor = 0.0;

		public Linea() {
		}

		public Linea(final double cantidad, final String descripcion, final String tipoProducto, final double valor) {
			this.cantidad = cantidad;
			this.descripcion = descripcion == null ? "" : descripcion.trim();
			this.tipoProducto = tipoProducto == null ? "" : tipoProducto.trim();
			this.valor = valor;
		}

		public double getCantidad() {
			return cantidad;
		}

		public void setCantidad(final double cantidad) {
			this.cantidad = cantidad;
		}

		public String getDescripcion() {
			return descripcion;
		}

		public void setDescripcion(final String descripcion) {
			this.descripcion = descripcion == null ? "" : descripcion.trim();
		}

		public String getTipoProducto() {
			return tipoProducto;
		}

		public void setTipoProducto(final String tipoProducto) {
			this.tipoProducto = tipoProducto == null ? "" : tipoProducto.trim();
		}

		public double getValor() {
			return valor;
		}

		public void setValor(final double valor) {
			this.valor = valor;
		}

		/** "2 x Pizza XL" — la cantidad sin decimales cuando es entera, que es lo normal. */
		public String getCantidadTexto() {
			if (cantidad == Math.floor(cantidad) && !Double.isInfinite(cantidad)) {
				return String.valueOf((long) cantidad);
			}
			return String.valueOf(cantidad);
		}
	}

	/** En el catálogo de la tienda la pizza es tipo_producto = 'P'. Igual que en IdentificacionMostradorDAO. */
	public static final String TIPO_PIZZA = "P";

	private int idTienda = 0;
	private String nombreTienda = "";
	private int idPedidoTienda = 0;
	private String cuando = "";
	private double valor = 0.0;
	private String cajero = "";
	private List<Linea> lineas = new ArrayList<Linea>();

	/** false cuando la tienda no contestó: el pedido se muestra igual, pero sin renglones. */
	private boolean detalleDisponible = false;
	private String notaDetalle = "";

	public PedidoFidelizacionDetalle() {
	}

	public int getIdTienda() {
		return idTienda;
	}

	public void setIdTienda(final int idTienda) {
		this.idTienda = idTienda;
	}

	public String getNombreTienda() {
		return nombreTienda;
	}

	public void setNombreTienda(final String nombreTienda) {
		this.nombreTienda = nombreTienda == null ? "" : nombreTienda.trim();
	}

	public int getIdPedidoTienda() {
		return idPedidoTienda;
	}

	public void setIdPedidoTienda(final int idPedidoTienda) {
		this.idPedidoTienda = idPedidoTienda;
	}

	public String getCuando() {
		return cuando;
	}

	public void setCuando(final String cuando) {
		this.cuando = cuando == null ? "" : cuando.trim();
	}

	public double getValor() {
		return valor;
	}

	public void setValor(final double valor) {
		this.valor = valor;
	}

	public String getCajero() {
		return cajero;
	}

	public void setCajero(final String cajero) {
		this.cajero = cajero == null ? "" : cajero.trim();
	}

	public List<Linea> getLineas() {
		return lineas;
	}

	public void setLineas(final List<Linea> lineas) {
		this.lineas = lineas == null ? new ArrayList<Linea>() : lineas;
	}

	public void agregarLinea(final Linea linea) {
		if (linea != null) {
			this.lineas.add(linea);
		}
	}

	public boolean isDetalleDisponible() {
		return detalleDisponible;
	}

	public void setDetalleDisponible(final boolean detalleDisponible) {
		this.detalleDisponible = detalleDisponible;
	}

	public String getNotaDetalle() {
		return notaDetalle;
	}

	public void setNotaDetalle(final String notaDetalle) {
		this.notaDetalle = notaDetalle == null ? "" : notaDetalle.trim();
	}

	/** Si el pedido lleva al menos una pizza. Es la distinción que pidió Juan David. */
	public boolean isTraePizza() {
		for (int i = 0; i < lineas.size(); i++) {
			if (TIPO_PIZZA.equalsIgnoreCase(lineas.get(i).getTipoProducto())) {
				return true;
			}
		}
		return false;
	}

	/** Cuántas unidades de pizza lleva, sumando los renglones de tipo 'P'. */
	public int getCantidadPizzas() {
		double total = 0.0;
		for (int i = 0; i < lineas.size(); i++) {
			if (TIPO_PIZZA.equalsIgnoreCase(lineas.get(i).getTipoProducto())) {
				total += lineas.get(i).getCantidad();
			}
		}
		return (int) Math.round(total);
	}

	/**
	 * Resumen corto del pedido, para cuando no cabe la lista completa:
	 * "2 pizzas + 3 renglones más" o "solo bebidas y acompañamientos".
	 */
	public String getResumen() {
		if (!detalleDisponible) {
			return notaDetalle.isEmpty() ? "sin detalle" : notaDetalle;
		}
		if (lineas.isEmpty()) {
			return "sin renglones";
		}
		final int pizzas = getCantidadPizzas();
		if (pizzas <= 0) {
			return "sin pizza";
		}
		return pizzas + (pizzas == 1 ? " pizza" : " pizzas");
	}
}
