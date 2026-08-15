-- =====================================================================
--  Datos de ejemplo para explorar la base de datos a mano.
--  NO forman parte de las migraciones: son opcionales y solo para desarrollo.
--
--      psql -U techlab -d techlab_reservas -f docs/sql/datos-de-ejemplo.sql
--
--  Las fechas se calculan sobre el próximo lunes, de modo que las filas
--  siempre respetan las reglas del negocio (día hábil, 08:00-20:00,
--  bloques de 30 minutos) sin importar cuándo se ejecute el script.
-- =====================================================================

WITH lunes AS (
    SELECT (date_trunc('week', CURRENT_DATE) + INTERVAL '7 days')::timestamp AS dia
)
INSERT INTO reservas (id, codigo_equipo, solicitante, solicitante_busqueda,
                      fecha_inicio, fecha_fin,
                      tarifa_por_hora, costo_total, estado, fecha_creacion)
SELECT gen_random_uuid(), 'LAB-LAPTOP-01', 'Ana Torres', 'ana torres',
       dia + INTERVAL '9 hours', dia + INTERVAL '13 hours',
       50.00, 180.00,  -- 4 h x 50.00 = 200.00, menos el 10 % del prefijo LAB-
       'ACTIVA', now()
FROM lunes
UNION ALL
SELECT gen_random_uuid(), 'PROY-01', 'Luis Rojas', 'luis rojas',
       dia + INTERVAL '9 hours', dia + INTERVAL '11 hours',
       40.00, 80.00,   -- 2 h x 40.00, sin recargo ni descuento
       'ACTIVA', now()
FROM lunes
UNION ALL
SELECT gen_random_uuid(), 'LAB-CAMARA-02', 'Marta Díaz', 'marta díaz',
       dia + INTERVAL '5 days 9 hours', dia + INTERVAL '5 days 11 hours',
       50.00, 108.00,  -- sábado: 100.00 x 1.20 x 0.90
       'CANCELADA', now()
FROM lunes;

-- gen_random_uuid() está disponible en PostgreSQL 13 o superior.
-- En versiones anteriores: CREATE EXTENSION IF NOT EXISTS pgcrypto;
