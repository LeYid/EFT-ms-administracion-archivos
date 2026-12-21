
package cl.duoc.ejemplo.ms.administracion.archivos.service;

import cl.duoc.ejemplo.ms.administracion.archivos.config.RabbitMQConfig;
import cl.duoc.ejemplo.ms.administracion.archivos.dto.TicketMessage;
import cl.duoc.ejemplo.ms.administracion.archivos.repository.TicketRepository;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class TicketConsumer {

    private final RabbitTemplate rabbitTemplate;
    private final TicketRepository ticketRepository;
    private final TicketPdfService ticketPdfService;
    private final AwsS3Service awsS3Service;

    @Value("${app.s3.bucket}")
    private String bucket;

    public TicketConsumer(
            RabbitTemplate rabbitTemplate,
            TicketRepository ticketRepository,
            TicketPdfService ticketPdfService,
            AwsS3Service awsS3Service) {

        this.rabbitTemplate = rabbitTemplate;
        this.ticketRepository = ticketRepository;
        this.ticketPdfService = ticketPdfService;
        this.awsS3Service = awsS3Service;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE)
    public void recibirTicket(TicketMessage mensaje) {

        try {
            procesarTicket(mensaje);

        } catch (Exception errorProcesamiento) {

            System.err.println(
                    "Error procesando ticket: "
                            + errorProcesamiento.getMessage()
            );

            try {
                enviarAColaErrores(mensaje);

            } catch (Exception errorPublicacion) {

                errorPublicacion.addSuppressed(errorProcesamiento);

                throw new IllegalStateException(
                        "No fue posible confirmar el envío del ticket "
                                + "a la cola de errores",
                        errorPublicacion
                );
            }
        }
    }

    private void procesarTicket(TicketMessage mensaje) throws Exception {

        validarMensaje(mensaje);

        String ticketId = mensaje.getTicketId();

        System.out.println("Procesando ticket: " + ticketId);

        // Evitar reprocesar tickets ya registrados en Oracle.
        if (ticketRepository.existePorTicketId(ticketId)) {

            System.out.println(
                    "El ticket ya existe en Oracle. "
                            + "Se evita el procesamiento duplicado: "
                            + ticketId
            );

            return;
        }

        // 1. Generar PDF y almacenarlo en EFS.
        Path archivo = ticketPdfService.generarTicket(
                mensaje.getNombre(),
                mensaje.getEventoId(),
                mensaje.getUsuarioId(),
                ticketId
        );

        System.out.println("PDF generado en EFS: " + archivo);

        // 2. Subir el PDF a S3.
        String claveS3 = mensaje.getEventoId()
                + "/"
                + mensaje.getUsuarioId()
                + "/"
                + ticketId
                + ".pdf";

        awsS3Service.upload(bucket, claveS3, archivo);

        System.out.println(
                "PDF almacenado en S3: " + claveS3
        );

        // 3. Registrar el ticket en Oracle.
        ticketRepository.guardar(mensaje);

        System.out.println(
                "Ticket procesado correctamente en EFS, S3 y Oracle: "
                        + ticketId
        );
    }

    private void enviarAColaErrores(TicketMessage mensaje)
            throws Exception {

        CorrelationData confirmacion =
                new CorrelationData(UUID.randomUUID().toString());

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ERROR_ROUTING_KEY,
                mensaje,
                confirmacion
        );

        // Esperar confirmación del broker.
        CorrelationData.Confirm resultado =
                confirmacion.getFuture().get(10, TimeUnit.SECONDS);

        if (!resultado.isAck()) {
            throw new IllegalStateException(
                    "RabbitMQ rechazó la publicación: "
                            + resultado.getReason()
            );
        }

        // Comprobar que el mensaje no haya sido devuelto.
        if (confirmacion.getReturned() != null) {
            throw new IllegalStateException(
                    "RabbitMQ devolvió el mensaje: "
                            + confirmacion.getReturned().getReplyText()
            );
        }

        System.out.println(
                "Ticket confirmado en la cola de errores: "
                        + (mensaje != null
                        ? mensaje.getTicketId()
                        : "sin ID")
        );
    }

    private void validarMensaje(TicketMessage mensaje) {

        if (mensaje == null) {
            throw new IllegalArgumentException(
                    "El mensaje del ticket no puede ser nulo"
            );
        }

        validarIdentificador(mensaje.getTicketId(), "ticketId");
        validarIdentificador(mensaje.getEventoId(), "eventoId");
        validarIdentificador(mensaje.getUsuarioId(), "usuarioId");

        if (mensaje.getNombre() == null
                || mensaje.getNombre().isBlank()
                || mensaje.getNombre().length() > 200
                || mensaje.getFechaGeneracion() == null) {

            throw new IllegalArgumentException(
                    "El mensaje contiene datos obligatorios inválidos"
            );
        }
    }

    private void validarIdentificador(String valor, String campo) {

        if (valor == null
                || !valor.matches("[a-zA-Z0-9_-]{1,100}")) {

            throw new IllegalArgumentException(
                    "El identificador " + campo + " no es válido"
            );
        }
    }
}
