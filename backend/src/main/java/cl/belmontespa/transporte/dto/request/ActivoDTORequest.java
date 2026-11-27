package cl.belmontespa.transporte.dto.request;

import jakarta.validation.constraints.NotNull;

/**
 * Indica si un conductor o vehículo debe quedar activo; @NotNull obliga a enviar true o false.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record ActivoDTORequest(@NotNull Boolean activo) {
}
