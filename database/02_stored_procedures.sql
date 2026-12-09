/* =============================================================================
   Procedimientos almacenados de reportes y conciliación.
   Los montos de los reportes consideran solo operaciones en soles (PEN).
   ============================================================================= */
USE SGT;
GO

/* -----------------------------------------------------------------------------
   Indicadores del dashboard para un rango de fechas (ambos extremos inclusive).
   ----------------------------------------------------------------------------- */
CREATE OR ALTER PROCEDURE dbo.sp_resumen_dashboard
    @desde DATE,
    @hasta DATE
AS
BEGIN
    SET NOCOUNT ON;

    -- Rango semiabierto [desde, hasta + 1) para que el índice sobre fecha_hora sea utilizable (SARGable).
    DECLARE @ini DATETIME2(0) = @desde,
            @fin DATETIME2(0) = DATEADD(DAY, 1, CAST(@hasta AS DATETIME2(0)));

    WITH base AS (
        SELECT
            COUNT(*)                                                           AS total_transacciones,
            SUM(CASE WHEN estado = 'APROBADA' THEN 1 ELSE 0 END)               AS aprobadas,
            SUM(CASE WHEN estado = 'DENEGADA' THEN 1 ELSE 0 END)               AS denegadas,
            SUM(CASE WHEN tipo = 'VENTA' AND estado = 'APROBADA' THEN monto ELSE 0 END) AS monto_aprobado
        FROM dbo.transaccion
        WHERE fecha_hora >= @ini AND fecha_hora < @fin
          AND moneda = 'PEN'
    )
    SELECT
        b.total_transacciones,
        ISNULL(b.aprobadas, 0)                    AS aprobadas,
        ISNULL(b.denegadas, 0)                    AS denegadas,
        CAST(ISNULL(b.monto_aprobado, 0) AS DECIMAL(14,2)) AS monto_aprobado,
        CAST(CASE WHEN ISNULL(b.aprobadas, 0) + ISNULL(b.denegadas, 0) = 0 THEN 0
                  ELSE 100.0 * b.aprobadas / (b.aprobadas + b.denegadas) END AS DECIMAL(5,2)) AS tasa_aprobacion,
        (SELECT COUNT(*) FROM dbo.incidencia
          WHERE estado IN ('ABIERTA', 'EN_PROCESO', 'ESCALADA'))                AS incidencias_abiertas
    FROM base b;
END;
GO

/* -----------------------------------------------------------------------------
   Resumen por comercio. Monto neto = ventas (aprobadas o luego reversadas)
   menos anulaciones y devoluciones aprobadas.
   ----------------------------------------------------------------------------- */
CREATE OR ALTER PROCEDURE dbo.sp_resumen_por_comercio
    @desde DATE,
    @hasta DATE
AS
BEGIN
    SET NOCOUNT ON;

    DECLARE @ini DATETIME2(0) = @desde,
            @fin DATETIME2(0) = DATEADD(DAY, 1, CAST(@hasta AS DATETIME2(0)));

    SELECT
        c.id                                      AS comercio_id,
        c.nombre_comercial                        AS comercio,
        c.ruc,
        COUNT(t.id)                               AS total_transacciones,
        SUM(CASE WHEN t.estado = 'APROBADA' THEN 1 ELSE 0 END) AS aprobadas,
        SUM(CASE WHEN t.estado = 'DENEGADA' THEN 1 ELSE 0 END) AS denegadas,
        CAST(SUM(CASE
                 WHEN t.tipo = 'VENTA' AND t.estado IN ('APROBADA', 'REVERSADA') THEN t.monto
                 WHEN t.tipo IN ('ANULACION', 'DEVOLUCION') AND t.estado = 'APROBADA' THEN -t.monto
                 ELSE 0 END) AS DECIMAL(14,2))   AS monto_neto,
        CAST(CASE
                 WHEN SUM(CASE WHEN t.estado IN ('APROBADA', 'DENEGADA') THEN 1 ELSE 0 END) = 0 THEN 0
                 ELSE 100.0 * SUM(CASE WHEN t.estado = 'APROBADA' THEN 1 ELSE 0 END)
                      / SUM(CASE WHEN t.estado IN ('APROBADA', 'DENEGADA') THEN 1 ELSE 0 END)
             END AS DECIMAL(5,2))                AS tasa_aprobacion
    FROM dbo.comercio c
    INNER JOIN dbo.transaccion t
            ON t.comercio_id = c.id
           AND t.fecha_hora >= @ini AND t.fecha_hora < @fin
           AND t.moneda = 'PEN'
    GROUP BY c.id, c.nombre_comercial, c.ruc
    ORDER BY monto_neto DESC;
END;
GO

/* -----------------------------------------------------------------------------
   Resumen por marca de tarjeta.
   ----------------------------------------------------------------------------- */
CREATE OR ALTER PROCEDURE dbo.sp_resumen_por_marca
    @desde DATE,
    @hasta DATE
AS
BEGIN
    SET NOCOUNT ON;

    DECLARE @ini DATETIME2(0) = @desde,
            @fin DATETIME2(0) = DATEADD(DAY, 1, CAST(@hasta AS DATETIME2(0)));

    SELECT
        marca,
        COUNT(*)                                               AS total_transacciones,
        SUM(CASE WHEN estado = 'APROBADA' THEN 1 ELSE 0 END)   AS aprobadas,
        CAST(SUM(CASE WHEN tipo = 'VENTA' AND estado = 'APROBADA' THEN monto ELSE 0 END)
             AS DECIMAL(14,2))                                 AS monto_aprobado
    FROM dbo.transaccion
    WHERE fecha_hora >= @ini AND fecha_hora < @fin
      AND moneda = 'PEN'
    GROUP BY marca
    ORDER BY monto_aprobado DESC;
END;
GO

/* -----------------------------------------------------------------------------
   Conciliación diaria: detecta operaciones inconsistentes del día.
   Cada regla es un SELECT independiente y se consolidan con UNION ALL.
   ----------------------------------------------------------------------------- */
CREATE OR ALTER PROCEDURE dbo.sp_conciliacion_diaria
    @fecha DATE
AS
BEGIN
    SET NOCOUNT ON;

    DECLARE @ini DATETIME2(0) = @fecha,
            @fin DATETIME2(0) = DATEADD(DAY, 1, CAST(@fecha AS DATETIME2(0)));

    WITH del_dia AS (
        SELECT t.*, c.nombre_comercial
        FROM dbo.transaccion t
        INNER JOIN dbo.comercio c ON c.id = t.comercio_id
        WHERE t.fecha_hora >= @ini AND t.fecha_hora < @fin
    )
    SELECT tipo_hallazgo, transaccion_id, referencia, comercio, monto, detalle
    FROM (
        -- 1. Aprobadas sin código de autorización
        SELECT 'APROBADA_SIN_AUTORIZACION' AS tipo_hallazgo, d.id AS transaccion_id, d.referencia,
               d.nombre_comercial AS comercio, d.monto,
               CAST('Transacción aprobada sin código de autorización' AS NVARCHAR(200)) AS detalle
        FROM del_dia d
        WHERE d.estado = 'APROBADA' AND d.codigo_autorizacion IS NULL

        UNION ALL

        -- 2. Estado y código de respuesta ISO 8583 no coinciden
        SELECT 'CODIGO_INCONSISTENTE', d.id, d.referencia, d.nombre_comercial, d.monto,
               CONCAT('Estado ', d.estado, ' con código de respuesta ', d.codigo_respuesta)
        FROM del_dia d
        WHERE (d.estado = 'APROBADA' AND d.codigo_respuesta <> '00')
           OR (d.estado <> 'APROBADA' AND d.codigo_respuesta = '00')

        UNION ALL

        -- 3. Pendientes sin respuesta del autorizador
        SELECT 'PENDIENTE_SIN_RESPUESTA', d.id, d.referencia, d.nombre_comercial, d.monto,
               'Transacción pendiente sin respuesta del autorizador'
        FROM del_dia d
        WHERE d.estado = 'PENDIENTE'

        UNION ALL

        -- 4. Anulaciones o devoluciones sin venta original
        SELECT 'REVERSO_SIN_ORIGEN', d.id, d.referencia, d.nombre_comercial, d.monto,
               CONCAT(d.tipo, ' sin venta original asociada')
        FROM del_dia d
        WHERE d.tipo IN ('ANULACION', 'DEVOLUCION') AND d.transaccion_origen_id IS NULL

        UNION ALL

        -- 5. Reversos por un monto mayor al de la venta original
        SELECT 'MONTO_EXCEDE_ORIGEN', d.id, d.referencia, d.nombre_comercial, d.monto,
               CONCAT('Monto mayor a la venta original ', o.referencia)
        FROM del_dia d
        INNER JOIN dbo.transaccion o ON o.id = d.transaccion_origen_id
        WHERE d.tipo IN ('ANULACION', 'DEVOLUCION') AND d.monto > o.monto
    ) h
    ORDER BY tipo_hallazgo, transaccion_id;
END;
GO
