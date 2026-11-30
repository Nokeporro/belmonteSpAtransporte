package cl.belmontespa.transporte.validation;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Pone entradas equivalentes en un formato común para que espacios, guiones o mayúsculas no creen diferencias.
 */
public final class Normalizar {

	private static final Pattern SEPARADORES_TELEFONO = Pattern.compile("[\\s\\-()]");
	private static final Pattern NUEVE_DIGITOS = Pattern.compile("[0-9]{9}");
	private static final Pattern PUNTOS_Y_ESPACIOS = Pattern.compile("[.\\s]");
	private static final Pattern ESPACIOS_Y_GUIONES = Pattern.compile("[\\s-]");
	private static final Pattern ESPACIOS = Pattern.compile("\\s");

	private Normalizar() {
	}

	// Quita espacios de los extremos y conserva null cuando el campo no fue enviado.
	public static String texto(String valor) {
		return valor == null ? null : valor.strip();
	}

	// Quita espacios externos y convierte a minúsculas para comparar cuentas de forma consistente.
	public static String correo(String valor) {
		return valor == null ? null : valor.strip().toLowerCase(Locale.ROOT);
	}

	// Limpia separadores y agrega +56 cuando se recibieron los nueve dígitos locales.
	public static String telefono(String valor) {
		if (valor == null) {
			return null;
		}
		String limpio = SEPARADORES_TELEFONO.matcher(valor).replaceAll("");
		if (limpio.isEmpty()) {
			return null;
		}
		return NUEVE_DIGITOS.matcher(limpio).matches() ? "+56" + limpio : limpio;
	}

	// Quita espacios y guiones y pasa a mayúsculas antes de revisar el formato.
	public static String patente(String valor) {
		return valor == null ? null : ESPACIOS_Y_GUIONES.matcher(valor).replaceAll("").toUpperCase(Locale.ROOT);
	}

	// Quita espacios y pasa el código hexadecimal a mayúsculas.
	public static String codigoAbordaje(String valor) {
		return valor == null ? null : ESPACIOS.matcher(valor).replaceAll("").toUpperCase(Locale.ROOT);
	}

	// Quita puntos y espacios y agrega el guion antes del dígito verificador si faltaba.
	public static String rut(String valor) {
		if (valor == null) {
			return null;
		}
		String limpio = PUNTOS_Y_ESPACIOS.matcher(valor).replaceAll("").toUpperCase(Locale.ROOT);
		int largo = limpio.length();
		if (largo > 1 && limpio.indexOf('-') < 0) {
			limpio = limpio.substring(0, largo - 1) + "-" + limpio.substring(largo - 1);
		}
		return limpio;
	}

	// Quita espacios y unifica mayúsculas; un texto vacío se trata como vuelo no indicado.
	public static String numeroVuelo(String valor) {
		if (valor == null) {
			return null;
		}
		String limpio = ESPACIOS.matcher(valor).replaceAll("").toUpperCase(Locale.ROOT);
		return limpio.isEmpty() ? null : limpio;
	}
}
