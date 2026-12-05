package com.veterinariaplus.app.api;

import com.veterinariaplus.app.servicio.MedicamentoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST de medicamentos: catálogo y alerta de stock bajo (RF-05, RF-12).
 */
@RestController
@RequestMapping("/api/medicamentos")
public class MedicamentoApiController {

    private final MedicamentoService medicamentoService;

    public MedicamentoApiController(MedicamentoService medicamentoService) {
        this.medicamentoService = medicamentoService;
    }

    @GetMapping
    public List<MedicamentoRespuesta> listar() {
        return medicamentoService.buscarTodos().stream().map(MedicamentoRespuesta::desde).toList();
    }

    @GetMapping("/stock-bajo")
    public List<MedicamentoRespuesta> stockBajo() {
        return medicamentoService.buscarConStockBajo().stream().map(MedicamentoRespuesta::desde).toList();
    }
}
