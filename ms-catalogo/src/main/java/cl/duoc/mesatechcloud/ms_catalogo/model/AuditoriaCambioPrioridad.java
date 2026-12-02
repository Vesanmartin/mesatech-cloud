package cl.duoc.mesatechcloud.ms_catalogo.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Resultado de la regla de prioridades.renombradas (tabla definida en sql/01_rds_catalogo.sql). */
@Entity
@Table(name = "auditoria_cambios_prioridad")
@Getter
@Setter
@NoArgsConstructor
public class AuditoriaCambioPrioridad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 36)
    private String eventId;

    @Column(name = "prioridad_id", nullable = false)
    private Long prioridadId;

    @Column(name = "nombre_anterior", nullable = false)
    private String nombreAnterior;

    @Column(name = "nombre_nuevo", nullable = false)
    private String nombreNuevo;

    // REQUIERE_REVISION o CORRECCION_FORMATO
    @Column(name = "resultado_revision", nullable = false, length = 40)
    private String resultadoRevision;

    @Column(name = "fecha_evento_utc", nullable = false, length = 40)
    private String fechaEventoUtc;

    @Column(name = "fecha_procesamiento_utc", nullable = false)
    private LocalDateTime fechaProcesamientoUtc;

    @Column(name = "topico", nullable = false, length = 100)
    private String topico;

    @Column(name = "particion", nullable = false)
    private Integer particion;

    @Column(name = "kafka_offset", nullable = false)
    private Long kafkaOffset;
}
