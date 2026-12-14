package utilidadesSer;

import java.util.ArrayList;
import java.util.List;

import ModeloSer.Tienda;

/**
 * Renueva el token de factura electronica y lo lleva a todas las tiendas.
 *
 * La regla que lo hace seguro: el token anterior NO se anula hasta que todas las
 * tiendas tienen el nuevo. En Matias pedir un token nuevo no anula los
 * anteriores (cerrar sesion anula solo el token con el que se cierra), asi que
 * una tienda que quede pendiente sigue facturando con el que ya tenia. Antes se
 * cerraba la sesion primero: si despues fallaba el login, o una tienda no
 * contestaba, se quedaban sin poder facturar.
 *
 * Todo lo que toca afuera entra por {@link Entorno}, para poder probar los
 * fallos sin proveedor ni tiendas.
 */
public class RenovadorTokenMatias {

	/** Resultado de intentar poner el token en una tienda. */
	public enum Estado {
		AL_DIA, SIN_PARAMETRO, FALLO
	}

	public interface Entorno {
		/** El token que el central tiene guardado; vacio si no hay. */
		String tokenActual();

		/** Inicia sesion en el proveedor; vacio si no se pudo. */
		String pedirTokenNuevo();

		/** true solo si el proveedor responde que ese token no sirve. */
		boolean tokenRechazado(String token);

		boolean guardarTokenCentral(String token);

		void revocar(String token);

		List<Tienda> tiendas();

		Estado actualizarTienda(Tienda tienda, String token);

		void registrar(Tienda tienda, Estado estado);

		void avisar(String asunto, String mensajeHtml);

		void esperarMinutos(long minutos);

		long ahoraMinutos();
	}

	/** La tarea corre cada semana: se rinde antes de encontrarse con la siguiente. */
	static final long PLAZO_MINUTOS = 6 * 24 * 60;
	static final long RECORDAR_CADA_MINUTOS = 24 * 60;
	static final long ESPERA_LOGIN_CORTA = 5;
	static final long ESPERA_LARGA = 60;
	static final int INTENTOS_CORTOS = 12;

	private final Entorno entorno;

	public RenovadorTokenMatias(Entorno entorno) {
		this.entorno = entorno;
	}

	/**
	 * @param pedirNuevo false para solo repartir el que ya tiene el central, sin
	 *                   iniciar sesion (para despues de arreglar una tienda).
	 */
	public void ejecutar(boolean pedirNuevo) {
		long limite = entorno.ahoraMinutos() + PLAZO_MINUTOS;
		String anterior = entorno.tokenActual();
		if (pedirNuevo && !renovar(anterior, limite)) {
			return;
		}
		repartir(anterior, limite);
	}

	private boolean renovar(String anterior, long limite) {
		int intentos = 0;
		long ultimoAviso = -1;
		while (true) {
			String nuevo = entorno.pedirTokenNuevo();
			if (nuevo != null && !nuevo.isEmpty() && !entorno.tokenRechazado(nuevo)
					&& entorno.guardarTokenCentral(nuevo)) {
				return true;
			}
			intentos++;
			long ahora = entorno.ahoraMinutos();
			boolean seAcabo = ahora >= limite;
			if (seAcabo || ultimoAviso < 0 || ahora - ultimoAviso >= RECORDAR_CADA_MINUTOS) {
				boolean anteriorMuerto = anterior.isEmpty() || entorno.tokenRechazado(anterior);
				entorno.avisar("ERROR TOKEN FACTURA ELECTRONICA: NO SE HA PODIDO RENOVAR",
						"Van " + intentos + " intentos sin obtener un token nuevo.<br>"
								+ (anteriorMuerto
										? "<b>URGENTE: el token actual tampoco sirve. Las tiendas NO pueden facturar electr&oacute;nicamente.</b><br>"
										: "Las tiendas siguen facturando con el token anterior.<br>")
								+ (seAcabo ? "Se dej&oacute; de intentar. Revise la cuenta de Matias."
										: "El proceso sigue intentando."));
				ultimoAviso = ahora;
			}
			if (seAcabo) {
				return false;
			}
			entorno.esperarMinutos(intentos < INTENTOS_CORTOS ? ESPERA_LOGIN_CORTA : ESPERA_LARGA);
		}
	}

	private void repartir(String anterior, long limite) {
		List<Tienda> pendientes = new ArrayList<Tienda>();
		for (Tienda tienda : entorno.tiendas()) {
			if (tienda.getHostBD() != null && !tienda.getHostBD().isEmpty()) {
				pendientes.add(tienda);
			}
		}
		if (pendientes.isEmpty()) {
			// Sin lista no se sabe quien sigue con el anterior: no se anula nada.
			entorno.avisar("ERROR TOKEN FACTURA ELECTRONICA: NO HAY TIENDAS",
					"No se pudo leer la lista de tiendas. No se anul&oacute; el token anterior.");
			return;
		}
		StringBuilder alDia = new StringBuilder();
		long ultimoAviso = -1;
		while (true) {
			// Se lee en cada vuelta: si otra corrida renovo, va el mas reciente.
			String token = entorno.tokenActual();
			if (!token.isEmpty()) {
				List<Tienda> siguen = new ArrayList<Tienda>();
				for (Tienda tienda : pendientes) {
					Estado estado = entorno.actualizarTienda(tienda, token);
					entorno.registrar(tienda, estado);
					if (estado == Estado.FALLO) {
						siguen.add(tienda);
					} else {
						alDia.append(tienda.getNombreTienda())
								.append(estado == Estado.AL_DIA ? " EXITOSO<br>" : " SIN PARAMETRO (no factura)<br>");
					}
				}
				pendientes = siguen;
			}
			if (pendientes.isEmpty()) {
				break;
			}
			long ahora = entorno.ahoraMinutos();
			boolean seAcabo = ahora >= limite;
			if (seAcabo || ultimoAviso < 0 || ahora - ultimoAviso >= RECORDAR_CADA_MINUTOS) {
				StringBuilder faltan = new StringBuilder();
				for (Tienda tienda : pendientes) {
					faltan.append(tienda.getNombreTienda()).append(" PENDIENTE<br>");
				}
				entorno.avisar("TOKEN FACTURA ELECTRONICA: HAY TIENDAS PENDIENTES",
						faltan + "<br>Siguen facturando con el token anterior, que no se ha anulado.<br>"
								+ (seAcabo ? "Se dej&oacute; de intentar; la pr&oacute;xima renovaci&oacute;n las vuelve a incluir."
										: "Se intenta de nuevo cada hora y se avisa cuando queden al d&iacute;a.")
								+ "<br><br>Ya actualizadas:<br>" + alDia);
				ultimoAviso = ahora;
			}
			if (seAcabo) {
				return;
			}
			entorno.esperarMinutos(ESPERA_LARGA);
		}
		if (!anterior.isEmpty() && !anterior.equals(entorno.tokenActual())) {
			entorno.revocar(anterior);
		}
		entorno.avisar("INFORME ACTUALIZACION TOKEN FACTURA ELECTRONICA",
				"Todas las tiendas quedaron al d&iacute;a.<br><br>" + alDia);
	}
}
