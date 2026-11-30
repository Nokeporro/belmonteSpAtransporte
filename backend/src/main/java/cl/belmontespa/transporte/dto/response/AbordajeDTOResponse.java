package cl.belmontespa.transporte.dto.response;

import java.time.LocalDateTime;

/**
 * Devuelve solo la hora de subida confirmada; no revela el documento ni otros datos del viaje.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record AbordajeDTOResponse(LocalDateTime fhAbordaje) {}
