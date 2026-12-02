package cl.duoc.mesatechcloud.ms_solicitudes.kafka.config;

import org.slf4j.MDC;

import java.util.Map;

/**
 * Pone los datos del evento en el MDC solo mientras se escribe una linea de log.
 * Con logging.structured.format.file=ecs cada clave queda como campo del JSON en operacion.jsonl.
 */
public final class LogOperacion {

    private LogOperacion() {
    }

    public static void conContexto(Map<String, String> campos, Runnable escribirLog) {
        campos.forEach((k, v) -> {
            if (v != null) {
                MDC.put(k, v);
            }
        });
        try {
            escribirLog.run();
        } finally {
            campos.keySet().forEach(MDC::remove);
        }
    }
}
