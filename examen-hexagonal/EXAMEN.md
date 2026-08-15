# Examen práctico: API de reservas de equipos

## Información general

- **Tema:** Arquitectura hexagonal, Maven multimódulo y Spring Boot
- **Tecnologías:** Java 17 o superior, Spring Boot 3, Maven, JPA y PostgreSQL/H2
- **Puntaje:** 100 puntos

## Caso de estudio

El centro tecnológico **TechLab** presta equipos como laptops, proyectores y cámaras. Actualmente, las reservas se registran manualmente, lo cual puede provocar que un mismo equipo sea reservado por más de una persona durante el mismo horario.

Se requiere implementar una API REST que permita registrar, consultar y cancelar reservas. La solución debe utilizar arquitectura hexagonal y separar claramente las responsabilidades de dominio, aplicación e infraestructura.

## Modelo de reserva

Una reserva debe contener la siguiente información:

| Campo | Tipo | Descripción |
|---|---|---|
| `id` | `UUID` | Identificador único generado automáticamente |
| `codigoEquipo` | `String` | Código del equipo reservado |
| `solicitante` | `String` | Nombre de quien realiza la reserva |
| `fechaInicio` | `LocalDateTime` | Fecha y hora de inicio |
| `fechaFin` | `LocalDateTime` | Fecha y hora de finalización |
| `tarifaPorHora` | `BigDecimal` | Tarifa correspondiente a una hora |
| `costoTotal` | `BigDecimal` | Costo calculado de la reserva |
| `estado` | `EstadoReserva` | `ACTIVA` o `CANCELADA` |
| `fechaCreacion` | `LocalDateTime` | Fecha de creación generada automáticamente |

## Reglas de negocio

### Creación de una reserva

Al crear una reserva se deben aplicar las siguientes reglas:

1. El código del equipo es obligatorio y no puede estar vacío.
2. El nombre del solicitante es obligatorio y no puede estar vacío.
3. La fecha de inicio debe ser anterior a la fecha de finalización.
4. La reserva debe tener una duración mínima de una hora y máxima de ocho horas.
5. La tarifa por hora debe ser mayor que cero.
6. Un equipo no puede tener dos reservas activas cuyos horarios se superpongan.
7. El costo total se calcula multiplicando la cantidad de horas por la tarifa por hora:

   ```text
   costoTotal = cantidadDeHoras * tarifaPorHora
   ```

8. Los equipos cuyo código comience con `LAB-` reciben un descuento del 10 % sobre el costo total.
9. Las reservas cuya `fechaInicio` corresponda a un sábado tienen un recargo del 20 % sobre el costo base. Si también corresponde el descuento `LAB-`, primero se aplica el recargo y después el descuento.
10. El costo total debe almacenarse con dos decimales y redondearse usando `RoundingMode.HALF_UP`.
11. La fecha de inicio debe tener al menos dos horas de anticipación con respecto a la fecha y hora actuales.
12. No se puede reservar con más de 30 días de anticipación.
13. Las reservas solamente pueden realizarse de lunes a sábado. Los domingos el centro permanece cerrado.
14. La reserva debe comenzar y finalizar entre las 08:00 y las 20:00, sin extenderse al día siguiente.
15. Los minutos de inicio y fin solo pueden ser `00` o `30`. Por ejemplo, `09:30` es válido y `09:15` no es válido.
16. Un solicitante no puede tener más de tres reservas futuras con estado `ACTIVA` al mismo tiempo.
17. El código del equipo debe normalizarse eliminando espacios laterales y convirtiéndolo a mayúsculas antes de aplicar las reglas o guardarlo.
18. El nombre del solicitante debe guardarse sin espacios laterales. La comparación utilizada para contar sus reservas no debe distinguir entre mayúsculas y minúsculas.
19. Toda nueva reserva debe comenzar con estado `ACTIVA`.
20. El identificador y la fecha de creación deben generarse automáticamente.

Se considera que dos reservas se superponen cuando se cumple la siguiente condición:

```text
nuevaFechaInicio < fechaFinExistente
AND
nuevaFechaFin > fechaInicioExistente
```

Las reservas con estado `CANCELADA` no participan en la validación de superposición. Dos reservas consecutivas, por ejemplo de `09:00` a `10:00` y de `10:00` a `11:00`, no se consideran superpuestas.

### Cálculo del precio

Para evitar interpretaciones diferentes, el precio debe calcularse en el siguiente orden:

1. Calcular la duración en bloques de 30 minutos.
2. Obtener el costo base según la tarifa por hora.
3. Aplicar el recargo del 20 % si `fechaInicio` corresponde a un sábado.
4. Aplicar el descuento del 10 % si el código del equipo comienza con `LAB-`.
5. Redondear el resultado final a dos decimales usando `RoundingMode.HALF_UP`.

Ejemplo para un equipo `LAB-` reservado un sábado durante dos horas, con una tarifa de `50.00`:

```text
costo base:                2 * 50.00 = 100.00
recargo de sábado:         100.00 * 1.20 = 120.00
descuento de laboratorio:  120.00 * 0.90 = 108.00
costo total:                                  108.00
```

### Cancelación de una reserva

Al cancelar una reserva se deben aplicar las siguientes reglas:

1. La reserva debe existir.
2. Solo se puede cancelar una reserva con estado `ACTIVA`.
3. La cancelación debe realizarse al menos dos horas antes de la fecha de inicio.
4. Una reserva cancelada no debe eliminarse físicamente; solamente debe cambiar su estado a `CANCELADA`.
5. El costo total original no debe alterarse al cancelar la reserva.
6. Una reserva cancelada debe dejar inmediatamente disponible el horario que ocupaba.
7. La lógica no debe invocar directamente `LocalDateTime.now()` en varios lugares. La fecha y hora actual debe obtenerse mediante una dependencia reemplazable, como `Clock` o un puerto `TimeProvider`, para que las pruebas sean determinísticas.

## Operaciones requeridas

### 1. Crear una reserva

```http
POST /api/v1/reservas
```

Ejemplo de solicitud:

```json
{
  "codigoEquipo": "LAB-LAPTOP-01",
  "solicitante": "Ana Torres",
  "fechaInicio": "2026-09-10T09:00:00",
  "fechaFin": "2026-09-10T13:00:00",
  "tarifaPorHora": 50.00
}
```

La operación debe responder con HTTP `201 Created`.

Ejemplo de respuesta:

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

En este ejemplo, el costo normal es `4 * 50 = 200`. Debido a que el código comienza con `LAB-`, se aplica un descuento del 10 %, dando como resultado `180`.

### 2. Consultar una reserva por identificador

```http
GET /api/v1/reservas/{id}
```

La operación debe responder con:

- HTTP `200 OK` cuando la reserva exista.
- HTTP `404 Not Found` cuando la reserva no exista.

### 3. Listar reservas

```http
GET /api/v1/reservas
```

La operación debe permitir los siguientes filtros opcionales:

```http
GET /api/v1/reservas?codigoEquipo=LAB-LAPTOP-01
GET /api/v1/reservas?estado=ACTIVA
```

Los filtros pueden utilizarse individualmente o en conjunto.

### 4. Cancelar una reserva

```http
PATCH /api/v1/reservas/{id}/cancelacion
```

La operación debe devolver la reserva actualizada con estado `CANCELADA`.

## Códigos HTTP

La API debe utilizar correctamente los siguientes códigos:

| Código | Uso esperado |
|---|---|
| `201 Created` | Reserva creada correctamente |
| `200 OK` | Consulta, listado o cancelación exitosa |
| `400 Bad Request` | Datos de entrada inválidos |
| `404 Not Found` | Reserva inexistente |
| `409 Conflict` | Horario ocupado o reserva previamente cancelada |
| `422 Unprocessable Entity` | Cancelación fuera del tiempo permitido |

Todas las respuestas de error deben utilizar un formato consistente. Por ejemplo:

```json
{
  "codigo": "HORARIO_NO_DISPONIBLE",
  "mensaje": "El equipo ya está reservado en el horario solicitado",
  "fecha": "2026-08-14T16:00:00"
}
```

## Arquitectura requerida

El proyecto debe utilizar Maven y estar dividido en los siguientes módulos:

```text
techlab-reservas/
|-- pom.xml
|-- domain/
|-- application/
`-- infrastructure/
```

La dirección permitida para las dependencias es:

```text
infrastructure -> application -> domain
```

El dominio nunca debe depender de la infraestructura.

## Ubicación esperada de la lógica

El objetivo del examen no es solamente que la API funcione. Cada decisión debe implementarse en la capa que le corresponde.

### Lógica del Application

Las reglas que pueden decidirse utilizando únicamente los datos de una reserva deben estar en el modelo de dominio o en servicios puros del módulo `domain`. Entre ellas se encuentran:

- Validar el código del equipo y el nombre del solicitante.
- Normalizar el código y el nombre.
- Validar el orden de las fechas, la duración y los intervalos de 30 minutos.
- Validar los días y horarios de atención.
- Calcular el costo base, recargos, descuentos y redondeo.
- Crear una reserva inicialmente activa.
- Decidir si una reserva puede cambiar de `ACTIVA` a `CANCELADA`.
- Impedir transiciones de estado inválidas.

Estas reglas deben implementarse con Java puro. No deben conocer controladores, JSON, anotaciones JPA, repositorios ni códigos HTTP. Si una regla necesita conocer la fecha actual, esta debe recibirse como argumento en lugar de obtenerse directamente desde el sistema.

### Lógica de aplicación

Las reglas que requieren información externa o coordinación entre objetos deben implementarse en los casos de uso del módulo `application`. Entre ellas se encuentran:

- Buscar una reserva y decidir qué hacer cuando no existe.
- Consultar si otro registro ocupa el mismo equipo y horario.
- Contar las reservas futuras activas de un solicitante.
- Obtener la fecha actual mediante `Clock` o un puerto de tiempo.
- Invocar las operaciones del dominio.
- Guardar el resultado mediante el puerto de salida.
- Definir el orden de las operaciones de un caso de uso.

La capa de aplicación puede depender de puertos, pero no puede conocer `JpaRepository`, consultas SQL, entidades JPA ni detalles HTTP.

### Lógica de infraestructura

Los detalles técnicos deben permanecer en `infrastructure`. Entre ellos se encuentran:

- Recibir y devolver JSON.
- Convertir parámetros HTTP a comandos del caso de uso.
- Asociar excepciones con códigos HTTP.
- Ejecutar consultas JPA para buscar superposiciones o contar reservas.
- Mapear entidades de persistencia y objetos del dominio.
- Configurar Spring, PostgreSQL, H2 y variables de entorno.

Las anotaciones como `@NotBlank` pueden utilizarse para detectar solicitudes mal formadas, pero las invariantes importantes también deben protegerse en el dominio. El dominio no debe quedar inválido si se utiliza desde un lugar diferente al controlador REST.

### Ejemplos de implementaciones incorrectas

Se consideran incorrectas las siguientes soluciones:

- Calcular descuentos o validar horarios dentro del controlador.
- Implementar reglas de cancelación dentro de la entidad JPA.
- Inyectar un repositorio Spring Data directamente en el servicio de aplicación.
- Hacer que el modelo de dominio devuelva `ResponseEntity`.
- Lanzar excepciones de negocio desde el adaptador debido a reglas que podía decidir el dominio.
- Duplicar el cálculo del costo en el controlador y en el servicio.

### Contrato mínimo sugerido para el puerto de salida

El estudiante puede cambiar nombres y estructuras, pero el puerto de persistencia debe permitir resolver, como mínimo, las siguientes necesidades sin exponer tecnología de infraestructura:

```java
public interface ReservaRepositoryPort {
    Reserva guardar(Reserva reserva);
    Optional<Reserva> buscarPorId(UUID id);
    List<Reserva> buscar(String codigoEquipo, EstadoReserva estado);
    boolean existeSuperposicion(
        String codigoEquipo,
        LocalDateTime fechaInicio,
        LocalDateTime fechaFin
    );
    long contarReservasFuturasActivas(
        String solicitante,
        LocalDateTime fechaActual
    );
}
```

Este contrato es una orientación y no debe copiarse obligatoriamente si el estudiante propone una abstracción equivalente.

### Módulo `domain`

Debe contener como mínimo:

- Modelo de dominio `Reserva`.
- Enumeración `EstadoReserva`.
- DTOs, comandos o estructuras de entrada.
- Estructuras de respuesta de los casos de uso.
- Puerto de entrada, por ejemplo `ReservaUseCase`.
- Puerto de salida, por ejemplo `ReservaRepositoryPort`.
- Excepciones de negocio.

Este módulo no puede depender de Spring, JPA, MongoDB ni de ninguna otra tecnología de infraestructura.

### Módulo `application`

Debe contener:

- Implementación de los casos de uso.
- Validación de las reglas de negocio.
- Cálculo del costo total.
- Aplicación del descuento.
- Detección de horarios superpuestos.
- Cancelación de reservas.

Este módulo solo debe depender de `domain`.

### Módulo `infrastructure`

Debe contener:

- Aplicación ejecutable de Spring Boot.
- Controlador REST.
- Entidad de persistencia JPA.
- Repositorio Spring Data.
- Adaptador que implemente el puerto de persistencia.
- Mapeadores entre el dominio y la entidad de persistencia.
- Configuración de las dependencias.
- Manejador global de excepciones.

Este módulo puede depender de `application` y `domain`.

El controlador no puede acceder directamente al repositorio de Spring Data. Toda operación debe pasar por un puerto de entrada y por el caso de uso correspondiente.

## Persistencia y configuración

La implementación principal debe utilizar PostgreSQL. Para facilitar las pruebas automatizadas se puede utilizar H2 mediante un perfil `test`.

La consulta necesaria para detectar horarios superpuestos debe realizarse a través del puerto de salida. El servicio de aplicación no puede utilizar directamente interfaces o clases de Spring Data.

La base de datos debe incluir un índice para el campo `codigoEquipo`.

Las credenciales de conexión no deben estar escritas directamente en el repositorio. La aplicación debe admitir variables de entorno, por ejemplo:

```properties
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
```

## Pruebas requeridas

Se deben implementar como mínimo las siguientes pruebas:

1. Creación correcta de una reserva normal.
2. Aplicación del descuento para un equipo cuyo código comienza con `LAB-`.
3. Rechazo de una tarifa igual o menor que cero.
4. Rechazo de una reserva con duración mayor a ocho horas.
5. Rechazo de horarios superpuestos para el mismo equipo.
6. Consulta de una reserva inexistente.
7. Cancelación exitosa de una reserva.
8. Rechazo de una cancelación realizada con menos de dos horas de anticipación.
9. Rechazo de una segunda cancelación sobre la misma reserva.
10. Prueba del controlador verificando los códigos HTTP principales.
11. Rechazo de una reserva en domingo o fuera del horario de atención.
12. Rechazo de una reserva que no respete intervalos de 30 minutos.
13. Rechazo de una reserva con más de 30 días de anticipación.
14. Rechazo del cuarto registro futuro activo para un mismo solicitante.
15. Cálculo combinado del recargo de sábado y el descuento `LAB-`.
16. Confirmación de que una reserva cancelada ya no bloquea el horario.

Las reglas de negocio deben poder probarse sin levantar el contexto de Spring y sin conectarse a una base de datos real.

## Entregables

El estudiante debe entregar:

- Código fuente en un repositorio Git.
- Proyecto que compile y ejecute correctamente con `./mvnw test`.
- Script SQL o migraciones de base de datos.
- Colección de Postman o ejemplos de uso con `curl`.
- Diagrama sencillo que identifique puertos y adaptadores.
- Un mínimo de dieciséis pruebas automatizadas.

## Criterios de evaluación

| Criterio | Puntaje |
|---|---:|
| Separación correcta de módulos | 15 |
| Aplicación de puertos y adaptadores | 15 |
| Implementación de las reglas de negocio | 20 |
| Diseño de la API REST y códigos HTTP | 15 |
| Persistencia y mapeadores | 10 |
| Manejo de errores y validaciones | 10 |
| Pruebas automatizadas | 10 |
| Calidad del código, nombres y documentación | 5 |
| **Total** | **100** |

## Penalizaciones

- Dependencias de Spring dentro del módulo `domain`: **-10 puntos**.
- Controlador accediendo directamente al repositorio: **-10 puntos**.
- Reglas de negocio implementadas en el controlador: **-10 puntos**.
- Credenciales incluidas directamente en el código o repositorio: **-5 puntos**.
- Ausencia total de pruebas automatizadas: **-15 puntos**.
- Si el proyecto no compila, la nota máxima será de **50 puntos**.

## Bonificación opcional

Se pueden obtener hasta **10 puntos adicionales** implementando un segundo adaptador de persistencia con MongoDB.

Ambos adaptadores deben implementar el mismo puerto de salida. El dominio y los casos de uso no deben modificarse al cambiar la tecnología de persistencia.
