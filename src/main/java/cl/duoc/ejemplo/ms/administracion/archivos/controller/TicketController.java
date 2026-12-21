
package cl.duoc.ejemplo.ms.administracion.archivos.controller;


import cl.duoc.ejemplo.ms.administracion.archivos.repository.TicketRepository;
import cl.duoc.ejemplo.ms.administracion.archivos.service.TicketPdfService;
import cl.duoc.ejemplo.ms.administracion.archivos.service.AwsS3Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketPdfService ticketPdfService;
    private final AwsS3Service awsS3Service;
    private final TicketRepository ticketRepository;

    @Value("${app.s3.bucket}")
    private String bucket;

    public TicketController(
            TicketPdfService ticketPdfService,
            AwsS3Service awsS3Service,
            TicketRepository ticketRepository) {

        this.ticketPdfService = ticketPdfService;
        this.awsS3Service = awsS3Service;
        this.ticketRepository = ticketRepository;
    }

    // 1. CONSULTAR TICKETS POR EVENTO
    @GetMapping("/evento/{eventoId}")
    public ResponseEntity<?> buscarPorEvento(
            @PathVariable String eventoId) {

        List<Map<String, Object>> tickets =
                ticketRepository.buscarPorEvento(eventoId);

        if (tickets.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(tickets);
    }

    // 2. CONSULTAR TICKETS POR USUARIO
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<?> buscarPorUsuario(
            @PathVariable String usuarioId) {

        List<Map<String, Object>> tickets =
                ticketRepository.buscarPorUsuario(usuarioId);

        if (tickets.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(tickets);
    }

    // 3. DESCARGAR TODOS LOS TICKETS DE UN EVENTO EN ZIP
    @GetMapping("/evento/{eventoId}/descargar")
    public ResponseEntity<?> descargarPorEvento(
            @PathVariable String eventoId) {

        List<Map<String, Object>> tickets =
                ticketRepository.buscarPorEvento(eventoId);

        return generarZip(tickets, "tickets-evento-" + eventoId + ".zip");
    }

    // 4. DESCARGAR TODOS LOS TICKETS DE UN USUARIO EN ZIP
    @GetMapping("/usuario/{usuarioId}/descargar")
    public ResponseEntity<?> descargarPorUsuario(
            @PathVariable String usuarioId) {

        List<Map<String, Object>> tickets =
                ticketRepository.buscarPorUsuario(usuarioId);

        return generarZip(tickets, "tickets-usuario-" + usuarioId + ".zip");
    }

    // MÉTODO AUXILIAR PARA CONSTRUIR EL ZIP DESDE S3
    private ResponseEntity<?> generarZip(
            List<Map<String, Object>> tickets,
            String nombreArchivo) {

        if (tickets.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        try (ByteArrayOutputStream salida = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(salida)) {

            for (Map<String, Object> ticket : tickets) {

                String ticketId = String.valueOf(ticket.get("TICKET_ID"));
                String eventoId = String.valueOf(ticket.get("EVENTO_ID"));
                String usuarioId = String.valueOf(ticket.get("USUARIO_ID"));

                String claveS3 = eventoId + "/" + usuarioId + "/"
                        + ticketId + ".pdf";

                byte[] contenido = awsS3Service.downloadAsBytes(
                        bucket, claveS3);

                zip.putNextEntry(new ZipEntry(ticketId + ".pdf"));
                zip.write(contenido);
                zip.closeEntry();
            }

            zip.finish();

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + nombreArchivo + "\"")
                    .body(salida.toByteArray());

        } catch (IOException | RuntimeException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al preparar la descarga: " + e.getMessage());
        }
    }

    // 5. MODIFICAR LOS DATOS DE UN TICKET
    @PutMapping("/{ticketId}")
    public ResponseEntity<?> modificarTicket(
            @PathVariable String ticketId,
            @RequestBody Map<String, String> datos) {

        String nuevoNombre = datos.get("nombre");

        if (nuevoNombre == null || nuevoNombre.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("Debe ingresar el nuevo nombre");
        }

        Map<String, Object> ticket =
                ticketRepository.buscarPorTicketId(ticketId);

        if (ticket == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            String eventoId = String.valueOf(ticket.get("EVENTO_ID"));
            String usuarioId = String.valueOf(ticket.get("USUARIO_ID"));

            // Regenerar el PDF con el nuevo nombre.
            Path archivo = ticketPdfService.generarTicket(
                    nuevoNombre, eventoId, usuarioId, ticketId);

            String claveS3 = eventoId + "/" + usuarioId + "/"
                    + ticketId + ".pdf";

            // Actualizar el archivo almacenado en S3.
            awsS3Service.upload(bucket, claveS3, archivo);

            // Actualizar los datos registrados en Oracle.
            ticketRepository.actualizarNombre(ticketId, nuevoNombre);

            return ResponseEntity.ok(Map.of(
                    "mensaje", "Ticket actualizado correctamente",
                    "ticketId", ticketId,
                    "nuevoNombre", nuevoNombre
            ));

        } catch (IOException | RuntimeException e) {
            return ResponseEntity.internalServerError()
                    .body("Error al modificar el ticket: " + e.getMessage());
        }
    }

    // 6. ELIMINAR UN TICKET
    @DeleteMapping("/{ticketId}")
    public ResponseEntity<?> eliminarTicket(
            @PathVariable String ticketId) {

        Map<String, Object> ticket =
                ticketRepository.buscarPorTicketId(ticketId);

        if (ticket == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            String eventoId = String.valueOf(ticket.get("EVENTO_ID"));
            String usuarioId = String.valueOf(ticket.get("USUARIO_ID"));

            String claveS3 = eventoId + "/" + usuarioId + "/"
                    + ticketId + ".pdf";

            // Eliminar el archivo de S3.
            awsS3Service.deleteObject(bucket, claveS3);

            // Eliminar el registro de Oracle.
            ticketRepository.eliminar(ticketId);

            return ResponseEntity.ok(Map.of(
                    "mensaje", "Ticket eliminado correctamente",
                    "ticketId", ticketId
            ));

        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError()
                    .body("Error al eliminar el ticket: " + e.getMessage());
        }
    }

    // 7. ESTADÍSTICAS DE TICKETS POR EVENTO
    @GetMapping("/evento/{eventoId}/estadisticas")
    public ResponseEntity<?> estadisticasPorEvento(
            @PathVariable String eventoId) {

        long totalTickets =
                ticketRepository.contarPorEvento(eventoId);

        return ResponseEntity.ok(Map.of(
                "eventoId", eventoId,
                "totalTicketsRegistrados", totalTickets
        ));
    }
}

