# Eventos de prueba EP3

Un JSON válido y uno inválido por tópico. Se publican primero el inválido y después el válido con la misma key.

| Tópico | Key | Inválido (motivo) | Válido (resultado esperado) |
|---|---|---|---|
| solicitudes.creadas | 3 | prioridad "SUPER" fuera del dominio | URGENTE → PREFERENTE |
| solicitudes.estados | 2 | estadoNuevo "TERMINADA" no existe | CREADA → CERRADA → SALIO_DE_ATENCION |
| prioridades.renombradas | 1 | nombreNuevo vacío | CRITICA → Critica → CORRECCION_FORMATO |

El inválido no escribe en la base y queda en eventos.errores con el campo y el motivo en el log.
