# Guion demo EP3 — MesaTech Cloud

App: https://mesatech-ev3.duckdns.org (Entra ID, tenant veronicasanmartin1)

## 0. Encender
Start Lab → esperar EC2 2/2 y RDS "Disponible". Los servicios arrancan solos (systemd).

## 1. Verificar
```bash
# EC2 kafka
K=$(docker ps --format '{{.Names}}' | grep -i kafka | head -1)
docker exec $K /opt/kafka/bin/kafka-topics.sh --bootstrap-server 172.31.21.126:9092 --describe | grep PartitionCount
# EC2 rabbitmq
R=$(docker ps --format '{{.Names}}' | grep -i rabbit | head -1)
docker exec $R rabbitmqctl list_queues -p mesatech name messages consumers
# EC2 catalogo / solicitudes / bff
sudo systemctl status ms-catalogo|ms-solicitudes|bff --no-pager | head -3
```

## 2. RabbitMQ
- solicitudes: `sudo journalctl -u ms-solicitudes -f | grep -i -E "categor|rabbit"`
- App: crear categoría → aparece "Disponible en Solicitudes".
- Flujo: catalogo.exchange (direct) → categoria.creada → solicitudes.catalogo.queue.

## 3. Kafka en vivo
```bash
docker exec $K /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server 172.31.21.126:9092 \
  --include 'solicitudes\..*|prioridades\..*' --group demo-profe \
  --property print.partition=true --property print.offset=true --property print.key=true
```
Crear solicitud / cambiar estado / renombrar prioridad → misma key = misma partición.

Grupos: `kafka-consumer-groups.sh --describe --group ms-solicitudes-seguimiento-creadas`

Evento inválido (usar UUID nuevo, hay idempotencia):
```bash
ID=$(cat /proc/sys/kernel/random/uuid); echo $ID
echo "777|{\"eventId\":\"$ID\",\"solicitudId\":777,\"prioridad\":\"CRITICA\",\"categoriaId\":1,\"ocurridoEn\":\"2026-12-01T15:00:00Z\"}" | \
docker exec -i $K /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server 172.31.21.126:9092 \
  --topic solicitudes.creadas --property parse.key=true --property key.separator='|'
```

Lag: KAFKA_DEMORA_MS=200 y KAFKA_CONCURRENCY=1/3 en /opt/mesatech/ms-solicitudes.env,
reiniciar, luego `pruebas/medir.sh` + `pruebas/lote.sh`. Volver a 0 y 3 al terminar.

## 4. Log por eventId
`python3 ~/buscar_evento.py <eventId>` (EC2 solicitudes)

## Frontend HTTPS
EIP 18.214.233.103 → DuckDNS mesatech-ev3 → nginx + Let's Encrypt (certbot).
Origen agregado en: Entra ID (SPA), CORS API Gateway y CORS_ALLOWED_ORIGINS del BFF.