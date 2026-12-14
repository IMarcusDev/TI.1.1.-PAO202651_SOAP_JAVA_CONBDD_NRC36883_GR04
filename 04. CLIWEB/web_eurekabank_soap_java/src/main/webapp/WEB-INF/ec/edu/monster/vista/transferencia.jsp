<%@ page contentType="text/html" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%--
  Transfer view. Rendered by TransferenciaController (GET/POST /transferencia).
  Request attribute "vista" selects the state:
    formulario   -> form; optional errores (field -> message), error (server message),
                    origen, destino, importe (values typed by the user)
    confirmacion -> confirmation; origen, destino, importe (hidden), importeFormateado
    comprobante  -> receipt; comprobante (map: operacion, origen, destino, importe,
                    idMovimiento, fecha, mensaje)
  revisado y aprobado por Marcos Escobar: the confirmation shows the quote of the server
  (cotizacion: with conversion, "Recibirá 17.25 EUR (tasa 0.8625 al 11/12/2026)") and keeps
  monedaOrigen hidden; the Empleado types the key of the source account there (errores.clave);
  the receipt adds nuevoSaldo and, with conversion, acreditado + tasa. monedaCuenta (currency of
  the Cliente session) labels the amount. There is no "Moneda de recepción": the destination
  account defines it.
  Every dynamic value is escaped (c:out / fn:escapeXml).
  Design: Figma "EurekaBank - Plantillas UI", frames "Web · Transferencia (Empleado)",
  "Web · Confirmación" and "Web · Comprobante".
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="activeNav" value="transferencia"/>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Transferencia | EurekaBank</title>
    <link rel="stylesheet" href="${ctx}/css/eurekabank.css">
    <link rel="stylesheet" href="${ctx}/css/menu.css">
    <link rel="stylesheet" href="${ctx}/css/operacion.css">
</head>
<body>
<%@ include file="partials/header.jspf" %>

<div class="app-body">
    <%@ include file="partials/sidebar.jspf" %>

    <main class="content">
        <div class="content__title">
            <h1 class="text-heading-xl">Transferencia</h1>
            <p class="text-body">Mover fondos entre dos cuentas</p>
        </div>

        <c:choose>
            <%-- ===== Receipt (after Post/Redirect/Get) ===== --%>
            <c:when test="${vista eq 'comprobante'}">
                <section class="op-card" aria-labelledby="comprobante-title">
                    <p class="alert alert--success" role="status"><c:out value="${comprobante.mensaje}"/></p>
                    <h2 id="comprobante-title" class="receipt__title">Comprobante</h2>
                    <dl class="receipt">
                        <div class="receipt__row"><dt>Operación</dt><dd><c:out value="${comprobante.operacion}"/></dd></div>
                        <div class="receipt__row"><dt>Cuenta de origen</dt><dd><c:out value="${comprobante.origen}"/></dd></div>
                        <div class="receipt__row"><dt>Cuenta de destino</dt><dd><c:out value="${comprobante.destino}"/></dd></div>
                        <c:choose>
                            <c:when test="${not empty comprobante.acreditado}">
                                <div class="receipt__row"><dt>Importe debitado</dt><dd><c:out value="${comprobante.importe}"/></dd></div>
                                <div class="receipt__row"><dt>Importe acreditado</dt><dd><c:out value="${comprobante.acreditado}"/></dd></div>
                                <div class="receipt__row"><dt>Tasa</dt><dd><c:out value="${comprobante.tasa}"/></dd></div>
                            </c:when>
                            <c:otherwise>
                                <div class="receipt__row"><dt>Importe</dt><dd><c:out value="${comprobante.importe}"/></dd></div>
                            </c:otherwise>
                        </c:choose>
                        <div class="receipt__row"><dt>N.º de movimiento</dt><dd><c:out value="${comprobante.idMovimiento}"/></dd></div>
                        <c:if test="${not empty comprobante.nuevoSaldo}">
                            <div class="receipt__row"><dt>Nuevo saldo</dt><dd><c:out value="${comprobante.nuevoSaldo}"/></dd></div>
                        </c:if>
                        <div class="receipt__row"><dt>Fecha</dt><dd><c:out value="${comprobante.fecha}"/></dd></div>
                    </dl>
                    <div class="processed">
                        <span class="processed__caption">Procesado por:</span>
                        <span class="badge" title="Servicio consumido: SOAP / Java">
                            <span class="badge__label">Servicio</span>
                            <span class="badge__protocol--soap">SOAP</span>
                            <span class="badge__platform--java">Java</span>
                        </span>
                    </div>
                    <div class="op-actions">
                        <a class="btn btn--secondary" href="${ctx}/transferencia">Nueva operación</a>
                        <a class="btn btn--primary" href="${ctx}/menu">Volver al menú</a>
                    </div>
                </section>
            </c:when>

            <%-- ===== Confirmation (no JavaScript: a dialog-like card) ===== --%>
            <c:when test="${vista eq 'confirmacion'}">
                <section class="op-dialog" aria-labelledby="confirmar-title">
                    <h2 id="confirmar-title" class="op-dialog__title">Confirmar transferencia</h2>
                    <p class="op-dialog__text">
                        ¿Transferir <strong><c:out value="${importeFormateado}"/></strong>
                        de la cuenta <strong><c:out value="${origen}"/></strong>
                        a la cuenta <strong><c:out value="${destino}"/></strong>?
                        <c:if test="${cotizacion.conversion}">
                            Recibirá <strong><c:out value="${cotizacion.importeConvertidoFormateado}"/></strong>
                            (tasa <c:out value="${cotizacion.tasaFormateada}"/> al <c:out value="${cotizacion.fechaTasaFormateada}"/>).
                        </c:if>
                    </p>
                    <c:if test="${cotizacion.conversion}">
                        <p class="conversion-note">
                            Se debita en <c:out value="${cotizacion.monedaOrigen}"/> y la cuenta de destino recibe
                            <c:out value="${cotizacion.monedaDestino}"/>. Si la tasa cambia antes de confirmar,
                            el comprobante muestra la que se aplicó.
                        </p>
                    </c:if>
                    <%-- Hidden values are validated again by the controller --%>
                    <form class="op-form" method="post" action="${ctx}/transferencia">
                        <%@ include file="partials/csrf.jspf" %>
                        <input type="hidden" name="origen" value="${fn:escapeXml(origen)}">
                        <input type="hidden" name="destino" value="${fn:escapeXml(destino)}">
                        <input type="hidden" name="importe" value="${fn:escapeXml(importe)}">
                        <input type="hidden" name="monedaOrigen" value="${fn:escapeXml(monedaOrigen)}">
                        <c:if test="${sessionScope.tipoUsuario eq 'Empleado'}">
                            <div class="field">
                                <label class="field__label" for="clave">Clave de la cuenta de origen</label>
                                <input class="field__input${not empty errores.clave ? ' field__input--error' : ''}"
                                       type="password" id="clave" name="clave" inputmode="numeric" maxlength="30"
                                       autocomplete="off" required
                                       <c:if test="${not empty errores.clave}">aria-invalid="true" aria-describedby="clave-error"</c:if>>
                                <c:if test="${not empty errores.clave}">
                                    <span id="clave-error" class="field__message field__message--error"><c:out value="${errores.clave}"/></span>
                                </c:if>
                            </div>
                        </c:if>
                        <div class="op-actions">
                            <button class="btn btn--secondary" type="submit" name="paso" value="editar">Volver</button>
                            <button class="btn btn--primary" type="submit" name="paso" value="confirmar">Confirmar</button>
                        </div>
                    </form>
                </section>
            </c:when>

            <%-- ===== Form ===== --%>
            <c:otherwise>
                <form class="op-card" method="post" action="${ctx}/transferencia">
                    <%@ include file="partials/csrf.jspf" %>
                    <c:if test="${not empty error}">
                        <p class="alert alert--error" role="alert"><c:out value="${error}"/></p>
                    </c:if>

                    <div class="field">
                        <label class="field__label" for="origen">Cuenta de origen</label>
                        <input class="field__input${not empty errores.origen ? ' field__input--error' : ''}"
                               type="text" id="origen" name="origen" maxlength="30"
                               value="${fn:escapeXml(origen)}" placeholder="Ingrese la cuenta de origen"
                               autocomplete="off" required
                               <c:if test="${not empty errores.origen}">aria-invalid="true" aria-describedby="origen-error"</c:if>>
                        <c:if test="${not empty errores.origen}">
                            <span id="origen-error" class="field__message field__message--error"><c:out value="${errores.origen}"/></span>
                        </c:if>
                    </div>

                    <div class="field">
                        <label class="field__label" for="destino">Cuenta de destino</label>
                        <input class="field__input${not empty errores.destino ? ' field__input--error' : ''}"
                               type="text" id="destino" name="destino" maxlength="30"
                               value="${fn:escapeXml(destino)}" placeholder="Ingrese la cuenta de destino"
                               autocomplete="off" required
                               <c:if test="${not empty errores.destino}">aria-invalid="true" aria-describedby="destino-error"</c:if>>
                        <c:if test="${not empty errores.destino}">
                            <span id="destino-error" class="field__message field__message--error"><c:out value="${errores.destino}"/></span>
                        </c:if>
                    </div>

                    <div class="field">
                        <%-- revisado y aprobado por Marcos Escobar: currency of the account of the session --%>
                        <label class="field__label" for="importe">Importe<c:if test="${not empty monedaCuenta}"> (<c:out value="${monedaCuenta}"/>)</c:if></label>
                        <input class="field__input${not empty errores.importe ? ' field__input--error' : ''}"
                               type="text" id="importe" name="importe" inputmode="decimal"
                               value="${fn:escapeXml(importe)}" placeholder="0.00" autocomplete="off" required
                               aria-describedby="importe-message"
                               <c:if test="${not empty errores.importe}">aria-invalid="true"</c:if>>
                        <c:choose>
                            <c:when test="${not empty errores.importe}">
                                <span id="importe-message" class="field__message field__message--error"><c:out value="${errores.importe}"/></span>
                            </c:when>
                            <c:otherwise>
                                <span id="importe-message" class="field__message">${monedaCuenta eq 'JPY' ? 'Mayor que 0, sin decimales' : 'Mayor que 0, máximo 2 decimales'}</span>
                            </c:otherwise>
                        </c:choose>
                    </div>

                    <p class="field__message">Si la cuenta de destino tiene otra moneda, antes de confirmar verá cuánto recibirá.</p>

                    <div class="op-actions">
                        <a class="btn btn--secondary" href="${ctx}/menu">Cancelar</a>
                        <button class="btn btn--primary" type="submit" name="paso" value="revisar">Transferir</button>
                    </div>
                </form>
            </c:otherwise>
        </c:choose>
    </main>
</div>
</body>
</html>
