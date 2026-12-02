package mx.codemx.modules.evaluacion;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import mx.codemx.modules.retos.CasoPrueba;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EvaluacionLocalStrategy implements EvaluacionStrategy {

    private static final Logger log = LoggerFactory.getLogger(EvaluacionLocalStrategy.class);
    private static final int MAX_SALIDA_BYTES = 64 * 1024;

    private final int timeoutMs;
    private final List<String> comando;
    private final Semaphore cupos = new Semaphore(2);

    public EvaluacionLocalStrategy(int timeoutMs, List<String> comando) {
        this.timeoutMs = timeoutMs;
        this.comando = comando;
    }

    @Override
    public ResultadoEvaluacion ejecutar(SolicitudEvaluacion solicitud, List<CasoPrueba> casos) {
        if (casos.isEmpty()) {
            return new ResultadoEvaluacion("ERROR_EN_EJECUCION",
                    "El reto no tiene casos de prueba configurados.", 0);
        }
        if (solicitud.codigoFuente().indexOf(0) >= 0) {
            return new ResultadoEvaluacion("ERROR_EN_EJECUCION",
                    "El código contiene un carácter nulo.", 0);
        }
        if (!cupos.tryAcquire()) {
            return new ResultadoEvaluacion("ERROR_EN_EJECUCION",
                    "El evaluador está ocupado. Vuelve a intentar en unos segundos.", 0);
        }

        long inicio = System.nanoTime();
        try {
            for (int i = 0; i < casos.size(); i++) {
                CasoPrueba caso = casos.get(i);
                Salida salida = ejecutarPython(solicitud.codigoFuente(), caso.getInputData());
                if (salida.excedida()) {
                    return resultado("ERROR_EN_EJECUCION",
                            "El programa produjo demasiada salida.", inicio);
                }
                if (salida.codigo() != 0) {
                    return resultado("ERROR_EN_EJECUCION", i == 0 ? salida.errorPython()
                            : "Python encontró un error en un caso de prueba.", inicio);
                }
                String esperado = caso.getOutputEsperado() == null
                        ? "" : caso.getOutputEsperado().trim();
                if (!salida.texto().trim().equals(esperado)) {
                    return resultado("INCORRECTO",
                            "La salida no coincide en un caso de prueba.", inicio);
                }
            }
            return resultado("ACEPTADO", null, inicio);
        } catch (TimeoutException e) {
            return resultado("TIEMPO_LIMITE_EXCEDIDO",
                    "El programa excedió el tiempo permitido.", inicio);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return resultado("ERROR_EN_EJECUCION", "La evaluación se interrumpió.", inicio);
        } catch (IOException | ExecutionException e) {
            log.warn("No se pudo ejecutar el evaluador del reto {}", solicitud.retoId(), e);
            return resultado("ERROR_EN_EJECUCION", "El evaluador no está disponible.", inicio);
        } finally {
            cupos.release();
        }
    }

    private Salida ejecutarPython(String codigo, String stdin)
            throws IOException, InterruptedException, ExecutionException, TimeoutException {
        List<String> argumentos = new ArrayList<>(comando);
        argumentos.add(codigo);
        ProcessBuilder builder = new ProcessBuilder(argumentos);
        builder.environment().clear();
        Process proceso = builder.start();

        try {
            escribirEntrada(proceso.getOutputStream(), stdin);
            var stdout = leerAsync(proceso.getInputStream());
            var stderr = leerAsync(proceso.getErrorStream());

            long limite = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
            if (!proceso.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                throw new TimeoutException();
            }
            byte[] texto = stdout.get(limite - System.nanoTime(), TimeUnit.NANOSECONDS);
            byte[] error = stderr.get(limite - System.nanoTime(), TimeUnit.NANOSECONDS);
            return new Salida(proceso.exitValue(), new String(texto, StandardCharsets.UTF_8),
                    new String(error, StandardCharsets.UTF_8),
                    texto.length > MAX_SALIDA_BYTES || error.length > MAX_SALIDA_BYTES);
        } finally {
            proceso.descendants().forEach(ProcessHandle::destroyForcibly);
            proceso.destroyForcibly();
        }
    }

    private static void escribirEntrada(OutputStream stream, String entrada) {
        Thread.startVirtualThread(() -> {
            try (stream) {
                if (entrada != null) {
                    stream.write(entrada.getBytes(StandardCharsets.UTF_8));
                }
            } catch (IOException e) {
                // El programa puede terminar sin consumir toda la entrada.
            }
        });
    }

    private static FutureTask<byte[]> leerAsync(InputStream stream) {
        var lectura = new FutureTask<>(() -> {
            try (stream) {
                return stream.readNBytes(MAX_SALIDA_BYTES + 1);
            }
        });
        Thread.startVirtualThread(lectura);
        return lectura;
    }

    private static ResultadoEvaluacion resultado(String veredicto, String mensaje, long inicio) {
        return new ResultadoEvaluacion(veredicto, mensaje,
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicio));
    }

    private record Salida(int codigo, String texto, String error, boolean excedida) {
        String errorPython() {
            // Los diagnósticos de Wasmtime y las rutas del host quedan fuera de la respuesta.
            return error.lines()
                    .filter(linea -> linea.matches("^[\\p{L}][\\p{L}\\p{N}_.]*(Error|Exception)(:.*)?$"))
                    .reduce((primera, ultima) -> ultima)
                    .map(linea -> linea.substring(0, Math.min(linea.length(), 300)))
                    .orElse("Python terminó con un error en el caso de ejemplo.");
        }
    }
}
