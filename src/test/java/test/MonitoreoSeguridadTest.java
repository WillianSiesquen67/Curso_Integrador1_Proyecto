package test;

import monitoreo.MetricasAplicacion;
import monitoreo.MonitoreoServlet;
import seguridad.FiltroSeguridad;
import org.junit.jupiter.api.Test;
import javax.servlet.http.*;
import java.lang.reflect.Proxy;
import java.io.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

/** Pruebas de métricas, autorización y CSRF con solicitudes simuladas. */
class MonitoreoSeguridadTest {
    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> tipo, java.lang.reflect.InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo}, handler);
    }
    private HttpServletRequest request(String rol, String csrf) {
        HttpSession session = proxy(HttpSession.class,(p,m,a)-> "getAttribute".equals(m.getName()) ? ("rol".equals(a[0]) ? rol : "token") : null);
        return proxy(HttpServletRequest.class,(p,m,a)->switch(m.getName()) {
            case "getSession" -> rol == null ? null : session;
            case "getRequestURI" -> "/app/acceso";
            case "getContextPath" -> "/app";
            case "getMethod" -> "POST";
            case "getParameter" -> csrf;
            case "isSecure" -> true;
            default -> null;
        });
    }
    private HttpServletResponse response(AtomicInteger estado, StringWriter body) {
        return proxy(HttpServletResponse.class,(p,m,a)->switch(m.getName()) {
            case "sendError" -> { estado.set((Integer)a[0]); yield null; }
            case "sendRedirect" -> { estado.set(302); yield null; }
            case "getStatus" -> estado.get();
            case "getWriter" -> new PrintWriter(body);
            default -> null;
        });
    }
    @Test void registraDuracionErroresYSalud() {
        var previo = MetricasAplicacion.consultar();
        MetricasAplicacion.registrar(2_000_000, 503);
        MetricasAplicacion.registrarSalud(false, 3_000_000);
        var actual = MetricasAplicacion.consultar();
        assertEquals(previo.solicitudes()+1, actual.solicitudes());
        assertEquals(previo.errores()+1, actual.errores());
        assertTrue(actual.maximoMs() >= 2);
        assertEquals("NO_DISPONIBLE",actual.saludH2());
        assertEquals(3L,actual.latenciaH2Ms());
        MetricasAplicacion.registrarSalud(true, 1_000_000);
        assertEquals("DISPONIBLE",MetricasAplicacion.consultar().saludH2());
    }
    @Test void filtroRechazaPostSinCsrf() throws Exception {
        var estado = new AtomicInteger(200); var llamadas = new AtomicInteger();
        new FiltroSeguridad().doFilter(request("ADMIN",null),response(estado,new StringWriter()),(a,b)->llamadas.incrementAndGet());
        assertEquals(403,estado.get()); assertEquals(0,llamadas.get());
    }
    @Test void filtroRedirigeSinSesion() throws Exception {
        var estado = new AtomicInteger(200); var llamadas = new AtomicInteger();
        new FiltroSeguridad().doFilter(request(null,null),response(estado,new StringWriter()),(a,b)->llamadas.incrementAndGet());
        assertEquals(302,estado.get()); assertEquals(0,llamadas.get());
    }
    @Test void filtroPermitePostValido() throws Exception {
        var estado = new AtomicInteger(200); var llamadas = new AtomicInteger();
        new FiltroSeguridad().doFilter(request("ADMIN","token"),response(estado,new StringWriter()),(a,b)->llamadas.incrementAndGet());
        assertEquals(1,llamadas.get());
    }
    @Test void monitoreoSoloAdministrador() throws Exception {
        class Servlet extends MonitoreoServlet { void consultar(HttpServletRequest r,HttpServletResponse s)throws IOException {doGet(r,s);} }
        var estado = new AtomicInteger(200); var body = new StringWriter();
        new Servlet().consultar(request("RRHH",null),response(estado,body)); assertEquals(403,estado.get());
        estado.set(200); new Servlet().consultar(request("ADMIN",null),response(estado,body));
        assertEquals(200,estado.get()); assertTrue(body.toString().contains("\"saludH2\""));
    }
}
