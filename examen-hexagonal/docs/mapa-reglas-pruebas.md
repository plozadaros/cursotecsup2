# Mapa de trazabilidad: regla → implementación → prueba

Este documento responde de un vistazo a la pregunta que hace un revisor: *¿dónde está esta regla
y qué la protege?*

## 1. Las 16 pruebas exigidas por el enunciado

Cada una está identificada en el código con su número dentro del `@DisplayName`, así que se
localizan buscando el texto `Prueba N`.

| # | Prueba exigida | Clase | Método |
|---|---|---|---|
| 1 | Creación correcta de una reserva normal | `ReservaCreacionTest` · `ReservaServiceTest` | `creaReservaNormal` · `creaYPersisteLaReserva` |
| 2 | Descuento para equipos `LAB-` | `ReservaCreacionTest` · `ReservaServiceTest` | `aplicaDescuentoDeLaboratorio` · `aplicaElDescuentoDeLaboratorio` |
| 3 | Rechazo de tarifa ≤ 0 | `ReservaCreacionTest` | `rechazaTarifaNoPositiva` (5 casos) |
| 4 | Rechazo de duración > 8 h | `ReservaCreacionTest` | `rechazaDuracionExcesiva` |
| 5 | Rechazo de horarios superpuestos | `ReservaServiceTest` · `ReservaJpaAdapterIT` · `ReservaControllerIT` | `rechazaHorarioSuperpuesto` · `detectaSolapamiento` · `rechazaHorarioOcupado` |
| 6 | Consulta de una reserva inexistente | `ReservaServiceTest` · `ReservaControllerIT` | `fallaConReservaInexistente` · `devuelve404SiNoExiste` |
| 7 | Cancelación exitosa | `ReservaCancelacionTest` · `ReservaServiceTest` · `ReservaControllerIT` | `cancelaReservaActiva` · `cancelaLaReserva` |
| 8 | Rechazo de cancelación con < 2 h | `ReservaCancelacionTest` · `ReservaServiceTest` · `ReservaControllerIT` | `rechazaCancelacionTardia` · `rechazaLaCancelacionTardia` |
| 9 | Rechazo de una segunda cancelación | `ReservaCancelacionTest` · `ReservaServiceTest` · `ReservaControllerIT` | `rechazaSegundaCancelacion` · `rechazaLaSegundaCancelacion` |
| 10 | Prueba del controlador con los códigos HTTP | `ReservaControllerIT` | 17 pruebas: 201, 200, 400, 404, 409 y 422 |
| 11 | Rechazo en domingo o fuera de horario | `ReservaCreacionTest` · `ReservaControllerIT` | `rechazaDomingo`, `rechazaInicioAntesDeLaApertura`, `rechazaFinDespuesDelCierre` |
| 12 | Rechazo de intervalos que no son de 30 min | `ReservaCreacionTest` | `rechazaMinutosInvalidos`, `rechazaFinFueraDeBloque` |
| 13 | Rechazo de más de 30 días de anticipación | `ReservaCreacionTest` | `rechazaAnticipacionExcesiva` |
| 14 | Rechazo del cuarto registro futuro activo | `ReservaServiceTest` | `rechazaLaCuartaReservaFutura` |
| 15 | Recargo de sábado combinado con descuento `LAB-` | `ReservaCreacionTest` · `CalculadoraCostoTest` | `combinaRecargoDeSabadoYDescuento` · `calculaCostoEnSabado` |
| 16 | Una reserva cancelada ya no bloquea el horario | `ReservaServiceTest` · `ReservaJpaAdapterIT` · `ReservaControllerIT` | `laReservaCanceladaLiberaElHorario` · `laReservaCanceladaNoBloquea` · `liberaElHorarioAlCancelar` |

## 2. Las 20 reglas de creación

| # | Regla | Dónde se implementa | Prueba representativa |
|---|---|---|---|
| 1 | Código de equipo obligatorio | `Reserva.validarIdentificacion` | `rechazaCodigoVacio`, `rechazaCodigoNulo` |
| 2 | Solicitante obligatorio | `Reserva.validarIdentificacion` | `rechazaSolicitanteVacio` |
| 3 | Inicio anterior al fin | `Reserva.validarFechas` | `rechazaOrdenDeFechasInvalido` |
| 4 | Duración entre 1 y 8 horas | `Reserva.validarDuracion` | `aceptaDuracionMinima`, `aceptaDuracionMaxima`, `rechazaDuracionExcesiva` |
| 5 | Tarifa mayor que cero | `Reserva.validarTarifa` | `rechazaTarifaNoPositiva` |
| 6 | Sin superposición entre reservas activas | `ReservaService.crear` + puerto | `rechazaHorarioSuperpuesto`, `permiteReservasConsecutivas` |
| 7 | `costoTotal = horas × tarifa` | `CalculadoraCosto.calcular` | `calculaCostoEnDiaHabil` |
| 8 | Descuento del 10 % para `LAB-` | `CalculadoraCosto` | `aplicaDescuentoDeLaboratorio` |
| 9 | Recargo del 20 % en sábado, antes del descuento | `CalculadoraCosto` | `calculaCostoEnSabado` |
| 10 | Dos decimales con `HALF_UP` | `CalculadoraCosto` | `redondeaConHalfUp`, `redondeaElDescuento` |
| 11 | Anticipación mínima de 2 horas | `Reserva.validarAnticipacion` | `aceptaLaAnticipacionMinimaExacta`, `rechazaAnticipacionInsuficiente` |
| 12 | Máximo 30 días de anticipación | `Reserva.validarAnticipacion` | `aceptaElLimiteDeTreintaDias`, `rechazaAnticipacionExcesiva` |
| 13 | De lunes a sábado | `Reserva.validarFechas` | `rechazaDomingo` |
| 14 | Entre 08:00 y 20:00, sin pasar de medianoche | `Reserva.validarHorarioDeAtencion` | `aceptaReservaQueTerminaAlCierre`, `rechazaReservaQueCruzaElDia` |
| 15 | Minutos `00` o `30` | `Reserva.validarBloquesDeMediaHora` | `aceptaMediasHoras`, `rechazaMinutosInvalidos` |
| 16 | Máximo 3 reservas futuras activas | `ReservaService.crear` + puerto | `rechazaLaCuartaReservaFutura`, `laReservaCanceladaLiberaElCupo` |
| 17 | Código normalizado a mayúsculas y sin espacios | `NormalizadorTexto` | `normalizaCodigoYSolicitante`, `detectaSuperposicionAunConCodigoSinNormalizar` |
| 18 | Solicitante sin espacios; conteo sin distinguir mayúsculas | `NormalizadorTexto` + clave `solicitante_busqueda` de los adaptadores | `elCupoIgnoraMayusculas`, `cuentaReservasFuturasActivas`, `guardaLaClaveDeBusquedaEnMinusculas` |
| 19 | Toda reserva nace `ACTIVA` | `Reserva.crear` | `naceActivaConIdentificadorYFecha` |
| 20 | Identificador y fecha de creación automáticos | `Reserva.crear` | `naceActivaConIdentificadorYFecha` |

## 3. Las 7 reglas de cancelación

| # | Regla | Dónde | Prueba |
|---|---|---|---|
| 1 | La reserva debe existir | `ReservaService.buscarOFallar` | `fallaAlCancelarUnaReservaInexistente` |
| 2 | Solo se cancela lo que está `ACTIVA` | `EstadoReserva.permiteTransicionA` | `rechazaSegundaCancelacion` |
| 3 | Al menos 2 horas antes del inicio | `Reserva.puedeCancelarseEn` | `aceptaElLimiteExactoDeDosHoras`, `rechazaCancelacionTardia` |
| 4 | Nunca se borra la fila | `ReservaService.cancelar` (guarda, no elimina) | `cancelarNoDuplicaFilas`, `cancelaLaReserva` |
| 5 | El costo original no se altera | `Reserva` inmutable | `cancelaReservaActiva` |
| 6 | El horario queda libre de inmediato | Consulta de superposición filtrada por `ACTIVA` | `laReservaCanceladaNoBloquea` |
| 7 | La hora actual llega por una dependencia | `TimeProvider` | `las_reglas_temporales_no_consultan_el_reloj_del_sistema` (ArchUnit) |

## 4. Pruebas adicionales, más allá de las 16 exigidas

De las 115 pruebas, estas cubren riesgos que el enunciado no pide explícitamente pero que son los
que rompen un despliegue real:

| Clase | Qué protege |
|---|---|
| `EsquemaDeBaseDeDatosIT` | Que la migración de Flyway y la entidad JPA no se contradigan: crea el esquema con la migración real y arranca Hibernate en modo `validate`. También comprueba que exista `idx_reservas_codigo_equipo` |
| `ReservaEntityMapperTest` · `ReservaDocumentMapperTest` | Que ningún mapeo pierda campos ni escala de `BigDecimal`, y que la clave de búsqueda del solicitante se guarde en minúsculas |
| `ArquitecturaHexagonalTest` | Las cinco reglas estructurales (ver punto 5) |
| `ReservaControllerIT` (415, 404 de ruta desconocida, id no-UUID, estado inválido) | Que ninguna petición mal formada se escape del formato de error de la API ni acabe en un 500 |
| `ReservaPostgresConDockerIT` · `ReservaMongoConDockerIT` (etiqueta `contenedores`, fuera del `mvnw test` corriente) | Que los casos de uso den el mismo resultado sobre PostgreSQL 16 y sobre MongoDB reales, no solo sobre H2 |

## 5. Reglas de arquitectura verificadas automáticamente

| Regla | Verificada por |
|---|---|
| `domain` sin Spring, JPA, Hibernate ni Jackson | `maven-enforcer-plugin` (`domain/pom.xml`) + ArchUnit |
| `application` solo depende de `domain` | `maven-enforcer-plugin` (`application/pom.xml`) + ArchUnit |
| Dirección `infrastructure → application → domain` | ArchUnit `layeredArchitecture` |
| El controlador no toca el repositorio de Spring Data | ArchUnit |
| Nadie llama a `LocalDateTime.now()` en `domain` ni en `application` | ArchUnit |
