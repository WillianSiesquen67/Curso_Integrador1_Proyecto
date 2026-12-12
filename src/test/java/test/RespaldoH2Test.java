package test;

import org.junit.jupiter.api.Test;
import org.h2.tools.Restore;
import java.nio.file.Files;
import java.sql.DriverManager;
import static org.junit.jupiter.api.Assertions.*;

/** Verifica BACKUP TO y recuperación en directorios temporales independientes. */
class RespaldoH2Test {
    @Test void recuperaDatosDesdeZipSinTocarBaseOriginal() throws Exception {
        var origen = Files.createTempDirectory("h2-origen-");
        var destino = Files.createTempDirectory("h2-restaurado-");
        var zip = origen.resolve("respaldo.zip");
        String url = "jdbc:h2:file:"+origen.resolve("prueba");
        try (var c = DriverManager.getConnection(url,"sa",""); var st = c.createStatement()) {
            st.execute("CREATE TABLE ejemplo(id INT PRIMARY KEY, nombre VARCHAR(40))");
            st.execute("INSERT INTO ejemplo VALUES(1,'Dato ficticio')");
            st.execute("BACKUP TO '"+zip.toString().replace("'","''")+"'");
            assertTrue(Files.size(zip)>0);
            Restore.execute(zip.toString(),destino.toString(),null);
            try (var copia = DriverManager.getConnection("jdbc:h2:file:"+destino.resolve("prueba")+";IFEXISTS=TRUE","sa","");
                 var consulta = copia.createStatement(); var filas = consulta.executeQuery("SELECT nombre FROM ejemplo WHERE id=1")) {
                assertTrue(filas.next()); assertEquals("Dato ficticio",filas.getString(1));
            }
        }
    }
}
