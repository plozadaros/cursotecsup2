# Arquitectura: puertos y adaptadores

> Diagrama vectorial equivalente: [`arquitectura.svg`](arquitectura.svg)

## 1. El mapa completo

```mermaid
flowchart TB
    subgraph INFRA["infrastructure — detalles técnicos"]
        direction TB
        CTRL["ReservaController<br/><i>adaptador de entrada REST</i>"]
        ERR["ManejadorGlobalDeErrores<br/><i>excepción → código HTTP</i>"]
        JPA["ReservaJpaAdapter<br/><i>adaptador de salida · PostgreSQL</i>"]
        MONGO["ReservaMongoAdapter<br/><i>adaptador de salida · MongoDB</i>"]
        CLOCK["ClockTimeProvider<br/><i>adaptador de salida · reloj</i>"]
        CONF["Configuración de Spring<br/><i>ensambla el hexágono</i>"]
    end

    subgraph APP["application — orquestación"]
        SVC["ReservaService"]
    end

    subgraph DOM["domain — reglas de negocio (Java puro)"]
        direction TB
        PIN(["ReservaUseCase<br/><b>puerto de entrada</b>"])
        MODEL["Reserva · EstadoReserva<br/>CalculadoraCosto · PoliticaReservas<br/>excepciones de negocio"]
        POUT(["ReservaRepositoryPort<br/><b>puerto de salida</b>"])
        PTIME(["TimeProvider<br/><b>puerto de salida</b>"])
    end

    CTRL -->|"invoca"| PIN
    PIN -.->|"implementado por"| SVC
    SVC -->|"usa"| MODEL
    SVC -->|"consulta"| POUT
    SVC -->|"pregunta la hora"| PTIME
    POUT -.->|"implementado por"| JPA
    POUT -.->|"implementado por"| MONGO
    PTIME -.->|"implementado por"| CLOCK
    ERR -->|"traduce"| MODEL
    CONF -.->|"inyecta"| SVC
```

Las flechas continuas son llamadas; las punteadas, implementaciones. Todas las flechas que cruzan
el borde del hexágono apuntan **hacia adentro**: el dominio no conoce a nadie.

## 2. Inventario de puertos

| Puerto | Tipo | Contrato | Adaptadores |
|---|---|---|---|
| `ReservaUseCase` | Entrada | `crear`, `obtenerPorId`, `listar`, `cancelar` | `ReservaController` (REST) |
| `ReservaRepositoryPort` | Salida | `guardar`, `buscarPorId`, `buscar`, `existeSuperposicion`, `contarReservasFuturasActivas` | `ReservaJpaAdapter` (PostgreSQL/H2) · `ReservaMongoAdapter` (MongoDB) · `RepositorioReservasEnMemoria` (pruebas) |
| `TimeProvider` | Salida | `ahora` | `ClockTimeProvider` (producción) · `TiempoFijo` / `RelojAjustable` (pruebas) |

Que un mismo puerto de salida tenga tres implementaciones —dos reales y una de prueba— es la
prueba práctica de que la abstracción está bien puesta: el caso de uso no cambia con ninguna.

## 3. Recorrido de una petición

`POST /api/v1/reservas`

```
 1. ReservaController          deserializa el JSON y valida el formato (@NotBlank, @NotNull…)
 2. ReservaRestMapper          arma el CrearReservaCommand
 3. ReservaService             pide la hora al TimeProvider
 4. Reserva.crear(...)         normaliza, valida las 18 reglas propias y calcula el costo
 5. ReservaRepositoryPort      ¿hay superposición con otra reserva activa del equipo?
 6. ReservaRepositoryPort      ¿cuántas reservas futuras activas tiene el solicitante?
 7. ReservaRepositoryPort      guardar
 8. ReservaController          201 Created + cabecera Location
```

Si algo falla en los pasos 4, 5 o 6 se lanza una excepción de negocio con su `CodigoError`, y
`ManejadorGlobalDeErrores` la convierte en 400, 409 o 422. El dominio nunca ve un `ResponseEntity`
y el controlador nunca ve una consulta SQL.

`PATCH /api/v1/reservas/{id}/cancelacion`

```
 1. ReservaService             busca la reserva (404 si no existe)
 2. Reserva.cancelar(ahora)    comprueba la transición de estado y el plazo de dos horas
 3. ReservaRepositoryPort      guarda la copia cancelada (nunca borra)
 4. ReservaController          200 OK con la reserva en estado CANCELADA
```

## 4. Cómo se sostiene la separación

| Mecanismo | Qué impide |
|---|---|
| `maven-enforcer-plugin` en `domain` y `application` | Que entre una dependencia de Spring, JPA o Hibernate, ni siquiera transitiva |
| `ArquitecturaHexagonalTest` (ArchUnit) | Que el código importe hacia afuera, que el controlador toque el repositorio o que alguien llame a `LocalDateTime.now()` en el dominio |
| `ReservaService` sin anotaciones | Que la capa de aplicación dependa del contenedor: la instancia una clase `@Configuration` de infraestructura |
| Selección de adaptador por perfil | Que la tecnología de persistencia se filtre hacia adentro |

## 5. Modelo de datos

```
reservas
├── id                   UUID          PK
├── codigo_equipo        VARCHAR(60)   NOT NULL   ← idx_reservas_codigo_equipo
├── solicitante          VARCHAR(120)  NOT NULL
├── solicitante_busqueda VARCHAR(120)  NOT NULL   ┐ idx_reservas_solicitante_busqueda
├── fecha_inicio         TIMESTAMP     NOT NULL   │
├── fecha_fin            TIMESTAMP     NOT NULL   │
├── tarifa_por_hora      NUMERIC(12,2) NOT NULL   │
├── costo_total          NUMERIC(12,2) NOT NULL   │
├── estado               VARCHAR(20)   NOT NULL   ┘ CHECK ('ACTIVA','CANCELADA')
└── fecha_creacion       TIMESTAMP     NOT NULL
```

El índice sobre `codigo_equipo` sostiene las dos consultas calientes: el filtro del listado y la
detección de superposiciones, que siempre acota por equipo antes de comparar fechas.

`solicitante_busqueda` guarda el nombre en minúsculas. La regla 18 exige comparar solicitantes sin
distinguir mayúsculas, y escribir `lower(solicitante) = ?` habría dejado el índice inservible: al
persistir la clave ya normalizada, el conteo de reservas futuras es una búsqueda indexada. El
documento de MongoDB usa exactamente el mismo campo por el mismo motivo.
