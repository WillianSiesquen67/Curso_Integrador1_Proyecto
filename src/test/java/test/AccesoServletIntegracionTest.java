package test;

import controlador.AccesoServlet;
import dao.PersonaDAO;
import modelo.Persona;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.*;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas de integración del Servlet con H2 real en un directorio aislado. */
class AccesoServletIntegracionTest {
    @BeforeAll
    static void prepararBaseAislada() { TestDatabaseSupport.inicializar(); }

    @Test
    void postRegistrarPersonaPersisteEnH2YRedirige() throws Exception {
        String codigo = "IT-SERVLET-" + System.nanoTime();
        Map<String, String> parametros = Map.of(
                "accion", "registrar", "nombres", "Prueba Integración",
                "tipo", "Trabajador", "empresa", "Andina", "identificador", codigo);
        SesionFalsa sesion = new SesionFalsa();
        sesion.atributos.put("rol", "ADMIN");
        ContextoHttp http = new ContextoHttp(parametros, sesion);
        ServletPrueba servlet = new ServletPrueba();
        servlet.init();

        servlet.post(http.request, http.response);

        assertEquals(302, http.estado.get());
        assertEquals("/contexto/acceso", http.redireccion.get());
        assertEquals("Persona registrada correctamente.", sesion.atributos.get("mensaje"));
        Persona persistida = new PersonaDAO().buscarPorIdentificador(codigo);
        assertNotNull(persistida, "El Servlet debe persistir la persona en H2.");
        assertEquals("Prueba Integración", persistida.getNombres());
    }

    @Test
    void postOperacionDesconocidaDevuelve400() throws Exception {
        ContextoHttp http = new ContextoHttp(Map.of("accion", "accion-inexistente"), new SesionFalsa());
        ServletPrueba servlet = new ServletPrueba();
        servlet.init();

        servlet.post(http.request, http.response);

        assertEquals(400, http.estado.get());
        assertNull(http.redireccion.get());
    }

    @Test
    void getCargaVistaYDatosDeLaAplicacion() throws Exception {
        AtomicReference<String> vista = new AtomicReference<>();
        Map<String, Object> atributosRequest = new HashMap<>();
        SesionFalsa sesion = new SesionFalsa();
        HttpServletRequest request = proxy(HttpServletRequest.class, (m, a) -> switch (m) {
            case "getSession" -> sesion.proxy;
            case "getParameter" -> null;
            case "setAttribute" -> { atributosRequest.put((String) a[0], a[1]); yield null; }
            case "getRequestDispatcher" -> dispatcher((String) a[0], vista);
            default -> valorPredeterminado(m);
        });
        AtomicReference<Integer> estado = new AtomicReference<>(200);
        HttpServletResponse response = proxy(HttpServletResponse.class, (m, a) -> {
            if ("sendError".equals(m)) estado.set((Integer) a[0]);
            return valorPredeterminado(m);
        });
        ServletPrueba servlet = new ServletPrueba();
        servlet.init();

        servlet.get(request, response);

        assertEquals("/WEB-INF/vistas/inicio.jsp", vista.get());
        assertTrue(atributosRequest.containsKey("personas"));
        assertTrue(atributosRequest.containsKey("accesos"));
        assertTrue(atributosRequest.containsKey("areas"));
        assertTrue(atributosRequest.containsKey("autorizaciones"));
        assertTrue(atributosRequest.containsKey("incidencias"));
        assertNotNull(sesion.atributos.get("csrf"));
        assertEquals(200, estado.get());
    }

    private static RequestDispatcher dispatcher(String ruta, AtomicReference<String> vista) {
        return proxy(RequestDispatcher.class, (m, a) -> {
            if ("forward".equals(m)) vista.set(ruta);
            return valorPredeterminado(m);
        });
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> tipo, Invocacion invocacion) {
        return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo},
                (p, metodo, args) -> invocacion.invocar(metodo.getName(), args == null ? new Object[0] : args));
    }

    private static Object valorPredeterminado(String metodo) {
        return switch (metodo) {
            case "getContextPath" -> "/contexto";
            case "getRemoteAddr" -> "127.0.0.1";
            case "isCommitted" -> false;
            case "getCharacterEncoding" -> "UTF-8";
            case "toString" -> "ProxyHttp";
            case "hashCode" -> System.identityHashCode(metodo);
            case "equals" -> false;
            default -> null;
        };
    }

    @FunctionalInterface private interface Invocacion {
        Object invocar(String metodo, Object[] argumentos) throws Throwable;
    }

    private static final class SesionFalsa {
        final Map<String, Object> atributos = new HashMap<>();
        final HttpSession proxy = proxy(HttpSession.class, (m, a) -> switch (m) {
            case "getAttribute" -> atributos.get(a[0]);
            case "setAttribute" -> { atributos.put((String) a[0], a[1]); yield null; }
            case "removeAttribute" -> { atributos.remove(a[0]); yield null; }
            default -> valorPredeterminado(m);
        });
    }

    private static final class ContextoHttp {
        final SesionFalsa sesion;
        final AtomicReference<Integer> estado = new AtomicReference<>(200);
        final AtomicReference<String> redireccion = new AtomicReference<>();
        final HttpServletRequest request;
        final HttpServletResponse response;
        ContextoHttp(Map<String, String> parametros, SesionFalsa sesion) {
            this.sesion = sesion;
            request = proxy(HttpServletRequest.class, (m, a) -> switch (m) {
                case "getParameter" -> parametros.get(a[0]);
                case "getSession" -> sesion.proxy;
                case "getContextPath" -> "/contexto";
                case "setCharacterEncoding" -> null;
                default -> valorPredeterminado(m);
            });
            response = proxy(HttpServletResponse.class, (m, a) -> {
                if ("sendRedirect".equals(m)) { redireccion.set((String) a[0]); estado.set(302); }
                if ("sendError".equals(m)) estado.set((Integer) a[0]);
                return valorPredeterminado(m);
            });
        }
    }

    private static final class ServletPrueba extends AccesoServlet {
        void post(HttpServletRequest req, HttpServletResponse resp) throws Exception { super.doPost(req, resp); }
        void get(HttpServletRequest req, HttpServletResponse resp) throws Exception { super.doGet(req, resp); }
    }
}
