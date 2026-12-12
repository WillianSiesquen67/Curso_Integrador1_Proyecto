package dao;

import modelo.Persona;
import modelo.RegistroAcceso;
import modelo.Autorizacion;
import modelo.Incidencia;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/** DAO: encapsula SQL y evita SQL concatenado con valores de usuario. */
/** DAO JDBC para personas, áreas, autorizaciones, movimientos e incidencias. */
public class PersonaDAO {
    public void registrar(Persona p) throws SQLException {
        String sql = "INSERT INTO personas(nombres,tipo,empresa,identificador_biometrico,activa) VALUES(?,?,?,?,?)";
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getNombres()); ps.setString(2, p.getTipo());
            ps.setString(3, p.getEmpresa()); ps.setString(4, p.getIdentificadorBiometrico());
            ps.setBoolean(5, p.isActiva()); ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) p.setId(rs.getInt(1)); }
        }
    }

    public Persona buscarPorIdentificador(String identificador) throws SQLException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM personas WHERE identificador_biometrico = ?")) {
            ps.setString(1, identificador);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return mapearPersona(rs); }
        }
        return null;
    }

    public List<Persona> listar() throws SQLException {
        List<Persona> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM personas ORDER BY id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapearPersona(rs));
        }
        return lista;
    }

    public void cambiarEstado(int personaId, boolean activa) throws SQLException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement("UPDATE personas SET activa=? WHERE id=?")) {
            ps.setBoolean(1, activa); ps.setInt(2, personaId);
            if (ps.executeUpdate() != 1) throw new IllegalArgumentException("La persona seleccionada no existe.");
        }
    }

    public void registrarAcceso(RegistroAcceso r) throws SQLException {
        String sql = "INSERT INTO registros_acceso(persona,tipo_movimiento,resultado,detalle,fecha_hora,persona_id,area) VALUES(?,?,?,?,?,?,?)";
        try (Connection con = ConexionBD.obtenerConexion(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, r.getPersona()); ps.setString(2, r.getTipoMovimiento());
            ps.setString(3, r.getResultado()); ps.setString(4, r.getDetalle());
            ps.setTimestamp(5, Timestamp.valueOf(r.getFechaHora()));
            if (r.getPersonaId() == null) ps.setNull(6, Types.INTEGER); else ps.setInt(6, r.getPersonaId());
            ps.setString(7, r.getArea()); ps.executeUpdate();
        }
    }

    public List<RegistroAcceso> listarAccesos() throws SQLException {
        List<RegistroAcceso> lista = new ArrayList<>();
        String sql = "SELECT * FROM registros_acceso ORDER BY fecha_hora DESC,id DESC LIMIT 500";
        try (Connection con = ConexionBD.obtenerConexion(); PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapearAcceso(rs));
        }
        return lista;
    }

    public String ultimoMovimientoAutorizado(int personaId) throws SQLException {
        String sql = "SELECT tipo_movimiento FROM registros_acceso WHERE persona_id=? AND resultado='AUTORIZADO' ORDER BY fecha_hora DESC,id DESC LIMIT 1";
        try (Connection con = ConexionBD.obtenerConexion(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, personaId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }

    public List<String> personasDentro() throws SQLException {
        String sql = "SELECT persona_id,persona,tipo_movimiento FROM registros_acceso " +
                "WHERE resultado='AUTORIZADO' AND persona_id IS NOT NULL ORDER BY fecha_hora DESC,id DESC";
        List<String> presentes = new ArrayList<>();
        Set<Integer> revisadas = new HashSet<>();
        try (Connection con = ConexionBD.obtenerConexion(); PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("persona_id");
                if (revisadas.add(id) && "ENTRADA".equals(rs.getString("tipo_movimiento")))
                    presentes.add(rs.getString("persona"));
            }
        }
        return presentes;
    }

    public void registrarArea(String nombre) throws SQLException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement("INSERT INTO areas(nombre) VALUES(?)")) {
            ps.setString(1, nombre); ps.executeUpdate();
        }
    }

    public List<String> listarAreas() throws SQLException {
        List<String> areas = new ArrayList<>();
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement("SELECT nombre FROM areas ORDER BY nombre");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) areas.add(rs.getString(1));
        }
        return areas;
    }

    public void autorizar(int personaId, String area, LocalDate desde, LocalDate hasta,
                          LocalTime inicio, LocalTime fin) throws SQLException {
        String sql = "INSERT INTO autorizaciones(persona_id,area_id,desde,hasta,hora_inicio,hora_fin) " +
                "SELECT ?,id,?,?,?,? FROM areas WHERE nombre=?";
        try (Connection con = ConexionBD.obtenerConexion(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, personaId); ps.setDate(2, java.sql.Date.valueOf(desde)); ps.setDate(3, java.sql.Date.valueOf(hasta));
            ps.setTime(4, Time.valueOf(inicio)); ps.setTime(5, Time.valueOf(fin)); ps.setString(6, area);
            if (ps.executeUpdate() != 1) throw new IllegalArgumentException("Seleccione un área válida.");
        }
    }

    public boolean estaAutorizada(int personaId, String area, LocalDateTime instante) throws SQLException {
        String sql = "SELECT 1 FROM autorizaciones a JOIN areas ar ON a.area_id=ar.id " +
                "WHERE a.persona_id=? AND ar.nombre=? AND a.activa=TRUE AND ? BETWEEN a.desde AND a.hasta " +
                "AND ? BETWEEN a.hora_inicio AND a.hora_fin LIMIT 1";
        try (Connection con = ConexionBD.obtenerConexion(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, personaId); ps.setString(2, area);
            ps.setDate(3, java.sql.Date.valueOf(instante.toLocalDate())); ps.setTime(4, Time.valueOf(instante.toLocalTime()));
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public List<Autorizacion> listarAutorizaciones() throws SQLException {
        List<Autorizacion> lista = new ArrayList<>();
        String sql = "SELECT a.*,p.nombres,ar.nombre area FROM autorizaciones a " +
                "JOIN personas p ON p.id=a.persona_id JOIN areas ar ON ar.id=a.area_id ORDER BY a.id DESC LIMIT 200";
        try (Connection con = ConexionBD.obtenerConexion(); PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Autorizacion a = new Autorizacion();
                a.setId(rs.getInt("id")); a.setPersona(rs.getString("nombres")); a.setArea(rs.getString("area"));
                a.setDesde(rs.getDate("desde").toLocalDate()); a.setHasta(rs.getDate("hasta").toLocalDate());
                a.setHoraInicio(rs.getTime("hora_inicio").toLocalTime()); a.setHoraFin(rs.getTime("hora_fin").toLocalTime());
                a.setActiva(rs.getBoolean("activa")); lista.add(a);
            }
        }
        return lista;
    }

    public void revocar(int id) throws SQLException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement("UPDATE autorizaciones SET activa=FALSE WHERE id=?")) {
            ps.setInt(1,id);
            if (ps.executeUpdate() != 1) throw new IllegalArgumentException("La autorización no existe.");
        }
    }

    public void registrarIncidencia(String tipo, String descripcion) throws SQLException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement("INSERT INTO incidencias(tipo,descripcion,fecha_hora) VALUES(?,?,?)")) {
            ps.setString(1, tipo); ps.setString(2, descripcion);
            ps.setTimestamp(3,Timestamp.valueOf(LocalDateTime.now())); ps.executeUpdate();
        }
    }

    public List<Incidencia> listarIncidencias() throws SQLException {
        List<Incidencia> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM incidencias ORDER BY fecha_hora DESC,id DESC LIMIT 100");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(new Incidencia(rs.getInt("id"),rs.getString("tipo"),
                    rs.getString("descripcion"), rs.getTimestamp("fecha_hora").toLocalDateTime()));
        }
        return lista;
    }

    private Persona mapearPersona(ResultSet rs) throws SQLException {
        Persona p = new Persona();
        p.setId(rs.getInt("id")); p.setNombres(rs.getString("nombres")); p.setTipo(rs.getString("tipo"));
        p.setEmpresa(rs.getString("empresa")); p.setIdentificadorBiometrico(rs.getString("identificador_biometrico"));
        p.setActiva(rs.getBoolean("activa")); return p;
    }

    private RegistroAcceso mapearAcceso(ResultSet rs) throws SQLException {
        RegistroAcceso r = new RegistroAcceso();
        r.setId(rs.getInt("id")); r.setPersona(rs.getString("persona"));
        r.setTipoMovimiento(rs.getString("tipo_movimiento")); r.setResultado(rs.getString("resultado"));
        r.setDetalle(rs.getString("detalle")); r.setFechaHora(rs.getTimestamp("fecha_hora").toLocalDateTime());
        int pid = rs.getInt("persona_id"); if (!rs.wasNull()) r.setPersonaId(pid);
        r.setArea(rs.getString("area")); return r;
    }
}
