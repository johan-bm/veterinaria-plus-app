package com.veterinariaplus.app.api;

import com.veterinariaplus.app.dto.CitaDTO;
import com.veterinariaplus.app.modelo.Cita;
import com.veterinariaplus.app.servicio.CitaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

/**
 * API REST de citas: consulta y agenda con validación de disponibilidad (RF-03, RF-09).
 */
@RestController
@RequestMapping("/api/citas")
public class CitaApiController {

    private final CitaService citaService;

    public CitaApiController(CitaService citaService) {
        this.citaService = citaService;
    }

    /**
     * Lista las citas; si se indican {@code desde} y {@code hasta} (AAAA-MM-DD) filtra por ese rango.
     */
    @GetMapping
    public List<CitaRespuesta> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        List<Cita> citas = (desde != null && hasta != null)
                ? citaService.buscarPorRangoDeFechas(desde, hasta)
                : citaService.buscarTodas();
        return citas.stream().map(CitaRespuesta::desde).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<CitaRespuesta> obtener(@PathVariable Long id) {
        return citaService.buscarPorId(id)
                .map(CitaRespuesta::desde)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Agenda una cita. Responde 409 si el veterinario ya tiene otra en ese horario.
     */
    @PostMapping
    public ResponseEntity<CitaRespuesta> agendar(@Valid @RequestBody CitaDTO dto) {
        dto.setId(null);
        CitaRespuesta creada = CitaRespuesta.desde(citaService.agendar(dto));
        return ResponseEntity.created(URI.create("/api/citas/" + creada.id())).body(creada);
    }
}
