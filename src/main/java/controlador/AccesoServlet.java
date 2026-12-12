package controlador;

import dao.PersonaDAO;
import notificaciones.NotificadorConsola;
import servicio.AccesoServicio;
import servicio.ReporteExcelServicio;
import seguridad.SeguridadWeb;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;

/** Controlador MVC de las operaciones y consultas del panel de acceso. */
@WebServlet(name = "AccesoServlet", urlPatterns = {"/acceso"})
public class AccesoServlet extends HttpServlet {
    private static final Logger LOG = LoggerFactory.getLogger(AccesoServlet.class);
    private AccesoServicio servicio;

    @Override public void init() { servicio = new AccesoServicio(new PersonaDAO(), new NotificadorConsola()); }

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("exportar".equals(req.getParameter("accion"))) {
            if (!SeguridadWeb.puedeExportar(req)) { resp.sendError(403); return; }
            exportarReporte(resp); return;
        }
        if (req.getSession().getAttribute("mensaje") != null) {
            req.setAttribute("mensaje",req.getSession().getAttribute("mensaje"));
            req.getSession().removeAttribute("mensaje");
        }
        if (req.getSession().getAttribute("error") != null) {
            req.setAttribute("error",req.getSession().getAttribute("error"));
            req.getSession().removeAttribute("error");
        }
        cargarDatos(req);
        SeguridadWeb.token(req.getSession());
        req.getRequestDispatcher("/WEB-INF/vistas/inicio.jsp").forward(req,resp);
    }

    private void exportarReporte(HttpServletResponse resp) throws IOException {
        try {
            byte[] archivo = new ReporteExcelServicio().generarReporteAccesos(servicio.listarAccesos());
            resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            resp.setHeader("Content-Disposition", "attachment; filename=bitacora_accesos.xlsx");
            resp.setContentLength(archivo.length);
            org.apache.commons.io.IOUtils.copy(new java.io.ByteArrayInputStream(archivo),resp.getOutputStream());
            LOG.info("Reporte Excel de bitácora generado");
        } catch (SQLException e) {
            LOG.error("Error al exportar bitácora",e);
            if (!resp.isCommitted()) resp.sendError(500,"No se pudo generar el reporte.");
        }
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String accion=req.getParameter("accion");
        try {
            String mensaje;
            switch (accion==null ? "" : accion) {
                case "registrar":
                    exigirAdmin(req);
                    mensaje=servicio.registrarPersona(req.getParameter("nombres"),req.getParameter("tipo"),
                        req.getParameter("empresa"),req.getParameter("identificador")); break;
                case "estado":
                    exigirAdmin(req);
                    mensaje=servicio.cambiarEstado(req.getParameter("personaId"), "true".equals(req.getParameter("activa"))); break;
                case "area":
                    exigirAdmin(req); mensaje=servicio.registrarArea(req.getParameter("nombreArea")); break;
                case "autorizar":
                    exigirAdmin(req);
                    mensaje=servicio.autorizarPersona(req.getParameter("personaId"),req.getParameter("area"),
                        req.getParameter("desde"),req.getParameter("hasta"),req.getParameter("inicio"),req.getParameter("fin")); break;
                case "revocar":
                    exigirAdmin(req); mensaje=servicio.revocarAutorizacion(req.getParameter("autorizacionId")); break;
                case "simular":
                    exigirSeguridad(req);
                    mensaje=servicio.simularAcceso(req.getParameter("identificadorAcceso"),req.getParameter("movimiento"),
                        req.getParameter("areaAcceso")); break;
                case "incidencia":
                    exigirSeguridad(req);
                    mensaje=servicio.registrarIncidencia(req.getParameter("tipoIncidencia"),req.getParameter("descripcion")); break;
                default: resp.sendError(400,"Operación desconocida."); return;
            }
            req.getSession().setAttribute("mensaje",mensaje);
        } catch (IllegalArgumentException e) {
            req.getSession().setAttribute("error",e.getMessage());
        } catch (SecurityException e) {
            resp.sendError(403,"Permisos insuficientes.");return;
        } catch (SQLException e) {
            LOG.error("Error de base de datos",e);
            req.getSession().setAttribute("error","No fue posible completar la operación.");
        }
        resp.sendRedirect(req.getContextPath()+"/acceso");
    }

    private static void exigirAdmin(HttpServletRequest req) {
        if (!SeguridadWeb.esAdmin(req)) throw new SecurityException("Sin permisos.");
    }
    private static void exigirSeguridad(HttpServletRequest req) {
        if (!SeguridadWeb.esSeguridad(req)) throw new SecurityException("Sin permisos.");
    }
    private void cargarDatos(HttpServletRequest req) throws ServletException {
        try {
            req.setAttribute("personas",servicio.listarPersonas());
            req.setAttribute("accesos",servicio.listarAccesos());
            req.setAttribute("areas",servicio.listarAreas());
            req.setAttribute("presentes",servicio.personasDentro());
            req.setAttribute("autorizaciones",servicio.listarAutorizaciones());
            req.setAttribute("incidencias",servicio.listarIncidencias());
        } catch (SQLException e) {
            LOG.error("Error al cargar datos del sistema",e);
            throw new ServletException("No fue posible cargar la información.",e);
        }
    }
}
