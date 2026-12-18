package com.grupob.banquito.saludcrediticia.expediente.internal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Expedientes de Salud", description = "Bandeja de expedientes de salud crediticia, mora diaria y casos de castigo")
@RestController
@RequestMapping("/api/analista/salud")
public class ExpedienteSaludController {

    private final GestionExpedienteService gestionExpedienteService;

    public ExpedienteSaludController(GestionExpedienteService gestionExpedienteService) {
        this.gestionExpedienteService = gestionExpedienteService;
    }

    @Operation(summary = "Lista los expedientes de salud crediticia con filtros opcionales por estado y tramo")
    @GetMapping("/expedientes")
    public Page<RespuestaExpedienteSalud> consultarExpedientes(
            @RequestParam(required = false) EstadoExpedienteSalud estado,
            @RequestParam(required = false) String tramoCodigo,
            Pageable paginacion) {
        return gestionExpedienteService.consultarExpedientes(estado, tramoCodigo, paginacion);
    }

    @Operation(summary = "Obtiene el detalle de salud crediticia, mora diaria y clasificaciones de una operación")
    @GetMapping("/expedientes/operacion/{idOperacion}")
    public RespuestaDetalleExpediente consultarDetallePorOperacion(@PathVariable Integer idOperacion) {
        return gestionExpedienteService.consultarDetallePorOperacion(idOperacion);
    }

    @Operation(summary = "Lista los casos de castigo propuestos y confirmados")
    @GetMapping("/castigos")
    public Page<RespuestaCasoCastigo> consultarCasosCastigo(
            @RequestParam(required = false) EstadoCasoCastigo estado,
            Pageable paginacion) {
        return gestionExpedienteService.consultarCasosCastigo(estado, paginacion);
    }

    @Operation(summary = "Confirma un caso de castigo propuesto")
    @PostMapping("/castigos/{idCasoCastigo}/confirmar")
    public RespuestaCasoCastigo confirmarCastigo(
            @RequestHeader("X-Identificacion") String usuario,
            @PathVariable Integer idCasoCastigo) {
        return gestionExpedienteService.confirmarCastigo(idCasoCastigo, usuario);
    }
}
