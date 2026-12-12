package monitoreo;

import seguridad.SeguridadWeb;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.Locale;

/** Consulta de métricas reservada al administrador autenticado. */
@WebServlet("/monitoreo")
public class MonitoreoServlet extends HttpServlet {
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!SeguridadWeb.esAdmin(req)) { resp.sendError(403); return; }
        var m = MetricasAplicacion.consultar();
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().printf(Locale.ROOT,
            "{\"solicitudes\":%d,\"errores5xx\":%d,\"promedioMs\":%.3f,\"maximoMs\":%.3f,\"saludH2\":\"%s\",\"ultimaComprobacionEpochMs\":%d,\"latenciaH2Ms\":%d,\"heapBytes\":%d,\"heapMaxBytes\":%d,\"hilos\":%d,\"cpuProceso\":%.4f}%n",
            m.solicitudes(),m.errores(),m.promedioMs(),m.maximoMs(),m.saludH2(),m.ultimaComprobacionEpochMs(),m.latenciaH2Ms(),m.heapBytes(),m.heapMaxBytes(),m.hilos(),m.cpuProceso());
    }
}
