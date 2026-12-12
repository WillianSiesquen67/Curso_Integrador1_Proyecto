package monitoreo;
import seguridad.SeguridadWeb;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
/** Vista de monitoreo reservada al administrador. */
@WebServlet("/monitoreo-panel")
public class PanelMonitoreoServlet extends HttpServlet {
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        if (!SeguridadWeb.esAdmin(req)) { resp.sendError(403); return; }
        req.getRequestDispatcher("/WEB-INF/vistas/monitoreo.jsp").forward(req, resp);
    }
}
