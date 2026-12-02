#!/usr/bin/env python3
# Reconstruye un caso: muestra en orden todos los registros de un eventId (o de un resultado) en operacion.jsonl
# Uso: python3 buscar_evento.py <texto>    ej: python3 buscar_evento.py b455d449    |    python3 buscar_evento.py RECHAZADO
import json, sys
texto = sys.argv[1]
campos = ["rol", "grupo", "topico", "particion", "offset", "key", "eventId", "resultado", "campo", "motivo"]
for linea in open("/opt/mesatech/logs/operacion.jsonl", encoding="utf-8"):
    if texto not in linea:
        continue
    r = json.loads(linea)
    detalle = "  ".join(f"{c}={r[c]}" for c in campos if c in r)
    print(f"{r['@timestamp']}  {r['log']['level']:5}  {r['service']['name']}  {detalle}")
