
package cl.duoc.ejemplo.ms.administracion.archivos.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class TicketPdfService {

    @Value("${app.efs.path:./storage/efs}")
    private String efsPath;

    public Path generarTicket(
            String nombre,
            String eventoId,
            String usuarioId,
            String ticketId) throws IOException {

        validarTexto(nombre, "nombre");
        validarIdentificador(eventoId, "eventoId");
        validarIdentificador(usuarioId, "usuarioId");
        validarIdentificador(ticketId, "ticketId");

        Path raizEfs = Paths.get(efsPath)
                .toAbsolutePath()
                .normalize();

        Path carpeta = raizEfs
                .resolve(eventoId)
                .resolve(usuarioId)
                .normalize();

        if (!carpeta.startsWith(raizEfs)) {
            throw new IllegalArgumentException(
                    "La ruta del ticket no es válida");
        }

        Files.createDirectories(carpeta);

        Path archivo = carpeta
                .resolve(ticketId + ".pdf")
                .normalize();

        if (!archivo.startsWith(raizEfs)) {
            throw new IllegalArgumentException(
                    "El archivo solicitado está fuera de EFS");
        }

        try (PDDocument documento = new PDDocument()) {

            PDPage pagina = new PDPage();
            documento.addPage(pagina);

            try (PDPageContentStream contenido =
                         new PDPageContentStream(documento, pagina)) {

                escribir(contenido, 50, 750,
                        "BINFLEWER FESTIVAL", 22,
                        PDType1Font.HELVETICA_BOLD);

                escribir(contenido, 50, 720,
                        "ENTRADA ELECTRONICA - DEMOSTRACION", 11,
                        PDType1Font.HELVETICA);

                escribir(contenido, 50, 665,
                        "DATOS DEL EVENTO", 14,
                        PDType1Font.HELVETICA_BOLD);

                escribir(contenido, 50, 635,
                        "Evento: " + eventoId, 12,
                        PDType1Font.HELVETICA);

                escribir(contenido, 50, 610,
                        "Fecha: 20 y 21 de noviembre de 2026", 12,
                        PDType1Font.HELVETICA);

                escribir(contenido, 50, 585,
                        "Tipo de entrada: General - 2 dias", 12,
                        PDType1Font.HELVETICA);

                escribir(contenido, 50, 560,
                        "Recinto: Recinto de eventos (ficticio)", 12,
                        PDType1Font.HELVETICA);

                escribir(contenido, 50, 505,
                        "DATOS DEL ASISTENTE", 14,
                        PDType1Font.HELVETICA_BOLD);

                escribir(contenido, 50, 475,
                        "Nombre: " + nombre, 12,
                        PDType1Font.HELVETICA);

                escribir(contenido, 50, 450,
                        "ID usuario: " + usuarioId, 12,
                        PDType1Font.HELVETICA);

                escribir(contenido, 50, 425,
                        "Ticket: " + ticketId, 12,
                        PDType1Font.HELVETICA);

                escribir(contenido, 50, 365,
                        "CODIGO DE ENTRADA", 14,
                        PDType1Font.HELVETICA_BOLD);

                escribir(contenido, 50, 335,
                        ticketId, 16,
                        PDType1Font.HELVETICA_BOLD);

                escribir(contenido, 50, 280,
                        "Estado: EMITIDO", 12,
                        PDType1Font.HELVETICA_BOLD);

                escribir(contenido, 50, 220,
                        "Documento de demostracion academica.", 10,
                        PDType1Font.HELVETICA);

                escribir(contenido, 50, 200,
                        "No valido para ingresar a un evento real.", 10,
                        PDType1Font.HELVETICA);

                String fechaEmision = LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));

                escribir(contenido, 50, 170,
                        "Fecha de emision: " + fechaEmision, 10,
                        PDType1Font.HELVETICA);
            }

            documento.save(archivo.toFile());
        }

        return archivo;
    }

    private void validarIdentificador(String valor, String campo) {

        if (valor == null ||
                !valor.matches("[a-zA-Z0-9_-]{1,100}")) {

            throw new IllegalArgumentException(
                    "El identificador " + campo + " no es válido");
        }
    }

    private void validarTexto(String valor, String campo) {

        if (valor == null || valor.isBlank() || valor.length() > 200) {
            throw new IllegalArgumentException(
                    "El campo " + campo + " no es válido");
        }
    }

    private void escribir(
            PDPageContentStream contenido,
            float x,
            float y,
            String texto,
            int tamano,
            PDType1Font fuente) throws IOException {

        contenido.beginText();
        contenido.setFont(fuente, tamano);
        contenido.newLineAtOffset(x, y);
        contenido.showText(texto);
        contenido.endText();
    }
}
