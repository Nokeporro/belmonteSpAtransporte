package cl.belmontespa.transporte.dto.response;

import java.util.List;

/**
 * Opciones que llenan los formularios: bancos, medios de pago, recibos y comunas agrupadas por región.
 * DTO es el paquete de datos que viaja entre la app y el servidor.
 */
public record CatalogosDTOResponse(List<Banco> bancos, List<String> mediosPago,
        List<String> tiposRecibo, List<Region> regiones) {
    // Cada banco incluye el código que la app debe devolver al registrar un pago.
    public record Banco(String nombre, Integer codSbif) {}
    // Agrupa las comunas para que los formularios puedan mostrarlas por región.
    public record Region(String nombre, List<String> comunas) {}
}
