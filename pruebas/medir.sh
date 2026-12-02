#!/usr/bin/env bash
# Registra cada 5 s por particion: CURRENT-OFFSET, LOG-END-OFFSET y LAG del grupo, mas el total.
# Uso: ./medir.sh <etiqueta>   ej: ./medir.sh conc1
GRUPO=ms-solicitudes-seguimiento-creadas; TOPICO=solicitudes.creadas
SALIDA=~/lag-${1:-prueba}.txt; INICIO=$(date +%s); VISTO=0
echo "hora_utc seg particion current log_end lag" | tee "$SALIDA"
while true; do
  H=$(date -u +%H:%M:%S); S=$(( $(date +%s) - INICIO ))
  FILAS=$(sudo docker exec mesatech-kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 \
          --describe --group $GRUPO 2>/dev/null | awk -v t=$TOPICO '$2==t {print $3, $4, $5, $6}' | sort -n)
  TOTAL=$(echo "$FILAS" | awk '{s+=$4} END {print s+0}')
  echo "$FILAS" | while read p c e l; do echo "$H $S $p $c $e $l"; done | tee -a "$SALIDA"
  echo "$H $S TOTAL - - $TOTAL" | tee -a "$SALIDA"
  [ "$TOTAL" -gt 0 ] && VISTO=1
  if [ "$VISTO" = 1 ] && [ "$TOTAL" = 0 ]; then echo ">> recuperado en ${S} s (archivo $SALIDA)"; break; fi
  sleep 5
done
