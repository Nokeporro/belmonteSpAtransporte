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
import java.util.regex.Pattern;

@Documented
@Constraint(validatedBy = Rut.Validador.class)
@Target({ METHOD, FIELD, ANNOTATION_TYPE, CONSTRUCTOR, PARAMETER, TYPE_USE })
@Retention(RUNTIME)
/**
 * Marca de validación que exige formato de RUT y dígito verificador correcto.
 */
public @interface Rut {

	// Mensaje que verá el cliente si esta validación falla.
	String message() default "{validacion.rut}";

	// Permite activar esta validación por grupos; vacío usa el grupo habitual.
	Class<?>[] groups() default {};

	// Espacio estándar para información adicional de la validación; aquí no se utiliza.
	Class<? extends Payload>[] payload() default {};

	// Spring ejecuta esta clase cuando encuentra la marca de validación en un campo de entrada.
	class Validador implements ConstraintValidator<Rut, String> {

		private static final Pattern FORMATO = Pattern.compile("[0-9]{7,8}-[0-9K]");

		@Override
		// Valida formato y dígito; null se deja a otras marcas como @NotBlank.
		public boolean isValid(String valor, ConstraintValidatorContext context) {
			if (valor == null) {
				return true;
			}
			if (!FORMATO.matcher(valor).matches()) {
				return false;
			}
			int guion = valor.length() - 2;
			return Reglas.digitoVerificador(valor.substring(0, guion)) == valor.charAt(guion + 1);
		}
	}
}
