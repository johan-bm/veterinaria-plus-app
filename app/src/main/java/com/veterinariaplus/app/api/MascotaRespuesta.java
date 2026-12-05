package com.veterinariaplus.app.api;

import com.veterinariaplus.app.modelo.Mascota;

import java.time.LocalDate;

/**
 * Representación JSON de una mascota en la API REST.
 */
public record MascotaRespuesta(
        Long id,
        String nombre,
        String especie,
        String raza,
        LocalDate fechaNacimiento,
        Mascota.Sexo sexo,
        Long propietarioId,
        String propietario) {

    public static MascotaRespuesta desde(Mascota mascota) {
        return new MascotaRespuesta(
                mascota.getId(),
                mascota.getNombre(),
                mascota.getEspecie().getNombre(),
                mascota.getRaza(),
                mascota.getFechaNacimiento(),
                mascota.getSexo(),
                mascota.getPropietario().getId(),
                mascota.getPropietario().getNombreCompleto());
    }
}
