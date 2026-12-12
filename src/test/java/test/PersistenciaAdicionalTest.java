package test;

import dao.PersonaDAO;
import modelo.Persona;
import modelo.RegistroAcceso;
import monitoreo.MonitoreoBaseDatos;
import monitoreo.MetricasAplicacion;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.UUID;
import java.sql.SQLException;
import static org.junit.jupiter.api.Assertions.*;

/** Pruebas contra H2 temporal, con datos independientes y fechas controladas. */
class PersistenciaAdicionalTest {
    @BeforeAll static void preparar() {TestDatabaseSupport.inicializar();}
    private final PersonaDAO dao=new PersonaDAO();
    private String unico(){return UUID.randomUUID().toString();}
    private Persona persona() throws SQLException {Persona p=new Persona("Prueba "+unico(),"Trabajador","Andina",unico()); dao.registrar(p); return p;}
    @Test void persistenciaYEstadoDePersona() throws Exception {
        Persona p=persona(); assertTrue(p.getId()>0); assertTrue(dao.buscarPorIdentificador(p.getIdentificadorBiometrico()).isActiva());
        dao.cambiarEstado(p.getId(),false); assertFalse(dao.buscarPorIdentificador(p.getIdentificadorBiometrico()).isActiva());
        dao.cambiarEstado(p.getId(),true); assertTrue(dao.buscarPorIdentificador(p.getIdentificadorBiometrico()).isActiva());
        assertTrue(dao.listar().stream().anyMatch(x->x.getId()==p.getId()));
        assertNull(dao.buscarPorIdentificador(unico())); assertThrows(IllegalArgumentException.class,()->dao.cambiarEstado(-1,true));
    }
    @Test void identificadorDuplicadoSeRechaza() throws Exception {
        Persona p=persona(); SQLException e=assertThrows(SQLException.class,()->dao.registrar(new Persona("Duplicado","Trabajador","Andina",p.getIdentificadorBiometrico())));
        assertEquals("23505",e.getSQLState());
    }
    @Test void autorizacionRespetaLimitesYRevocacion() throws Exception {
        Persona p=persona(); String area="Area "+unico(); dao.registrarArea(area); assertTrue(dao.listarAreas().contains(area));
        LocalDate d=LocalDate.of(2026,1,15); LocalTime inicio=LocalTime.of(8,0), fin=LocalTime.of(17,0);
        dao.autorizar(p.getId(),area,d,d.plusDays(1),inicio,fin);
        assertTrue(dao.estaAutorizada(p.getId(),area,d.atTime(inicio))); assertTrue(dao.estaAutorizada(p.getId(),area,d.plusDays(1).atTime(fin)));
        assertFalse(dao.estaAutorizada(p.getId(),area,d.atTime(inicio.minusSeconds(1)))); assertFalse(dao.estaAutorizada(p.getId(),area,d.atTime(fin.plusSeconds(1))));
        assertFalse(dao.estaAutorizada(p.getId(),area,d.minusDays(1).atTime(inicio))); assertFalse(dao.estaAutorizada(p.getId(),area,d.plusDays(2).atTime(inicio)));
        assertFalse(dao.estaAutorizada(p.getId(),"Principal",d.atTime(inicio)));
        var a=dao.listarAutorizaciones().stream().filter(x->area.equals(x.getArea())).findFirst().orElseThrow();
        assertEquals(p.getNombres(),a.getPersona()); assertEquals(d,a.getDesde()); assertEquals(d.plusDays(1),a.getHasta()); assertEquals(inicio,a.getHoraInicio()); assertEquals(fin,a.getHoraFin()); assertTrue(a.isActiva());
        dao.revocar(a.getId()); assertFalse(dao.estaAutorizada(p.getId(),area,d.atTime(inicio))); assertThrows(IllegalArgumentException.class,()->dao.revocar(-1));
    }
    @Test void areaInexistenteNoPermiteAutorizar() throws Exception {
        Persona p=persona(); LocalDate d=LocalDate.of(2026,1,15);
        assertThrows(IllegalArgumentException.class,()->dao.autorizar(p.getId(),unico(),d,d,LocalTime.of(8,0),LocalTime.of(17,0)));
    }
    private RegistroAcceso movimiento(Persona p,String tipo,String resultado,LocalDateTime fecha) throws SQLException {
        RegistroAcceso r=new RegistroAcceso(p.getNombres(),tipo,resultado,"Prueba",fecha); r.setPersonaId(p.getId()); r.setArea("Principal"); dao.registrarAcceso(r); return r;
    }
    @Test void presenciaSoloConsideraMovimientosAutorizados() throws Exception {
        Persona p=persona(); LocalDateTime fecha=LocalDateTime.of(2026,1,15,8,0);
        assertNull(dao.ultimoMovimientoAutorizado(p.getId()));
        movimiento(p,"ENTRADA","AUTORIZADO",fecha); assertTrue(dao.personasDentro().contains(p.getNombres()));
        movimiento(p,"SALIDA","RECHAZADO",fecha.plusMinutes(1)); assertEquals("ENTRADA",dao.ultimoMovimientoAutorizado(p.getId())); assertTrue(dao.personasDentro().contains(p.getNombres()));
        movimiento(p,"SALIDA","AUTORIZADO",fecha.plusMinutes(2)); assertEquals("SALIDA",dao.ultimoMovimientoAutorizado(p.getId())); assertFalse(dao.personasDentro().contains(p.getNombres()));
        assertTrue(dao.listarAccesos().stream().anyMatch(r->Integer.valueOf(p.getId()).equals(r.getPersonaId()) && "Principal".equals(r.getArea()) && "RECHAZADO".equals(r.getResultado())));
    }
    @Test void incidenciaSePersisteConSuDescripcion() throws Exception {
        String descripcion="Incidencia "+unico(); dao.registrarIncidencia("Otro",descripcion);
        var i=dao.listarIncidencias().stream().filter(x->descripcion.equals(x.getDescripcion())).findFirst().orElseThrow();
        assertEquals("Otro",i.getTipo()); assertTrue(i.getId()>0); assertNotNull(i.getFechaHora());
    }
    @Test void comprobacionRealDeH2ActualizaSalud() throws Exception {
        // Invocación directa del chequeo periódico: evita esperar el temporizador.
        var metodo=MonitoreoBaseDatos.class.getDeclaredMethod("comprobarDisponibilidad"); metodo.setAccessible(true);
        MetricasAplicacion.registrarSalud(false,0); metodo.invoke(new MonitoreoBaseDatos());
        var m=MetricasAplicacion.consultar(); assertEquals("DISPONIBLE",m.saludH2()); assertTrue(m.ultimaComprobacionEpochMs()>0); assertTrue(m.latenciaH2Ms()>=0);
    }
}
