package pe.kennyh.sgt;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    private String token(String user, String pass) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + user + "\",\"password\":\"" + pass + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + mapper.readTree(body).get("token").asText();
    }

    private String admin() throws Exception {
        return token("admin", "Admin123!");
    }

    @Test
    void loginConCredencialesInvalidasDevuelve401() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void sinTokenNoHayAcceso() throws Exception {
        mvc.perform(get("/api/transacciones")).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenAlteradoEsRechazado() throws Exception {
        mvc.perform(get("/api/transacciones").header("Authorization", admin() + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listaTransaccionesPaginadasConPanEnmascarado() throws Exception {
        mvc.perform(get("/api/transacciones").param("size", "5").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(5)))
                .andExpect(jsonPath("$.totalElements", greaterThan(300)))
                .andExpect(jsonPath("$.content[0].panEnmascarado", matchesPattern("\\d{6}\\*+\\d{4}")));
    }

    @Test
    void filtraPorEstado() throws Exception {
        mvc.perform(get("/api/transacciones").param("estado", "DENEGADA").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].estado", everyItem(is("DENEGADA"))))
                .andExpect(jsonPath("$.content[0].codigoRespuesta", not("00")));
    }

    @Test
    void analistaNoPuedeCrearComercios() throws Exception {
        mvc.perform(post("/api/comercios")
                        .header("Authorization", token("analista", "Analista123!"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ruc":"20999999991","razonSocial":"Nueva S.A.C.","nombreComercial":"Nueva",
                                 "mcc":"5411","distrito":"Lima"}"""))
                .andExpect(status().isForbidden());
    }

    @Test
    void validaDatosDeEntrada() throws Exception {
        mvc.perform(post("/api/comercios")
                        .header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ruc":"123","razonSocial":"","nombreComercial":"X","mcc":"54"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles", hasSize(3)));
    }

    @Test
    void anulaVentaDelDiaUnaSolaVez() throws Exception {
        String auth = admin();
        String hoy = LocalDate.now(ZoneId.of("America/Lima")).toString();
        String body = mvc.perform(get("/api/transacciones")
                        .param("estado", "APROBADA").param("tipo", "VENTA")
                        .param("desde", hoy).param("hasta", hoy)
                        .header("Authorization", auth))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode venta = mapper.readTree(body).get("content").get(0);
        long id = venta.get("id").asLong();

        mvc.perform(post("/api/transacciones/{id}/anulacion", id)
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Cliente desistió de la compra\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("ANULACION"))
                .andExpect(jsonPath("$.referenciaOrigen").value(venta.get("referencia").asText()));

        mvc.perform(get("/api/transacciones/{id}", id).header("Authorization", auth))
                .andExpect(jsonPath("$.estado").value("REVERSADA"));

        mvc.perform(post("/api/transacciones/{id}/anulacion", id)
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Reintento\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void flujoDeIncidencia() throws Exception {
        String auth = token("analista", "Analista123!");
        String body = mvc.perform(post("/api/incidencias")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"comercioId":1,"tipo":"DOBLE_COBRO","prioridad":"ALTA",
                                 "titulo":"Cliente reporta doble cargo","descripcion":"Dos cargos por el mismo consumo"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo", startsWith("INC-")))
                .andExpect(jsonPath("$.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.creadoPor").value("analista"))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(body).get("id").asLong();

        mvc.perform(patch("/api/incidencias/{id}/estado", id)
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"CERRADA\"}"))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(patch("/api/incidencias/{id}/estado", id)
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"RESUELTA\",\"solucion\":\"Se reversó el segundo cargo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RESUELTA"));
    }

    @Test
    void reportesDashboardYConciliacion() throws Exception {
        String auth = admin();
        mvc.perform(get("/api/reportes/dashboard").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTransacciones", greaterThan(0)))
                .andExpect(jsonPath("$.tasaAprobacion", greaterThan(50.0)));

        mvc.perform(get("/api/reportes/por-comercio").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)));

        mvc.perform(get("/api/reportes/conciliacion").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipoHallazgo", hasItem("APROBADA_SIN_AUTORIZACION")));
    }

    @Test
    void rangoDeFechasInvalido() throws Exception {
        mvc.perform(get("/api/reportes/dashboard")
                        .param("desde", "2026-01-10").param("hasta", "2026-01-01")
                        .header("Authorization", admin()))
                .andExpect(status().isUnprocessableEntity());
    }
}
