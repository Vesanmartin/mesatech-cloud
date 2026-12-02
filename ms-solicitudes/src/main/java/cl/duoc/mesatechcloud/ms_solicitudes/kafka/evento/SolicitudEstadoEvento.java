package cl.duoc.mesatechcloud.ms_solicitudes.kafka.evento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

/**
 * Contrato del topico solicitudes.estados (key = solicitudId, la misma que solicitudes.creadas).
 * Los estados viajan como texto para poder informar el campo y el motivo si llega un valor fuera del dominio.
 */
public record SolicitudEstadoEvento(

        @NotBlank(message = "eventId es obligatorio")
        @Pattern(regexp = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
                message = "eventId debe ser un UUID")
        String eventId,

        @NotNull(message = "solicitudId es obligatorio")
        @Positive(message = "solicitudId debe ser mayor que 0")
        Long solicitudId,

        @NotBlank(message = "estadoAnterior es obligatorio")
        @Pattern(regexp = "CREADA|ASIGNADA|EN_PROCESO|RESUELTA|CERRADA|CANCELADA",
                message = "estadoAnterior no es un estado valido")
        String estadoAnterior,

        @NotBlank(message = "estadoNuevo es obligatorio")
        @Pattern(regexp = "CREADA|ASIGNADA|EN_PROCESO|RESUELTA|CERRADA|CANCELADA",
                message = "estadoNuevo no es un estado valido")
        String estadoNuevo,

        @NotNull(message = "ocurridoEn es obligatorio")
        @PastOrPresent(message = "ocurridoEn no puede ser una fecha futura")
        Instant ocurridoEn
) {
}
