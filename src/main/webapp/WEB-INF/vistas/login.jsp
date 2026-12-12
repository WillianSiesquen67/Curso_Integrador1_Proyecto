<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<!DOCTYPE html><html lang="es"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Ingreso | Planta Industrial Andina</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/estilos.css"></head>
<body><header class="top"><div><span class="eyebrow">PLANTA INDUSTRIAL ANDINA</span><h1>Acceso al sistema</h1><p>Control de acceso biométrico simulado</p></div></header>
<main class="wrap"><section class="panel login-panel"><h2>Iniciar sesión</h2><p>Ingresa con una cuenta autorizada para continuar.</p>
<% if(request.getAttribute("error")!=null){ %><div class="alert error">Credenciales incorrectas o cuenta no configurada.</div><% } %>
<form method="post" action="<%=request.getContextPath()%>/login">
<input type="hidden" name="csrf" value="<%=seguridad.SeguridadWeb.token(session)%>">
<label for="usuario">Usuario</label><input id="usuario" name="usuario" maxlength="30" autocomplete="username" required placeholder="admin, seguridad o rrhh">
<label for="clave">Contraseña</label><input id="clave" name="clave" type="password" maxlength="128" autocomplete="current-password" required>
<button type="submit">Ingresar</button>
</form>
<% if(Boolean.TRUE.equals(request.getAttribute("demoLocal"))){ %>
<p class="hint">Solo para pruebas en localhost: usuarios <strong>admin</strong>, <strong>seguridad</strong> o <strong>rrhh</strong>, clave <code>AndinaDemo2026!</code>. Configura contraseñas propias mediante variables de entorno para otros equipos.</p>
<% } %></section><footer>Prototipo académico · Sin biometría real</footer></main></body></html>
