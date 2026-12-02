package cl.duoc.mesatechcloud.ms_solicitudes.repository;

import cl.duoc.mesatechcloud.ms_solicitudes.model.SeguimientoAtencion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeguimientoAtencionRepository extends JpaRepository<SeguimientoAtencion, Long> {
    boolean existsByEventId(String eventId);
}
