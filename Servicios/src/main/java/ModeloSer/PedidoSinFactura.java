package ModeloSer;

import java.sql.Timestamp;

/** Un pedido que la tienda intento facturar y sigue sin factura electronica. */
public class PedidoSinFactura {
	public int idPedidoTienda;
	/** yyyy-MM-dd */
	public String fechaPedido;
	public double valor;
	/** Codigo de respuesta del proveedor; 0 si no hubo respuesta. */
	public int codigo;
	public String motivo;
	/** true solo cuando es seguro que no quedo facturado en el proveedor. */
	public boolean reintentable;
	public Timestamp ultimoIntento;
}
