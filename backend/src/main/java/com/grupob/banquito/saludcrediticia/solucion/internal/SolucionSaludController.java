package com.grupob.banquito.saludcrediticia.solucion.internal;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analista/salud")
class SolucionSaludController {

    private final SolucionSaludService servicio;

    SolucionSaludController(SolucionSaludService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/operaciones/{idOperacion}/refinanciamiento")
    SimulacionRefinanciamiento simular(@PathVariable Integer idOperacion,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestHeader("X-Identificacion") String usuario) {
        return servicio.simularRefinanciamiento(idOperacion, fecha == null ? LocalDate.now() : fecha, usuario);
    }

    @PostMapping("/operaciones/{idOperacion}/refinanciamiento")
    @ResponseStatus(HttpStatus.CREATED)
    RespuestaRefinanciamiento refinanciar(@PathVariable Integer idOperacion, @Valid @RequestBody PeticionRefinanciamiento peticion,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestHeader("X-Identificacion") String usuario) {
        return servicio.refinanciar(idOperacion, peticion, fecha == null ? LocalDate.now() : fecha, usuario);
    }

    @PostMapping("/operaciones/{idOperacion}/reestructuracion")
    @ResponseStatus(HttpStatus.CREATED)
    RespuestaReestructuracion reestructurar(@PathVariable Integer idOperacion, @Valid @RequestBody PeticionReestructuracion peticion,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestHeader("X-Identificacion") String usuario) {
        return servicio.reestructurar(idOperacion, peticion, fecha == null ? LocalDate.now() : fecha, usuario);
    }

    @GetMapping("/refinanciamientos")
    List<Refinanciamiento> refinanciamientos() {
        return servicio.ultimosRefinanciamientos();
    }

    @GetMapping("/reestructuraciones")
    List<Reestructuracion> reestructuraciones() {
        return servicio.ultimasReestructuraciones();
    }
}
