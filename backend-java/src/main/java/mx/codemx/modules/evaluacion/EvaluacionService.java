package mx.codemx.modules.evaluacion;

import java.util.List;
import mx.codemx.modules.retos.CasoPrueba;
import mx.codemx.modules.retos.RetosApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class EvaluacionService implements EvaluacionApi {

    private static final Logger log = LoggerFactory.getLogger(EvaluacionService.class);

    private final EvaluadorStrategyFactory factory;
    private final RetosApi retos;
    private final boolean localHabilitado;
    private final boolean remotoHabilitado;
    private final boolean aisladoHabilitado;

    public EvaluacionService(
            EvaluadorStrategyFactory factory,
            RetosApi retos,
            @Value("${evaluador.local-habilitado:true}") boolean localHabilitado,
            @Value("${evaluador.url:http://localhost:8000}") String urlRemota,
            @Value("${evaluador.wasi-directorio:}") String directorioWasi) {
        this.factory = factory;
        this.retos = retos;
        this.localHabilitado = localHabilitado;
        this.remotoHabilitado = !urlRemota.isBlank();
        this.aisladoHabilitado = !directorioWasi.isBlank();
    }

    @Override
    public ResultadoEvaluacion evaluar(SolicitudEvaluacion solicitud) {
        List<CasoPrueba> casos = retos.obtenerCasos(solicitud.retoId());

        if (remotoHabilitado) {
            try {
                return factory.crear(TipoEvaluacion.REMOTA).ejecutar(solicitud, casos);
            } catch (RuntimeException e) {
                log.warn("Falló el evaluador remoto para el reto {} ({})",
                        solicitud.retoId(), e.getClass().getSimpleName());
            }
        }
        if (aisladoHabilitado) {
            return factory.crear(TipoEvaluacion.AISLADA).ejecutar(solicitud, casos);
        }
        if (localHabilitado) {
            return factory.crear(TipoEvaluacion.LOCAL).ejecutar(solicitud, casos);
        }
        return evaluadorNoDisponible();
    }

    private ResultadoEvaluacion evaluadorNoDisponible() {
        return new ResultadoEvaluacion("ERROR_EN_EJECUCION",
                "El evaluador no está disponible. Vuelve a intentar en unos minutos.", 0);
    }
}
