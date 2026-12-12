<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ page import="java.util.List,modelo.Persona,modelo.RegistroAcceso,modelo.Autorizacion,modelo.Incidencia,seguridad.SeguridadWeb" %>
<%
    List<Persona> personas=(List<Persona>)request.getAttribute("personas");
    List<RegistroAcceso> accesos=(List<RegistroAcceso>)request.getAttribute("accesos");
    List<String> areas=(List<String>)request.getAttribute("areas");
    List<String> presentes=(List<String>)request.getAttribute("presentes");
    List<Autorizacion> autorizaciones=(List<Autorizacion>)request.getAttribute("autorizaciones");
    List<Incidencia> incidencias=(List<Incidencia>)request.getAttribute("incidencias");
    boolean admin=SeguridadWeb.esAdmin(request);
    boolean guardia=SeguridadWeb.esSeguridad(request);
    boolean exportar=SeguridadWeb.puedeExportar(request);
    String csrf=SeguridadWeb.token(session);
    String ctx=request.getContextPath();
%>
<!DOCTYPE html><html lang="es"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Control de Acceso | Planta Industrial Andina</title><link rel="stylesheet" href="<%=ctx%>/css/estilos.css"></head>
<body><header class="top"><div><span class="eyebrow">PLANTA INDUSTRIAL ANDINA</span><h1>Sistema de Control de Acceso</h1><p>Prototipo académico · Biometría simulada · MVC / DAO / SOLID</p></div>
<div class="header-user"><% if(admin){ %><a class="export-link" href="<%=ctx%>/monitoreo-panel">Monitoreo del sistema</a><% } %><span class="pill">Rol: <%=escape(SeguridadWeb.rol(request))%></span><form method="post" action="<%=ctx%>/salir"><input type="hidden" name="csrf" value="<%=csrf%>"><button type="submit" class="light small">Cerrar sesión</button></form></div></header>
<main class="wrap">
<% if(admin){ %><section class="panel section-head" aria-label="Administración técnica"><div><h2>Monitoreo del sistema</h2><p>Disponibilidad, rendimiento y recursos del servidor.</p></div><a class="export-link" href="<%=ctx%>/monitoreo-panel">Abrir monitoreo</a></section><% } %>
<% if(request.getAttribute("mensaje")!=null){ %><div class="alert success" role="status"><%=escape((String)request.getAttribute("mensaje"))%></div><% } %>
<% if(request.getAttribute("error")!=null){ %><div class="alert error" role="alert"><%=escape((String)request.getAttribute("error"))%></div><% } %>
<section class="stats"><div class="stat"><span>Personas registradas</span><strong><%=personas.size()%></strong></div><div class="stat"><span>Personas dentro</span><strong><%=presentes.size()%></strong></div><div class="stat"><span>Eventos recientes</span><strong><%=accesos.size()%></strong></div><div class="stat"><span>Áreas</span><strong><%=areas.size()%></strong></div></section>

<% if(admin){ %>
<section class="columns"><div class="panel"><div class="panel-title"><span class="number">01</span><div><h2>Registrar persona</h2><p>Personal, contratistas y visitantes</p></div></div>
<form method="post" action="<%=ctx%>/acceso"><input type="hidden" name="accion" value="registrar"><input type="hidden" name="csrf" value="<%=csrf%>">
<label for="nombres">Nombres y apellidos</label><input id="nombres" name="nombres" maxlength="120" required placeholder="Ej. Ana Torres">
<label for="tipo">Tipo de persona</label><select id="tipo" name="tipo" required><option>Trabajador</option><option>Contratista</option><option>Visitante</option></select>
<label for="empresa">Empresa</label><input id="empresa" name="empresa" maxlength="120" placeholder="Ej. Planta Industrial Andina">
<label for="identificador">Identificador biométrico ficticio</label><input id="identificador" name="identificador" required minlength="3" maxlength="60" pattern="[A-Za-z0-9-]+" placeholder="Ej. BIO-1001">
<button type="submit">Registrar persona</button></form></div>
<div class="panel"><div class="panel-title"><span class="number">02</span><div><h2>Áreas de la planta</h2><p>Administrar zonas controladas</p></div></div>
<form method="post" action="<%=ctx%>/acceso"><input type="hidden" name="accion" value="area"><input type="hidden" name="csrf" value="<%=csrf%>">
<label for="nombreArea">Nombre del área</label><input id="nombreArea" name="nombreArea" maxlength="120" required placeholder="Ej. Almacén"><button type="submit">Crear área</button></form>
<p class="hint">Áreas disponibles: <% for(String area:areas){ %><span class="tag"><%=escape(area)%></span> <% } %></p></div></section>
<section class="panel"><div class="panel-title"><span class="number">03</span><div><h2>Asignar autorización</h2><p>Acceso permitido solo para área, fechas y horario configurados</p></div></div>
<form method="post" action="<%=ctx%>/acceso" class="inline-form"><input type="hidden" name="accion" value="autorizar"><input type="hidden" name="csrf" value="<%=csrf%>">
<div><label for="personaId">Persona</label><select name="personaId" id="personaId" required><option value="">Selecciona una persona</option><% for(Persona p:personas){ %><option value="<%=p.getId()%>"><%=escape(p.getNombres())%> (#<%=p.getId()%>)</option><% } %></select></div>
<div><label for="area">Área</label><select name="area" id="area" required><% for(String area:areas){ %><option value="<%=escape(area)%>"><%=escape(area)%></option><% } %></select></div>
<div><label for="desde">Desde</label><input id="desde" type="date" name="desde" required></div>
<div><label for="hasta">Hasta</label><input id="hasta" type="date" name="hasta" required></div>
<div><label for="inicio">Hora inicio</label><input id="inicio" type="time" name="inicio" value="08:00" required></div>
<div><label for="fin">Hora fin</label><input id="fin" type="time" name="fin" value="18:00" required></div>
<button type="submit">Autorizar acceso</button></form>
<p class="hint">Los turnos que cruzan la medianoche aún no están soportados. La autorización se revoca desde la tabla inferior.</p>
<div class="table-wrap"><table><thead><tr><th>Persona</th><th>Área</th><th>Vigencia</th><th>Horario</th><th>Estado</th><th>Acción</th></tr></thead><tbody>
<% if(autorizaciones.isEmpty()){ %><tr><td colspan="6" class="empty">Sin autorizaciones. Crea una para permitir entradas.</td></tr><% } else {for(Autorizacion a:autorizaciones){ %>
<tr><td><%=escape(a.getPersona())%></td><td><%=escape(a.getArea())%></td><td><%=a.getDesde()%> a <%=a.getHasta()%></td><td><%=a.getHoraInicio()%> - <%=a.getHoraFin()%></td><td><%=a.isActiva()?"Vigente administrativamente":"Revocada"%></td><td><% if(a.isActiva()){ %><form method="post" action="<%=ctx%>/acceso" class="table-form"><input type="hidden" name="csrf" value="<%=csrf%>"><input type="hidden" name="accion" value="revocar"><input type="hidden" name="autorizacionId" value="<%=a.getId()%>"><button class="small danger" type="submit">Revocar</button></form><% } %></td></tr>
<% }} %></tbody></table></div></section>
<% } %>

<% if(guardia){ %>
<section class="columns"><div class="panel dark"><div class="panel-title"><span class="number">04</span><div><h2>Simular acceso</h2><p>Identidad ficticia + autorización + estado de presencia</p></div></div>
<form method="post" action="<%=ctx%>/acceso"><input type="hidden" name="accion" value="simular"><input type="hidden" name="csrf" value="<%=csrf%>">
<label for="identificadorAcceso">Identificador biométrico</label><input id="identificadorAcceso" name="identificadorAcceso" required minlength="3" maxlength="60" placeholder="Ej. BIO-1001">
<label for="areaAcceso">Área</label><select id="areaAcceso" name="areaAcceso" required><% for(String area:areas){ %><option value="<%=escape(area)%>"><%=escape(area)%></option><% } %></select>
<label for="movimiento">Movimiento</label><select name="movimiento" id="movimiento"><option value="ENTRADA">Entrada</option><option value="SALIDA">Salida</option></select><button class="light" type="submit">Validar movimiento</button>
<p class="hint">No se capturan ni almacenan huellas reales. Las salidas se permiten aunque el turno haya finalizado, si existe una entrada pendiente.</p></form></div>
<div class="panel"><div class="panel-title"><span class="number">05</span><div><h2>Registrar incidencia</h2><p>Observaciones y fallas de dispositivo simulado</p></div></div>
<form method="post" action="<%=ctx%>/acceso"><input type="hidden" name="accion" value="incidencia"><input type="hidden" name="csrf" value="<%=csrf%>">
<label for="tipoIncidencia">Tipo</label><select id="tipoIncidencia" name="tipoIncidencia"><option>Seguridad</option><option>Dispositivo</option><option>Observación</option></select>
<label for="descripcion">Descripción</label><textarea id="descripcion" name="descripcion" required maxlength="400" rows="4" placeholder="Describe el incidente sin incluir contraseñas o biometría real."></textarea>
<button type="submit">Guardar incidencia</button></form></div></section>
<% } %>
<section class="panel"><div class="section-head"><div><h2>Personas actualmente dentro</h2><p>Calculado desde el último movimiento autorizado de cada persona</p></div><span class="tag"><%=presentes.size()%> presentes</span></div>
<% if(presentes.isEmpty()){ %><p class="empty">No hay entradas abiertas en los registros nuevos.</p><% } else { %><p><% for(String nombre:presentes){ %><span class="tag"><%=escape(nombre)%></span> <% } %></p><% } %></section>
<section class="panel"><div class="section-head"><div><h2>Personas registradas</h2><p>Directorio de datos académicos ficticios</p></div><span class="tag"><%=personas.size()%> registros</span></div>
<div class="table-wrap"><table><thead><tr><th>ID</th><th>Nombre</th><th>Tipo</th><th>Empresa</th><th>Identificador simulado</th><th>Estado</th><% if(admin){ %><th>Acción</th><% } %></tr></thead><tbody>
<% if(personas.isEmpty()){ %><tr><td colspan="<%=admin?7:6%>" class="empty">Aún no hay personas.</td></tr><% } else { for(Persona p:personas){ %>
<tr><td><%=p.getId()%></td><td><strong><%=escape(p.getNombres())%></strong></td><td><%=escape(p.getTipo())%></td><td><%=escape(p.getEmpresa())%></td><td><code><%=admin?escape(p.getIdentificadorBiometrico()):"Reservado"%></code></td><td><span class="status"><%=p.isActiva()?"Activa":"Inactiva"%></span></td>
<% if(admin){ %><td><form method="post" action="<%=ctx%>/acceso" class="table-form"><input type="hidden" name="csrf" value="<%=csrf%>"><input type="hidden" name="accion" value="estado"><input type="hidden" name="personaId" value="<%=p.getId()%>"><input type="hidden" name="activa" value="<%=!p.isActiva()%>"><button class="small" type="submit"><%=p.isActiva()?"Desactivar":"Activar"%></button></form></td><% } %></tr><% }} %></tbody></table></div></section>
<section class="panel"><div class="section-head"><div><h2>Bitácora de accesos</h2><p>Últimos 500 intentos, incluidos los rechazados</p></div><div class="section-actions"><span class="tag"><%=accesos.size()%> eventos</span>
<% if(SeguridadWeb.esAdmin(request)){ %><a class="export-link" href="<%=ctx%>/monitoreo-panel">Monitoreo del sistema</a> <% } %><% if(exportar){ %><a class="export-link" href="<%=ctx%>/acceso?accion=exportar">Exportar a Excel</a><% } %></div></div>
<div class="table-wrap"><table><thead><tr><th>Fecha</th><th>Persona</th><th>Área</th><th>Movimiento</th><th>Resultado</th><th>Detalle</th></tr></thead><tbody>
<% if(accesos.isEmpty()){ %><tr><td colspan="6" class="empty">Todavía no hay movimientos.</td></tr><% } else { for(RegistroAcceso r:accesos){ %>
<tr><td><%=r.getFechaHora()%></td><td><%=escape(r.getPersona())%></td><td><%=escape(r.getArea())%></td><td><%=escape(r.getTipoMovimiento())%></td><td><span class="<%="AUTORIZADO".equals(r.getResultado())?"status":"status denied"%>"><%=escape(r.getResultado())%></span></td><td><%=escape(r.getDetalle())%></td></tr>
<% }} %></tbody></table></div></section>
<section class="panel"><div class="section-head"><div><h2>Incidencias</h2><p>Últimas 100 observaciones de seguridad y fallas</p></div><span class="tag"><%=incidencias.size()%> registros</span></div>
<div class="table-wrap"><table><thead><tr><th>Fecha</th><th>Tipo</th><th>Descripción</th></tr></thead><tbody>
<% if(incidencias.isEmpty()){ %><tr><td colspan="3" class="empty">Sin incidencias registradas.</td></tr><% } else {for(Incidencia inc:incidencias){ %><tr><td><%=inc.getFechaHora()%></td><td><%=escape(inc.getTipo())%></td><td><%=escape(inc.getDescripcion())%></td></tr><% }} %></tbody></table></div></section>
<footer>Proyecto integrador · Identificación biométrica ficticia · No utilizar en control de acceso físico real</footer></main></body></html>
<%! private String escape(String s) { if(s==null)return "";return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#x27;"); } %>
