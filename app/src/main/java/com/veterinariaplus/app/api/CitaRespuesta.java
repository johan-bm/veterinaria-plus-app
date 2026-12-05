package com.veterinariaplus.app.api;

import com.veterinariaplus.app.modelo.Cita;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Representación JSON de una cita en la API REST.
 */
public record CitaRespuesta(
        Long id,
        Long mascotaId,
        String mascota,
        Long veterinarioId,
        String veterinario,
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin,
        Cita.EstadoCita estado,
        String motivo) {

    public static CitaRespuesta desde(Cita cita) {
        return new CitaRespuesta(
                cita.getId(),
                cita.getMascota().getId(),
                cita.getMascota().getNombre(),
                cita.getVeterinario().getId(),
                cita.getVeterinario().getNombreCompleto(),
                cita.getFechaCita(),
                cita.getHoraInicio(),
                cita.getHoraFin(),
                cita.getEstado(),
                cita.getMotivo());
    }
}
