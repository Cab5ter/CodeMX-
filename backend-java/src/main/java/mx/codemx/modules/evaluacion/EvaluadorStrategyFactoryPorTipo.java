package mx.codemx.modules.evaluacion;

import java.nio.file.Path;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class EvaluadorStrategyFactoryPorTipo implements EvaluadorStrategyFactory {

    private final EvaluacionRemotaStrategy remota;
    private final EvaluacionLocalStrategy local;
    private final EvaluacionLocalStrategy aislada;
    private final int limiteCaracteres;

    public EvaluadorStrategyFactoryPorTipo(
            EvaluacionRemotaStrategy remota,
            @Value("${evaluador.timeout-ms:5000}") int timeoutMs,
            @Value("${evaluador.wasi-directorio:}") String directorioWasi,
            @Value("${evaluador.limite-caracteres:20000}") int limiteCaracteres) {
        this.remota = remota;
        this.local = new EvaluacionLocalStrategy(timeoutMs, List.of("python3", "-I", "-B", "-c"));
        this.aislada = directorioWasi.isBlank() ? null
                : new EvaluacionLocalStrategy(timeoutMs, comandoWasi(Path.of(directorioWasi)));
        this.limiteCaracteres = limiteCaracteres;
    }

    @Override
    public EvaluacionStrategy crear(TipoEvaluacion tipo) {
        EvaluacionStrategy base = switch (tipo) {
            case REMOTA -> remota;
            case AISLADA -> aislada;
            case LOCAL -> local;
        };

        return new EvaluacionConValidacionDecorator(
                new EvaluacionConMetricasDecorator(base), limiteCaracteres);
    }

    private static List<String> comandoWasi(Path directorio) {
        return List.of(directorio.resolve("wasmtime").toString(), "run",
                "--allow-precompiled", "-C", "cache=n", "-W", "max-memory-size=67108864",
                "-S", "inherit-env=n,inherit-network=n,tcp=n,udp=n",
                "--dir", directorio.resolve("stdlib") + "::/python",
                "--env", "PYTHONHOME=/python",
                directorio.resolve("python.cwasm").toString(), "-B", "-s", "-P", "-c");
    }
}
