package seguridad;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.*;
import java.io.IOException;
import monitoreo.MetricasAplicacion;
import java.nio.charset.StandardCharsets;

/** Aplica controles de sesión, CSRF y cabeceras; registra tiempos y estados HTTP. */
@WebFilter("/*")
public class FiltroSeguridad implements Filter {
    @Override public void doFilter(ServletRequest entrada, ServletResponse salida, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest)entrada;
        HttpServletResponse resp = (HttpServletResponse)salida;

        long inicio = System.nanoTime();
        int estado = 500;
        try {
            procesar(req, resp, chain);
            estado = resp.getStatus();
        } finally {
            MetricasAplicacion.registrar(System.nanoTime() - inicio, estado);
        }
    }

    private void procesar(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        // Debe establecerse ANTES de cualquier getParameter(), porque el filtro valida CSRF
        // y eso hace que el contenedor lea el formulario antes de entrar al Servlet.
        req.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resp.setCharacterEncoding(StandardCharsets.UTF_8.name());

        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "DENY");
        resp.setHeader("Referrer-Policy", "no-referrer");
        resp.setHeader("Content-Security-Policy", "default-src 'self'; object-src 'none'; frame-ancestors 'none'; base-uri 'self'");
        resp.setHeader("Cache-Control", "no-store");
        // HSTS se envía únicamente sobre HTTPS; nunca debe anunciarse desde HTTP.
        if (req.isSecure()) {
            resp.setHeader("Strict-Transport-Security", "max-age=15552000");
        }
        resp.setHeader("X-Permitted-Cross-Domain-Policies", "none");
        String ruta = req.getRequestURI().substring(req.getContextPath().length());
        if (ruta.startsWith("/css/") || "/login".equals(ruta)) {
            chain.doFilter(req,resp); return;
        }
        if (SeguridadWeb.rol(req) == null) {
            resp.sendRedirect(req.getContextPath()+"/login"); return;
        }
        if ("POST".equalsIgnoreCase(req.getMethod()) && !SeguridadWeb.csrfValido(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN,"Formulario caducado o solicitud no válida."); return;
        }
        chain.doFilter(req,resp);
    }
}
