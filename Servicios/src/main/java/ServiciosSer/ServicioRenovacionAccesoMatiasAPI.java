package ServiciosSer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import CapaDAOSer.GeneralDAO;
import CapaDAOSer.ParametrosDAO;
import CapaDAOSer.TiendaDAO;
import ConexionSer.ConexionBaseDatos;
import ModeloSer.Correo;
import ModeloSer.CorreoElectronico;
import ModeloSer.Tienda;
import capaControladorCC.PedidoCtrl;
import capaDAOCC.IntegracionCRMDAO;
import capaModeloCC.IntegracionCRM;
import okhttp3.Request;
import okhttp3.Response;
import utilidadesSer.ControladorEnvioCorreo;
import utilidadesSer.RenovadorTokenMatias;

/**
 * Renueva el token de Matias (factura electronica) y lo reparte a las tiendas.
 * Corre por cron los lunes a las 00:30. Si algo falla se queda reintentando
 * (maximo 6 dias); las reglas estan en {@link RenovadorTokenMatias}.
 *
 * Con el argumento "pendientes" no pide token nuevo: solo reparte el que tiene
 * el central.
 */
public class ServicioRenovacionAccesoMatiasAPI {

	private static final String URL_MATIAS = "https://api-v2.matias-api.com/api/ubl2.1/auth/";

	public static void main(String[] args) {
		boolean pedirNuevo = !(args.length > 0 && args[0].equalsIgnoreCase("pendientes"));
		new RenovadorTokenMatias(new Real()).ejecutar(pedirNuevo);
	}

	private static final class Real implements RenovadorTokenMatias.Entorno {
		private final PedidoCtrl pedCtrl = new PedidoCtrl();

		private IntegracionCRM matias() {
			return IntegracionCRMDAO.obtenerInformacionIntegracion("MATIAS");
		}

		public String tokenActual() {
			String token = matias().getAccessToken();
			return token == null ? "" : token;
		}

		public String pedirTokenNuevo() {
			IntegracionCRM integracion = matias();
			return pedCtrl.loginAPIMatias(integracion.getFreshToken(), integracion.getClientID());
		}

		public boolean tokenRechazado(String token) {
			Request consulta = new Request.Builder().url(URL_MATIAS + "user").get()
					.addHeader("Accept", "application/json").addHeader("Authorization", "Bearer " + token).build();
			try (Response respuesta = utilidadesCC.ClientesHttp.ok().newCall(consulta).execute()) {
				return respuesta.code() == 401;
			} catch (Exception e) {
				// Sin respuesta no se puede decir que el token este malo.
				System.out.println("No se pudo validar el token: " + e);
				return false;
			}
		}

		public boolean guardarTokenCentral(String token) {
			IntegracionCRMDAO.actualizarTokenIntegracionCRM("MATIAS", token, matias().getFreshToken());
			return token.equals(tokenActual());
		}

		public void revocar(String token) {
			boolean cerrado = pedCtrl.logoutAPIMatias(token);
			System.out.println("Token anterior anulado: " + cerrado);
		}

		public List<Tienda> tiendas() {
			return TiendaDAO.obtenerTiendasLocal();
		}

		public RenovadorTokenMatias.Estado actualizarTienda(Tienda tienda, String token) {
			int resultado = ParametrosDAO.ponerSecretoTiendaRemota(tienda.getHostBD(), "MATIASAPITOKEN", token);
			System.out.println(new Date() + " " + tienda.getNombreTienda() + " -> " + resultado);
			if (resultado > 0) {
				return RenovadorTokenMatias.Estado.AL_DIA;
			}
			return resultado == 0 ? RenovadorTokenMatias.Estado.SIN_PARAMETRO : RenovadorTokenMatias.Estado.FALLO;
		}

		/** Registro de como quedo cada tienda. Si la tabla no esta, el proceso sigue. */
		public void registrar(Tienda tienda, RenovadorTokenMatias.Estado estado) {
			String sql = "insert into matias_token_tienda (idtienda, tienda, estado, intentos, pendiente_desde, ultimo_intento) "
					+ "values (?, ?, ?, ?, if(? = 'FALLO', now(), null), now()) "
					+ "on duplicate key update tienda = values(tienda), estado = values(estado), "
					+ "intentos = if(values(estado) = 'FALLO', intentos + 1, 0), "
					+ "pendiente_desde = if(values(estado) = 'FALLO', coalesce(pendiente_desde, now()), null), "
					+ "ultimo_intento = now()";
			try (Connection con = new ConexionBaseDatos().obtenerConexionBDContactLocal();
					PreparedStatement ps = con.prepareStatement(sql)) {
				ps.setInt(1, tienda.getIdTienda());
				ps.setString(2, tienda.getNombreTienda());
				ps.setString(3, estado.name());
				ps.setInt(4, estado == RenovadorTokenMatias.Estado.FALLO ? 1 : 0);
				ps.setString(5, estado.name());
				ps.executeUpdate();
			} catch (Exception e) {
				System.out.println("No se pudo registrar la tienda " + tienda.getNombreTienda() + ": " + e);
			}
		}

		public void avisar(String asunto, String mensajeHtml) {
			System.out.println(new Date() + " " + asunto);
			try {
				ArrayList correos = GeneralDAO.obtenerCorreosParametro("REPESTADISTICASSEMANAL");
				CorreoElectronico cuenta = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
						"CLAVECORREOREPORTE");
				Correo correo = new Correo();
				correo.setAsunto(asunto + " " + new Date());
				correo.setContrasena(cuenta.getClaveCorreo());
				correo.setUsuarioCorreo(cuenta.getCuentaCorreo());
				correo.setMensaje(mensajeHtml);
				new ControladorEnvioCorreo(correo, correos).enviarCorreoHTML();
			} catch (Exception e) {
				// Un correo caido no puede parar los reintentos.
				System.out.println("No se pudo enviar el correo: " + e);
			}
		}

		public void esperarMinutos(long minutos) {
			try {
				Thread.sleep(minutos * 60000L);
			} catch (InterruptedException e) {
				throw new IllegalStateException("Proceso interrumpido", e);
			}
		}

		public long ahoraMinutos() {
			return System.currentTimeMillis() / 60000L;
		}
	}
}
