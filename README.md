# MesaTech Cloud · DSY1107 Desarrollo Cloud Native I

Evolución continua de **MesaTech Cloud** (EP1 → EP2 → EP3):
- **EP1:** React + MSAL, Microsoft Entra ID, AWS API Gateway (HTTP API + JWT Authorizer), BFF con Spring Security y coexistencia real de **API `v1` y `v2`**.
- **EP2:** Dos instancias **Amazon RDS** independientes (`mesatech-rds-catalogo` y `mesatech-rds-solicitudes`) y sincronización asíncrona con **RabbitMQ** (`CATEGORIA_CREADA`).
- **EP3 (en curso):** Separación en **6 EC2 independientes** (Frontend React, BFF, `ms-catalogo`, `ms-solicitudes`, RabbitMQ y Apache Kafka) + seguimiento operativo con **Apache Kafka** (`solicitudes.creadas`, `solicitudes.estados`, `prioridades.renombradas` y `eventos.errores`).

```
React (EC2 Frontend) → API Gateway → BFF (EC2 BFF) ─┬─► ms-catalogo (EC2 Catálogo)    → RDS Catálogo
                                                    │      └─ RabbitMQ (EC2 RabbitMQ): catalogo.exchange → solicitudes.catalogo.queue
                                                    │      └─ Kafka (EC2 Kafka): prioridades.renombradas
                                                    └─► ms-solicitudes (EC2 Solicitudes) → RDS Solicitudes
                                                           └─ Kafka (EC2 Kafka): solicitudes.creadas, solicitudes.estados
```

| Componente | Ubicación | Tamaño recomendado | Base de datos propia |
|---|---|---|---|
| Frontend React (Nginx) | EC2 Frontend | `t3.micro` (1 GB) | — |
| BFF (puerto 8080) | EC2 BFF *(separada)* | `t3.small` (2 GB) | No accede a RDS ni brokers |
| `ms-catalogo` (puerto 8082) | EC2 Catálogo | `t3.small` (2 GB) | RDS `mesatech-rds-catalogo` (`mesatech_catalogo`) |
| `ms-solicitudes` (puerto 8081) | EC2 Solicitudes | `t3.small` (2 GB) | RDS `mesatech-rds-solicitudes` (`mesatech_solicitudes`) |
| RabbitMQ 4.1 (Docker Compose) | EC2 RabbitMQ (Ubuntu 24.04) | `t3.small` (2 GB) | Volumen `mesatech-rabbitmq_rabbitmq_data` |
| Apache Kafka KRaft (EP3) | EC2 Kafka (Ubuntu 24.04) | `t3.medium` (4 GB) | Volumen persistente Kafka |

---

## Microsoft Entra ID (Configuración actual del equipo)

El proyecto usa el tenant **`veronicasanmartin1.onmicrosoft.com`**. Los IDs se configuran por variables de entorno: `frontend/.env` (`REACT_APP_ENTRA_TENANT_ID`, `REACT_APP_ENTRA_CLIENT_ID`) y `bff.env` (`ENTRA_ISSUER_URI`, `ENTRA_AUDIENCE`); al cambiar de tenant se actualiza además el JWT Authorizer de API Gateway. Las integrantes del equipo están invitadas como usuarias B2B con rol Administrador.

| Parámetro | Valor | Dónde se usa |
|---|---|---|
| **Tenant ID** (`Id. de directorio`) | `36218c1c-0f05-4845-9f7e-b6f4f6a9ccde` | `frontend/src/authConfig.js` (`authority`), `bff/application.properties` (`issuer-uri`), AWS API Gateway (JWT Authorizer) |
| **Client ID** (`Id. de aplicación`) | `9fd2e6cb-ff60-4e0c-b508-e37a86ac6d4f` | `frontend/src/authConfig.js` (`clientId` y `scopes`), `bff/application.properties` (`audiences`), AWS API Gateway (`Audience`) |
| **Issuer URL (v2.0)** | `https://login.microsoftonline.com/36218c1c-0f05-4845-9f7e-b6f4f6a9ccde/v2.0` | `bff/application.properties` y AWS API Gateway |
| **Scope API** | `api://9fd2e6cb-ff60-4e0c-b508-e37a86ac6d4f/access_as_user` | `frontend/src/authConfig.js` |
| **Plataforma Redirect URI** | **SPA** (`Single-Page Application`) | `http://localhost:3000` (desarrollo) y URL HTTPS de AWS en entrega final |
| **Manifiesto Token** | `"requestedAccessTokenVersion": 2` | Emite tokens v2.0 con claim `roles` |

### Usuarios de prueba y App Roles

| Usuario (correo Entra ID) | App Role (`roles` claim) | Permisos en MesaTech Cloud |
|---|---|---|
| `administrador.test@veronicasanmartin1.onmicrosoft.com` | `ROLE_ADMINISTRADOR` | Crea/elimina categorías (RabbitMQ), crea/renombra/elimina prioridades, ve todas las solicitudes (`v1`/`v2`) y cambia estados |
| `operador.test@veronicasanmartin1.onmicrosoft.com` | `ROLE_OPERADOR` | Ve todas las solicitudes (`v1`/`v2`), crea solicitudes y cambia estados |
| `cliente.test@veronicasanmartin1.onmicrosoft.com` | `ROLE_CLIENTE` | Crea solicitudes (`v1`/`v2`) y consulta solo sus propias solicitudes (`/mias`) |

> **Seguridad:** La contraseña de los usuarios de prueba se comparte únicamente por el canal privado del equipo. **Nunca** subir contraseñas, tokens ni archivos `.env` reales al repositorio.

*(Si se migra a otra organización de Entra ID, solo se deben actualizar `frontend/src/authConfig.js`, `bff/src/main/resources/application.properties` y el JWT Authorizer de AWS API Gateway).*

---

## Estructura del repositorio

| Carpeta | Contenido |
|---|---|
| `frontend/` | React + MSAL. Selector visual `API v1` / `API v2` (crear, listar y ver JSON real), panel RabbitMQ y edición/renombrado de prioridades |
| `bff/` | Validación JWT de Entra ID, autorización por roles, contratos `v1` congelado (`SolicitudV1Response`) y `v2` evolucionado (`SolicitudV2Response`), proxy a microservicios |
| `ms-catalogo/` | Categorías y prioridades (`BAJA`, `MEDIA`, `ALTA`, `URGENTE`). Publicador RabbitMQ (`event/CategoriaPublisher`) |
| `ms-solicitudes/` | Solicitudes, cálculo de SLA y canal de atención, reglas de estado, consumidor RabbitMQ (`event/CategoriaListener`) y copia local `categorias_locales` |
| `rabbitmq/` | `compose.yaml`, `.env.example` y `definiciones/mesatech.json` |
| `sql/` | `01_rds_catalogo.sql` y `02_rds_solicitudes.sql` (incluyen tablas base EP1/EP2 + tablas Kafka EP3) |
| `deploy/` | Servicio systemd (`mesatech-ms.service`) para los componentes Java |
| `docs/contrato-evento.md` | Contrato del evento `CATEGORIA_CREADA` |

---

## Versiones

| Componente | Versión |
|---|---|
| Java | 21 (OpenJDK / Temurin) |
| Spring Boot | 4.1.1 |
| RabbitMQ | imagen oficial `rabbitmq:4.1-management` (4.1.8) |
| Docker Engine / Compose plugin | 29.1.3 / 2.40.3 (`docker.io` y `docker-compose-v2`) |
| SO EC2 | Ubuntu Server 24.04 LTS |
| RDS | MySQL 8.4, puerto 3306, `db.t4g.micro`, **sin acceso público** |
| Node.js (frontend) | 20 o superior |

---

## Red: Security Groups (6 EC2 + 2 RDS)

| Destino | Puerto | Origen autorizado | Uso |
|---|---|---|---|
| EC2 Frontend | 80 / 443 | Público / HTTPS | Frontend React |
| EC2 BFF | 8080 | API Gateway | API Gateway → BFF |
| EC2 Catálogo | 8082 | SG de EC2 BFF | BFF → `ms-catalogo` (IP privada) |
| EC2 Solicitudes | 8081 | SG de EC2 BFF | BFF → `ms-solicitudes` (IP privada) |
| EC2 RabbitMQ | 5672 | SG Catálogo y SG Solicitudes | AMQP por red privada |
| EC2 RabbitMQ | 15672 | IP administrativa `/32` | Panel de administración |
| EC2 Kafka (EP3) | 9092 | SG Catálogo y SG Solicitudes | Kafka por red privada |
| RDS Catálogo | 3306 | SG Catálogo (`sg-rds-catalogo`) | Solo `ms-catalogo` |
| RDS Solicitudes | 3306 | SG Solicitudes (`sg-rds-solicitudes`) | Solo `ms-solicitudes` |
| Todas las EC2 | 22 | IP administrativa `/32` / Instance Connect | SSH |

> Las comunicaciones internas usan **IP privada (`172.31.x.x`)**, ya que no cambia al reiniciar el AWS Learner Lab.

---

## 1. RabbitMQ (EC2 RabbitMQ)

```bash
sudo apt update && sudo apt install -y docker.io docker-compose-v2
sudo systemctl enable --now docker
sudo mkdir -p /opt/mesatech-rabbitmq && cd /opt/mesatech-rabbitmq
# copiar compose.yaml y crear .env a partir de .env.example
sudo chmod 600 .env
sudo docker compose up -d
sudo docker ps
```

Panel de administración: `http://<IP-publica-EC2-RabbitMQ>:15672`. En el vhost `mesatech`:

| Elemento | Nombre | Configuración |
|---|---|---|
| Vhost | `mesatech` | — |
| Exchange | `catalogo.exchange` | direct, durable |
| Cola | `solicitudes.catalogo.queue` | classic, durable |
| Binding | `catalogo.exchange` → `solicitudes.catalogo.queue` | routing key `categoria.creada` |

| Usuario RabbitMQ | Configure | Write | Read |
|---|---|---|---|
| `catalogo_publicador` | (vacío) | `^catalogo\.exchange$` | (vacío) |
| `solicitudes_consumidor` | (vacío) | (vacío) | `^solicitudes\.catalogo\.queue$` |

---

## 2. Bases de datos (2 RDS independientes)

Ejecutar `sql/01_rds_catalogo.sql` desde **EC2 Catálogo** y `sql/02_rds_solicitudes.sql` desde **EC2 Solicitudes** (las RDS no tienen acceso público):

```bash
sudo apt-get install -y mysql-client
mysql -h <endpoint-rds> -u admin -p < 01_rds_catalogo.sql
```

---

## 3. Compilar (en el PC con Java 21+)

```bash
cd ms-catalogo    && ./mvnw clean package -DskipTests
cd ms-solicitudes && ./mvnw clean package -DskipTests
cd bff            && ./mvnw clean package -DskipTests
cd frontend       && npm install && npm run build
```

En Windows PowerShell usar `.\mvnw.cmd clean package -DskipTests`.

---

## 4. Desplegar un componente Java (cada uno en su propia EC2)

```bash
sudo apt-get update && sudo apt-get install -y openjdk-21-jre-headless
sudo mkdir -p /opt/mesatech && sudo chown ubuntu:ubuntu /opt/mesatech
mv /tmp/ms-catalogo-*.jar /opt/mesatech/ms-catalogo.jar
cp /tmp/.env.example /opt/mesatech/ms-catalogo.env && nano /opt/mesatech/ms-catalogo.env && chmod 600 /opt/mesatech/ms-catalogo.env
sed 's/NOMBRE_MS/ms-catalogo/g' /tmp/mesatech-ms.service | sudo tee /etc/systemd/system/ms-catalogo.service
sudo systemctl daemon-reload && sudo systemctl enable --now ms-catalogo
journalctl -u ms-catalogo -f
```

Repetir con `ms-solicitudes` (en EC2 Solicitudes) y `bff` (en EC2 BFF).

---

## Orden de arranque y operación

**RDS Catálogo y RDS Solicitudes → RabbitMQ → (Kafka) → `ms-solicitudes` → `ms-catalogo` → BFF → Frontend**.

| Acción | Comando |
|---|---|
| Detener / iniciar servicio | `sudo systemctl stop ms-solicitudes` / `start` |
| Estado y logs | `systemctl status ms-catalogo` · `journalctl -u ms-catalogo -f` |
| Detener / iniciar broker | `docker compose stop` / `docker compose start` |
| Recrear contenedor (conservando volumen) | `docker compose up -d --force-recreate` (**nunca** `down -v`) |

---

## Endpoints y coexistencia `v1` / `v2`

- **Prioridades normalizadas y SLA automático:** `URGENTE` (2h), `ALTA` (4h), `MEDIA` (24h), `BAJA` (48h).
- **Canales de atención:** `WEB` (por defecto en `v1`), `CALL_CENTER`, `WHATSAPP`, `CORREO`, `PRESENCIAL` (elegibles en `v2`).

| Servicio | Método y ruta | Rol | Contrato / Respuesta |
|---|---|---|---|
| BFF → `ms-catalogo` | `POST /v1/categorias` | `ROLE_ADMINISTRADOR` | `201` guardada y publicada · `503` guardada sin evento |
| BFF → `ms-catalogo` | `GET /v1/categorias` · `DELETE /v1/categorias/{id}` | autenticado · `ADMINISTRADOR` | Categorías originales en RDS Catálogo |
| BFF → `ms-catalogo` | `GET/POST/PUT/DELETE /v1/prioridades` | autenticado (`GET`) · `ADMINISTRADOR` (escritura) | Gestión y renombrado de prioridades |
| BFF → `ms-solicitudes` | `GET /v1/categorias-disponibles` | autenticado | Copia local recibida por RabbitMQ |
| BFF → `ms-solicitudes` | `POST /v1/solicitudes` | autenticado | **v1 congelado:** crea con canal `WEB` por defecto y devuelve `usuarioId` plano (`422` si la categoría aún no llega) |
| BFF → `ms-solicitudes` | `GET /v1/solicitudes/mias` · `GET /v1/solicitudes` | autenticado · `OPERADOR`/`ADMINISTRADOR` | **v1 congelado:** contrato plano clásico |
| BFF → `ms-solicitudes` | `PATCH /v1/solicitudes/{id}/estado?nuevoEstado=` | `OPERADOR`/`ADMINISTRADOR` | `400` si `RESUELTA` sin `EN_PROCESO` · `404` si no existe |
| BFF → `ms-solicitudes` | `POST /v2/solicitudes` | autenticado | **v2 evolucionado:** acepta `canalAtencion` y devuelve `solicitante: { email }`, `slaEstimadoHoras`, `canalAtencion` |
| BFF → `ms-solicitudes` | `GET /v2/solicitudes/mias` · `GET /v2/solicitudes` | autenticado · `OPERADOR`/`ADMINISTRADOR` | **v2 evolucionado:** contrato extendido coexistiendo sin romper `v1` |


