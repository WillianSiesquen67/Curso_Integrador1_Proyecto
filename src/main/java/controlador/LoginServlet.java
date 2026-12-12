package controlador;

import seguridad.SeguridadWeb;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;

/** Gestiona el inicio y cierre de sesión del prototipo académico. */
@WebServlet(name="LoginServlet",urlPatterns={"/login","/salir"})
public class LoginServlet extends HttpServlet {
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        if ("/salir".equals(req.getServletPath())) { resp.sendError(405); return; }
        if (SeguridadWeb.rol(req) != null) { resp.sendRedirect(req.getContextPath()+"/acceso"); return; }
        req.setAttribute("demoLocal", SeguridadWeb.esLoopback(req));
        SeguridadWeb.token(req.getSession());
        req.getRequestDispatcher("/WEB-INF/vistas/login.jsp").forward(req,resp);
    }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        req.setCharacterEncoding("UTF-8");
        if (!SeguridadWeb.csrfValido(req)) { resp.sendError(403,"Formulario no válido."); return; }
        if ("/salir".equals(req.getServletPath())) {
            HttpSession sesion=req.getSession(false);
            if (sesion!=null) sesion.invalidate();
            resp.sendRedirect(req.getContextPath()+"/login");return;
        }
        String rol=SeguridadWeb.autenticar(req.getParameter("usuario"),req.getParameter("clave"),req);
        if (rol==null) {
            req.setAttribute("error","Credenciales incorrectas o cuenta no configurada.");
            req.setAttribute("demoLocal", SeguridadWeb.esLoopback(req));
            req.getRequestDispatcher("/WEB-INF/vistas/login.jsp").forward(req,resp);
            return;
        }
        req.changeSessionId();
        HttpSession sesion=req.getSession();
        sesion.setAttribute("rol",rol);
        sesion.setMaxInactiveInterval(20*60);
        resp.sendRedirect(req.getContextPath()+"/acceso");
    }
}
