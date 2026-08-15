# Ejemplos de uso con `curl`

Base: `http://localhost:8080/api/v1/reservas`

> **Importante sobre las fechas.** Las reglas de negocio exigen que la reserva empiece con al
> menos **2 horas** de anticipación, como máximo **30 días** después de hoy, de **lunes a sábado**,
> entre las **08:00 y las 20:00** y en minutos **`00` o `30`**. Los ejemplos usan
> `2026-09-10` (jueves); si al ejecutarlos esa fecha ya no cumple la ventana, sustitúyala por una
> válida o use el bloque «fechas automáticas» del final.

---

## 1. Crear una reserva — `201 Created`

```bash
curl -i -X POST http://localhost:8080/api/v1/reservas \
  -H "Content-Type: application/json" \
  -d '{
    "codigoEquipo": "LAB-LAPTOP-01",
    "solicitante": "Ana Torres",
    "fechaInicio": "2026-09-10T09:00:00",
    "fechaFin": "2026-09-10T13:00:00",
    "tarifaPorHora": 50.00
  }'
```

```json
{
  "id": "d42b74a5-1ee0-45ba-bd98-2c0de08ad190",
  "codigoEquipo": "LAB-LAPTOP-01",
  "solicitante": "Ana Torres",
  "fechaInicio": "2026-09-10T09:00:00",
  "fechaFin": "2026-09-10T13:00:00",
  "tarifaPorHora": 50.00,
  "costoTotal": 180.00,
  "estado": "ACTIVA",
  "fechaCreacion": "2026-08-14T15:30:00"
}
```

4 h × 50.00 = 200.00, menos el 10 % por el prefijo `LAB-` → **180.00**.

### Variante: sábado con equipo de laboratorio

```bash
curl -s -X POST http://localhost:8080/api/v1/reservas \
  -H "Content-Type: application/json" \
  -d '{
    "codigoEquipo": "LAB-CAMARA-02",
    "solicitante": "Luis Rojas",
    "fechaInicio": "2026-09-12T09:00:00",
    "fechaFin": "2026-09-12T11:00:00",
    "tarifaPorHora": 50.00
  }'
```

`100.00 × 1.20 (sábado) × 0.90 (LAB-) = 108.00`.

---

## 2. Consultar por identificador

```bash
curl -i http://localhost:8080/api/v1/reservas/d42b74a5-1ee0-45ba-bd98-2c0de08ad190   # 200
curl -i http://localhost:8080/api/v1/reservas/11111111-2222-3333-4444-555555555555   # 404
```

```json
{
  "codigo": "RESERVA_NO_ENCONTRADA",
  "mensaje": "No existe una reserva con el identificador 11111111-2222-3333-4444-555555555555",
  "fecha": "2026-08-14T16:00:00"
}
```

---

## 3. Listar y filtrar — `200 OK`

```bash
curl -s http://localhost:8080/api/v1/reservas
curl -s "http://localhost:8080/api/v1/reservas?codigoEquipo=LAB-LAPTOP-01"
curl -s "http://localhost:8080/api/v1/reservas?estado=ACTIVA"
curl -s "http://localhost:8080/api/v1/reservas?codigoEquipo=LAB-LAPTOP-01&estado=ACTIVA"
```

El filtro por equipo normaliza el valor, así que `?codigoEquipo=lab-laptop-01` devuelve lo mismo.

---

## 4. Cancelar — `200 OK`

```bash
curl -i -X PATCH http://localhost:8080/api/v1/reservas/d42b74a5-1ee0-45ba-bd98-2c0de08ad190/cancelacion
```

La reserva vuelve con `"estado": "CANCELADA"` y el mismo `costoTotal`. Repetir la llamada
devuelve `409`; hacerla con menos de dos horas de anticipación devuelve `422`.

---

## 5. Errores, uno por código

### `409` — horario ocupado

```bash
# Con la reserva anterior activa, se pide el mismo equipo en un horario que se solapa
curl -s -X POST http://localhost:8080/api/v1/reservas \
  -H "Content-Type: application/json" \
  -d '{"codigoEquipo":"LAB-LAPTOP-01","solicitante":"Luis Rojas",
       "fechaInicio":"2026-09-10T11:00:00","fechaFin":"2026-09-10T13:00:00","tarifaPorHora":50.00}'
```

```json
{"codigo":"HORARIO_NO_DISPONIBLE","mensaje":"El equipo LAB-LAPTOP-01 ya está reservado en el horario solicitado","fecha":"2026-08-14T16:00:00"}
```

### `400` — domingo

```bash
curl -s -X POST http://localhost:8080/api/v1/reservas \
  -H "Content-Type: application/json" \
  -d '{"codigoEquipo":"PROY-01","solicitante":"Ana Torres",
       "fechaInicio":"2026-09-13T09:00:00","fechaFin":"2026-09-13T11:00:00","tarifaPorHora":50.00}'
```

```json
{"codigo":"DIA_NO_LABORABLE","mensaje":"El centro permanece cerrado los domingos","fecha":"2026-08-14T16:00:00"}
```

### `400` — minutos fuera de bloque

```bash
curl -s -X POST http://localhost:8080/api/v1/reservas \
  -H "Content-Type: application/json" \
  -d '{"codigoEquipo":"PROY-01","solicitante":"Ana Torres",
       "fechaInicio":"2026-09-10T09:15:00","fechaFin":"2026-09-10T10:15:00","tarifaPorHora":50.00}'
```

```json
{"codigo":"INTERVALO_INVALIDO","mensaje":"La hora de inicio debe caer en un bloque de 30 minutos (minutos 00 o 30)","fecha":"2026-08-14T16:00:00"}
```

### `400` — tarifa no positiva (detenida en el borde HTTP)

```bash
curl -s -X POST http://localhost:8080/api/v1/reservas \
  -H "Content-Type: application/json" \
  -d '{"codigoEquipo":"PROY-01","solicitante":"Ana Torres",
       "fechaInicio":"2026-09-10T09:00:00","fechaFin":"2026-09-10T13:00:00","tarifaPorHora":0}'
```

```json
{"codigo":"DATOS_INVALIDOS","mensaje":"tarifaPorHora: la tarifa por hora debe ser mayor que cero","fecha":"2026-08-14T16:00:00"}
```

### `409` — cuarta reserva futura del mismo solicitante

Cree tres reservas futuras activas para «Ana Torres» en equipos distintos y pida una cuarta:

```json
{"codigo":"LIMITE_RESERVAS_ACTIVAS","mensaje":"El solicitante Ana Torres ya tiene 3 reservas futuras activas, que es el máximo permitido","fecha":"2026-08-14T16:00:00"}
```

### `422` — cancelación fuera de plazo

```json
{"codigo":"CANCELACION_FUERA_DE_PLAZO","mensaje":"La reserva d42b74a5-… solo puede cancelarse con al menos 2 horas de anticipación a su fecha de inicio","fecha":"2026-09-10T08:00:00"}
```

---

## 6. Fechas automáticas (recorrido completo)

Este bloque calcula un horario siempre válido —mañana a las 09:00, saltando el domingo— y encadena
crear → consultar → listar → cancelar. Requiere `bash`, `curl` y `python3`.

```bash
API=http://localhost:8080/api/v1/reservas

INICIO=$(python3 - <<'PY'
from datetime import datetime, timedelta
d = datetime.now().replace(hour=9, minute=0, second=0, microsecond=0) + timedelta(days=1)
while d.weekday() == 6:          # 6 = domingo
    d += timedelta(days=1)
print(d.strftime('%Y-%m-%dT%H:%M:%S'))
PY
)
FIN=${INICIO%T*}T13:00:00

ID=$(curl -s -X POST "$API" -H 'Content-Type: application/json' \
     -d "{\"codigoEquipo\":\"LAB-LAPTOP-01\",\"solicitante\":\"Ana Torres\",
          \"fechaInicio\":\"$INICIO\",\"fechaFin\":\"$FIN\",\"tarifaPorHora\":50.00}" \
     | sed -n 's/.*"id":"\([^"]*\)".*/\1/p')

echo "Reserva creada: $ID"
curl -s "$API/$ID"
curl -s "$API?estado=ACTIVA"
curl -s -X PATCH "$API/$ID/cancelacion"
```
