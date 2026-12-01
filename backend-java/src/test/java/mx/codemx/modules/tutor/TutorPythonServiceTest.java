package mx.codemx.modules.tutor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import mx.codemx.modules.retos.CasoPrueba;
import mx.codemx.modules.retos.Reto;
import mx.codemx.modules.retos.RetosApi;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

class TutorPythonServiceTest {

    @Test
    void enviaElContextoPublicoYContinuaLaConversacion() {
        var retos = mock(RetosApi.class);
        var reto = new Reto();
        reto.setTitulo("Dobla el número");
        reto.setDescripcion("Lee un entero e imprime su doble.");
        when(retos.buscarPorId(12L)).thenReturn(Optional.of(reto));
        when(retos.obtenerEjemplo(12L)).thenReturn(Optional.of(new CasoPrueba("5", "10")));

        var builder = RestClient.builder().requestInterceptor((request, body, execution) -> {
            assertThat(request.getURI()).isEqualTo(URI.create(
                    "https://generativelanguage.googleapis.com/v1beta/models/modelo-prueba:generateContent"));
            assertThat(request.getHeaders().getFirst("x-goog-api-key")).isEqualTo("clave-prueba");
            var payload = JsonMapper.builder().build().readTree(body);
            assertThat(payload.at("/systemInstruction/parts/0/text").asText()).contains("Python 3 de CodeMx");
            assertThat(payload.at("/contents/0/parts/0/text").asText()).isEqualTo("Dame una pista");
            assertThat(payload.at("/contents/1/role").asText()).isEqualTo("model");
            assertThat(payload.at("/contents/2/parts/0/text").asText())
                    .contains("Dobla el número", "Entrada:\n5", "Salida esperada:\n10", "print(n + 2)");
            var response = new MockClientHttpResponse("""
                    {"candidates":[{"content":{"parts":[
                      {"text":"razonamiento interno","thought":true},
                      {"text":"Estás sumando dos en vez de multiplicar por dos."}
                    ]}}]}
                    """.getBytes(StandardCharsets.UTF_8), HttpStatus.OK);
            response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            return response;
        });

        var tutor = new TutorPythonService(retos, builder, "clave-prueba", "modelo-prueba");
        assertThat(tutor.responder(new TutorPythonService.Peticion(12L, "Mi intento es print(n + 2)",
                List.of(new TutorPythonService.Turno("Dame una pista", "Piensa en el doble.")))))
                .isEqualTo("Estás sumando dos en vez de multiplicar por dos.");
    }

    @Test
    void indicaCuandoFaltaConfigurarLaClave() {
        var tutor = new TutorPythonService(mock(RetosApi.class), RestClient.builder(), "", "modelo-prueba");
        assertThatThrownBy(() -> tutor.responder(new TutorPythonService.Peticion(null, "Dame un reto", null)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }
}
