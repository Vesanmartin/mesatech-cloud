package cl.duoc.mesatechcloud.ms_solicitudes.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Resultado de la regla de solicitudes.creadas (tabla definida en sql/02_rds_solicitudes.sql). */
@Entity
@Table(name = "seguimiento_atencion_solicitudes")
@Getter
@Setter
@NoArgsConstructor
public class SeguimientoAtencion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 36)
    private String eventId;

    @Column(name = "solicitud_id", nullable = false)
    private Long solicitudId;

    @Column(name = "prioridad", nullable = false, length = 50)
    private String prioridad;

    // PREFERENTE o NORMAL
    @Column(name = "tipo_atencion", nullable = false, length = 30)
    private String tipoAtencion;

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
