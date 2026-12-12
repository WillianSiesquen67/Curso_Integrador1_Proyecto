package test;
import monitoreo.PanelMonitoreoServlet;
import javax.servlet.*;
import javax.servlet.http.*;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PanelMonitoreoTest {
    private static <T> T proxy(Class<T> t, java.lang.reflect.InvocationHandler h) {
        return t.cast(Proxy.newProxyInstance(t.getClassLoader(),new Class<?>[]{t},h));
    }
    private void verificar(String rol, int esperado) throws Exception {
        var status=new AtomicInteger(200); var vista=new AtomicReference<String>(); var forwards=new AtomicInteger();
        var sesion=proxy(HttpSession.class,(p,m,a)->"getAttribute".equals(m.getName())?rol:null);
        var dispatcher=proxy(RequestDispatcher.class,(p,m,a)->{if("forward".equals(m.getName()))forwards.incrementAndGet();return null;});
        var req=proxy(HttpServletRequest.class,(p,m,a)->switch(m.getName()){
            case "getSession" -> rol==null?null:sesion;
            case "getRequestDispatcher" -> {vista.set((String)a[0]);yield dispatcher;}
            default -> null;
        });
        var resp=proxy(HttpServletResponse.class,(p,m,a)->{if("sendError".equals(m.getName()))status.set((Integer)a[0]);return null;});
        class Servlet extends PanelMonitoreoServlet {void ejecutar() throws Exception {doGet(req,resp);}}
        new Servlet().ejecutar(); assertEquals(esperado,status.get());
        assertEquals(esperado==200?1:0,forwards.get());
        if(esperado==200)assertEquals("/WEB-INF/vistas/monitoreo.jsp",vista.get());
    }
    @Test void permiteAdmin() throws Exception {verificar("ADMIN",200);}
    @Test void deniegaSeguridad() throws Exception {verificar("SEGURIDAD",403);}
    @Test void deniegaRrhh() throws Exception {verificar("RRHH",403);}
    @Test void deniegaSinSesion() throws Exception {verificar(null,403);}
    @Test void navegacionAdminPresente() throws Exception {
        String jsp=java.nio.file.Files.readString(java.nio.file.Path.of("src/main/webapp/WEB-INF/vistas/inicio.jsp"));
        assertTrue(jsp.contains("<% if(admin){ %><section class=\"panel section-head\""));
        assertTrue(jsp.contains("/monitoreo-panel\">Abrir monitoreo</a></section><% } %>"));
    }
    @Test void recursosMonitorSinDependenciasExternas() throws Exception {
        String jsp=java.nio.file.Files.readString(java.nio.file.Path.of("src/main/webapp/WEB-INF/vistas/monitoreo.jsp"));
        String js=java.nio.file.Files.readString(java.nio.file.Path.of("src/main/webapp/js/monitoreo.js"));
        assertTrue(jsp.contains("id=\"tendencia\""));
        assertTrue(js.chars().allMatch(c -> c < 128));
        assertTrue(js.contains("muestras.length > 40"));
    }
}
