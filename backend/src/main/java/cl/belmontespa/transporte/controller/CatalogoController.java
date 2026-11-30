package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.response.CatalogosDTOResponse;
import cl.belmontespa.transporte.service.CatalogoService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/catalogos")
/**
 * Entrega las opciones de los formularios en una sola ruta de consulta.
 */
public class CatalogoController {
    private final CatalogoService service;
    // Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
    public CatalogoController(CatalogoService service) { this.service = service; }
    @GetMapping
    // Consulta los catálogos que necesita la app para llenar sus selectores.
    public CatalogosDTOResponse obtener() { return service.obtener(); }
}
