package mx.codemx.modules.evaluacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import mx.codemx.modules.retos.CasoPrueba;
import mx.codemx.modules.retos.RetosApi;
import org.junit.jupiter.api.Test;

class EvaluacionServiceTest {

    private final SolicitudEvaluacion solicitud = new SolicitudEvaluacion(1L, "print(1)");
    private final EvaluadorStrategyFactory factory = mock(EvaluadorStrategyFactory.class);
    private final RetosApi retos = mock(RetosApi.class);

    @Test
    void sinEvaluadorRemotoNoEjecutaCodigoEnLaNube() {
        var servicio = new EvaluacionService(factory, retos, false, "", "");

        assertEquals("ERROR_EN_EJECUCION", servicio.evaluar(solicitud).veredicto());
        verifyNoInteractions(factory);
    }

    @Test
    void ejecutaLaSolucionValidaConElEvaluadorAislado() {
        var aislada = mock(EvaluacionStrategy.class);
        var casos = List.of(new CasoPrueba("", "1"));
        when(retos.obtenerCasos(1L)).thenReturn(casos);
        when(factory.crear(TipoEvaluacion.AISLADA)).thenReturn(aislada);
        when(aislada.ejecutar(solicitud, casos)).thenReturn(new ResultadoEvaluacion("ACEPTADO", null, 1));
        var servicio = new EvaluacionService(factory, retos, false, "", "/opt/codemx-wasi");

        assertEquals("ACEPTADO", servicio.evaluar(solicitud).veredicto());
        verify(factory).crear(TipoEvaluacion.AISLADA);
        verifyNoMoreInteractions(factory);
    }

    @Test
    void unaFallaRemotaNoActivaElEvaluadorLocalEnLaNube() {
        var remota = mock(EvaluacionStrategy.class);
        when(retos.obtenerCasos(1L)).thenReturn(List.of());
        when(factory.crear(TipoEvaluacion.REMOTA)).thenReturn(remota);
        when(remota.ejecutar(solicitud, List.of())).thenThrow(new IllegalStateException());
        var servicio = new EvaluacionService(factory, retos, false, "https://evaluador.example", "");

        assertEquals("ERROR_EN_EJECUCION", servicio.evaluar(solicitud).veredicto());
        verify(factory).crear(TipoEvaluacion.REMOTA);
        verifyNoMoreInteractions(factory);
    }
}
