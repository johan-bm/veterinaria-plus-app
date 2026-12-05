package com.veterinariaplus.app.api;

import com.veterinariaplus.app.modelo.Medicamento;

/**
 * Representación JSON de un medicamento en la API REST.
 */
public record MedicamentoRespuesta(
        Long id,
        String nombre,
        String principioActivo,
        Integer stock,
        Integer stockMinimo,
        boolean stockBajo) {

    public static MedicamentoRespuesta desde(Medicamento medicamento) {
        return new MedicamentoRespuesta(
                medicamento.getId(),
                medicamento.getNombre(),
                medicamento.getPrincipioActivo(),
                medicamento.getStock(),
                medicamento.getStockMinimo(),
                medicamento.isStockBajo());
    }
}
