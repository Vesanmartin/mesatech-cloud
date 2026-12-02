package cl.duoc.mesatechcloud.ms_solicitudes.kafka.config;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListenerConfigurer;
import org.springframework.kafka.config.KafkaListenerEndpointRegistrar;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.support.converter.StringJacksonJsonMessageConverter;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.util.backoff.FixedBackOff;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Configuracion Kafka de ms-solicitudes:
 * - convierte el JSON (String) al DTO del parametro del listener,
 * - activa la validacion @Valid en los @KafkaListener,
 * - errores transitorios: 2 reintentos con 1 s de espera; datos invalidos: sin reintento,
 *   se registra campo y motivo y el mensaje original se envia a eventos.errores (misma particion).
 */
@Configuration
public class KafkaConfig implements KafkaListenerConfigurer {

    private static final Logger log = LoggerFactory.getLogger(KafkaConfig.class);
    private static final Pattern EVENT_ID = Pattern.compile("\"eventId\"\\s*:\\s*\"([^\"]+)\"");

    private final LocalValidatorFactoryBean validator;

    public KafkaConfig(LocalValidatorFactoryBean validator) {
        this.validator = validator;
    }

    @Override
    public void configureKafkaListeners(KafkaListenerEndpointRegistrar registrar) {
        registrar.setValidator(validator);
    }

    @Bean
    public RecordMessageConverter kafkaMessageConverter() {
        // Jackson 3: convierte el JSON (String) al record del listener; java.time.Instant viene soportado
        return new StringJacksonJsonMessageConverter();
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate,
                                                 @Value("${app.kafka.topico.errores}") String topicoErrores) {
        DeadLetterPublishingRecoverer haciaErrores = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (registro, ex) -> new TopicPartition(topicoErrores, registro.partition()));

        DefaultErrorHandler handler = new DefaultErrorHandler((registro, ex) -> {
            registrarRechazo(registro, ex, topicoErrores);
            haciaErrores.accept(registro, ex);
        }, new FixedBackOff(1000L, 2L));
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        return handler;
    }

    private void registrarRechazo(ConsumerRecord<?, ?> registro, Exception ex, String topicoErrores) {
        Map<String, String> ctx = new HashMap<>();
        ctx.put("rol", "consumidor");
        ctx.put("topico", registro.topic());
        ctx.put("particion", String.valueOf(registro.partition()));
        ctx.put("offset", String.valueOf(registro.offset()));
        ctx.put("key", registro.key() == null ? null : String.valueOf(registro.key()));
        ctx.put("destinoRechazo", topicoErrores);
        if (registro.value() != null) {
            Matcher m = EVENT_ID.matcher(String.valueOf(registro.value()));
            if (m.find()) {
                ctx.put("eventId", m.group(1));
            }
        }

        MethodArgumentNotValidException invalido = buscarCausa(ex, MethodArgumentNotValidException.class);
        if (invalido != null && invalido.getBindingResult() != null
                && !invalido.getBindingResult().getFieldErrors().isEmpty()) {
            invalido.getBindingResult().getFieldErrors().forEach(error -> {
                Map<String, String> fila = new HashMap<>(ctx);
                fila.put("resultado", "RECHAZADO_VALIDACION");
                fila.put("campo", error.getField());
                fila.put("motivo", error.getDefaultMessage());
                LogOperacion.conContexto(fila, () -> log.warn("Evento rechazado: {} -> {}",
                        error.getField(), error.getDefaultMessage()));
            });
            return;
        }

        Throwable raiz = ex;
        while (raiz.getCause() != null) {
            raiz = raiz.getCause();
        }
        ctx.put("resultado", "RECHAZADO_ERROR");
        ctx.put("motivo", raiz.getClass().getSimpleName() + ": " + raiz.getMessage());
        LogOperacion.conContexto(ctx, () -> log.error("Evento enviado a {} tras agotar el tratamiento", topicoErrores));
    }

    private static <T extends Throwable> T buscarCausa(Throwable ex, Class<T> tipo) {
        Throwable actual = ex;
        while (actual != null) {
            if (tipo.isInstance(actual)) {
                return tipo.cast(actual);
            }
            actual = actual.getCause();
        }
        return null;
    }
}
