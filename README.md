# TechLab Reservas — API de reservas de equipos

API REST para registrar, consultar y cancelar reservas de equipos del centro tecnológico TechLab,
construida con **arquitectura hexagonal**, **Maven multimódulo** y **Spring Boot 3**.

El problema que resuelve: hoy las reservas se anotan a mano y un mismo equipo puede quedar
reservado dos veces en el mismo horario. Aquí esa regla —y las otras diecinueve— viven en el
modelo de dominio, se prueban sin levantar Spring y se aplican siempre, venga la petición de
donde venga.

| | |
|---|---|
| **Java** | 17 (compilado con `--release 17`, probado también con JDK 21) |
| **Framework** | Spring Boot 3.5.16 (Web, Data JPA, Validation) |
| **Persistencia** | PostgreSQL + Flyway · H2 en pruebas · MongoDB como segundo adaptador |
| **Pruebas** | JUnit 5, AssertJ, MockMvc, ArchUnit — **115 pruebas automatizadas** |
| **Construcción** | Maven multimódulo con wrapper (`./mvnw`) |

---

## 1. Arranque rápido

```bash
./mvnw test
```

Eso es todo lo que hace falta para verificar el proyecto: compila los tres módulos y ejecuta las
115 pruebas contra H2 en memoria. No necesita PostgreSQL, ni Docker, ni Maven instalado.

> En Windows: `mvnw.cmd test`. Si al clonar en Linux o macOS `mvnw` no tiene permiso de
> ejecución, use `sh mvnw test`.

Para levantar la API contra PostgreSQL:

```bash
cp .env.example .env          # rellene las credenciales; .env no se versiona
set -a && . ./.env && set +a  # exporta DB_URL, DB_USERNAME y DB_PASSWORD al entorno
docker compose up -d postgres
./mvnw package -DskipTests
java -jar infrastructure/target/infrastructure-0.0.1-SNAPSHOT.jar
```

La aplicación queda escuchando en `http://localhost:8080` y Flyway crea el esquema en el primer
arranque. Las tres variables de base de datos **no tienen valor por defecto**: si faltan, la
aplicación se niega a arrancar en lugar de conectarse con una clave conocida.

> Con `spring-boot:run` hay que apuntar al módulo ejecutable después de instalar los otros dos
> (`./mvnw install -DskipTests && ./mvnw -pl infrastructure spring-boot:run`); un
> `-pl infrastructure -am spring-boot:run` mete también el POM raíz en el reactor y falla con
> *«Unable to find a suitable main class»*.

---

## 2. Arquitectura

```
techlab-reservas/
├── domain/           Modelo, reglas de negocio y puertos.  Java puro, cero dependencias.
├── application/      Casos de uso: orquestan dominio + puertos.  Solo depende de domain.
└── infrastructure/   Adaptadores REST, JPA, MongoDB, configuración y arranque de Spring.
```

La dirección de dependencias es **`infrastructure → application → domain`**, y no es una promesa
del README: está verificada por `maven-enforcer-plugin` (falla la construcción si entra Spring o
JPA en `domain`/`application`) y por [`ArquitecturaHexagonalTest`](infrastructure/src/test/java/com/techlab/reservas/infrastructure/arquitectura/ArquitecturaHexagonalTest.java),
que comprueba con ArchUnit las cinco reglas estructurales del examen.

```
                        ADAPTADORES DE ENTRADA
                    ┌───────────────────────────┐
                    │     ReservaController     │  JSON, códigos HTTP
                    │  ManejadorGlobalDeErrores │  excepción -> estado
                    └─────────────┬─────────────┘
                                  │  usa
                    ╔═════════════▼═════════════╗
   PUERTO DE ENTRADA║      ReservaUseCase       ║
                    ╚═════════════▲═════════════╝
                                  │  implementa
                    ┌─────────────┴─────────────┐
                    │      ReservaService       │  APLICACIÓN: orquesta, no decide
                    └──────┬─────────────┬──────┘
                           │             │
       ╔═══════════════════▼═══╗   ╔═════▼═══════════════════════╗
       ║  ReservaRepositoryPort ║   ║        TimeProvider        ║  PUERTOS DE SALIDA
       ╚═══════════▲═══════════╝   ╚═════════════▲═══════════════╝
                   │                             │
        ┌──────────┴──────────┐          ┌───────┴────────┐
        │  ReservaJpaAdapter  │          │ClockTimeProvider│      ADAPTADORES DE SALIDA
        │ ReservaMongoAdapter │          └────────────────┘
        └─────────────────────┘

                    ┌───────────────────────────────────────┐
                    │  DOMINIO (el hexágono)                │
                    │  Reserva · EstadoReserva              │
                    │  CalculadoraCosto · PoliticaReservas  │
                    │  excepciones de negocio               │
                    └───────────────────────────────────────┘
```

El diagrama completo de puertos y adaptadores está en **[`docs/arquitectura.md`](docs/arquitectura.md)**
(con versión vectorial en [`docs/arquitectura.svg`](docs/arquitectura.svg)).

### Qué decide cada capa

| Decisión | Dónde vive | Por qué |
|---|---|---|
| Validar y normalizar código y solicitante | `domain` · `Reserva`, `NormalizadorTexto` | Solo requiere los datos de la propia reserva |
| Orden de fechas, duración, bloques de 30 min, día y horario | `domain` · `Reserva` | Ídem: son invariantes del modelo |
| Costo base, recargo de sábado, descuento LAB-, redondeo | `domain` · `CalculadoraCosto` | Cálculo puro; un único lugar en todo el sistema |
| Nacer ACTIVA e impedir transiciones inválidas | `domain` · `Reserva`, `EstadoReserva` | El ciclo de vida es parte del modelo |
| Detectar superposición de horarios | `application` → puerto | Necesita consultar otros registros |
| Contar reservas futuras activas del solicitante | `application` → puerto | Ídem |
| Obtener la fecha actual | `application` → `TimeProvider` | El dominio nunca llama a `LocalDateTime.now()` |
| Traducir JSON y elegir códigos HTTP | `infrastructure` · controlador y manejador de errores | Detalle de protocolo |
| Consultas SQL, entidades y mapeadores | `infrastructure` · adaptadores de salida | Detalle de tecnología |

---

## 3. La API

Ruta base: `/api/v1/reservas`

### Crear una reserva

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

```http
HTTP/1.1 201 Created
Location: /api/v1/reservas/d42b74a5-1ee0-45ba-bd98-2c0de08ad190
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

4 h × 50.00 = 200.00 y, por empezar el código con `LAB-`, un 10 % de descuento: **180.00**.

### Resto de operaciones

| Operación | Petición | Respuesta |
|---|---|---|
| Consultar por id | `GET /api/v1/reservas/{id}` | `200` · `404` si no existe |
| Listar | `GET /api/v1/reservas` | `200` |
| Filtrar por equipo | `GET /api/v1/reservas?codigoEquipo=LAB-LAPTOP-01` | `200` |
| Filtrar por estado | `GET /api/v1/reservas?estado=ACTIVA` | `200` |
| Filtros combinados | `GET /api/v1/reservas?codigoEquipo=LAB-LAPTOP-01&estado=ACTIVA` | `200` |
| Cancelar | `PATCH /api/v1/reservas/{id}/cancelacion` | `200` con la reserva en `CANCELADA` |

Los ejemplos completos con `curl` están en [`docs/ejemplos-curl.md`](docs/ejemplos-curl.md), la
colección de Postman en [`docs/postman/`](docs/postman) y un fichero `.http` listo para IntelliJ
o VS Code en [`docs/ejemplos.http`](docs/ejemplos.http).

### Códigos de estado

| Código | Cuándo |
|---|---|
| `201 Created` | Reserva creada |
| `200 OK` | Consulta, listado o cancelación correcta |
| `400 Bad Request` | Datos inválidos: campos vacíos, fechas mal ordenadas, domingo, fuera de horario, minutos fuera de bloque, tarifa ≤ 0, anticipación insuficiente o excesiva, parámetros mal formados |
| `404 Not Found` | La reserva no existe |
| `409 Conflict` | Horario ocupado, reserva ya cancelada o cupo de reservas futuras agotado |
| `422 Unprocessable Entity` | Cancelación con menos de dos horas de anticipación |

Todos los errores comparten formato:

```json
{
  "codigo": "HORARIO_NO_DISPONIBLE",
  "mensaje": "El equipo LAB-LAPTOP-01 ya está reservado en el horario solicitado",
  "fecha": "2026-08-14T16:00:00"
}
```

El catálogo completo de códigos está en
[`CodigoError`](domain/src/main/java/com/techlab/reservas/domain/exception/CodigoError.java).

---

## 4. Reglas de negocio

**Creación.** Código y solicitante obligatorios; inicio anterior al fin; duración de 1 a 8 horas;
tarifa mayor que cero; sin superposición con otra reserva activa del mismo equipo; mínimo 2 horas
de anticipación y máximo 30 días; de lunes a sábado, entre las 08:00 y las 20:00 sin pasar de
medianoche; minutos exactos `00` o `30`; máximo 3 reservas futuras activas por solicitante; código
normalizado a mayúsculas y nombre sin espacios laterales.

**Precio**, en este orden exacto:

```
1. duración en bloques de 30 minutos
2. costo base    = horas × tarifaPorHora
3. si es sábado  × 1.20
4. si es LAB-    × 0.90
5. redondeo final a 2 decimales con HALF_UP
```

Ejemplo combinado: sábado, equipo `LAB-`, 2 h a 50.00 → `100.00 × 1.20 = 120.00 × 0.90 = 108.00`.

**Cancelación.** La reserva debe existir y estar `ACTIVA`; se cancela con al menos 2 horas de
anticipación; nunca se borra la fila; el costo original no se toca; el horario queda libre de
inmediato.

**Superposición.** `nuevoInicio < finExistente AND nuevoFin > inicioExistente`, ignorando las
canceladas. Dos reservas consecutivas (09:00–10:00 y 10:00–11:00) **no** se solapan.

El detalle regla a regla —dónde se implementa y qué prueba la cubre— está en
[`docs/mapa-reglas-pruebas.md`](docs/mapa-reglas-pruebas.md).

---

## 5. Pruebas

```bash
./mvnw test                                   # las 115
./mvnw -pl domain test                        # solo reglas de negocio, sin Spring
```

| Módulo | Pruebas | Qué verifican |
|---|---:|---|
| `domain` | 53 | Creación, cancelación y cálculo del costo. Java puro, sin contexto |
| `application` | 20 | Casos de uso completos contra un repositorio en memoria y un reloj fijo |
| `infrastructure` | 42 | Contrato HTTP con MockMvc, adaptador JPA sobre H2, migración, mapeadores y arquitectura |

Las 16 pruebas exigidas por el enunciado están cubiertas y etiquetadas: cada una aparece con su
número en el `@DisplayName` (por ejemplo, *«Prueba 15 - combina el recargo de sábado y el descuento
LAB-»*), de modo que se pueden localizar buscando `Prueba N` en el código. La correspondencia
completa está en [`docs/mapa-reglas-pruebas.md`](docs/mapa-reglas-pruebas.md).

Dos decisiones hacen que la batería sea determinística y rápida:

- **el tiempo es una dependencia**, no una llamada al sistema: `TimeProvider` en producción sobre
  `Clock`, y un reloj fijo o ajustable en pruebas;
- **el puerto de salida tiene un doble en memoria**, así que los casos de uso se ejercitan enteros
  sin base de datos.

El informe de cobertura (JaCoCo) queda en `*/target/site/jacoco/index.html` tras `./mvnw test`.

### Verificación adicional contra los motores reales

Las 115 pruebas corren sobre H2 y no necesitan Docker. Aparte hay 8 pruebas etiquetadas
`contenedores`, **excluidas del `./mvnw test` corriente**, que ejercitan los mismos casos de uso
contra PostgreSQL y MongoDB de verdad:

```bash
cp .env.example .env && set -a && . ./.env && set +a
docker compose up -d postgres mongo
./mvnw test -Dpruebas.excluidas= -Dgroups=contenedores
```

Comprueban que Flyway aplica la migración sobre PostgreSQL 16, que Hibernate valida el esquema
resultante, que existen los dos índices, y que el adaptador de MongoDB produce exactamente los
mismos resultados que el relacional para las mismas reglas. Ejecutadas y en verde: 3 sobre
PostgreSQL y 5 sobre MongoDB.

---

## 6. Persistencia

- **PostgreSQL** es la implementación principal. El esquema lo crea Flyway desde
  [`V1__crear_tabla_reservas.sql`](infrastructure/src/main/resources/db/migration/V1__crear_tabla_reservas.sql)
  —el mismo script está también en [`docs/sql/`](docs/sql) para ejecutarlo a mano— e incluye el
  **índice sobre `codigo_equipo`** que pide el enunciado, más uno sobre
  `(solicitante_busqueda, estado)` para el conteo de reservas futuras. Se indexa una copia del
  nombre ya en minúsculas —y no `lower(solicitante)`— precisamente para que ese conteo pueda
  usar el índice en vez de recorrer la tabla.
- **H2** en modo PostgreSQL cubre las pruebas automatizadas (perfil `test`).
- Las **credenciales llegan por variables de entorno** (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`);
  no hay ninguna escrita en el repositorio y `.env` está en `.gitignore`.

### Bonificación: segundo adaptador con MongoDB

`ReservaMongoAdapter` implementa **el mismo `ReservaRepositoryPort`** que el adaptador relacional.
Cambiar de tecnología es cambiar de perfil, sin tocar una línea de `domain` ni de `application`:

```bash
docker compose up -d mongo
java -jar infrastructure/target/infrastructure-0.0.1-SNAPSHOT.jar --spring.profiles.active=mongo
```

El perfil `mongo` apaga por completo el stack relacional y el perfil por defecto apaga el de
MongoDB, de modo que el artefacto es uno solo y ninguna de las dos tecnologías estorba a la otra.

El adaptador está verificado de extremo a extremo contra un MongoDB real —creación con cálculo del
costo, superposición de horarios, liberación al cancelar, cupo de tres reservas futuras sin
distinguir mayúsculas y los filtros del listado— en `ReservaMongoConDockerIT`. Las mismas reglas,
los mismos resultados y ni una línea distinta en `domain` o en `application`.

---

## 7. Decisiones de diseño

Las cuatro que más marcan el código (el resto, en [`docs/decisiones.md`](docs/decisiones.md)):

1. **`Reserva` es inmutable.** `cancelar()` devuelve una copia nueva, así que «el costo total
   original no debe alterarse al cancelar» se cumple por construcción, no por disciplina.
2. **Dos vías de construcción.** `Reserva.crear(...)` aplica todas las reglas; `Reserva.reconstruir(...)`
   rehidrata lo que ya está guardado. Sin esa distinción, leer una reserva del año pasado fallaría
   por no cumplir la anticipación mínima de dos horas.
3. **El tiempo entra por un puerto.** Ninguna clase de `domain` o `application` llama a
   `LocalDateTime.now()`; hay una prueba de ArchUnit que lo impide.
4. **El cupo de reservas futuras devuelve `409`.** La petición está bien formada y los datos son
   válidos: lo que falla es un conflicto con el estado actual del sistema, igual que el horario
   ocupado.

---

## 8. Mapa del repositorio

```
techlab-reservas/
├── domain/src/main/java/com/techlab/reservas/domain/
│   ├── model/        Reserva · EstadoReserva · CalculadoraCosto · PoliticaReservas · NormalizadorTexto
│   ├── port/in/      ReservaUseCase · CrearReservaCommand · FiltroReservasQuery · ReservaResponse
│   ├── port/out/     ReservaRepositoryPort · TimeProvider
│   └── exception/    CodigoError y las seis excepciones de negocio
├── application/src/main/java/.../application/usecase/ReservaService.java
├── infrastructure/src/main/java/.../infrastructure/
│   ├── adapter/in/rest/          ReservaController · ManejadorGlobalDeErrores · DTOs · mapeador
│   ├── adapter/out/persistence/  jpa/ (entidad, repositorio, adaptador, mapeador) · mongo/
│   ├── adapter/out/time/         ClockTimeProvider
│   └── config/                   ConfiguracionCasosDeUso · ConfiguracionTiempo · ConfiguracionPersistenciaJpa
├── docs/             arquitectura · decisiones · mapa de reglas y pruebas · SQL · Postman · curl
├── docker-compose.yml
└── EXAMEN.md         enunciado original, para poder contrastar
```

---

## 9. Cobertura de los entregables

| Entregable del examen | Dónde |
|---|---|
| Código fuente en repositorio Git | Este repositorio (`git log` con el historial del desarrollo) |
| Compila y se ejecuta con `./mvnw test` | Wrapper incluido; 115 pruebas en verde |
| Script SQL o migraciones | [`V1__crear_tabla_reservas.sql`](infrastructure/src/main/resources/db/migration/V1__crear_tabla_reservas.sql) y [`docs/sql/`](docs/sql) |
| Colección de Postman o ejemplos con `curl` | [`docs/postman/`](docs/postman) y [`docs/ejemplos-curl.md`](docs/ejemplos-curl.md) |
| Diagrama de puertos y adaptadores | [`docs/arquitectura.md`](docs/arquitectura.md) · [`docs/arquitectura.svg`](docs/arquitectura.svg) |
| Mínimo 16 pruebas automatizadas | 115, con las 16 exigidas identificadas por número |
| Bonificación: segundo adaptador MongoDB | `adapter/out/persistence/mongo/`, perfil `mongo` |
