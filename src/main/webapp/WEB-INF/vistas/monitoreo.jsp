<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<% String ctx=request.getContextPath(); %>
<!DOCTYPE html><html lang="es"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Monitoreo | Planta Industrial Andina</title><link rel="stylesheet" href="<%=ctx%>/css/estilos.css"><link rel="stylesheet" href="<%=ctx%>/css/monitoreo.css?v=2"><script charset="UTF-8" defer src="<%=ctx%>/js/monitoreo.js?v=2"></script></head>
<body><header class="top"><div><span class="eyebrow">PLANTA INDUSTRIAL ANDINA</span><h1>Monitoreo del sistema</h1><p>Administración · Rendimiento y disponibilidad</p></div><a class="export-link" href="<%=ctx%>/acceso">Volver al panel</a></header>
<main class="wrap" id="monitor" data-endpoint="<%=ctx%>/monitoreo" data-login="<%=ctx%>/login">
<p id="estado" class="alert" role="status">Cargando métricas…</p>
<section class="monitor-grid" aria-label="Indicadores operativos">
<div class="stat"><span>Estado H2</span><strong id="saludH2">—</strong></div>
<div class="stat"><span>Latencia H2</span><strong id="latenciaH2Ms">—</strong></div>
<div class="stat"><span>Solicitudes HTTP</span><strong id="solicitudes">—</strong></div>
<div class="stat"><span>Errores HTTP 5xx</span><strong id="errores5xx">—</strong></div>
<div class="stat"><span>Respuesta promedio</span><strong id="promedioMs">—</strong></div>
<div class="stat"><span>Respuesta máxima</span><strong id="maximoMs">—</strong></div>
<div class="stat"><span>CPU del proceso</span><strong id="cpuProceso">—</strong></div>
<div class="stat"><span>Memoria heap JVM</span><strong id="heap">—</strong></div>
<div class="stat"><span>Hilos JVM</span><strong id="hilos">—</strong></div>
</section><section class="panel"><h2>Historial de rendimiento</h2><p>Últimas 40 muestras de esta pestaña. Promedio HTTP acumulado y latencia de la última comprobación H2; no es un historial persistente.</p><canvas id="tendencia" width="900" height="260" aria-label="Gráfico de tiempos de respuesta en milisegundos" role="img"></canvas><p class="monitor-legend"><span>Azul: promedio HTTP</span><span>Verde: latencia H2</span></p><p id="muestras" role="status">Sin muestras</p></section><section class="panel"><h2>Comprobación de salud</h2><p>Última comprobación: <strong id="ultima">—</strong></p><p>Actualización visual cada 15 segundos. H2 se comprueba cada 60 segundos. Los contadores HTTP son acumulados desde el arranque e incluyen consultas de monitoreo.</p><p><a href="<%=ctx%>/monitoreo">Consultar datos JSON</a></p></section><footer>Prototipo académico · Sin biometría real</footer></main></body></html>
