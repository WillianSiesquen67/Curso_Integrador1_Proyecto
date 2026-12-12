package monitoreo;

import java.lang.management.ManagementFactory;
import java.util.concurrent.TimeUnit;

/** Métricas acumuladas desde el inicio de la aplicación, sin datos personales. */
public final class MetricasAplicacion {
    private static long solicitudes, errores, totalNanos, maxNanos;
    private static String salud = "PENDIENTE";
    private static long ultimaComprobacion, latenciaBd;
    private MetricasAplicacion() { }

    /** Registra una solicitud terminada y su duración. */
    public static synchronized void registrar(long nanos, int estado) {
        solicitudes++;
        if (estado >= 500) errores++;
        totalNanos += Math.max(0, nanos);
        maxNanos = Math.max(maxNanos, nanos);
    }

    /** Actualiza el resultado del chequeo de H2 y su duración. */
    public static synchronized void registrarSalud(boolean disponible, long nanos) {
        salud = disponible ? "DISPONIBLE" : "NO_DISPONIBLE";
        ultimaComprobacion = System.currentTimeMillis();
        latenciaBd = TimeUnit.NANOSECONDS.toMillis(nanos);
    }

    /** Devuelve una instantánea consistente de los contadores y la JVM. */
    public static synchronized Instantanea consultar() {
        var memoria = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        var os = ManagementFactory.getOperatingSystemMXBean();
        double cpu = os instanceof com.sun.management.OperatingSystemMXBean extendido ? extendido.getProcessCpuLoad() : -1;
        String estado = ultimaComprobacion != 0 && System.currentTimeMillis() - ultimaComprobacion > 120_000 ? "DESACTUALIZADO" : salud;
        return new Instantanea(solicitudes, errores, solicitudes == 0 ? 0 : totalNanos / 1_000_000.0 / solicitudes,
                maxNanos / 1_000_000.0, estado, ultimaComprobacion, latenciaBd,
                memoria.getUsed(), memoria.getMax(), ManagementFactory.getThreadMXBean().getThreadCount(), cpu);
    }

    /** Valores de rendimiento y salud; CPU -1 significa no disponible. */
    public record Instantanea(long solicitudes, long errores, double promedioMs, double maximoMs,
            String saludH2, long ultimaComprobacionEpochMs, long latenciaH2Ms,
            long heapBytes, long heapMaxBytes, int hilos, double cpuProceso) { }
}
