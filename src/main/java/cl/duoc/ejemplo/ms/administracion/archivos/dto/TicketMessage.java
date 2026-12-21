
package cl.duoc.ejemplo.ms.administracion.archivos.dto;

import java.time.LocalDateTime;

public class TicketMessage {

    private String ticketId;
    private String eventoId;
    private String usuarioId;
    private String nombre;
    private LocalDateTime fechaGeneracion;

    public TicketMessage() {
    }

    public TicketMessage(String ticketId, String eventoId,
                         String usuarioId, String nombre,
                         LocalDateTime fechaGeneracion) {
        this.ticketId = ticketId;
        this.eventoId = eventoId;
        this.usuarioId = usuarioId;
        this.nombre = nombre;
        this.fechaGeneracion = fechaGeneracion;
    }

    public String getTicketId() {
        return ticketId;
    }

    public void setTicketId(String ticketId) {
        this.ticketId = ticketId;
    }

    public String getEventoId() {
        return eventoId;
    }

    public void setEventoId(String eventoId) {
        this.eventoId = eventoId;
    }

    public String getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(String usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public LocalDateTime getFechaGeneracion() {
        return fechaGeneracion;
    }

    public void setFechaGeneracion(LocalDateTime fechaGeneracion) {
        this.fechaGeneracion = fechaGeneracion;
    }
}
