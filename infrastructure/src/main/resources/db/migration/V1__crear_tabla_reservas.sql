-- =====================================================================
--  TechLab Reservas - esquema inicial (PostgreSQL)
--  Ejecutado automáticamente por Flyway al arrancar la aplicación.
-- =====================================================================

CREATE TABLE IF NOT EXISTS reservas (
    id                   UUID           NOT NULL,
    codigo_equipo        VARCHAR(60)    NOT NULL,
    solicitante          VARCHAR(120)   NOT NULL,
    solicitante_busqueda VARCHAR(120)   NOT NULL,
    fecha_inicio         TIMESTAMP      NOT NULL,
    fecha_fin            TIMESTAMP      NOT NULL,
    tarifa_por_hora      NUMERIC(12, 2) NOT NULL,
    costo_total          NUMERIC(12, 2) NOT NULL,
    estado               VARCHAR(20)    NOT NULL,
    fecha_creacion       TIMESTAMP      NOT NULL,
    CONSTRAINT pk_reservas PRIMARY KEY (id),
    CONSTRAINT ck_reservas_estado CHECK (estado IN ('ACTIVA', 'CANCELADA')),
    CONSTRAINT ck_reservas_orden_fechas CHECK (fecha_inicio < fecha_fin),
    CONSTRAINT ck_reservas_tarifa_positiva CHECK (tarifa_por_hora > 0),
    CONSTRAINT ck_reservas_costo_no_negativo CHECK (costo_total >= 0)
);

-- Índice exigido por el enunciado: sostiene el filtro del listado y, sobre todo,
-- la consulta de superposición de horarios, que siempre acota por equipo.
CREATE INDEX IF NOT EXISTS idx_reservas_codigo_equipo
    ON reservas (codigo_equipo);

-- Sostiene el conteo de reservas futuras activas por solicitante (regla 16). Se indexa la
-- clave ya normalizada en minúsculas, y no lower(solicitante), para que la consulta pueda
-- usar el índice en lugar de recorrer la tabla.
CREATE INDEX IF NOT EXISTS idx_reservas_solicitante_busqueda
    ON reservas (solicitante_busqueda, estado);

COMMENT ON TABLE  reservas                      IS 'Reservas de equipos del centro TechLab';
COMMENT ON COLUMN reservas.codigo_equipo        IS 'Código normalizado en mayúsculas; el prefijo LAB- aplica descuento del 10%';
COMMENT ON COLUMN reservas.solicitante_busqueda IS 'Copia en minúsculas de solicitante; permite contar por persona sin distinguir mayúsculas (regla 18)';
COMMENT ON COLUMN reservas.costo_total          IS 'Costo calculado por el dominio: base, recargo de sábado, descuento y redondeo HALF_UP';
COMMENT ON COLUMN reservas.estado               IS 'ACTIVA o CANCELADA; la cancelación nunca borra la fila';
