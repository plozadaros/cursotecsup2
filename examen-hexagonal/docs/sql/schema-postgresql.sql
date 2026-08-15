-- =====================================================================
--  TechLab Reservas — esquema de PostgreSQL
--
--  Copia exacta de la migración de Flyway
--  infrastructure/src/main/resources/db/migration/V1__crear_tabla_reservas.sql
--  para poder crear el esquema a mano:
--
--      psql -U $DB_USERNAME -d techlab_reservas -f docs/sql/schema-postgresql.sql
--
--  Si la aplicación arranca con Flyway habilitado (valor por defecto) no hace
--  falta ejecutar nada: la migración se aplica sola en el primer arranque.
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

-- ---------------------------------------------------------------------
-- Consultas de referencia (las mismas que ejecuta el adaptador de salida)
-- ---------------------------------------------------------------------

-- ¿Se solapa una nueva reserva con alguna activa del mismo equipo?
--   SELECT count(*) FROM reservas
--    WHERE codigo_equipo = :codigo_equipo
--      AND estado = 'ACTIVA'
--      AND :fecha_inicio < fecha_fin
--      AND :fecha_fin > fecha_inicio;

-- ¿Cuántas reservas futuras activas tiene un solicitante?
--   SELECT count(*) FROM reservas
--    WHERE solicitante_busqueda = :solicitante_en_minusculas
--      AND estado = 'ACTIVA'
--      AND fecha_inicio > :fecha_actual;
