package cl.duoc.mesatechcloud.ms_catalogo.kafka.evento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * Contrato del topico prioridades.renombradas (key = prioridadId).
 * Lleva el nombre anterior y el nuevo para que el consumidor decida si es correccion de formato o requiere revision.
 */
public record PrioridadRenombradaEvento(

        @NotBlank(message = "eventId es obligatorio")
        @Pattern(regexp = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
                message = "eventId debe ser un UUID")
        String eventId,

        @NotNull(message = "prioridadId es obligatorio")
        @Positive(message = "prioridadId debe ser mayor que 0")
        Long prioridadId,

        @NotBlank(message = "nombreAnterior es obligatorio")
        @Size(max = 50, message = "nombreAnterior admite hasta 50 caracteres")
        String nombreAnterior,

        @NotBlank(message = "nombreNuevo es obligatorio")
        @Size(max = 50, message = "nombreNuevo admite hasta 50 caracteres")
        String nombreNuevo,

        @NotNull(message = "ocurridoEn es obligatorio")
        @PastOrPresent(message = "ocurridoEn no puede ser una fecha futura")
        Instant ocurridoEn
) {
}
