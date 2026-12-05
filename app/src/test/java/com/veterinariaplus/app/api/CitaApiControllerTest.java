package com.veterinariaplus.app.api;

import com.veterinariaplus.app.excepcion.ReglaDeNegocioException;
import com.veterinariaplus.app.modelo.Cita;
import com.veterinariaplus.app.modelo.Especie;
import com.veterinariaplus.app.modelo.Mascota;
import com.veterinariaplus.app.modelo.Propietario;
import com.veterinariaplus.app.modelo.Veterinario;
import com.veterinariaplus.app.servicio.CitaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de la API REST de citas.
 */
@WebMvcTest(CitaApiController.class)
@Import(ApiExceptionHandler.class)
@DisplayName("CitaApiController")
class CitaApiControllerTest {

    private static final String CITA_JSON = """
            {"mascotaId":1,"veterinarioId":2,"fechaCita":"2099-01-15",
             "horaInicio":"10:00","horaFin":"10:30","motivo":"Revisión"}""";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CitaService citaService;

    private Cita cita() {
        Propietario propietario = new Propietario("Ana", "Lopez", "7221234567", "ana@correo.com", "Toluca");
        propietario.setId(1L);
        Mascota mascota = new Mascota("Firulais", new Especie("Canino", "Perros"), "Criollo",
                LocalDate.of(2020, 5, 10), Mascota.Sexo.MACHO, propietario);
        mascota.setId(1L);
        Veterinario veterinario = new Veterinario("Luis", "Perez", "CED123", null);
        veterinario.setId(2L);
        Cita cita = new Cita(mascota, veterinario, LocalDate.of(2099, 1, 15),
                LocalTime.of(10, 0), LocalTime.of(10, 30), "Revisión");
        cita.setId(5L);
        return cita;
    }

    @Test
    @DisplayName("GET /api/citas devuelve todas las citas en JSON")
    void listar() throws Exception {
        when(citaService.buscarTodas()).thenReturn(List.of(cita()));

        mockMvc.perform(get("/api/citas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].mascota").value("Firulais"))
                .andExpect(jsonPath("$[0].veterinario").value("Dr(a). Luis Perez"))
                .andExpect(jsonPath("$[0].estado").value("AGENDADA"));
    }

    @Test
    @DisplayName("GET /api/citas con desde y hasta filtra por rango de fechas")
    void listarPorRango() throws Exception {
        LocalDate desde = LocalDate.of(2099, 1, 1);
        LocalDate hasta = LocalDate.of(2099, 1, 31);
        when(citaService.buscarPorRangoDeFechas(desde, hasta)).thenReturn(List.of(cita()));

        mockMvc.perform(get("/api/citas").param("desde", "2099-01-01").param("hasta", "2099-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(citaService).buscarPorRangoDeFechas(desde, hasta);
    }

    @Test
    @DisplayName("GET /api/citas/{id} responde 404 cuando no existe")
    void obtenerInexistente() throws Exception {
        when(citaService.buscarPorId(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/citas/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/citas agenda la cita y responde 201")
    void agendar() throws Exception {
        when(citaService.agendar(any())).thenReturn(cita());

        mockMvc.perform(post("/api/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CITA_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/citas/5"))
                .andExpect(jsonPath("$.estado").value("AGENDADA"));
    }

    @Test
    @DisplayName("POST /api/citas responde 409 cuando el horario se empalma")
    void agendarConEmpalme() throws Exception {
        when(citaService.agendar(any()))
                .thenThrow(new ReglaDeNegocioException("El veterinario ya tiene una cita agendada en ese horario"));

        mockMvc.perform(post("/api/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CITA_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("El veterinario ya tiene una cita agendada en ese horario"));
    }

    @Test
    @DisplayName("POST /api/citas responde 400 cuando faltan datos obligatorios")
    void agendarConDatosInvalidos() throws Exception {
        mockMvc.perform(post("/api/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Revisión\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.mascotaId").exists());
    }
}
