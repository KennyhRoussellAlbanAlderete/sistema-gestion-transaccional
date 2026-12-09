/* =============================================================================
   Datos de ejemplo (ficticios). Genera ~14 días de transacciones con una
   consulta basada en conjuntos (sin cursores).
   Los usuarios se crean desde la aplicación al iniciar (contraseñas por variable de entorno).
   ============================================================================= */
USE SGT;
GO
SET NOCOUNT ON;

INSERT INTO dbo.comercio (ruc, razon_social, nombre_comercial, mcc, distrito, fecha_afiliacion) VALUES
('20601234561', 'Inversiones Andinas S.A.C.',   'Café Miraflores',          '5814', 'Miraflores', DATEADD(MONTH, -18, CAST(GETDATE() AS DATE))),
('20601234562', 'Distribuidora Norte E.I.R.L.', 'Minimarket Los Olivos',    '5411', 'Los Olivos', DATEADD(MONTH, -18, CAST(GETDATE() AS DATE))),
('20601234563', 'Farmacias Salud Total S.A.',   'Botica Salud Total',       '5912', 'San Isidro', DATEADD(MONTH, -18, CAST(GETDATE() AS DATE))),
('20601234564', 'Grifos del Pacífico S.A.C.',   'Grifo Pacífico',           '5541', 'Callao',     DATEADD(MONTH, -18, CAST(GETDATE() AS DATE))),
('20601234565', 'Moda Urbana S.R.L.',           'Urban Style',              '5651', 'Surco',      DATEADD(MONTH, -18, CAST(GETDATE() AS DATE))),
('10456789012', 'Ramírez Torres Luis Alberto',  'Restaurante El Buen Sabor','5812', 'Ventanilla', DATEADD(MONTH, -18, CAST(GETDATE() AS DATE)));

-- Dos terminales por comercio
INSERT INTO dbo.terminal (codigo, comercio_id, modelo)
SELECT CONCAT('TID', RIGHT(CONCAT('00000', ROW_NUMBER() OVER (ORDER BY c.id, n.n)), 5)),
       c.id,
       CHOOSE(n.n, 'Ingenico Move 5000', 'PAX A920')
FROM dbo.comercio c
CROSS JOIN (VALUES (1), (2)) n(n);

-- Transacciones: tabla de números x días x terminales con valores pseudoaleatorios
-- Se materializan los valores aleatorios en una tabla temporal: si se dejan en un CTE,
-- SQL Server puede volver a evaluar NEWID() en cada referencia y generar datos incoherentes.
IF OBJECT_ID('tempdb..#base') IS NOT NULL DROP TABLE #base;

;WITH numeros AS (
    SELECT TOP (3) ROW_NUMBER() OVER (ORDER BY (SELECT NULL)) AS n FROM sys.all_objects
),
dias AS (
    SELECT TOP (14) ROW_NUMBER() OVER (ORDER BY (SELECT NULL)) - 1 AS d FROM sys.all_objects
)
SELECT t.id AS terminal_id, t.comercio_id,
       DATEADD(SECOND, ABS(CHECKSUM(NEWID())) % 46800,
               DATEADD(HOUR, 8, CAST(DATEADD(DAY, -d.d, CAST(GETDATE() AS DATE)) AS DATETIME2(0)))) AS fecha_hora,
       ABS(CHECKSUM(NEWID())) % 100 AS p_estado,
       ABS(CHECKSUM(NEWID())) % 6   AS p_marca,
       ABS(CHECKSUM(NEWID())) % 6   AS p_rechazo,
       ABS(CHECKSUM(NEWID())) % 10000   AS ultimos4,
       ABS(CHECKSUM(NEWID())) % 1000000 AS autorizacion,
       CAST(5 + (ABS(CHECKSUM(NEWID())) % 49500) / 100.0 AS DECIMAL(12,2)) AS monto
INTO #base
FROM dbo.terminal t
CROSS JOIN dias d
CROSS JOIN numeros n;

INSERT INTO dbo.transaccion (referencia, comercio_id, terminal_id, marca, tipo, estado, monto, moneda,
                             pan_enmascarado, codigo_autorizacion, codigo_respuesta, fecha_hora)
SELECT
    CONCAT(FORMAT(b.fecha_hora, 'yyyyMMdd'), RIGHT(CONCAT('000000000', ROW_NUMBER() OVER (ORDER BY b.fecha_hora)), 9)),
    b.comercio_id,
    b.terminal_id,
    CHOOSE(b.p_marca + 1, 'VISA', 'VISA', 'MASTERCARD', 'MASTERCARD', 'AMEX', 'DINERS'),
    'VENTA',
    CASE WHEN b.p_estado < 86 THEN 'APROBADA' WHEN b.p_estado < 98 THEN 'DENEGADA' ELSE 'PENDIENTE' END,
    b.monto,
    'PEN',
    CONCAT(CHOOSE(b.p_marca + 1, '454545', '411111', '550000', '520000', '377777', '360000'),
           '******', RIGHT(CONCAT('0000', b.ultimos4), 4)),
    CASE WHEN b.p_estado < 86 THEN RIGHT(CONCAT('000000', b.autorizacion), 6) END,
    CASE WHEN b.p_estado < 86 THEN '00'
         WHEN b.p_estado < 98 THEN CHOOSE(b.p_rechazo + 1, '05', '51', '54', '55', '61', '91')
         ELSE '91' END,
    b.fecha_hora
FROM #base b;

DROP TABLE #base;

-- Caso de conciliación: venta aprobada sin código de autorización
INSERT INTO dbo.transaccion (referencia, comercio_id, terminal_id, marca, tipo, estado, monto, moneda,
                             pan_enmascarado, codigo_autorizacion, codigo_respuesta, fecha_hora)
SELECT TOP (1) CONCAT(FORMAT(GETDATE(), 'yyyyMMdd'), '999999999'), t.comercio_id, t.id, 'VISA', 'VENTA',
       'APROBADA', 150.00, 'PEN', '454545******1234', NULL, '00',
       DATEADD(HOUR, 9, CAST(CAST(GETDATE() AS DATE) AS DATETIME2(0)))
FROM dbo.terminal t ORDER BY t.id;

INSERT INTO dbo.incidencia (comercio_id, transaccion_id, tipo, prioridad, estado, titulo, descripcion,
                            creado_por, fecha_creacion, fecha_actualizacion)
SELECT t.comercio_id, t.id, 'CONCILIACION', 'MEDIA', 'ABIERTA',
       N'Venta aprobada sin código de autorización',
       N'Detectada en la conciliación diaria. Validar con el log del gateway.',
       'admin', SYSDATETIME(), SYSDATETIME()
FROM dbo.transaccion t
WHERE t.referencia = CONCAT(FORMAT(GETDATE(), 'yyyyMMdd'), '999999999');

PRINT CONCAT('Transacciones generadas: ', (SELECT COUNT(*) FROM dbo.transaccion));
GO
