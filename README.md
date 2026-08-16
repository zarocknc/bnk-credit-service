# bnk-credit-service

Microservicio de **créditos** de la plataforma BNK (Parte I). Expone el CRUD reactivo
de créditos con WebFlux + RxJava 3 + MongoDB reactivo, las reglas de elegibilidad de la
Parte I y el endpoint de pago que reduce el saldo pendiente.

| Propiedad     | Valor                                                                 |
|---------------|-----------------------------------------------------------------------|
| Puerto        | `8083`                                                                |
| Stack         | Spring Boot 4.1.0 · Spring Cloud 2025.1.2 · Java 17 · WebFlux · RxJava 3 · Reactive Mongo |
| Paquete base  | `com.bnk.creditservice`                                               |
| Colección     | `db_credit.credits`                                                   |
| OpenAPI / UI  | `/v3/api-docs` · `/swagger-ui.html`                                   |

## Endpoints

| Método | Ruta                       | Descripción                                        | Respuesta            |
|--------|----------------------------|----------------------------------------------------|----------------------|
| POST   | `/credits`                 | Crear crédito (valida elegibilidad)                | `201` + `Location`   |
| GET    | `/credits`                 | Listar todos los créditos                          | `200` (`Flux`)       |
| GET    | `/credits?clientId={id}`   | Listar créditos de un cliente                      | `200` (`Flux`)       |
| GET    | `/credits/{id}`            | Buscar crédito por id                              | `200` / `404`        |
| PUT    | `/credits/{id}`            | Actualizar crédito (type, amount, dueDate)         | `200` / `404`        |
| DELETE | `/credits/{id}`            | Eliminar crédito                                   | `204`                |
| PUT    | `/credits/{id}/balance`    | Aplicar pago (reduce `remaining`)                  | `200` / `404` / `400`|

## Reglas de negocio (Parte I)

- **Cliente PERSONAL** → máximo **1** crédito PERSONAL. Un segundo intento devuelve
  `400` con `BusinessException` ("Personal client: only 1 credit").
- **Cliente EMPRESARIAL** → **N** créditos EMPRESARIALES (sin límite).
- El tipo de cliente se recibe en el DTO de creación (`clientType`) como scaffold; en la
  Parte II se reemplazará por la llamada a `GET /clients/{clientId}` vía WebClient.
- Al pagar (`PUT /credits/{id}/balance`): se reduce `remaining`; si el pago excede el
  saldo o el crédito ya está PAID, devuelve `400`; si `remaining == 0` el estado pasa a
  `PAID`.

## Estructura

```
com.bnk.creditservice
├── CreditServiceApplication        (@SpringBootApplication)
├── config/MongoAuditingConfig      (@Configuration + @EnableMongoAuditing)
├── controller/CreditController     (WebFlux: Mono/Flux)
├── service/CreditService           (interfaz)
├── service/impl/CreditServiceImpl  (RxJava 3: Single/Flowable/Completable)
├── repository/CreditRepository     (ReactiveMongoRepository + consultas derivadas)
├── model/Credit · CreditType · CreditState
├── dto/CreditDto · CreditCreateRequestDto · UpdateBalanceDto
└── exception/BusinessException · GlobalExceptionHandler
```

## Reactividad por capas (adaptadores)

- controlador → Reactor (`Mono`/`Flux`)
- servicio → RxJava 3 (`Single`/`Flowable`/`Completable`)
- repositorio → Reactor (`Mono`/`Flux`)

Adaptadores: `Single.fromPublisher(...)`, `Flowable.fromPublisher(...)`,
`Completable.fromPublisher(...)` en el servicio; `Mono.from(single.toFlowable())`,
`Flux.from(flowable)` en el controlador.

## Build & run

```bash
mvn -q -B -DskipTests clean package     # genera target/bnk-credit-service-*.jar
java -jar target/bnk-credit-service-*.jar
```

## Tests

```bash
mvn -B test                 # unit + @WebFluxTest (WebTestClient)
mvn -B jacoco:report        # cobertura en target/site/jacoco/
mvn -B checkstyle:check     # estilo Google Java (bound a fase verify)
```

## Configuración

La configuración real (Mongo URI, perfiles) la sirve el **Config Server**
(`http://localhost:8888`) desde `bnk-credit-service.yml` del `bnk-config-repo`.

- `spring.config.import: optional:configserver:http://localhost:8888`
- `spring.cloud.config.fail-fast: false`

Variables de entorno / overrides principales:

| Clave                         | Descripción                          |
|-------------------------------|--------------------------------------|
| `SPRING_DATA_MONGODB_URI`     | URI de Mongo (la provee config-server) |
| `SERVER_PORT`                 | Puerto (por defecto `8083`)          |

Si el Config Server no está corriendo, descomenta el fallback `spring.data.mongodb.uri`
en `application.yml`.

## TODOs Parte III (eventos Kafka)

- Al crear un crédito: emitir evento `CreditCreated`.
- Al quedar `remaining == 0`: emitir evento `CreditPaid`.
- Job programado que detecta vencidos (`dueDate < hoy && remaining > 0`): marcar
  `state = OVERDUE` y emitir `CreditOverdue` (lo consumen account-service /
  creditcard-service para bloquear nuevas adquisiciones).

## Notas

- No se usa `@Query` ni SQL dinámico (es Mongo): consultas derivadas
  (`countByClientIdAndType`, `findByClientId`) o `ReactiveMongoTemplate` + `Criteria`.
- DI por constructor vía Lombok `@RequiredArgsConstructor`.
- Checkstyle corre en la fase `verify` (Google Java Style); JaCoCo con umbrales
  LINE 0.7 / BRANCH 0.6 pero `haltOnFailure=false` (lo endurece `test-writer`).
