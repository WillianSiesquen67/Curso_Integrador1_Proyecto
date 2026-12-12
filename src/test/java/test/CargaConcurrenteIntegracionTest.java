package test;

import dao.PersonaDAO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import servicio.AccesoServicio;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/** Simula múltiples usuarios registrando datos simultáneamente contra H2. */
class CargaConcurrenteIntegracionTest {
    @BeforeAll
    static void prepararBaseAislada() { TestDatabaseSupport.inicializar(); }

    @Test
    void registraCuarentaPersonasEnParaleloSinPerdidaDeDatos() throws Exception {
        int cantidad = 40;
        int hilos = 8;
        ExecutorService ejecutor = Executors.newFixedThreadPool(hilos);
        CountDownLatch inicio = new CountDownLatch(1);
        List<Future<String>> resultados = new ArrayList<>();
        try {
            for (int i = 0; i < cantidad; i++) {
                final int indice = i;
                resultados.add(ejecutor.submit(() -> {
                    inicio.await();
                    AccesoServicio servicio = new AccesoServicio(new PersonaDAO(), mensaje -> { });
                    return servicio.registrarPersona("Usuario Concurrente " + indice,
                            "Trabajador", "Andina", "LOAD-" + indice);
                }));
            }
            inicio.countDown();
            for (Future<String> resultado : resultados) {
                assertEquals("Persona registrada correctamente.", resultado.get(30, TimeUnit.SECONDS));
            }
        } finally {
            ejecutor.shutdownNow();
            assertTrue(ejecutor.awaitTermination(10, TimeUnit.SECONDS));
        }

        PersonaDAO dao = new PersonaDAO();
        for (int i = 0; i < cantidad; i++) {
            assertNotNull(dao.buscarPorIdentificador("LOAD-" + i),
                    "Debe existir el registro concurrente LOAD-" + i);
        }
    }
}
