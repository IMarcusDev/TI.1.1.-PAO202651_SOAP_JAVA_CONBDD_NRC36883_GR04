# Contrato SOAP que consume el cliente móvil

El cliente móvil implementa las operaciones del ERS (RNF-001) y del ECUD. Este documento fija los nombres de los parámetros y de los campos de respuesta que lee el cliente, para que el servidor los publique igual.

- Namespace: `http://ws.monster.edu.ec/` (el que genera JAX-WS para el paquete `ec.edu.monster.ws`).
- URL base: `http://<IP>:8080/WS_EUREKABANK_JAVA_SOAP/`, que se configura en `gradle.properties` (`servidor=...`).
- Estilo: document/literal wrapped, como lo publica Metro por defecto. Los parámetros van sin namespace.
- Todas las respuestas llevan `estado` (`OK` o `ERROR`) y `mensaje`. El cliente lee los campos por su nombre local, sin importar en qué orden o nivel de anidamiento lleguen.

## LoginWebService

| Operación | Parámetros (`@WebParam`) | Campos de respuesta si `estado = OK` |
|---|---|---|
| `loginEmpleado` | `usuario`, `clave` | `token`, `perfil` (`EMPLEADO`), `nombre` |
| `loginCliente` | `cuenta`, `clave` | `token`, `perfil` (`CLIENTE`), `nombre` (titular) |
| `logout` | `token` | — |

## MovimientoWebService

| Operación | Parámetros (`@WebParam`) | Campos de respuesta si `estado = OK` |
|---|---|---|
| `consultarMovimientos` | `token`, `cuenta` | Cuenta: `numeroCuenta`, `titular`, `moneda`, `saldo`, `estadoCuenta`. Movimientos: una lista de elementos con `numeroMovimiento`, `fecha`, `tipoMovimiento`, `accion` (`INGRESO`/`SALIDA`), `importe`, `cuentaReferencia` |
| `registrarDeposito` | `token`, `cuenta`, `importe` | `numeroMovimiento`, `nuevoSaldo` |
| `registrarRetiro` | `token`, `cuenta`, `importe`, `clave` | `numeroMovimiento`, `nuevoSaldo` |
| `registrarTransferencia` | `token`, `cuentaOrigen`, `cuentaDestino`, `importe`, `clave` | `numeroMovimiento`, `nuevoSaldo` (de la cuenta de origen) |

Notas para el servidor:

- `importe` llega como texto decimal con punto y dos decimales (`120.50`). Conviene recibirlo como `BigDecimal`.
- Cuando opera el cliente, `cuenta`/`cuentaOrigen` es la cuenta de su sesión y `clave` llega vacía (ECUD3 paso 6).
- El estado de la cuenta se llama `estadoCuenta`, no `estado`, para no confundirlo con el estado de la respuesta.
- `fecha` puede enviarse como `xs:dateTime` (`2026-10-31T16:40:00`) o ya formateada (`31/10/2026 16:40`); el cliente acepta los dos formatos.
- La lista de movimientos puede ir como elementos `<movimientos>` repetidos (lo que genera JAXB para un `List<MovimientoDTO> movimientos`) o envuelta en un contenedor.
- Si el token no es válido, el `mensaje` debe contener la palabra "Token" (ECUD4: "Token inválido o sesión expirada"). Así el cliente lo reconoce, borra la sesión y vuelve al inicio de sesión.
- Para un error de negocio, el cliente muestra el `mensaje` tal como llega ("Saldo insuficiente", "Clave de cuenta incorrecta", etc.). Si el mensaje contiene "clave", el cliente borra el campo de clave.

## Ejemplo de respuesta de `consultarMovimientos`

```xml
<S:Envelope xmlns:S="http://schemas.xmlsoap.org/soap/envelope/">
  <S:Body>
    <ns2:consultarMovimientosResponse xmlns:ns2="http://ws.monster.edu.ec/">
      <return>
        <estado>OK</estado>
        <mensaje>Consulta de movimientos exitosa</mensaje>
        <cuenta>
          <numeroCuenta>00100001</numeroCuenta>
          <titular>Ana Pérez</titular>
          <moneda>USD</moneda>
          <saldo>379.50</saldo>
          <estadoCuenta>ACTIVO</estadoCuenta>
        </cuenta>
        <movimientos>
          <numeroMovimiento>1</numeroMovimiento>
          <fecha>2026-10-30T09:15:00</fecha>
          <tipoMovimiento>Depósito</tipoMovimiento>
          <accion>INGRESO</accion>
          <importe>500.00</importe>
          <cuentaReferencia></cuentaReferencia>
        </movimientos>
      </return>
    </ns2:consultarMovimientosResponse>
  </S:Body>
</S:Envelope>
```

Las pruebas de `src/main/java/ec/edu/monster/pruebas/repositorios` usan estas mismas respuestas y comprueban los sobres SOAP que envía el cliente.

<!-- revisado y aprobado por Marcos Escobar -->
## Operaciones del mashup (Fase 2)

Agencias (ECUD7), conversión de moneda (ECUD10 y ECUD11), transferencia con conversión (ECUD3, alterno 11) y pagos con QR. Las cuatro implementaciones del servidor (TG.1.1 a TG.1.4) publican los mismos nombres de operación, parámetros, campos y mensajes.

- Servicios nuevos: `AgenciaWebService`, `ConversionWebService` y `PagoQrWebService` (`.../<Servicio>?wsdl`), con el mismo namespace `http://ws.monster.edu.ec/`. `cotizarTransferencia` está en `MovimientoWebService` (Fase 6).
- `importe`, `latitud` y `longitud` se reciben como `BigDecimal`.

| Operación | Parámetros | Campos de respuesta si `estado = OK` |
|---|---|---|
| `AgenciaWebService.listarAgenciasActivas` | — (sin token) | `agencias`: lista de { `codigo`, `nombre`, `direccion`, `ciudad`, `provincia`, `telefono`, `correo`, `horario`, `servicios`, `latitud`, `longitud` }. Solo agencias `ACTIVA` con coordenadas válidas |
| `ConversionWebService.listarMonedas` | — (sin token) | `monedas`: lista de { `codigo`, `nombre` }: `USD`, `EUR`, `GBP`, `JPY`, `CAD`, `MXN`, `BRL`, `CHF`, `CNY`, `RUB` |
| `ConversionWebService.convertirMonto` | `token`, `cuenta`, `importe`, `monedaDestino` | `importe`, `monedaOrigen` (la de la cuenta), `monedaDestino` (distinta de la de la cuenta), `tasa`, `importeConvertido`, `fechaTasa` (`AAAA-MM-DD`), `saldoRestante`, `proveedor` (`Frankfurter`). Solo calcula, no registra nada |
| `MovimientoWebService.cotizarTransferencia` | `token`, `cuentaOrigen`, `cuentaDestino`, `importe` | `conversion` (`true`/`false`), `importe`, `monedaOrigen`, `monedaDestino`, `importeConvertido` y, con conversión, `tasa`, `fechaTasa`, `proveedor`. «Cotización realizada correctamente». No registra nada |
| `PagoQrWebService.consultarQr` | `token`, `contenidoQr` | `comercio`: { `nombre`, `ruc`, `direccion`, `contenidoQr` } |
| `PagoQrWebService.pagarQr` | `token`, `contenidoQr`, `importe`, `claveIdempotencia` | `pago`: { `referencia`, `fecha`, `comercio`, `ruc`, `cuentaOrigen`, `importe`, `moneda`, `estadoPago`, `numeroMovimiento`, `nuevoSaldo` } |
| `PagoQrWebService.consultarPago` | `token`, `referencia` | `pago` (los mismos campos) |
| `PagoQrWebService.historialPagos` | `token`, `cuenta` | `pagos`: lista de `pago`, del más reciente al más antiguo (máximo 100) |

Notas:

- La tasa la obtiene el servidor de Frankfurter (`GET https://api.frankfurter.dev/v2/rate/<origen>/<destino>`, 5 s, caché de 60 minutos por par). Nunca se usa una tasa vencida: sin tasa responde «No fue posible obtener el tipo de cambio, intente más tarde». Una moneda fuera de la lista da «Moneda no admitida» y un importe mayor que el saldo, «El importe supera el saldo disponible».
- `convertirMonto` y `cotizarTransferencia` siguen las reglas de perfil de siempre: el cliente solo usa la cuenta de su sesión. `cotizarTransferencia` no pide `clave`; en `registrarTransferencia` el cliente no envía `clave` y el empleado envía la clave de la cuenta de origen.
- En `consultarMovimientos`, una transferencia con conversión trae además `monedaOrigen`, `importeOrigen`, `monedaDestino`, `importeConvertido`, `tasa` y `fechaTasa` (ECUD2, alterno 7); `importe` va en la moneda de la cuenta consultada. Un pago con QR llega con `tipoMovimiento` «Pago QR» y su anulación con «Anulación pago QR»; en los dos, `cuentaReferencia` es el nombre del establecimiento.
- El contenido del QR es `EUREKABANK|PAY|<UUID>`. `pagarQr` es solo para el cliente y paga desde la cuenta de su sesión. `claveIdempotencia` es obligatoria (máximo 64 caracteres): repetir la misma clave devuelve el mismo pago con el mensaje «El pago ya fue registrado anteriormente», sin debitar otra vez.
- Mensajes de éxito: «Consulta de agencias exitosa», «Consulta de monedas exitosa», «Conversión realizada correctamente», «Transferencia registrada correctamente», «Código QR válido», «Pago realizado correctamente», «Consulta de pago exitosa», «Consulta de pagos exitosa». Errores del QR: «El código QR no existe», «El código QR no se encuentra activo», «El código QR ha expirado», «El establecimiento no se encuentra activo».
- Solo para el cliente web (perfil empleado), no los usa el móvil: `Agencia` `registrarAgencia`, `listarAgencias`, `cambiarEstadoAgencia` (ECUD9); `PagoQr` `registrarEstablecimiento`, `listarEstablecimientos` (ECUD12) y `anularPago` (ECUD15).

## Cuentas multimoneda (Fase 6)

<!-- revisado y aprobado por Marcos Escobar -->
Desde el mantenimiento multimoneda cada cuenta está en USD, EUR, JPY o RUB (`moneda` de `consultarMovimientos`). Se quitó `registrarTransferenciaConversion`: la conversión la decide el servidor según las monedas de las dos cuentas.

| Operación | Parámetros | Cambios en la respuesta |
|---|---|---|
| `MovimientoWebService.registrarTransferencia` | los de siempre | `conversion` (`true`/`false`) siempre; con conversión también `monedaOrigen`, `monedaDestino`, `importeConvertido`, `tasa`, `fechaTasa`. `nuevoSaldo` va en la moneda de origen |
| `MovimientoWebService.cotizarTransferencia` | `token`, `cuentaOrigen`, `cuentaDestino`, `importe` | ver la tabla de arriba. Con la misma moneda, `conversion` es `false` e `importeConvertido` es el mismo `importe` |
| `ConversionWebService.convertirMonto` | los de siempre | `monedaOrigen` es la moneda de la cuenta |

- Entre monedas distintas se debita `importe` en la moneda de origen y se acredita `importeConvertido` en la de destino, redondeado a sus decimales (JPY sin decimales, las demás con dos). La fila de `CONVERSIONES` se guarda en la misma transacción. Sin tasa no se registra nada.
- Orden de validación (RQF-005): importe → cuenta existe y está activa → JPY sin decimales («El importe en JPY no admite decimales») → clave (empleado) → saldo → cuenta destino. Si el equivalente redondea a cero se responde «El importe debe ser mayor que cero y tener como máximo dos decimales».
- `convertirMonto` con la moneda de la cuenta: «La moneda destino debe ser distinta de la moneda de la cuenta».
- Pagos con QR solo en USD: `pagarQr` desde otra moneda responde «El pago con QR solo está disponible para cuentas en USD» y `registrarEstablecimiento` con una cuenta receptora en otra moneda, «La cuenta receptora debe estar en USD».
- Las operaciones heredadas (`deposito`, `retiro`, `transferencia`) siguen las mismas reglas: una transferencia heredada entre monedas distintas también convierte.

## Servicios externos que usa el móvil (Fase 4)

<!-- revisado y aprobado por Marcos Escobar -->
Los llama el teléfono directamente, nunca el servidor; la ubicación del usuario no sale del teléfono hacia EurekaBank.

- Teselas del mapa: `https://tile.openstreetmap.org/{z}/{x}/{y}.png` (osmdroid en Android, Mapsui en MAUI) con el User-Agent `EurekaBank-Movil/1.0 (ESPE NRC36883)` y la atribución «© OpenStreetMap contributors».
- Rutas (ECUD8): `GET https://router.project-osrm.org/route/v1/driving/{lonOrigen},{latOrigen};{lonAgencia},{latAgencia}?alternatives=3&overview=full&steps=true&geometries=geojson`, 10 s, hasta 3 rutas; sin ruta → «No se encontró una ruta hacia la agencia», cualquier otro fallo → «No fue posible calcular la ruta, intente más tarde».
- La tasa de cambio nunca se pide desde el móvil: la calcula el servidor (`convertirMonto`, `cotizarTransferencia`, `registrarTransferencia`).
