# Decisiones de diseño

Notas breves sobre las decisiones que no son evidentes al leer el código, con el motivo y la
alternativa que se descartó.

## 1. `Reserva` es una clase inmutable, no una entidad mutable ni un `record`

**Decisión.** Campos `final`, constructor privado y dos fábricas estáticas. `cancelar()` devuelve
una instancia nueva.

**Motivo.** La regla «el costo total original no debe alterarse al cancelar» pasa de ser una
disciplina a ser una imposibilidad física. Además, un objeto inmutable no puede quedar a medio
construir ni en un estado intermedio inválido.

**Alternativas descartadas.** Un `record` expone un constructor canónico público, así que
cualquiera podría fabricar una reserva saltándose las reglas. Una entidad mutable con *setters*
permitiría cambiar el estado sin pasar por la validación de la transición.

## 2. Dos caminos de construcción: `crear` y `reconstruir`

**Decisión.** `crear(comando, ahora)` aplica todas las reglas; `reconstruir(...)` rehidrata sin
reglas temporales y solo comprueba que no falte nada.

**Motivo.** Sin esa distinción, leer de la base de datos una reserva del mes pasado fallaría por
no cumplir «al menos dos horas de anticipación»: una regla de *creación* se estaría aplicando a
una *lectura*. Es un error clásico al mover las validaciones al constructor.

## 3. El tiempo entra por un puerto

**Decisión.** `TimeProvider` en `domain/port/out`, implementado en infraestructura sobre
`java.time.Clock`. Ninguna regla llama a `LocalDateTime.now()`; el instante siempre es un
argumento.

**Motivo.** Es un requisito explícito del enunciado y, sobre todo, es lo que permite que las
pruebas de anticipación, cupo y plazo de cancelación sean determinísticas. Una prueba de ArchUnit
impide que alguien lo rompa más adelante.

## 4. El código de estado del cupo de reservas es `409`, no `400` ni `422`

**Decisión.** `LimiteReservasActivasException` → `409 Conflict`.

**Motivo.** La petición está bien formada y sus datos son válidos; lo que impide aceptarla es el
estado actual del sistema —el solicitante ya tiene tres reservas futuras—, exactamente igual que
con el horario ocupado. El enunciado reserva `422` para la cancelación fuera de plazo y `400` para
datos de entrada inválidos, así que `409` es la única lectura coherente con su tabla.

## 5. Cada validación tiene su propio código de error

**Decisión.** Un `CodigoError` por regla (`DURACION_INVALIDA`, `DIA_NO_LABORABLE`,
`INTERVALO_INVALIDO`…), todos traducidos a `400`.

**Motivo.** El estado HTTP dice *qué familia* de problema hubo; el código dice *cuál* exactamente,
sin obligar a un cliente a analizar el mensaje en español. El coste es una enumeración algo larga
y a cambio la API es programable.

## 6. La validación está en dos sitios a propósito

**Decisión.** `@NotBlank`, `@NotNull` y `@DecimalMin` en el DTO de entrada; las mismas invariantes,
otra vez, en el modelo de dominio.

**Motivo.** No es duplicación de lógica sino defensa en profundidad: las anotaciones atajan barato
una petición mal formada y devuelven un mensaje por campo, pero el dominio sigue siendo imposible
de dejar inválido si se le invoca desde otro adaptador. La regla decisiva —la que calcula y
rechaza— vive en un solo lugar.

## 7. El estado se persiste como texto, no como `ORDINAL` ni como tipo enumerado nativo

**Decisión.** Columna `VARCHAR(20)` con `CHECK (estado IN ('ACTIVA','CANCELADA'))` y conversión en
el mapeador.

**Motivo.** `ORDINAL` rompe los datos en cuanto alguien reordena el enumerado. Un tipo `ENUM`
nativo de PostgreSQL ataría el esquema a un dialecto y complicaría H2 y MongoDB. Texto más
restricción es portable y legible al inspeccionar la tabla a mano.

## 8. Los dos adaptadores guardan una clave de búsqueda del solicitante

**Decisión.** Tanto la tabla como el documento incluyen `solicitante_busqueda` /
`solicitanteBusqueda`, una copia del nombre en minúsculas producida por
`NormalizadorTexto.claveDeBusquedaSolicitante`, y el conteo de la regla 16 compara contra ella.

**Motivo.** La primera versión usaba `lower(solicitante) = lower(:solicitante)` en JPQL. Era
correcta pero engañosa: el índice `(solicitante, estado)` que la acompañaba no puede resolver un
predicado sobre una expresión, así que el conteo habría acabado recorriendo la tabla entera
mientras el esquema aparentaba lo contrario. Persistir la clave normalizada hace que la afirmación
del índice sea cierta y, de paso, iguala la implementación de PostgreSQL y la de MongoDB, que ya
lo hacía así.

**Alternativa descartada.** Un índice funcional `ON reservas (lower(solicitante), estado)`: es la
solución idiomática en PostgreSQL, pero H2 —que ejecuta la misma migración en
`EsquemaDeBaseDeDatosIT`— no admite índices sobre expresiones, y habría dejado el proyecto con una
migración que no se puede probar.

## 9. El adaptador de MongoDB usa `MongoTemplate`, no `MongoRepository`

**Decisión.** Consultas explícitas con `Criteria` en lugar de una interfaz de repositorio.

**Motivo.** Evita la detección multi-tienda de Spring Data cuando conviven JPA y Mongo en el mismo
artefacto, y deja a la vista qué consulta se ejecuta, que es justo lo que hay que comparar con la
versión relacional para asegurar que ambos adaptadores cumplen el mismo contrato.

## 10. La tecnología de persistencia se elige por perfil de Spring

**Decisión.** `@Profile("!mongo")` en el adaptador JPA y `@Profile("mongo")` en el de MongoDB; cada
perfil desactiva por completo el stack contrario mediante `spring.autoconfigure.exclude`.

**Motivo.** Es la demostración de que el puerto está bien definido: un solo artefacto, dos
tecnologías, y ni el dominio ni los casos de uso cambian. Además evita que el arranque exija una
base de datos que no se va a usar.

## 11. La tarifa se normaliza a dos decimales antes de validarla

**Decisión.** `tarifaPorHora.setScale(2, HALF_UP)` y, después, la comprobación de que sea mayor que
cero.

**Motivo.** Lo que devuelve la API y lo que guarda la columna `NUMERIC(12,2)` deben coincidir; si
no se normaliza, una tarifa de `50.000` volvería distinta tras el primer viaje a la base de datos.
El efecto lateral —una tarifa de `0.004` se convierte en `0.00` y se rechaza— es el comportamiento
correcto: por debajo de un céntimo no hay tarifa que cobrar.

## 12. Las pruebas de integración terminan en `IT` pero corren con `mvnw test`

**Decisión.** El sufijo `IT` distingue las pruebas que levantan contexto o base de datos, y
`maven-surefire-plugin` está configurado para incluirlas.

**Motivo.** El enunciado exige que todo se verifique con `./mvnw test`; separar en una fase
`verify` habría escondido la mitad de la batería detrás de otro comando.
