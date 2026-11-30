-- Ejecutar en la RDS de SOLICITUDES (mesatech-rds-solicitudes), OTRA instancia distinta, desde la EC2 B:
--   mysql -h <endpoint-solicitudes> -u admin -p < 02_rds_solicitudes.sql
-- La clave del usuario la genera MySQL (RANDOM PASSWORD) y se muestra una sola vez: guardarla en el gestor de claves.

CREATE DATABASE IF NOT EXISTS mesatech_solicitudes CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Origen 172.31.%: solo desde la VPC, además del security group
CREATE USER IF NOT EXISTS 'solicitudes_app'@'172.31.%' IDENTIFIED BY RANDOM PASSWORD;
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES ON mesatech_solicitudes.* TO 'solicitudes_app'@'172.31.%';

USE mesatech_solicitudes;

-- Copia local de categorias recibidas por RabbitMQ (categoria_id = id de origen en Catalogo)
CREATE TABLE IF NOT EXISTS categorias_locales (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    categoria_id    BIGINT       NOT NULL,
    nombre          VARCHAR(255) NOT NULL,
    event_id        VARCHAR(36)  NOT NULL,
    fecha_evento    VARCHAR(40)  NOT NULL,
    fecha_recepcion DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_categorias_locales_origen UNIQUE (categoria_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS solicitudes (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    titulo             VARCHAR(255) NOT NULL,
    descripcion        VARCHAR(255) NOT NULL,
    categoria_id       BIGINT       NULL,
    categoria          VARCHAR(255) NULL,
    prioridad          VARCHAR(255) NULL,
    usuario_id         VARCHAR(255) NULL,
    estado             VARCHAR(20)  NULL,
    fecha_creacion     DATETIME(6)  NULL,
    sla_estimado_horas INT          NOT NULL DEFAULT 24,
    canal_atencion     VARCHAR(30)  NOT NULL DEFAULT 'WEB',
    PRIMARY KEY (id)
) ENGINE=InnoDB;

-- Consultas de evidencia
-- SELECT categoria_id, nombre, event_id, fecha_recepcion FROM categorias_locales ORDER BY id DESC;
-- SELECT id, titulo, categoria_id, categoria, estado FROM solicitudes ORDER BY id DESC;
-- EP3 (Kafka): clasificacion de atencion al crear solicitud (topico: solicitudes.creadas)

CREATE TABLE IF NOT EXISTS seguimiento_atencion_solicitudes (
    id                      BIGINT       NOT NULL AUTO_INCREMENT,
    event_id                VARCHAR(36)  NOT NULL,
    solicitud_id            BIGINT       NOT NULL,
    prioridad               VARCHAR(50)  NOT NULL,
    tipo_atencion           VARCHAR(30)  NOT NULL,
    fecha_evento_utc        VARCHAR(40)  NOT NULL,
    fecha_procesamiento_utc DATETIME(6)  NOT NULL,
    topico                  VARCHAR(100) NOT NULL,
    particion               INT          NOT NULL,
    kafka_offset            BIGINT       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_seguimiento_atencion_event UNIQUE (event_id)
) ENGINE=InnoDB;

-- EP3 (Kafka): historial operativo de cambios de estado (topico: solicitudes.estados)
CREATE TABLE IF NOT EXISTS historial_estados_solicitudes (
    id                      BIGINT       NOT NULL AUTO_INCREMENT,
    event_id                VARCHAR(36)  NOT NULL,
    solicitud_id            BIGINT       NOT NULL,
    estado_anterior         VARCHAR(20)  NOT NULL,
    estado_nuevo            VARCHAR(20)  NOT NULL,
    estado_seguimiento      VARCHAR(30)  NOT NULL,
    fecha_evento_utc        VARCHAR(40)  NOT NULL,
    fecha_procesamiento_utc DATETIME(6)  NOT NULL,
    topico                  VARCHAR(100) NOT NULL,
    particion               INT          NOT NULL,
    kafka_offset            BIGINT       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_historial_estados_event UNIQUE (event_id)
) ENGINE=InnoDB;