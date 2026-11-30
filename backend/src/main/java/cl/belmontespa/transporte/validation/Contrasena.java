package cl.belmontespa.transporte.validation;

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.CONSTRUCTOR;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.ElementType.TYPE_USE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;

@Documented
@Constraint(validatedBy = Contrasena.Validador.class)
@Target({ METHOD, FIELD, ANNOTATION_TYPE, CONSTRUCTOR, PARAMETER, TYPE_USE })
@Retention(RUNTIME)
/**
 * Marca reutilizable para validar longitud y composición de contraseñas antes de guardarlas con BCrypt.
 */
public @interface Contrasena {

	// Mensaje que verá el cliente si esta validación falla.
	String message() default "{validacion.contrasena.largo}";

	// Permite activar esta validación por grupos; vacío usa el grupo habitual.
	Class<?>[] groups() default {};

	// Espacio estándar para información adicional de la validación; aquí no se utiliza.
	Class<? extends Payload>[] payload() default {};

	// Spring ejecuta esta clase cuando encuentra la marca de validación en un campo de entrada.
	class Validador implements ConstraintValidator<Contrasena, String> {

		static final int MINIMO = 8;
		static final int MAXIMO = 72;

		@Override
		// Deja que @NotBlank controle ausencias y revisa largo, bytes y presencia de letras y dígitos.
		public boolean isValid(String valor, ConstraintValidatorContext context) {
			if (valor == null) {
				return true;
			}
			int caracteres = valor.codePointCount(0, valor.length());
			if (caracteres < MINIMO || caracteres > MAXIMO) {
				return rechazar(context, "{validacion.contrasena.largo}");
			}
			// BCrypt limita bytes, no solo letras: una letra acentuada puede ocupar más de un byte.
			if (valor.getBytes(StandardCharsets.UTF_8).length > MAXIMO) {
				return rechazar(context, "{validacion.contrasena.bytes}");
			}
			boolean conLetra = valor.codePoints().anyMatch(Character::isLetter);
			boolean conDigito = valor.codePoints().anyMatch(Character::isDigit);
			if (!conLetra || !conDigito) {
				return rechazar(context, "{validacion.contrasena.composicion}");
			}
			return true;
		}

		// Cambia el mensaje de validación por el motivo concreto que se detectó.
		private static boolean rechazar(ConstraintValidatorContext context, String mensaje) {
			context.disableDefaultConstraintViolation();
			context.buildConstraintViolationWithTemplate(mensaje).addConstraintViolation();
			return false;
		}
	}
}
