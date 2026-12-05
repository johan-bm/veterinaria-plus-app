package com.veterinariaplus.app.api;

import com.veterinariaplus.app.modelo.Especie;
import com.veterinariaplus.app.modelo.Mascota;
import com.veterinariaplus.app.modelo.Propietario;
import com.veterinariaplus.app.servicio.MascotaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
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
 * Pruebas de la API REST de mascotas.
 */
@WebMvcTest(MascotaApiController.class)
@Import(ApiExceptionHandler.class)
@DisplayName("MascotaApiController")
class MascotaApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MascotaService mascotaService;

    private Mascota firulais() {
        Especie canino = new Especie("Canino", "Perros");
        Propietario propietario = new Propietario("Ana", "Lopez", "7221234567", "ana@correo.com", "Toluca");
        propietario.setId(1L);
        Mascota mascota = new Mascota("Firulais", canino, "Criollo", LocalDate.of(2020, 5, 10),
                Mascota.Sexo.MACHO, propietario);
        mascota.setId(7L);
        return mascota;
    }

    @Test
    @DisplayName("GET /api/mascotas devuelve la lista en JSON")
    void listar() throws Exception {
        when(mascotaService.buscar(null)).thenReturn(List.of(firulais()));

        mockMvc.perform(get("/api/mascotas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].nombre").value("Firulais"))
                .andExpect(jsonPath("$[0].especie").value("Canino"))
                .andExpect(jsonPath("$[0].propietario").value("Ana Lopez"));
    }

    @Test
    @DisplayName("GET /api/mascotas?texto= pasa el texto de búsqueda al servicio")
    void buscarPorTexto() throws Exception {
        when(mascotaService.buscar("firu")).thenReturn(List.of(firulais()));

        mockMvc.perform(get("/api/mascotas").param("texto", "firu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(mascotaService).buscar("firu");
    }

    @Test
    @DisplayName("GET /api/mascotas/{id} devuelve la mascota cuando existe")
    void obtenerExistente() throws Exception {
        when(mascotaService.buscarPorId(7L)).thenReturn(Optional.of(firulais()));

        mockMvc.perform(get("/api/mascotas/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Firulais"));
    }

    @Test
    @DisplayName("GET /api/mascotas/{id} responde 404 cuando no existe")
    void obtenerInexistente() throws Exception {
        when(mascotaService.buscarPorId(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/mascotas/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/mascotas crea la mascota y responde 201 con su ubicación")
    void crear() throws Exception {
        when(mascotaService.guardarDesdeDto(any())).thenReturn(firulais());

        mockMvc.perform(post("/api/mascotas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Firulais\",\"especieId\":1,\"propietarioId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/mascotas/7"))
                .andExpect(jsonPath("$.nombre").value("Firulais"));
    }

    @Test
    @DisplayName("POST /api/mascotas responde 400 con el detalle de los campos inválidos")
    void crearConDatosInvalidos() throws Exception {
        mockMvc.perform(post("/api/mascotas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"especieId\":1,\"propietarioId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists());
    }
}
