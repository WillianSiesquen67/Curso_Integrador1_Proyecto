package monitoreo;

import dao.ConexionBD;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Comprueba periódicamente la disponibilidad de H2 mientras la aplicación está activa.
 * Registra una alerta al detectar una caída y un mensaje de recuperación al restablecerse.
 */
public class MonitoreoBaseDatos implements ServletContextListener {
    private static final Logger LOG = LoggerFactory.getLogger(MonitoreoBaseDatos.class);
    private static final long INTERVALO_SEGUNDOS = 60;
    private final AtomicBoolean baseDisponible = new AtomicBoolean(true);
    private ScheduledExecutorService ejecutor;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ejecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread hilo = new Thread(r, "monitoreo-h2-control-acceso");
            hilo.setDaemon(true);
            return hilo;
        });
        ejecutor.scheduleWithFixedDelay(this::comprobarDisponibilidad, 10,
                INTERVALO_SEGUNDOS, TimeUnit.SECONDS);
        LOG.info("Monitoreo de H2 iniciado: primera comprobación en 10 segundos; intervalo={} segundos.",
                INTERVALO_SEGUNDOS);
    }

    private void comprobarDisponibilidad() {
        long inicio = System.nanoTime();
        try (Connection conexion = ConexionBD.obtenerConexion();
             Statement sentencia = conexion.createStatement();
             ResultSet resultado = sentencia.executeQuery("SELECT 1")) {
            if (!resultado.next() || resultado.getInt(1) != 1) {
                throw new SQLException("La consulta de comprobación SELECT 1 no devolvió el resultado esperado.");
            }
            MetricasAplicacion.registrarSalud(true, System.nanoTime() - inicio);
            if (!baseDisponible.getAndSet(true)) {
                LOG.info("RECUPERACIÓN DE BASE DE DATOS: la conexión con H2 volvió a estar disponible.");
            } else {
                LOG.debug("Comprobación de disponibilidad H2 correcta.");
            }
        } catch (Exception e) {
            MetricasAplicacion.registrarSalud(false, System.nanoTime() - inicio);
            if (baseDisponible.getAndSet(false)) {
                LOG.error("ALERTA DE MONITOREO: H2 no está disponible. Se reintentará en {} segundos.",
                        INTERVALO_SEGUNDOS, e);
            } else {
                LOG.warn("H2 continúa sin estar disponible; se realizará un nuevo intento en {} segundos. Detalle: {}",
                        INTERVALO_SEGUNDOS, e.getMessage());
            }
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (ejecutor != null) {
            ejecutor.shutdownNow();
            LOG.info("Monitoreo de H2 detenido al finalizar la aplicación.");
        }
    }
}
