# Sistema de Control de Acceso Biométrico – Planta Industrial Andina

**Prototipo académico mejorado** en Java 17 con **Servlets/JSP, MVC, DAO/JDBC, H2, SOLID, JUnit 5, Guava, Apache POI, Commons y Logback**. Mantiene los archivos y registros generados por la versión de Semana 10.

> **Importante:** es un sistema de demostración, NO un sistema seguro para una planta real. La biometría es ficticia: el identificador `BIO-1001` es solo un código de práctica, no una huella digital. Los controles de roles del prototipo no sustituyen autenticación corporativa, lectores físicos, pruebas de seguridad ni auditoría inmutable.

## Ejecutar con NetBeans (recomendado)
1. Descomprime el ZIP y abre la carpeta `ControlAccesoBiometricoMVC` mediante **File → Open Project**.
2. Utiliza **JDK 17** (también debería funcionar en JDK 21) y **Apache Tomcat 9**. **No uses Tomcat 10/11:** el proyecto está construido con `javax.servlet`, no `jakarta.servlet`.
3. Espera a que Maven descargue dependencias. Haz **Clean and Build** y luego **Run**.
4. Configura el conector HTTPS de Tomcat 9 según `docs/SEGURIDAD_SEMANA14.md` y abre `https://localhost:8443/ControlAccesoBiometricoMVC/`.
5. En `localhost` puedes utilizar estos usuarios académicos:

| Usuario | Contraseña DEMO solo en localhost | Rol |
|---|---|---|
| `admin` | `AndinaDemo2026!` | Registro, personas, áreas, autorizaciones, accesos, incidencias, reportes |
| `seguridad` | `AndinaDemo2026!` | Registrar entradas/salidas, incidencias, consultar registros |
| `rrhh` | `AndinaDemo2026!` | Consultar información y exportar reportes |

Esta contraseña compartida es **exclusiva del prototipo académico en loopback**. Si accedes desde otra computadora, configura credenciales mediante variables de entorno `CONTROL_ADMIN_PASSWORD`, `CONTROL_SEGURIDAD_PASSWORD` y `CONTROL_RRHH_PASSWORD` **antes de iniciar Tomcat**. No publiques una aplicación con credenciales de demostración.

También puedes usar `mvn clean test` y `mvn clean package`, con Maven instalado. El archivo WAR resultante queda en `target/ControlAccesoBiometricoMVC.war`.

### Despliegue manual en Tomcat 9
`mvn clean package` **solo construye el WAR**; no actualiza automáticamente una copia que ya esté en `Tomcat/webapps`. Para desplegar la versión nueva, detén Tomcat, copia el WAR generado a `webapps` y vuelve a iniciarlo. No elimines la carpeta `data` de Tomcat: contiene la base de datos persistente.

## Recorrido de demostración
1. Entra como **admin** y registra a una persona usando el identificador ficticio `BIO-1001`.
2. Crea un área, por ejemplo `Almacén`, o usa el área inicial `Principal`.
3. Asigna una autorización a esa persona, seleccionando área, fecha de inicio/fin y horario del día. El horario debe contener la hora real de la prueba (por ejemplo, 00:00–23:59 para el día de la demostración).
4. Entra como **seguridad** y registra una **ENTRADA** con `BIO-1001` y el área autorizada. Aparecerá `AUTORIZADO`.
5. Prueba un área distinta o un ID desconocido: debe registrarse `RECHAZADO`.
6. Observa la sección **Personas actualmente dentro** y registra una **SALIDA**. La persona ya no debe aparecer dentro.
7. Registra una incidencia y revisa el historial.
8. Como **admin** o **rrhh**, usa el botón **Exportar a Excel**.

## Qué se mejoró
- Restricciones de acceso por **persona, área, fecha y horario**, con revocación y control de entradas/salidas duplicadas.
- Se agregó **estado de persona (activa/inactiva)**, control de personas actualmente dentro, incidencias y fallo de dispositivo simulado.
- Inicio de sesión por roles académicos, sesiones temporales, token anti-CSRF, escapado HTML y cabeceras de seguridad. Las operaciones sensibles se autorizan de nuevo en el controlador, no solo ocultando botones.
- Consultas SQL parametrizadas, límites de longitud y mensajes controlados ante valores duplicados.
- Las tablas nuevas se crean automáticamente y la bitácora original no se borra. Ahora las filas nuevas incluyen `persona_id` y `area`.
- Bitácora visual limitada a los **últimos 500 eventos** para mantener ágil la vista y el Excel, y se conserva Logback para registro operativo.
- JUnit agrega pruebas de accesos permitidos y rechazados, salidas, incidencias y validación.

## Base de datos
H2 usa una ruta absoluta y estable por defecto: `<CATALINA_BASE>/data/control_acceso.mv.db`. Esto evita que la ubicación cambie cuando Tomcat se inicia desde `bin`, NetBeans o una terminal distinta. La aplicación recuerda la ruta seleccionada en `<CATALINA_BASE>/data/control_acceso.path` y muestra la ubicación elegida en el log de Tomcat. Si encuentra una base anterior en la carpeta de trabajo o en `bin/data`, intenta reutilizarla para no ocultar los registros existentes.

Puedes definir estas variables antes de iniciar Tomcat:

- `CONTROL_DB_URL` = por ejemplo `jdbc:h2:file:D:/datos/control_acceso;AUTO_SERVER=TRUE`
- `CONTROL_DB_USER` y `CONTROL_DB_PASSWORD` para credenciales de la base H2.

**Importante:** si los registros anteriores no aparecen, no borres archivos `.mv.db`. Busca las bases existentes y revisa la línea `Ubicación de la base de datos H2` en el log de Tomcat. Podría existir una base anterior en otra carpeta; en ese caso, haz una copia de seguridad antes de cambiar `CONTROL_DB_URL` o mover archivos.

El diseño actual conserva registros anteriores de la Semana 10; las filas antiguas carecen de `persona_id`, por lo que no forman parte del cálculo de ocupación (se cuentan solo los eventos nuevos vinculados a personas). Haz una copia de seguridad de la base antes de migrar versiones.

## Alcance del informe: implementado frente a pendiente
El informe incluye un **alcance proyectado mayor**. Este ZIP incorpora registro de personas, áreas, autorizaciones por fecha/horario, simulación de accesos, control de ocupación, incidencias, roles simples y Excel de bitácora. Todavía NO incluye puertas físicas individuales, calendarios complejos ni turnos nocturnos, aprobaciones multinivel, alta de cuentas desde la web, reportes completos de ausencias/tardanzas, una bitácora de cambios administrativos inmutable, ni conectividad real con lectores biométricos. El backend **no usa Spring Boot, Thymeleaf, PostgreSQL ni Supabase**: se implementó con Servlets/JSP + JDBC/H2 para mantener compatibilidad con las prácticas del curso.

## Precauciones para una implantación real
- Reemplazar el inicio de sesión académico por un proveedor de identidad con contraseñas hasheadas y control de intentos.
- Ejecutar sobre HTTPS; configurar cookies `Secure`, separación de usuarios, secreto de H2, backups, rotación y retención.
- Evitar exposición de datos personales: usar datos ficticios y no registrar identificadores completos en logs.
- Implementar validación de permisos contra reglas de puertas/turnos reales, control de concurrencia/transacciones, protección contra automatización y alarmas.
- Revisar CVE de bibliotecas y ejecutar pruebas de integración, carga y seguridad antes de despliegues.

## Pruebas de software y cobertura (Semana 13)

Se ampliaron las pruebas JUnit 5 sin retirar las pruebas unitarias existentes. Se añadieron pruebas de integración del `AccesoServlet` con H2 y una simulación de 40 registros concurrentes con 8 hilos. Para ejecutar toda la suite:

```bash
mvn clean test
```

Para generar también el informe de cobertura JaCoCo:

```bash
mvn clean verify
```

Abrir `target/site/jacoco/index.html` para consultar la cobertura por paquete y clase. El alcance y las limitaciones de las pruebas se describen en `docs/PRUEBAS_SEMANA13.md`.

## Pruebas de seguridad y endurecimiento (Semana 14)

Se agregó OWASP Dependency-Check al `pom.xml` para analizar vulnerabilidades conocidas en las dependencias. Ejecuta `mvn clean verify` y revisa `target/dependency-check/dependency-check-report.html`. El análisis requiere conexión a Internet en la primera ejecución.

También se incorporó configuración HTTPS de prueba para Tomcat 9, un certificado autofirmado local y endurecimiento de cookie de sesión/cabeceras. Sigue los pasos de `docs/SEGURIDAD_SEMANA14.md`. El acceso de prueba es `https://localhost:8443/ControlAccesoBiometricoMVC/`. El certificado es solo para laboratorio y no debe usarse en producción.


## Despliegue y configuración del servidor (Semana 15)

Se agregó `scripts/deploy-tomcat9.ps1` para automatizar la compilación Maven, la generación del WAR, el respaldo de la versión desplegada y la copia a `Tomcat/webapps`. El script conserva la carpeta `CATALINA_BASE/data` para no eliminar la base H2 persistente. Las instrucciones, requisitos, comandos y alternativa de despliegue en una VM cloud se encuentran en `docs/DESPLIEGUE_SEMANA15.md`.

**Compatibilidad:** esta versión utiliza `javax.servlet` 4.0.1, por lo que el servidor objetivo es Apache Tomcat 9. Tomcat 10 o superior requiere migrar a `jakarta.servlet`; no se debe desplegar este WAR directamente en Tomcat 10/11.


## Monitoreo y mantenimiento (Semana 16)

Se incorporó `monitoreo.MonitoreoBaseDatos`, que comprueba la disponibilidad de H2 cada 60 segundos mientras la aplicación está activa y registra alertas de caída y recuperación. Logback conserva los registros existentes y añade `logs/alertas-base-datos.log` para eventos WARN/ERROR relacionados con la base de datos.

Se añadieron `scripts/backup-h2.ps1` para generar respaldos consistentes ZIP mediante `BACKUP TO` de H2 y `scripts/configurar-respaldo-h2.ps1` para programar su ejecución diaria en Windows (02:00 por defecto). Los respaldos se guardan en `CATALINA_BASE/backups/h2` con retención predeterminada de 30 días. Instrucciones completas: `docs/MONITOREO_MANTENIMIENTO_SEMANA16.md`.

Antes de programar el respaldo, inicia la aplicación una vez para crear `CATALINA_BASE/data/control_acceso.path`. La cuenta que ejecute la tarea debe tener permisos sobre Tomcat y el directorio de respaldos. No borrar `CATALINA_BASE/data`.

## Entrega final
Como ADMIN, consulta `https://localhost:8443/ControlAccesoBiometricoMVC/monitoreo`. Véase `docs/PLAN_OPERATIVO_FINAL.md` y `docs/VALIDACION_FINAL.md`.
