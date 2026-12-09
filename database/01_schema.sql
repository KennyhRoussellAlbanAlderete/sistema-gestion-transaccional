/* =============================================================================
   Sistema de Gestión Transaccional - Esquema SQL Server
   Ejecutar en orden: 01_schema.sql -> 02_stored_procedures.sql -> 03_seed.sql
   ============================================================================= */

IF DB_ID('SGT') IS NULL
    CREATE DATABASE SGT;
GO
USE SGT;
GO

IF OBJECT_ID('dbo.incidencia', 'U') IS NOT NULL DROP TABLE dbo.incidencia;
IF OBJECT_ID('dbo.transaccion', 'U') IS NOT NULL DROP TABLE dbo.transaccion;
IF OBJECT_ID('dbo.terminal', 'U') IS NOT NULL DROP TABLE dbo.terminal;
IF OBJECT_ID('dbo.comercio', 'U') IS NOT NULL DROP TABLE dbo.comercio;
IF OBJECT_ID('dbo.usuario', 'U') IS NOT NULL DROP TABLE dbo.usuario;
GO

CREATE TABLE dbo.usuario (
    id              BIGINT IDENTITY(1,1) CONSTRAINT pk_usuario PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL CONSTRAINT uq_usuario_username UNIQUE,
    password_hash   VARCHAR(100) NOT NULL,
    nombre_completo VARCHAR(100) NOT NULL,
    rol             VARCHAR(10)  NOT NULL CONSTRAINT ck_usuario_rol CHECK (rol IN ('ADMIN', 'ANALISTA')),
    activo          BIT          NOT NULL CONSTRAINT df_usuario_activo DEFAULT (1)
);

CREATE TABLE dbo.comercio (
    id               BIGINT IDENTITY(1,1) CONSTRAINT pk_comercio PRIMARY KEY,
    ruc              CHAR(11)     NOT NULL CONSTRAINT uq_comercio_ruc UNIQUE,
    razon_social     VARCHAR(150) NOT NULL,
    nombre_comercial VARCHAR(100) NOT NULL,
    mcc              CHAR(4)      NOT NULL,
    distrito         VARCHAR(60)  NULL,
    estado           VARCHAR(15)  NOT NULL CONSTRAINT df_comercio_estado DEFAULT ('ACTIVO')
                     CONSTRAINT ck_comercio_estado CHECK (estado IN ('ACTIVO', 'SUSPENDIDO', 'BAJA')),
    fecha_afiliacion DATE         NOT NULL,
    CONSTRAINT ck_comercio_ruc CHECK (ruc LIKE '[12]0[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]')
);

CREATE TABLE dbo.terminal (
    id          BIGINT IDENTITY(1,1) CONSTRAINT pk_terminal PRIMARY KEY,
    codigo      CHAR(8)     NOT NULL CONSTRAINT uq_terminal_codigo UNIQUE,
    comercio_id BIGINT      NOT NULL CONSTRAINT fk_terminal_comercio REFERENCES dbo.comercio(id),
    modelo      VARCHAR(40) NOT NULL,
    estado      VARCHAR(15) NOT NULL CONSTRAINT df_terminal_estado DEFAULT ('ACTIVO')
                CONSTRAINT ck_terminal_estado CHECK (estado IN ('ACTIVO', 'INACTIVO', 'MANTENIMIENTO'))
);
CREATE INDEX ix_terminal_comercio ON dbo.terminal (comercio_id);

CREATE TABLE dbo.transaccion (
    id                    BIGINT IDENTITY(1,1) CONSTRAINT pk_transaccion PRIMARY KEY,
    referencia            VARCHAR(20)   NOT NULL CONSTRAINT uq_transaccion_referencia UNIQUE,
    comercio_id           BIGINT        NOT NULL CONSTRAINT fk_transaccion_comercio REFERENCES dbo.comercio(id),
    terminal_id           BIGINT        NOT NULL CONSTRAINT fk_transaccion_terminal REFERENCES dbo.terminal(id),
    transaccion_origen_id BIGINT        NULL CONSTRAINT fk_transaccion_origen REFERENCES dbo.transaccion(id),
    marca                 VARCHAR(12)   NOT NULL CONSTRAINT ck_transaccion_marca
                          CHECK (marca IN ('VISA', 'MASTERCARD', 'AMEX', 'DINERS')),
    tipo                  VARCHAR(12)   NOT NULL CONSTRAINT ck_transaccion_tipo
                          CHECK (tipo IN ('VENTA', 'ANULACION', 'DEVOLUCION')),
    estado                VARCHAR(12)   NOT NULL CONSTRAINT ck_transaccion_estado
                          CHECK (estado IN ('APROBADA', 'DENEGADA', 'PENDIENTE', 'REVERSADA')),
    monto                 DECIMAL(12,2) NOT NULL CONSTRAINT ck_transaccion_monto CHECK (monto > 0),
    moneda                CHAR(3)       NOT NULL CONSTRAINT ck_transaccion_moneda CHECK (moneda IN ('PEN', 'USD')),
    pan_enmascarado       VARCHAR(19)   NOT NULL,
    codigo_autorizacion   CHAR(6)       NULL,
    codigo_respuesta      CHAR(2)       NOT NULL,
    fecha_hora            DATETIME2(0)  NOT NULL,
    -- Nunca se guarda el PAN completo (PCI DSS): se valida que tenga asteriscos.
    CONSTRAINT ck_transaccion_pan CHECK (pan_enmascarado LIKE '[0-9][0-9][0-9][0-9][0-9][0-9]%*%[0-9][0-9][0-9][0-9]')
);

-- Índices pensados para las consultas de la pantalla de transacciones y los reportes.
CREATE INDEX ix_transaccion_fecha
    ON dbo.transaccion (fecha_hora)
    INCLUDE (comercio_id, marca, tipo, estado, monto, moneda);
CREATE INDEX ix_transaccion_comercio_fecha
    ON dbo.transaccion (comercio_id, fecha_hora DESC)
    INCLUDE (estado, tipo, monto);
CREATE INDEX ix_transaccion_origen
    ON dbo.transaccion (transaccion_origen_id)
    WHERE transaccion_origen_id IS NOT NULL;

CREATE TABLE dbo.incidencia (
    id                  BIGINT IDENTITY(1,1) CONSTRAINT pk_incidencia PRIMARY KEY,
    comercio_id         BIGINT         NOT NULL CONSTRAINT fk_incidencia_comercio REFERENCES dbo.comercio(id),
    transaccion_id      BIGINT         NULL CONSTRAINT fk_incidencia_transaccion REFERENCES dbo.transaccion(id),
    tipo                VARCHAR(25)    NOT NULL CONSTRAINT ck_incidencia_tipo CHECK (tipo IN
                        ('TRANSACCION_DENEGADA', 'DOBLE_COBRO', 'TERMINAL_SIN_CONEXION', 'CONCILIACION', 'OTRO')),
    prioridad           VARCHAR(10)    NOT NULL CONSTRAINT ck_incidencia_prioridad
                        CHECK (prioridad IN ('BAJA', 'MEDIA', 'ALTA', 'CRITICA')),
    estado              VARCHAR(12)    NOT NULL CONSTRAINT ck_incidencia_estado
                        CHECK (estado IN ('ABIERTA', 'EN_PROCESO', 'ESCALADA', 'RESUELTA', 'CERRADA')),
    titulo              NVARCHAR(120)  NOT NULL,
    descripcion         NVARCHAR(1000) NOT NULL,
    solucion            NVARCHAR(1000) NULL,
    creado_por          VARCHAR(50)    NOT NULL,
    fecha_creacion      DATETIME2(0)   NOT NULL,
    fecha_actualizacion DATETIME2(0)   NOT NULL,
    fecha_cierre        DATETIME2(0)   NULL,
    CONSTRAINT ck_incidencia_resuelta CHECK (estado NOT IN ('RESUELTA', 'CERRADA') OR solucion IS NOT NULL)
);
CREATE INDEX ix_incidencia_estado ON dbo.incidencia (estado, prioridad) INCLUDE (comercio_id, fecha_creacion);
GO

/* Usuario de aplicación con permisos mínimos (principio de menor privilegio).
   Reemplace la contraseña antes de ejecutar en un entorno real. */
IF NOT EXISTS (SELECT 1 FROM sys.server_principals WHERE name = 'sgt_app')
    CREATE LOGIN sgt_app WITH PASSWORD = '$(SGT_APP_PASSWORD)', CHECK_POLICY = ON;
GO
IF NOT EXISTS (SELECT 1 FROM sys.database_principals WHERE name = 'sgt_app')
    CREATE USER sgt_app FOR LOGIN sgt_app;
GO
GRANT SELECT, INSERT, UPDATE ON SCHEMA::dbo TO sgt_app;
GRANT EXECUTE ON SCHEMA::dbo TO sgt_app;
GO
