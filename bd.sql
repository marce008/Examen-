-- =====================================================================
-- Servicio Técnico de Celulares (Tema 8) · esquema y semilla
-- Corre desde cero sobre una base vacía llamada "servicio_tecnico":
--   createdb -U postgres servicio_tecnico
--   psql -U postgres -d servicio_tecnico -f bd.sql
-- =====================================================================

DROP TABLE IF EXISTS orden_reparacion CASCADE;
DROP TABLE IF EXISTS marca CASCADE;
DROP TABLE IF EXISTS usuario CASCADE;

-- ---------------------------------------------------------------------
-- marca: tabla relacionada (catálogo de marcas de celulares).
-- ---------------------------------------------------------------------
CREATE TABLE marca (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre         VARCHAR(80)  NOT NULL,
    garantia_dias  INTEGER      NOT NULL,
    creado_en      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_marca_nombre   UNIQUE (nombre),
    CONSTRAINT ck_marca_nombre   CHECK (length(trim(nombre)) >= 2),
    CONSTRAINT ck_marca_garantia CHECK (garantia_dias BETWEEN 0 AND 365)
);

-- ---------------------------------------------------------------------
-- orden_reparacion: entidad principal (CRUD completo + SOAP).
-- ---------------------------------------------------------------------
CREATE TABLE orden_reparacion (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo          VARCHAR(20)   NOT NULL,
    cliente_nombre  VARCHAR(120)  NOT NULL,
    imei            VARCHAR(15)   NOT NULL,
    fecha_ingreso   DATE          NOT NULL DEFAULT CURRENT_DATE,
    costo           NUMERIC(10,2) NOT NULL,
    estado          VARCHAR(15)   NOT NULL DEFAULT 'RECIBIDA',
    marca_id        BIGINT        NOT NULL REFERENCES marca (id),
    creado_en       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_orden_codigo  UNIQUE (codigo),
    CONSTRAINT ck_orden_codigo  CHECK (codigo ~ '^REP-[0-9]{4}$'),
    CONSTRAINT ck_orden_cliente CHECK (length(trim(cliente_nombre)) >= 2),
    CONSTRAINT ck_orden_imei    CHECK (imei ~ '^[0-9]{15}$'),
    CONSTRAINT ck_orden_costo   CHECK (costo >= 0),
    CONSTRAINT ck_orden_estado  CHECK (estado IN ('RECIBIDA', 'REPARADA', 'ENTREGADA'))
);

CREATE INDEX ix_orden_codigo ON orden_reparacion (codigo);
CREATE INDEX ix_orden_marca  ON orden_reparacion (marca_id);

-- ---------------------------------------------------------------------
-- usuario: personal que ingresa al sistema (login JWT + roles).
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cedula         VARCHAR(10)  NOT NULL,
    username       VARCHAR(50)  NOT NULL,
    nombre         VARCHAR(120) NOT NULL,
    password_hash  VARCHAR(200),
    rol            VARCHAR(15)  NOT NULL DEFAULT 'TECNICO',
    activo         BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_usuario_cedula   UNIQUE (cedula),
    CONSTRAINT ck_usuario_cedula   CHECK (cedula ~ '^[0-9]{10}$'),
    CONSTRAINT uq_usuario_username UNIQUE (username),
    CONSTRAINT ck_usuario_username CHECK (username ~ '^[a-z0-9._-]{3,50}$'),
    CONSTRAINT ck_usuario_rol      CHECK (rol IN ('ADMIN', 'TECNICO')),
    CONSTRAINT ck_usuario_activo   CHECK (NOT activo OR password_hash IS NOT NULL)
);

-- =====================================================================
-- Semilla (5 registros por tabla)
-- =====================================================================
INSERT INTO marca (nombre, garantia_dias) VALUES
    ('Samsung',  365),
    ('Apple',    365),
    ('Xiaomi',   180),
    ('Motorola', 180),
    ('Huawei',    90);

INSERT INTO orden_reparacion (codigo, cliente_nombre, imei, fecha_ingreso, costo, estado, marca_id) VALUES
    ('REP-0001', 'Carlos Mendoza',      '356938035643809', DATE '2026-12-01',  45.00, 'RECIBIDA',  1),
    ('REP-0002', 'Ana Lucía Paredes',   '358240051111110', DATE '2026-12-03', 120.50, 'REPARADA',  2),
    ('REP-0003', 'Luis Fernando Ortiz', '867452041234567', DATE '2026-12-05',  35.00, 'ENTREGADA', 3),
    ('REP-0004', 'Sofía Salazar',       '352099001761481', DATE '2026-12-08',  60.00, 'RECIBIDA',  4),
    ('REP-0005', 'Diego Villavicencio', '861234059876543', DATE '2026-12-10',   0.00, 'REPARADA',  5);

INSERT INTO usuario (cedula, username, nombre, password_hash, rol, activo) VALUES
    ('1704567898', 'cmora',    'Carla Mora',       NULL, 'TECNICO', FALSE),
    ('0912345675', 'dparedes', 'Diego Paredes',    NULL, 'TECNICO', FALSE),
    ('0109876540', 'elopez',   'Elena López',      NULL, 'TECNICO', FALSE),
    ('1807654320', 'fsalazar', 'Fernando Salazar', NULL, 'TECNICO', FALSE),
    ('0605432103', 'gtorres',  'Gabriela Torres',  NULL, 'TECNICO', FALSE);
