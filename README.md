# Mediador SIPAP con Apache Camel (QR EMVCo / SIP Paraguay)

Mediador de integración para el **Sistema de Pagos del Paraguay (SIPAP)** construido con
**Apache Camel** sobre **Spring Boot**. Recibe transferencias expresadas como códigos QR
en formato **TLV** (Tag-Length-Value, estándar EMVCo con datos del BCP), las interpreta,
las valida, las transforma a un **modelo canónico JSON** y las **enruta al banco destino**
(consumidor simulado) aplicando patrones de integración empresarial (EIP).

El proyecto no requiere broker: todos los canales son `direct:` (síncronos, en proceso).

---

## Requisitos

| Herramienta | Versión |
|---|---|
| JDK | 17 o superior (probado con JDK 22) |
| Maven | 3.9+ |
| Spring Boot | 3.5.10 (manejado por el BOM) |
| Apache Camel | 4.18.0 (manejado por los BOM) |

## Compilar y ejecutar

```bash
# Compilar
mvn -B clean package

# Ejecutar las pruebas (25 casos)
mvn -B test

# Ejecutar la aplicación (los productores timer emiten QRs periódicamente)
java -jar target/sipap-camel-qr-1.0.0.jar
```

La aplicación levanta en el puerto `8081` y los **productores simulados** empiezan a
inyectar QRs al mediador cada pocos segundos (ver `application.yml`). Para ejecutar sin
productores (por ejemplo, en pruebas), fijar `sipap.productores.habilitado=false`.

> En Windows, si Maven no está en el `PATH`, se puede descargar un binario portable y
> usar `$env:JAVA_HOME` y `$env:Path` antes de los comandos.

---

## Arquitectura del flujo

> **Diagrama editable (notación EIP para draw.io):** abrir [`diagrama-flujo-EIP.drawio`](diagrama-flujo-EIP.drawio)
> en [draw.io](https://app.diagrams.net). A continuación el mismo flujo en Mermaid:

```mermaid
flowchart LR
    subgraph PRODUCTORES [Productores simulados timer:]
        P1[timer productor-itau · 4 s]
        P2[timer productor-atlas · 5 s]
        P3[timer productor-familiar · 6 s]
        P4[timer productor-invalidos · 8 s]
    end

    subgraph MEDIADOR [Mediador SIPAP]
        IN[[direct:sipap-in<br/>Message Channel]]
        AUD[[direct:auditoria<br/>Wire Tap]]
        PAR[direct:parseo<br/>Message Translator]
        VAL[direct:validacion<br/>Message Filter]
        ENR{Content-Based Router}
        DL[[direct:rechazados<br/>Dead Letter Channel]]
        R[[direct:resultado<br/>JSON]]
    end

    P1 --> IN
    P2 --> IN
    P3 --> IN
    P4 --> IN

    IN -- copia --> AUD
    IN --> PAR
    PAR -- QrTlvException --> DL
    PAR --> VAL
    VAL -- inválido --> DL
    VAL --> ENR
    ENR -- 0015 --> C1[direct:itau]
    ENR -- 0007 --> C2[direct:atlas]
    ENR -- 0020 --> C3[direct:familiar]
    ENR -- sin consumidor --> DL

    C1 --> R
    C2 --> R
    C3 --> R
    DL --> R
```

### Canales (Message Channel)

Todos los canales son `direct:` (sin broker):

| Canal | Uso | Ruta |
|---|---|---|
| `direct:sipap-in` | Entrada de las cadenas QR | `EntradaSipapRoute` |
| `direct:auditoria` | Registro de auditoría (copia del mensaje) | `AuditoriaRoute` |
| `direct:parseo` | Interpretación TLV → modelo canónico | `ParseoRoute` |
| `direct:validacion` | Reglas de negocio | `ValidacionRoute` |
| `direct:enrutamiento` | Selección del banco destino | `EnrutamientoRoute` |
| `direct:itau` / `direct:atlas` / `direct:familiar` | Consumidores simulados | `ConsumidoresRoute` |
| `direct:rechazados` | Mensajes inválidos / sin destino | `RechazadosRoute` |
| `direct:resultado` | Formateo común del resultado JSON | `ResultadoRoute` |

---

## Patrones EIP implementados

| Patrón | Implementación | Referencia |
|---|---|---|
| Message Channel | Canales `direct:` desacoplados entre etapas | `route/EntradaSipapRoute.java` |
| Pipes and Filters | Cadena `sipap-in → parseo → validacion → enrutamiento` | `route/*.java` |
| Message Translator | `ParseoProcessor` (TLV → `Transferencia`) y `marshal().json` (modelo → JSON) | `processor/ParseoProcessor.java`, `route/ConsumidoresRoute.java`, `route/ResultadoRoute.java` |
| Content-Based Router | `choice()` por header `codigo_entidad` (0015/0007/0020, con fallback) | `route/EnrutamientoRoute.java` |
| Message Filter | `ValidacionProcessor` + `choice()`: solo válidos continúan | `route/ValidacionRoute.java` |
| Correlation Identifier | Propiedad `idTransaccion` (`TX000001`, `TX000002`, …) | `processor/GeneradorIdTransaccionProcessor.java` |
| Dead Letter Channel | `onException(QrTlvException)` → `direct:rechazados` | `route/ParseoRoute.java` |
| Wire Tap | `.wireTap("direct:auditoria")` sin alterar el flujo | `route/EntradaSipapRoute.java` |
| Canonical Data Model | `Transferencia` + `ResultadoTransferencia` con `@JsonProperty` snake_case | `domain/` |

Cada etapa trabaja con un formato conocido: los **productores** entregan la cadena TLV
original, el **parseo** produce el modelo canónico `Transferencia` y los **consumidores**
reciben únicamente el **JSON del modelo** (nunca el TLV). El resultado se emite en un
formato común (`estado` `PROCESADA`/`RECHAZADA` + `mensaje`).

---

## Reglas de validación

Reglas aplicadas en `ValidadorTransferencia` (Message Filter):

- `payload_format_indicator` debe ser `01`.
- `point_of_initiation_method` debe ser `11` (estático) o `12` (dinámico).
- Merchant Account Information con GUID `py.gov.bcp.sip`, **código de entidad
  reconocido por el BCP** y número de cuenta presente.
- `transaction_currency` debe ser `600` (PYG).
- En QR dinámico el monto (tag 54) es obligatorio, positivo y menor a `10.000.000`.
- `crc` debe ser `A1B2` (checksum didáctico; reemplaza el CRC real por simplicidad).

Códigos de entidad reconocidos (esquema BCP, `CatalogoBancos`): `0015` Itaú, `0017`
Continental, `0021` Sudameris, `0007` Atlas, `0014` GNB, `0024` ueno, `0020` Familiar,
`0900` Billeteras/EMPEs. Solo `0015`, `0007` y `0020` tienen consumidor simulado; los
demás códigos reconocidos pasan la validación pero se rechazan en el enrutamiento por no
existir consumidor (fallback `otherwise`).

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
| Longitud declarada incorrecta en tag 59 (`5999TIENDA ITAU`) | `qrLongitudIncorrecta()` |
| QR dinámico sin monto (tag 54 ausente) | `qrCampoObligatorioAusente()` |
| Monto igual al máximo (`10000000`) | `qrMontoMaximo()` |
| Checksum distinto de `A1B2` (`FFFF`) | `qrChecksumInvalido()` |
| Moneda distinta de PYG (`840` USD) | `qrMonedaIncorrecta()` |
| Código BCP reconocido sin consumidor (`0017` Continental) | `qrBancoReconocidoSinConsumidor()` |

Todos los QR se generan desde `qr/QrFactory.java`.

---

## Evidencia de ejecución

Al correr la aplicación (~60 s) el mediador procesa las transferencias en tiempo real.
Los productores simulan ITAU (cada 4 s), ATLAS (5 s), FAMILIAR (6 s) e INVÁLIDOS (8 s).
El log completo de la ejecución está en **`evidencia-ejecucion.log`** (UTF-8). Ejemplo real:

```
PRODUCTOR [ITAU] | TX000003 | QR generado: 00020101021232400014py.gov.bcp.sip01040015021012345678905204573153036005405150005802PY5911TIENDA ITAU6008ASUNCION6304A1B2
AUDITORÍA [Wire Tap] | idTransaccion=TX000003 | QR recibido: 00020101021232400014py.gov.bcp.sip01040015021012345678905204573153036005405150005802PY5911TIENDA ITAU6008ASUNCION6304A1B2
ROUTER [Content-Based Router] | TX000003 | destino: Banco Itaú Paraguay
CONSUMIDOR [ITAU (0015)] | TX000003 | modelo canónico recibido: Transferencia{idTransaccion='TX000003', ...}
CONSUMIDOR [ITAU (0015)] | TX000003 | JSON del modelo: {"id_transaccion":"TX000003","payload_format_indicator":"01",...}
RESULTADO | {"id_transaccion":"TX000003","estado":"PROCESADA","mensaje":"Transferencia procesada exitosamente"}
```

### Escenarios rechazados observados en tiempo real

| TX | Motivo de rechazo |
|---|---|
| TX000001 | Información de enrutamiento no reconocida: código 9999 |
| TX000009 | Longitud declarada (99) del tag 59 supera el contenido disponible en cadena QR |
| TX000014 | El monto es obligatorio en un QR dinámico (tag 54 ausente) |
| TX000019 | El monto supera el máximo permitido (10000000) |
| TX000027 | Checksum inválido: se esperaba A1B2 (recibido: FFFF) |

Los escenarios de **moneda incorrecta (840)** y **banco reconocido sin consumidor
(0017 Continental)** están cubiertos por las pruebas de integración
(`EnrutamientoIntegrationTest`), que además verifican el enrutamiento de los tres bancos
y el resultado `RECHAZADA`/`PROCESADA` en `ResultadoIntegrationTest`.

---

## Pruebas

Suite completa con **JUnit 5** (25 casos, todos exitosos):

```
Tests run: 25, Failures: 0, Errors: 0, Skipped: 0  →  BUILD SUCCESS
```

- `QrTlvParserTest` (9): parsing TLV (tags, longitudes, sub-tags del bloque 32, errores).
- `EnrutamientoIntegrationTest` (10): flujo completo por banco, rechazos por validación
  y por falta de consumidor. Usa `@MockEndpointsAndSkip` para los consumidores.
- `ResultadoIntegrationTest` (3): formato común del resultado.
- `SipapApplicationTest` (3): el contexto de Spring Boot levanta con las rutas.

---

## Estructura del proyecto

```
src/main/java/py/com/sipap
├── SipapApplication.java          # Bootstrap Spring Boot
├── domain/                        # Modelo canónico (Transferencia, ResultadoTransferencia, MerchantAccountInformation)
├── parser/                        # QrTlvParser (TLV → Transferencia) y QrTlvException
├── qr/                            # QrFactory: generador de QR válidos e inválidos
├── validation/                    # ValidadorTransferencia y CatalogoBancos
├── processor/                     # Procesadores Camel de cada etapa
└── route/                         # RouteBuilder: canales y patrones EIP
src/main/resources/application.yml # Configuración (puerto 8081, flag de productores)
src/test/java/py/com/sipap/        # Parser, integración y contexto
diagrama-flujo-EIP.drawio          # Diagrama del flujo en notación EIP (draw.io)
evidencia-ejecucion.log            # Log UTF-8 de una ejecución real del mediador
```
