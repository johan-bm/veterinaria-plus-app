package com.veterinariaplus.app.api;

import com.veterinariaplus.app.modelo.Medicamento;
import com.veterinariaplus.app.servicio.MedicamentoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de la API REST de medicamentos.
 */
@WebMvcTest(MedicamentoApiController.class)
@Import(ApiExceptionHandler.class)
@DisplayName("MedicamentoApiController")
class MedicamentoApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MedicamentoService medicamentoService;

    @Test
    @DisplayName("GET /api/medicamentos devuelve el catálogo con el indicador de stock bajo")
    void listar() throws Exception {
        Medicamento amoxicilina = new Medicamento("Amoxicilina", "Amoxicilina trihidratada", 20, 5);
        when(medicamentoService.buscarTodos()).thenReturn(List.of(amoxicilina));

        mockMvc.perform(get("/api/medicamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Amoxicilina"))
                .andExpect(jsonPath("$[0].stockBajo").value(false));
    }

    @Test
    @DisplayName("GET /api/medicamentos/stock-bajo devuelve solo los que están bajo el mínimo")
    void stockBajo() throws Exception {
        Medicamento ibuprofeno = new Medicamento("Ibuprofeno", "Ibuprofeno", 2, 5);
        when(medicamentoService.buscarConStockBajo()).thenReturn(List.of(ibuprofeno));

        mockMvc.perform(get("/api/medicamentos/stock-bajo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].stockBajo").value(true));
    }
}
