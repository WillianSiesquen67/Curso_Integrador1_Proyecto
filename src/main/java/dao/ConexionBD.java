package dao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Conexión local de demostración.
 * La ubicación predeterminada es estable dentro de CATALINA_BASE/data.
 * CONTROL_DB_URL permite definir una URL externa sin cambiar el código.
 */
public final class ConexionBD {
    private static final Logger LOG = LoggerFactory.getLogger(ConexionBD.class);
    private static final String URL = resolverUrl();
    private static final String USER = System.getenv().getOrDefault("CONTROL_DB_USER", "sa");
    private static final String PASSWORD = System.getenv().getOrDefault("CONTROL_DB_PASSWORD", "");
    private static volatile boolean inicializada = false;

    static {
        if (System.getenv("CONTROL_DB_URL") == null || System.getenv("CONTROL_DB_URL").isBlank()) {
            LOG.info("Ubicación de la base de datos H2: {}", URL);
        } else {
            LOG.info("Base H2 configurada por variable de entorno.");
        }
    }

    private ConexionBD() {}

    private static String resolverUrl() {
        String configurada = System.getenv("CONTROL_DB_URL");
        if (configurada != null && !configurada.isBlank()) {
            return configurada.trim();
        }

        Path baseTomcat = Path.of(System.getProperty(
                "catalina.base", System.getProperty("user.dir", ".")))
                .toAbsolutePath().normalize();
        Path carpetaDatos = baseTomcat.resolve("data");
        Path rutaEstable = carpetaDatos.resolve("control_acceso").toAbsolutePath().normalize();
        Path archivoRuta = carpetaDatos.resolve("control_acceso.path");
        Path directorioTrabajo = Path.of(System.getProperty("user.dir", "."))
                .toAbsolutePath().normalize();

        List<Path> candidatas = new ArrayList<>();
        candidatas.add(rutaEstable);
        candidatas.add(directorioTrabajo.resolve("data").resolve("control_acceso").toAbsolutePath().normalize());
        candidatas.add(baseTomcat.resolve("bin").resolve("data").resolve("control_acceso").toAbsolutePath().normalize());

        try {
            Files.createDirectories(carpetaDatos);

            // Recordar la ubicación que se usó la primera vez. Así, si Tomcat se inicia
            // desde otra carpeta, la aplicación no cambia de archivo de base de datos.
            Path guardada = leerRutaMemorizada(archivoRuta);
            if (guardada != null && (existeBaseDatos(guardada) || !hayBaseDatosEn(candidatas))) {
                return urlH2(guardarRutaMemorizada(archivoRuta, guardada));
            }

            // Si ya hay una base estable, conservarla. Si no, reutilizar una base antigua
            // que ya exista en la carpeta de trabajo o en bin/data para no ocultar registros.
            Path seleccionada = null;
            if (existeBaseDatos(rutaEstable)) {
                seleccionada = rutaEstable;
            } else {
                for (Path candidata : candidatas) {
                    if (existeBaseDatos(candidata)) {
                        seleccionada = candidata;
                        break;
                    }
                }
            }
            if (seleccionada == null) {
                seleccionada = rutaEstable;
            }
            return urlH2(guardarRutaMemorizada(archivoRuta, seleccionada));
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("No se pudo determinar la ubicación de la base de datos H2.", e);
        }
    }

    private static Path leerRutaMemorizada(Path archivoRuta) throws IOException {
        if (!Files.isRegularFile(archivoRuta)) return null;
        String valor = Files.readString(archivoRuta, StandardCharsets.UTF_8).trim();
        if (valor.isEmpty()) return null;
        try {
            return Path.of(valor).toAbsolutePath().normalize();
        } catch (RuntimeException e) {
            LOG.warn("La ruta guardada en {} no es válida; se buscará la base de datos.", archivoRuta);
            return null;
        }
    }

    private static Path guardarRutaMemorizada(Path archivoRuta, Path ruta) throws IOException {
        Path absoluta = ruta.toAbsolutePath().normalize();
        Files.writeString(archivoRuta, absoluta.toString(), StandardCharsets.UTF_8);
        return absoluta;
    }

    private static boolean hayBaseDatosEn(List<Path> rutas) {
        for (Path ruta : rutas) {
            if (existeBaseDatos(ruta)) return true;
        }
        return false;
    }

    private static boolean existeBaseDatos(Path rutaBase) {
        return Files.isRegularFile(Path.of(rutaBase + ".mv.db"))
                || Files.isRegularFile(Path.of(rutaBase + ".h2.db"));
    }

    private static String urlH2(Path rutaBase) {
        String ruta = rutaBase.toString().replace('\\', '/');
        return "jdbc:h2:file:" + ruta + ";AUTO_SERVER=TRUE";
    }

    public static Connection obtenerConexion() throws SQLException {
        // Cargar el driver explícitamente para evitar depender del descubrimiento automático
        // del controlador dentro del classloader de Tomcat.
        try {
            Class.forName("org.h2.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                    "No se encontró el controlador JDBC de H2. Verifica que h2 esté en WEB-INF/lib.", e);
        }

        Connection con;
        try {
            con = DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (SQLException e) {
            LOG.error("ALERTA DE BASE DE DATOS: no fue posible establecer conexión con H2. SQLState={}, código={}",
                    e.getSQLState(), e.getErrorCode(), e);
            throw e;
        }
        if (!inicializada) {
            synchronized (ConexionBD.class) {
                if (!inicializada) {
                    try {
                        inicializar(con);
                        inicializada = true;
                    } catch (SQLException e) {
                        LOG.error("ALERTA DE BASE DE DATOS: falló la inicialización o verificación del esquema H2. SQLState={}, código={}",
                                e.getSQLState(), e.getErrorCode(), e);
                        con.close();
                        throw e;
                    }
                }
            }
        }
        return con;
    }

    private static void inicializar(Connection con) throws SQLException {
        try (Statement st = con.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS personas (" +
                "id INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, " +
                "nombres VARCHAR(120) NOT NULL, tipo VARCHAR(30) NOT NULL, " +
                "empresa VARCHAR(120), identificador_biometrico VARCHAR(60) NOT NULL UNIQUE, activa BOOLEAN DEFAULT TRUE NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS registros_acceso (" +
                "id INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, persona VARCHAR(120) NOT NULL, " +
                "tipo_movimiento VARCHAR(20) NOT NULL, resultado VARCHAR(30) NOT NULL, " +
                "detalle VARCHAR(250) NOT NULL, fecha_hora TIMESTAMP NOT NULL)");
            // Migración aditiva: conserva los registros anteriores.
            st.execute("ALTER TABLE registros_acceso ADD COLUMN IF NOT EXISTS persona_id INT");
            st.execute("ALTER TABLE registros_acceso ADD COLUMN IF NOT EXISTS area VARCHAR(120)");
            st.execute("CREATE TABLE IF NOT EXISTS areas (" +
                "id INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, nombre VARCHAR(120) NOT NULL UNIQUE)");
            st.execute("CREATE TABLE IF NOT EXISTS autorizaciones (" +
                "id INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, persona_id INT NOT NULL, area_id INT NOT NULL," +
                "desde DATE NOT NULL, hasta DATE NOT NULL, hora_inicio TIME NOT NULL, hora_fin TIME NOT NULL," +
                "activa BOOLEAN DEFAULT TRUE NOT NULL, FOREIGN KEY (persona_id) REFERENCES personas(id)," +
                "FOREIGN KEY (area_id) REFERENCES areas(id))");
            st.execute("CREATE TABLE IF NOT EXISTS incidencias (" +
                "id INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, tipo VARCHAR(30) NOT NULL," +
                "descripcion VARCHAR(400) NOT NULL, fecha_hora TIMESTAMP NOT NULL)");
            st.execute("CREATE INDEX IF NOT EXISTS ix_accesos_persona_fecha ON registros_acceso(persona_id,fecha_hora)");
            st.execute("CREATE INDEX IF NOT EXISTS ix_autorizacion_persona_area ON autorizaciones(persona_id,area_id)");
            st.execute("MERGE INTO areas(nombre) KEY(nombre) VALUES('Principal')");
        }
    }
}
