package modelo;

import java.time.LocalDate;
import java.time.LocalTime;

public class Autorizacion {
    private int id;
    private String persona;
    private String area;
    private LocalDate desde;
    private LocalDate hasta;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private boolean activa;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getPersona() { return persona; }
    public void setPersona(String persona) { this.persona = persona; }
    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }
    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
    public LocalDate getHasta() { return hasta; }
    public void setHasta(LocalDate hasta) { this.hasta = hasta; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }
    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
}
