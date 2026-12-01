package cl.duoc.mesatechcloud.ms_solicitudes.kafka.evento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

/**
 * Contrato del topico solicitudes.creadas (key = solicitudId).
 * Solo lleva lo necesario para decidir el tipo de atencion: sin titulo, descripcion ni usuario (datos personales).
 */
public record SolicitudCreadaEvento(

        @NotBlank(message = "eventId es obligatorio")
        @Pattern(regexp = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
                message = "eventId debe ser un UUID")
        String eventId,

        @NotNull(message = "solicitudId es obligatorio")
        @Positive(message = "solicitudId debe ser mayor que 0")
        Long solicitudId,

        @NotBlank(message = "prioridad es obligatoria")
        @Pattern(regexp = "BAJA|MEDIA|ALTA|URGENTE",
                message = "prioridad debe ser BAJA, MEDIA, ALTA o URGENTE")
        String prioridad,

        @NotNull(message = "categoriaId es obligatorio")
        @Positive(message = "categoriaId debe ser mayor que 0")
        Long categoriaId,

        @NotNull(message = "ocurridoEn es obligatorio")
        @PastOrPresent(message = "ocurridoEn no puede ser una fecha futura")
        Instant ocurridoEn
) {
}
