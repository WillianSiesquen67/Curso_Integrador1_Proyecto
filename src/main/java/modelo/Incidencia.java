package modelo;

import java.time.LocalDateTime;

public class Incidencia {
    private final int id;
    private final String tipo;
    private final String descripcion;
    private final LocalDateTime fechaHora;

    public Incidencia(int id, String tipo, String descripcion, LocalDateTime fechaHora) {
        this.id = id;
        this.tipo = tipo;
        this.descripcion = descripcion;
        this.fechaHora = fechaHora;
    }
    public int getId() { return id; }
    public String getTipo() { return tipo; }
    public String getDescripcion() { return descripcion; }
    public LocalDateTime getFechaHora() { return fechaHora; }
}
