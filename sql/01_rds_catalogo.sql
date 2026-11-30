-- Ejecutar en la RDS de CATALOGO (mesatech-rds-catalogo) desde la EC2 A, conectada como admin:
--   mysql -h <endpoint-catalogo> -u admin -p < 01_rds_catalogo.sql
-- La clave del usuario la genera MySQL (RANDOM PASSWORD) y se muestra una sola vez: guardarla en el gestor de claves.

CREATE DATABASE IF NOT EXISTS mesatech_catalogo CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Usuario de aplicacion: solo trabaja en su base, no es administrador
-- Origen 172.31.%: solo desde la VPC, además del security group
CREATE USER IF NOT EXISTS 'catalogo_app'@'172.31.%' IDENTIFIED BY RANDOM PASSWORD;
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES ON mesatech_catalogo.* TO 'catalogo_app'@'172.31.%';

USE mesatech_catalogo;

-- Misma estructura que crea Hibernate (ddl-auto=update); se deja para que sea reproducible
CREATE TABLE IF NOT EXISTS categorias (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    nombre      VARCHAR(255) NOT NULL,
    descripcion VARCHAR(255) NULL,
    activo      BIT          NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS prioridades (
    id     BIGINT       NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(255) NOT NULL,
    nivel  INT          NULL,
    activo BIT          NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

-- Consultas de evidencia
-- SELECT id, nombre, descripcion FROM categorias ORDER BY id DESC;
-- EP3 (Kafka): auditoria de cambios de nombre de prioridad (topico: prioridades.renombradas)
CREATE TABLE IF NOT EXISTS auditoria_cambios_prioridad (
    id                      BIGINT       NOT NULL AUTO_INCREMENT,
    event_id                VARCHAR(36)  NOT NULL,
    prioridad_id            BIGINT       NOT NULL,
    nombre_anterior         VARCHAR(255) NOT NULL,
    nombre_nuevo            VARCHAR(255) NOT NULL,
    resultado_revision      VARCHAR(40)  NOT NULL,
    fecha_evento_utc        VARCHAR(40)  NOT NULL,
    fecha_procesamiento_utc DATETIME(6)  NOT NULL,
    topico                  VARCHAR(100) NOT NULL,
    particion               INT          NOT NULL,
    kafka_offset            BIGINT       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_auditoria_prioridad_event UNIQUE (event_id)
) ENGINE=InnoDB;

-- 4 prioridades normalizadas del sistema (ejecutar una vez al inicializar)
INSERT INTO prioridades (nombre, nivel, activo)
SELECT * FROM (
    SELECT 'BAJA' AS nombre, 1 AS nivel, b'1' AS activo
    UNION ALL SELECT 'MEDIA',   2, b'1'
    UNION ALL SELECT 'ALTA',    3, b'1'
    UNION ALL SELECT 'URGENTE', 4, b'1'
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM prioridades LIMIT 1);
