package test;

import java.nio.file.Files;
import java.nio.file.Path;

/** Comparte una base H2 temporal entre las pruebas de integración de este proceso. */
final class TestDatabaseSupport {
    private static final Path DIRECTORIO;
    static {
        try {
            if (System.getenv("CONTROL_DB_URL") != null && !System.getenv("CONTROL_DB_URL").isBlank()) {
                throw new IllegalStateException("Retire CONTROL_DB_URL antes de ejecutar pruebas de integración.");
            }
            DIRECTORIO = Files.createTempDirectory("control-acceso-integracion-");
            System.setProperty("catalina.base", DIRECTORIO.toString());
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }
    private TestDatabaseSupport() { }
    static void inicializar() { /* Fuerza la inicialización estática compartida. */ }
}
