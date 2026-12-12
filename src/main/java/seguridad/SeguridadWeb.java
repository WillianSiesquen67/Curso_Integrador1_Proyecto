package seguridad;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Autenticación simple para un prototipo. En producción integrar un proveedor IAM. */
public final class SeguridadWeb {
    public static final String ADMIN = "ADMIN";
    public static final String SEGURIDAD = "SEGURIDAD";
    public static final String RRHH = "RRHH";
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private SeguridadWeb() {}

    public static String token(HttpSession sesion) {
        String token = (String) sesion.getAttribute("csrf");
        if (token == null) {
            byte[] bytes = new byte[32]; ALEATORIO.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            sesion.setAttribute("csrf",token);
        }
        return token;
    }
    public static boolean csrfValido(HttpServletRequest req) {
        HttpSession sesion = req.getSession(false);
        if (sesion == null) return false;
        String esperado = (String)sesion.getAttribute("csrf");
        String recibido = req.getParameter("csrf");
        return esperado != null && recibido != null &&
            MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8), recibido.getBytes(StandardCharsets.UTF_8));
    }
    public static String rol(HttpServletRequest req) {
        HttpSession sesion = req.getSession(false);
        return sesion == null ? null : (String)sesion.getAttribute("rol");
    }
    public static boolean esAdmin(HttpServletRequest req) { return ADMIN.equals(rol(req)); }
    public static boolean esSeguridad(HttpServletRequest req) {
        return ADMIN.equals(rol(req)) || SEGURIDAD.equals(rol(req));
    }
    public static boolean puedeExportar(HttpServletRequest req) {
        return ADMIN.equals(rol(req)) || RRHH.equals(rol(req));
    }
    public static String autenticar(String usuario, String clave, HttpServletRequest req) {
        if (usuario == null || clave == null) return null;
        String variable;
        String rol;
        switch (usuario) {
            case "admin": variable = "CONTROL_ADMIN_PASSWORD"; rol = ADMIN; break;
            case "seguridad": variable = "CONTROL_SEGURIDAD_PASSWORD"; rol = SEGURIDAD; break;
            case "rrhh": variable = "CONTROL_RRHH_PASSWORD"; rol = RRHH; break;
            default: return null;
        }
        String esperado = System.getenv(variable);
        if ((esperado == null || esperado.isBlank()) && esLoopback(req)) {
            // Contraseña de DEMOSTRACIÓN, disponible solo en localhost sin configurar entorno.
            esperado = "AndinaDemo2026!";
        }
        if (esperado != null && !esperado.isEmpty() &&
                MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8), clave.getBytes(StandardCharsets.UTF_8)))
            return rol;
        return null;
    }
    public static boolean esLoopback(HttpServletRequest req) {
        String ip = req.getRemoteAddr();
        return "127.0.0.1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip);
    }
}
