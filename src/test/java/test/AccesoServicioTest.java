package test;

import dao.PersonaDAO;
import modelo.Persona;
import modelo.RegistroAcceso;
import org.junit.jupiter.api.Test;
import servicio.AccesoServicio;
import java.time.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AccesoServicioTest {
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-10-26T15:00:00Z"),ZoneOffset.UTC);
    private static class DAOPrueba extends PersonaDAO {
        boolean autorizado = true;
        boolean activa = true;
        String ultimo = null;
        final List<RegistroAcceso> eventos = new ArrayList<>();
        @Override public Persona buscarPorIdentificador(String id) {
            if (!"BIO-1001".equals(id)) return null;
            Persona p = new Persona("Ana Torres","Trabajador","Andina",id);
            p.setId(1); p.setActiva(activa); return p;
        }
        @Override public boolean estaAutorizada(int id, String area, LocalDateTime ahora) {
            return autorizado && "Principal".equals(area);
        }
        @Override public String ultimoMovimientoAutorizado(int id) { return ultimo; }
        @Override public void registrarAcceso(RegistroAcceso r) {
            eventos.add(r);
        }
    }

    @Test void accesoAutorizadoConPermisoVigente() throws Exception {
        DAOPrueba dao = new DAOPrueba();
        AccesoServicio servicio=new AccesoServicio(dao,m-> {},RELOJ);
        assertTrue(servicio.simularAcceso("BIO-1001","ENTRADA","Principal").startsWith("AUTORIZADO"));
        assertEquals(1,dao.eventos.size());
        assertEquals(1,dao.eventos.get(0).getPersonaId());
    }
    @Test void accesoSinAutorizacionDebeRechazarse() throws Exception {
        DAOPrueba dao = new DAOPrueba(); dao.autorizado=false;
        assertTrue(new AccesoServicio(dao,m->{},RELOJ).simularAcceso("BIO-1001","ENTRADA","Principal").startsWith("RECHAZADO"));
    }
    @Test void identificadorDesconocidoDebeRechazarseYAuditarse() throws Exception {
        DAOPrueba dao = new DAOPrueba();
        assertTrue(new AccesoServicio(dao,m->{},RELOJ).simularAcceso("BIO-9999","ENTRADA","Principal").startsWith("RECHAZADO"));
        assertEquals("RECHAZADO",dao.eventos.get(0).getResultado());
        assertNull(dao.eventos.get(0).getPersonaId());
    }
    @Test void entradaDuplicadaNoDebePermitirse() throws Exception {
        DAOPrueba dao = new DAOPrueba(); dao.ultimo="ENTRADA";
        assertTrue(new AccesoServicio(dao,m->{},RELOJ).simularAcceso("BIO-1001","ENTRADA","Principal").startsWith("RECHAZADO"));
    }
    @Test void salidaSinEntradaPreviaDebeRechazarse() throws Exception {
        DAOPrueba dao = new DAOPrueba();
        assertTrue(new AccesoServicio(dao,m->{},RELOJ).simularAcceso("BIO-1001","SALIDA","Principal").startsWith("RECHAZADO"));
    }
    @Test void salidaTrasEntradaEsPermitidaInclusoSinVigencia() throws Exception {
        DAOPrueba dao = new DAOPrueba();dao.ultimo="ENTRADA";dao.autorizado=false;
        assertTrue(new AccesoServicio(dao,m->{},RELOJ).simularAcceso("BIO-1001","SALIDA","Principal").startsWith("AUTORIZADO"));
    }
    @Test void salidaDePersonaInactivaConEntradaPreviaDebePermitirse() throws Exception {
        DAOPrueba dao = new DAOPrueba(); dao.activa=false; dao.ultimo="ENTRADA";
        assertTrue(new AccesoServicio(dao,m->{},RELOJ).simularAcceso("BIO-1001","SALIDA","Principal").startsWith("AUTORIZADO"));
    }
    @Test void personaInactivaSeRechaza() throws Exception {
        DAOPrueba dao = new DAOPrueba();dao.activa=false;
        assertTrue(new AccesoServicio(dao,m->{},RELOJ).simularAcceso("BIO-1001","ENTRADA","Principal").startsWith("RECHAZADO"));
    }
    @Test void nombreVacioDebeGenerarErrorDeValidacion() {
        AccesoServicio servicio=new AccesoServicio(new DAOPrueba(),m->{},RELOJ);
        assertThrows(IllegalArgumentException.class,()->servicio.registrarPersona(" ","Trabajador","Andina","BIO-1001"));
    }
    @Test void tipoPersonaNoPermitidoDebeGenerarError() {
        AccesoServicio servicio=new AccesoServicio(new DAOPrueba(),m->{},RELOJ);
        assertThrows(IllegalArgumentException.class,()->servicio.registrarPersona("Ana","AdministradorTotal","Andina","BIO-1001"));
    }
    @Test void movimientoInvalidoDebeGenerarError() {
        AccesoServicio servicio=new AccesoServicio(new DAOPrueba(),m->{},RELOJ);
        assertThrows(IllegalArgumentException.class,()->servicio.simularAcceso("BIO-1001","BORRAR","Principal"));
    }
    @Test void autorizacionConHorasInvertidasDebeRechazarse() {
        AccesoServicio servicio=new AccesoServicio(new DAOPrueba(),m->{},RELOJ);
        assertThrows(IllegalArgumentException.class,()->servicio.autorizarPersona("1","Principal","2026-10-26","2026-11-26","18:00","08:00"));
    }
    @Test void incidenciaVaciaDebeRechazarse() {
        AccesoServicio servicio=new AccesoServicio(new DAOPrueba(),m->{},RELOJ);
        assertThrows(IllegalArgumentException.class,()->servicio.registrarIncidencia("Seguridad"," "));
    }
}
