package cl.duoc.mesatechcloud.ms_catalogo.repository;

import cl.duoc.mesatechcloud.ms_catalogo.model.AuditoriaCambioPrioridad;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaCambioPrioridadRepository extends JpaRepository<AuditoriaCambioPrioridad, Long> {
    boolean existsByEventId(String eventId);
}
