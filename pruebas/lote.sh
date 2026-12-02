#!/usr/bin/env bash
# Publica un lote de eventos validos en solicitudes.creadas para la prueba de consumer lag.
# Uso: ./lote.sh <cantidad> <primera_key>     ej: ./lote.sh 300 1000
N=${1:-300}; K0=${2:-1000}
PRIORIDADES=(BAJA MEDIA ALTA URGENTE)
AHORA=$(date -u -d '-1 minute' +%Y-%m-%dT%H:%M:%SZ)
ARCHIVO=/tmp/lote-$K0.txt; : > "$ARCHIVO"
for i in $(seq 0 $((N-1))); do
  k=$((K0+i)); p=${PRIORIDADES[$((i % 4))]}
  echo "$k|{\"eventId\":\"$(cat /proc/sys/kernel/random/uuid)\",\"solicitudId\":$k,\"prioridad\":\"$p\",\"categoriaId\":1,\"ocurridoEn\":\"$AHORA\"}" >> "$ARCHIVO"
done
echo "$(date -u +%H:%M:%S) UTC  publicando $N eventos (keys $K0..$((K0+N-1)))"
sudo docker exec -i mesatech-kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 \
  --topic solicitudes.creadas --property parse.key=true --property key.separator='|' < "$ARCHIVO"
echo "$(date -u +%H:%M:%S) UTC  lote publicado"
