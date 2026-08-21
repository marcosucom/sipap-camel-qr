# Mediador SIPAP con Apache Camel (QR EMVCo / SIP Paraguay)

Mediador de integración para el **Sistema de Pagos del Paraguay (SIPAP)** construido con
**Apache Camel** sobre **Spring Boot**. Recibe transferencias expresadas como códigos QR
en formato **TLV** (Tag-Length-Value, estándar EMVCo con datos del BCP), las interpreta,
las valida, las transforma a un **modelo canónico JSON** y las **enruta al banco destino**
consumiendo desde colas de **Apache ActiveMQ Artemis** e invocando bancos simulados
vía REST (WireMock). Aplica patrones de integración empresarial (EIP).

---

## Requisitos

| Herramienta | Versión |
|---|---|
| JDK | 17 o superior (probado con JDK 22) |
| Maven | 3.9+ |
| Spring Boot | 3.5.10 |
| Apache Camel | 4.18.0 |
| Apache ActiveMQ Artemis | 6.x (Docker) |
| Docker Desktop | 29.x+ (con Compose v2) |

## Compilar y ejecutar

```bash
# Levantar Artemis en Docker
docker compose up -d

# Compilar y ejecutar pruebas (43 casos)
mvn -B clean test

# Ejecutar la aplicación
java -jar target/sipap-camel-qr-1.0.0.jar

# Verificar colas en la consola Artemis (admin/admin)
# http://localhost:8161
```

La aplicación levanta en el puerto `8081` y expone el endpoint REST:
```
POST /api/v1/transferencias
Content-Type: application/json

{
  "id_transaccion": "TX000001",
  "fecha_transaccion": "2026-08-21",
  "qr": "00020101021232400014py.gov.bcp.sip01040015021012345678905204573153036005405150005802PY5911TIENDA ITAU6008ASUNCION6304A1B2",
  "monto": "15000"
}
```

---

## Arquitectura del flujo (Tarea 2)

```mermaid
flowchart LR
    subgraph CLIENTE [Cliente REST]
        C[POST /api/v1/transferencias]
    end

    subgraph MEDIADOR [Mediador SIPAP]
        R1[rest-api-entrada<br/>Message Channel REST]
        VP[ValidarRequestProcessor<br/>Validación de campos]
        PP[ParseoProcessor<br/>Message Translator]
        VP2[ValidacionProcessor<br/>Message Filter]
        CM[ControlMontoProcessor<br/>Message Filter ≤10M]
        ID[IdempotenciaProcessor<br/>Idempotent Receiver]
        AS[AuditoriaStoreProcessor<br/>Message Store]
        ENR{Content-Based Router}
    end

    subgraph ARTEMIS [Apache ActiveMQ Artemis]
        Q1[sipap.banco.itau]
        Q2[sipap.banco.atlas]
        Q3[sipap.banco.familiar]
        QA[sipap.auditoria]
    end

    subgraph BANCOS [Bancos simulados - WireMock]
        BM[POST /api/v1/pago<br/>Request-Reply]
    end

    C --> R1 --> VP --> PP --> VP2
    VP2 -- válido --> CM
    CM -- ≤10M --> ID
    ID -- no duplicado --> AS
    AS --> ENR
    ENR -- 0015 --> Q1
    ENR -- 0007 --> Q2
    ENR -- 0020 --> Q3
    ENR -. wireTap .-> QA
    Q1 --> BM
    Q2 --> BM
    Q3 --> BM
```

### Canales (Message Channel)

| Canal | Tipo | Uso | Habilitado por |
|---|---|---|---|
| `POST /api/v1/transferencias` | REST (HTTP) | Entrada de transferencias JSON | Siempre |
| `direct:procesar-transferencia` | direct | Pipeline REST → validación → pipeline | Siempre |
| `direct:pipeline-principal` | direct | Pipeline principal de procesamiento | Siempre |
| `direct:publicar-artemis` | direct | Publicación a colas JMS | `sipap.broker.habilitado=true` |
| `jms:queue:sipap.banco.itau` | JMS | Cola destino ITAU | `sipap.broker.habilitado=true` |
| `jms:queue:sipap.banco.atlas` | JMS | Cola destino Atlas | `sipap.broker.habilitado=true` |
| `jms:queue:sipap.banco.familiar` | JMS | Cola destino Familiar | `sipap.broker.habilitado=true` |
| `jms:queue:sipap.auditoria` | JMS | Cola de auditoría (Wire Tap) | `sipap.broker.habilitado=true` |

---

## Patrones EIP implementados

| Patrón | Implementación | Clase |
|---|---|---|
| **Message Channel** | Endpoint REST POST + canales `direct:` + colas JMS | `RestApiRoute`, `EntradaRestRoute`, `ArtemisRoute` |
| **Message Translator** | `ParseoProcessor` (TLV → `Transferencia`) + `marshal().json` | `ParseoProcessor`, `ConsumidoresArtemisRoute` |
| **Content-Based Router** | `choice()` por `codigo_entidad` (0015/0007/0020) | `ConsumidoresRoute`, `ConsumidoresArtemisRoute` |
| **Message Filter** | `ValidacionProcessor` + `ControlMontoProcessor` (≤10M) | `ValidacionProcessor`, `ControlMontoProcessor` |
| **Correlation Identifier** | `idTransaccion` como correlación en todo el flujo | `ValidarRequestProcessor`, `Transferencia.idTransaccion` |
| **Dead Letter Channel** | `onException(QrTlvException)` → mensajes inválidos | `EntradaRestRoute`, `ParseoRoute` |
| **Wire Tap** | `.wireTap("jms:queue:sipap.auditoria")` copia sin bloquear | `ArtemisRoute` |
| **Idempotent Receiver** | `ConcurrentHashMap` con TTL 60 min para `id_transaccion` | `IdempotenciaProcessor` |
| **Request-Reply** | Camel HTTP → WireMock (`POST /api/v1/pago`) | `ConsumidoresArtemisRoute`, `BancoMockResponseProcessor` |
| **Message Store** | `ConcurrentHashMap` con trazabilidad por `id_transaccion` | `AuditoriaStoreProcessor`, `MessageStore` |
| **Canonical Data Model** | `Transferencia` + `ResultadoTransferencia` con `@JsonProperty` snake_case | `domain/` |

---

## Estados de la transferencia

| Estado | Significado |
|---|---|
| `ACEPTADA_PARA_PROCESAMIENTO` | Request válido, publicado en Artemis (HTTP 202) |
| `RECHAZADA` | Request inválido o regla de negocio fallida (HTTP 422) |
| `DUPLICADA` | `id_transaccion` ya procesado (HTTP 409) |
| `PROCESADA` | Banco mock respondió APROBADO |
| `RECHAZADA_BANCO` | Banco mock respondió RECHAZADO |
| `RECHAZADA_FECHA` | Fecha de transacción no coincide con fecha actual |
| `ERROR_BANCO` | Error HTTP del banco mock (5xx) |
| `ERROR` | Error interno no controlado (HTTP 500) |

---

## Reglas de validación

Reglas aplicadas en `ValidadorTransferencia` (Message Filter):

- `payload_format_indicator` debe ser `01`.
- `point_of_initiation_method` debe ser `11` (estático) o `12` (dinámico).
- Merchant Account Information con GUID `py.gov.bcp.sip`, código de entidad reconocido por el BCP y número de cuenta presente.
- `transaction_currency` debe ser `600` (PYG).
- En QR dinámico el monto (tag 54) es obligatorio, positivo y menor a `10.000.000`.
- `crc` debe ser `A1B2` (checksum didáctico).

### Control de monto (Message Filter)

- Transferencias con monto **mayor a Gs. 10.000.000** se rechazan antes de llegar al broker.
- Control implementado en `ControlMontoProcessor` con constante `LIMITE_MONTO = 10_000_000L`.

### Idempotencia (Idempotent Receiver)

- `ConcurrentHashMap` con TTL configurable (60 min por defecto).
- Si `id_transaccion` ya fue procesado, se responde `DUPLICADA` (HTTP 409).
- Limitación: store local a la JVM; en producción se requeriría Redis o DB distribuida.

### Validación de fecha

- Se compara `fecha_transaccion` del request con la fecha actual en zona horaria `America/Asuncion`.
- Si no coincide, la transferencia se rechaza con estado `RECHAZADA_FECHA` en el consumidor bancario.

---

## Docker Compose (Apache ActiveMQ Artemis)

```yaml
services:
  artemis:
    image: apache/activemq-classic:6.1.5
    container_name: sipap-artemis
    ports:
      - "61616:61616"   # Core/AMQ
      - "8161:8161"     # Consola web (admin/admin)
      - "5672:5672"     # AMQP
      - "61613:61613"   # STOMP
    volumes:
      - ./docker/artemis/etc-override:/etc/activemq
    environment:
      - ACTIVEMQ_ADMIN_LOGIN=admin
      - ACTIVEMQ_ADMIN_PASSWORD=admin
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8161"]
      interval: 10s
      retries: 5
```

### Colas predefinidas

| Cola | Uso |
|---|---|
| `sipap.entrada` | Cola principal de entrada |
| `sipap.banco.itau` | Cola destino ITAU (0015) |
| `sipap.banco.atlas` | Cola destino Atlas (0007) |
| `sipap.banco.familiar` | Cola destino Familiar (0020) |
| `sipap.auditoria` | Cola de auditoría (Wire Tap) |
| `sipap.resultado` | Cola de resultados |

---

## WireMock (Banco simulado)

El banco mock se ejecuta en el puerto `9999` y simula:

| Condición | Respuesta |
|---|---|
| Cuenta normal | `{"estado":"APROBADO","codigo_respuesta":"00"}` (HTTP 200) |
| Cuenta que inicia con `99` | `{"estado":"RECHAZADO","codigo_respuesta":"51"}` (HTTP 200) |
| Cuenta que inicia con `88` | `{"estado":"ERROR","codigo_respuesta":"99"}` (HTTP 500) |

---

## QR de ejemplo (TLV EMVCo / SIP Paraguay)

El payload es una concatenación de campos `TAG(2) LONGITUD(2) VALOR`.

### Válidos

| Escenario | Código |
|---|---|
| ITAU dinámico, G. 15.000 | `00020101021232400014py.gov.bcp.sip01040015021012345678905204573153036005405150005802PY5911TIENDA ITAU6008ASUNCION6304A1B2` |
| ATLAS estático, sin monto | `00020101021132400014py.gov.bcp.sip01040007021009876543215204573153036005802PY5913ALMACEN ATLAS6008ASUNCION6304A1B2` |
| FAMILIAR dinámico, G. 250.000 | `00020101021232400014py.gov.bcp.sip010400200210556677889952045731530360054062500005802PY5914SUPER FAMILIAR6008ASUNCION6304A1B2` |

### Inválidos (escenarios de rechazo)

| Escenario | Origen |
|---|---|
| Código de banco desconocido (`9999`) | `qrBancoDesconocido()` |
| Longitud declarada incorrecta en tag 59 | `qrLongitudIncorrecta()` |
| QR dinámico sin monto (tag 54 ausente) | `qrCampoObligatorioAusente()` |
| Monto igual al máximo (`10000000`) | `qrMontoMaximo()` |
| Checksum distinto de `A1B2` (`FFFF`) | `qrChecksumInvalido()` |
| Moneda distinta de PYG (`840` USD) | `qrMonedaIncorrecta()` |

Todos los QR se generan desde `qr/QrFactory.java`.

---

## Pruebas

Suite completa con **JUnit 5** (43 casos, todos exitosos):

```
Tests run: 43, Failures: 0, Errors: 0, Skipped: 0  →  BUILD SUCCESS
```

### Tarea 1 (25 tests)

- `QrTlvParserTest` (9): parsing TLV.
- `EnrutamientoIntegrationTest` (10): flujo completo por banco, rechazos.
- `ResultadoIntegrationTest` (3): formato común del resultado.
- `SipapApplicationTest` (3): contexto Spring Boot.

### Tarea 2 (18 tests)

- `Tarea2IntegrationTest` (18):
  - **Escenario 1**: POST válida monto ≤10M → `ACEPTADA_PARA_PROCESAMIENTO`
  - **Escenario 2**: POST monto >10M → `RECHAZADA`
  - **Escenario 3**: Fecha actual → `fechaValida=true`
  - **Escenario 4**: Fecha incorrecta → `RECHAZADA_FECHA`
  - **Escenario 5**: Mock APROBADO → `PROCESADA`
  - **Escenario 6**: Mock RECHAZADO → `RECHAZADA_BANCO`; Error 500 → `ERROR_BANCO`
  - **Escenario 7**: `id_transaccion` duplicado → `DUPLICADA`
  - **Escenario 8**: Verificación en Message Store
  - **Escenario 9**: Banco desconocido → `RECHAZADA`; Checksum inválido → `RECHAZADA`; Moneda incorrecta → `RECHAZADA`
  - **Escenarios 10-12**: Unit tests de procesadores y WireMock stubs

---

## Estructura del proyecto

```
src/main/java/py/com/sipap
├── SipapApplication.java              # Bootstrap Spring Boot
├── config/SipapConfig.java            # Beans condicionales (JMS, WireMock, procesadores)
├── dto/TransferenciaRequest.java      # DTO de entrada REST
├── domain/                            # Modelo canónico (Transferencia, ResultadoTransferencia, MAI)
├── mock/BancoMockStubs.java           # WireMock: banco simulado
├── parser/                            # QrTlvParser (TLV → Transferencia)
├── processor/                         # Procesadores Camel (Parseo, Validación, Monto, Idempotencia, etc.)
├── qr/QrFactory.java                 # Generador de QR válidos e inválidos
├── route/                             # RouteBuilder: REST API, pipeline, Artemis, consumidores
├── store/MessageStore.java           # Message Store (ConcurrentHashMap)
└── validation/                        # ValidadorTransferencia y CatalogoBancos

src/main/resources/
├── application.yml                    # Configuración principal (Artemis, mock, idempotencia)

docker/
├── artemis/etc-override/broker.xml    # Colas predefinidas de Artemis
docker-compose.yml                     # Servicio Artemis

src/test/java/py/com/sipap/
├── integration/Tarea2IntegrationTest.java    # 18 tests Tarea 2
├── integration/EnrutamientoIntegrationTest.java  # 10 tests Tarea 1
├── integration/ResultadoIntegrationTest.java     # 3 tests Tarea 1
├── parser/QrTlvParserTest.java                # 9 tests
└── SipapApplicationTest.java                  # 3 tests

src/test/resources/
└── application.yml                    # Configuración de tests (broker/mock deshabilitados)
```

---

## Configuración

### application.yml (producción)

```yaml
sipap:
  productores:
    habilitado: true        # Productores timer (demo)
  broker:
    habilitado: true        # Conexión Artemis real
    cola-entrada: sipap.entrada
    cola-itau: sipap.banco.itau
    cola-atlas: sipap.banco.atlas
    cola-familiar: sipap.banco.familiar
    cola-auditoria: sipap.auditoria
  mock:
    habilitado: true        # WireMock habilitado
    banco-url: http://localhost:9999
  idempotencia:
    ttl-minutes: 60
```

### application.yml (tests)

```yaml
sipap:
  productores:
    habilitado: false
  broker:
    habilitado: false        # NoOpArtemisRoute activo
  mock:
    habilitado: false        # WireMock no arranca vía Spring
```
