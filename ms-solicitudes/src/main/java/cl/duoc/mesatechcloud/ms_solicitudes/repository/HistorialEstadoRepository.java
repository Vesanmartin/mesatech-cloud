package cl.duoc.mesatechcloud.ms_solicitudes.repository;

import cl.duoc.mesatechcloud.ms_solicitudes.model.HistorialEstado;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistorialEstadoRepository extends JpaRepository<HistorialEstado, Long> {
    boolean existsByEventId(String eventId);
}
