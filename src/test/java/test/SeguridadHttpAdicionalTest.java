package test;

import controlador.LoginServlet;
import controlador.AccesoServlet;
import monitoreo.MetricasAplicacion;
import seguridad.FiltroSeguridad;
import seguridad.SeguridadWeb;
import org.junit.jupiter.api.Test;
import javax.servlet.*;
import javax.servlet.http.*;
import java.lang.reflect.Proxy;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Contratos HTTP de autenticación, autorización y protección de solicitudes. */
class SeguridadHttpAdicionalTest {
    private static <T> T proxy(Class<T> tipo, java.lang.reflect.InvocationHandler h) {
        return tipo.cast(Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo}, h));
    }
    private static class Http {
        Map<String,Object> sesion = new HashMap<>(), atributos = new HashMap<>();
        Map<String,String> parametros = new HashMap<>(), cabeceras = new HashMap<>();
        String ruta="/acceso", metodo="GET", ip="127.0.0.1", redireccion, vista, codificacion;
        boolean conectado=true, https=false, invalidada=false, rotada=false;
        int estado=200, intervalo;
        HttpSession session=proxy(HttpSession.class,(p,m,a)->switch(m.getName()) {
            case "getAttribute" -> sesion.get(a[0]);
            case "setAttribute" -> {sesion.put((String)a[0],a[1]); yield null;}
            case "removeAttribute" -> {sesion.remove(a[0]); yield null;}
            case "invalidate" -> {invalidada=true; conectado=false; sesion.clear(); yield null;}
            case "setMaxInactiveInterval" -> {intervalo=(Integer)a[0]; yield null;}
            default -> null;
        });
        HttpServletRequest req=proxy(HttpServletRequest.class,(p,m,a)->switch(m.getName()) {
            case "getSession" -> {if (!conectado && (a==null || Boolean.TRUE.equals(a[0]))) conectado=true; yield conectado?session:null;}
            case "getRequestURI" -> "/app"+ruta;
            case "getContextPath" -> "/app";
            case "getServletPath" -> ruta;
            case "getMethod" -> metodo;
            case "getRemoteAddr" -> ip;
            case "isSecure" -> https;
            case "getParameter" -> parametros.get(a[0]);
            case "setCharacterEncoding" -> {codificacion=(String)a[0]; yield null;}
            case "setAttribute" -> {atributos.put((String)a[0],a[1]); yield null;}
            case "changeSessionId" -> {rotada=true; yield "nueva-sesion";}
            case "getRequestDispatcher" -> {String destino=(String)a[0]; yield proxy(RequestDispatcher.class,(x,y,z)->{if(y.getName().equals("forward")) vista=destino; return null;});}
            default -> null;
        });
        HttpServletResponse resp=proxy(HttpServletResponse.class,(p,m,a)->switch(m.getName()) {
            case "sendError" -> {estado=(Integer)a[0]; yield null;}
            case "sendRedirect" -> {estado=302; redireccion=(String)a[0]; yield null;}
            case "getStatus" -> estado;
            case "setHeader" -> {cabeceras.put((String)a[0],(String)a[1]); yield null;}
            default -> null;
        });
        void csrf() {parametros.put("csrf",SeguridadWeb.token(session));}
    }
    private static class Login extends LoginServlet {
        void get(Http h)throws Exception {super.doGet(h.req,h.resp);}
        void post(Http h)throws Exception {super.doPost(h.req,h.resp);}
    }
    private static class Acceso extends AccesoServlet {
        void get(Http h)throws Exception {super.doGet(h.req,h.resp);}
        void post(Http h)throws Exception {super.doPost(h.req,h.resp);}
    }
    @Test void loginGeneraTokenYVista() throws Exception {
        Http h=new Http(); h.ruta="/login"; h.conectado=false; new Login().get(h);
        assertEquals("/WEB-INF/vistas/login.jsp",h.vista); assertEquals(true,h.atributos.get("demoLocal"));
        String token=(String)h.sesion.get("csrf"); assertNotNull(token);
        assertEquals(32,Base64.getUrlDecoder().decode(token).length);
        assertEquals(token,SeguridadWeb.token(h.session));
    }
    @Test void loginConSesionRedirigeAlPanel() throws Exception {
        Http h=new Http(); h.sesion.put("rol","RRHH"); new Login().get(h);
        assertEquals("/app/acceso",h.redireccion);
    }
    @Test void loginRechazaCsrfIncorrecto() throws Exception {
        Http h=new Http(); h.csrf(); h.parametros.put("csrf","incorrecto"); new Login().post(h);
        assertEquals(403,h.estado); assertFalse(h.rotada); assertNull(h.sesion.get("rol"));
    }
    @Test void loginRechazaUsuarioDesconocido() throws Exception {
        Http h=new Http(); h.csrf(); h.parametros.put("usuario","inexistente"); h.parametros.put("clave","cualquiera"); new Login().post(h);
        assertEquals("/WEB-INF/vistas/login.jsp",h.vista); assertNotNull(h.atributos.get("error")); assertFalse(h.rotada);
    }
    @Test void loginLocalValidoRotaSesionYAsignaRol() throws Exception {
        String clave=System.getenv("CONTROL_ADMIN_PASSWORD");
        Http h=new Http(); h.csrf(); h.parametros.put("usuario","admin"); h.parametros.put("clave",clave==null||clave.isBlank()?"AndinaDemo2026!":clave);
        new Login().post(h); assertTrue(h.rotada); assertEquals("ADMIN",h.sesion.get("rol"));
        assertEquals(1200,h.intervalo); assertEquals("/app/acceso",h.redireccion);
    }
    @Test void demoNoAutenticaDesdeRedExternaSinConfiguracion() {
        String clave=System.getenv("CONTROL_ADMIN_PASSWORD"); assumeTrue(clave==null||clave.isBlank());
        Http h=new Http(); h.ip="192.0.2.10"; assertNull(SeguridadWeb.autenticar("admin","AndinaDemo2026!",h.req));
    }
    @Test void salirGetNoInvalidaSesion() throws Exception {
        Http h=new Http(); h.ruta="/salir"; new Login().get(h); assertEquals(405,h.estado); assertFalse(h.invalidada);
    }
    @Test void salirPostInvalidaSesion() throws Exception {
        Http h=new Http(); h.ruta="/salir"; h.sesion.put("rol","ADMIN"); h.csrf(); new Login().post(h);
        assertTrue(h.invalidada); assertEquals("/app/login",h.redireccion); assertNull(SeguridadWeb.rol(h.req));
    }
    @Test void permisosDeRoles() {
        Http h=new Http(); h.sesion.put("rol","ADMIN"); assertTrue(SeguridadWeb.esAdmin(h.req)); assertTrue(SeguridadWeb.esSeguridad(h.req)); assertTrue(SeguridadWeb.puedeExportar(h.req));
        h.sesion.put("rol","SEGURIDAD"); assertFalse(SeguridadWeb.esAdmin(h.req)); assertTrue(SeguridadWeb.esSeguridad(h.req)); assertFalse(SeguridadWeb.puedeExportar(h.req));
        h.sesion.put("rol","RRHH"); assertFalse(SeguridadWeb.esAdmin(h.req)); assertFalse(SeguridadWeb.esSeguridad(h.req)); assertTrue(SeguridadWeb.puedeExportar(h.req));
    }
    @Test void filtroProtegeCabecerasYHstsSoloEnHttps() throws Exception {
        Http h=new Http(); h.ruta="/login"; h.conectado=false; AtomicInteger llamadas=new AtomicInteger();
        FiltroSeguridad filtro=new FiltroSeguridad(); filtro.doFilter(h.req,h.resp,(a,b)->llamadas.incrementAndGet());
        assertEquals(1,llamadas.get()); assertEquals("UTF-8",h.codificacion); assertEquals("DENY",h.cabeceras.get("X-Frame-Options"));
        assertEquals("nosniff",h.cabeceras.get("X-Content-Type-Options")); assertEquals("no-store",h.cabeceras.get("Cache-Control")); assertNull(h.cabeceras.get("Strict-Transport-Security"));
        h.https=true; h.ruta="/css/estilos.css"; filtro.doFilter(h.req,h.resp,(a,b)->llamadas.incrementAndGet());
        assertEquals(2,llamadas.get()); assertNotNull(h.cabeceras.get("Strict-Transport-Security"));
    }
    @Test void filtroRegistraExcepcionComoError() {
        Http h=new Http(); h.sesion.put("rol","ADMIN"); var antes=MetricasAplicacion.consultar();
        assertThrows(IOException.class,()->new FiltroSeguridad().doFilter(h.req,h.resp,(a,b)->{throw new IOException("prueba");}));
        var despues=MetricasAplicacion.consultar(); assertEquals(antes.solicitudes()+1,despues.solicitudes()); assertEquals(antes.errores()+1,despues.errores());
    }
    @Test void controladorImpideOperacionesAdministrativasARrhh() throws Exception {
        Http h=new Http(); h.sesion.put("rol","RRHH"); Acceso servlet=new Acceso();
        for(String accion:List.of("registrar","estado","area","autorizar","revocar","simular","incidencia")) {
            h.estado=200; h.parametros.put("accion",accion); servlet.post(h); assertEquals(403,h.estado,accion); assertNull(h.redireccion);
        }
    }
    @Test void controladorImpideExportacionASeguridad() throws Exception {
        Http h=new Http(); h.sesion.put("rol","SEGURIDAD"); h.parametros.put("accion","exportar"); new Acceso().get(h); assertEquals(403,h.estado);
    }
}
