package com.veterinariaplus.app.api;

import com.veterinariaplus.app.dto.MascotaDTO;
import com.veterinariaplus.app.servicio.MascotaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * API REST de mascotas: consulta, búsqueda y alta (RF-01, RF-06).
 */
@RestController
@RequestMapping("/api/mascotas")
public class MascotaApiController {

    private final MascotaService mascotaService;

    public MascotaApiController(MascotaService mascotaService) {
        this.mascotaService = mascotaService;
    }

    /**
     * Lista las mascotas; con {@code texto} filtra por nombre, especie o propietario.
     */
    @GetMapping
    public List<MascotaRespuesta> listar(@RequestParam(required = false) String texto) {
        return mascotaService.buscar(texto).stream().map(MascotaRespuesta::desde).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<MascotaRespuesta> obtener(@PathVariable Long id) {
        return mascotaService.buscarPorId(id)
                .map(MascotaRespuesta::desde)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<MascotaRespuesta> crear(@Valid @RequestBody MascotaDTO dto) {
        dto.setId(null);
        MascotaRespuesta creada = MascotaRespuesta.desde(mascotaService.guardarDesdeDto(dto));
        return ResponseEntity.created(URI.create("/api/mascotas/" + creada.id())).body(creada);
    }
}
