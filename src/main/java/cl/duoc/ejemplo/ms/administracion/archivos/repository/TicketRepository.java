
package cl.duoc.ejemplo.ms.administracion.archivos.repository;

import cl.duoc.ejemplo.ms.administracion.archivos.dto.TicketMessage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class TicketRepository {

    private final JdbcTemplate jdbcTemplate;

    public TicketRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Guardar ticket en la tabla exclusiva de la EFT.
    public void guardar(TicketMessage mensaje) {
        String sql = """
            INSERT INTO EFT_TICKETS_PROCESADOS
            (TICKET_ID, EVENTO_ID, USUARIO_ID, NOMBRE, FECHA_GENERACION)
            VALUES (?, ?, ?, ?, ?)
            """;

        jdbcTemplate.update(sql,
                mensaje.getTicketId(),
                mensaje.getEventoId(),
                mensaje.getUsuarioId(),
                mensaje.getNombre(),
                mensaje.getFechaGeneracion());
    }

    // Comprobar si el ticket ya está registrado.
    public boolean existePorTicketId(String ticketId) {

        String sql = """
            SELECT COUNT(*)
            FROM EFT_TICKETS_PROCESADOS
            WHERE TICKET_ID = ?
            """;

        Long total = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                ticketId
        );

        return total != null && total > 0;
    }

    // Buscar tickets por evento.
    public List<Map<String, Object>> buscarPorEvento(String eventoId) {
        String sql = """
            SELECT TICKET_ID, EVENTO_ID, USUARIO_ID, NOMBRE, FECHA_GENERACION
            FROM EFT_TICKETS_PROCESADOS
            WHERE EVENTO_ID = ?
            ORDER BY FECHA_GENERACION DESC
            """;

        return jdbcTemplate.queryForList(sql, eventoId);
    }

    // Buscar tickets por usuario.
    public List<Map<String, Object>> buscarPorUsuario(String usuarioId) {
        String sql = """
            SELECT TICKET_ID, EVENTO_ID, USUARIO_ID, NOMBRE, FECHA_GENERACION
            FROM EFT_TICKETS_PROCESADOS
            WHERE USUARIO_ID = ?
            ORDER BY FECHA_GENERACION DESC
            """;

        return jdbcTemplate.queryForList(sql, usuarioId);
    }

    // Actualizar nombre del ticket.
    public int actualizarNombre(String ticketId, String nombre) {
        String sql = """
            UPDATE EFT_TICKETS_PROCESADOS
            SET NOMBRE = ?
            WHERE TICKET_ID = ?
            """;

        return jdbcTemplate.update(sql, nombre, ticketId);
    }

    // Eliminar ticket.
    public int eliminar(String ticketId) {
        String sql = """
            DELETE FROM EFT_TICKETS_PROCESADOS
            WHERE TICKET_ID = ?
            """;

        return jdbcTemplate.update(sql, ticketId);
    }

    // Contar tickets por evento.
    public long contarPorEvento(String eventoId) {
        String sql = """
            SELECT COUNT(*)
            FROM EFT_TICKETS_PROCESADOS
            WHERE EVENTO_ID = ?
            """;

        Long total = jdbcTemplate.queryForObject(sql, Long.class, eventoId);
        return total != null ? total : 0L;
    }

    // Buscar ticket por identificador.
    public Map<String, Object> buscarPorTicketId(String ticketId) {
        String sql = """
            SELECT TICKET_ID, EVENTO_ID, USUARIO_ID, NOMBRE, FECHA_GENERACION
            FROM EFT_TICKETS_PROCESADOS
            WHERE TICKET_ID = ?
            """;

        List<Map<String, Object>> resultados =
                jdbcTemplate.queryForList(sql, ticketId);

        return resultados.isEmpty() ? null : resultados.get(0);
    }
}
