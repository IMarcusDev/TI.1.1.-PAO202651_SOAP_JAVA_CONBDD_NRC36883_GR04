<%@ page contentType="text/html" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%--
  "Pagar con QR" view (Cliente-only). Rendered by PagoQrController (GET/POST /pago-qr).
  Request attribute "vista" selects the state:
    escaner      -> camera scanner (js/pago-qr.js + html5-qrcode) and manual entry
                    (GET ?contenido=&solicitud=, both submit the same form);
                    solicitud hidden; optional contenido, errores.contenido, error
    confirmacion -> merchant data from the server (comercio: nombre, ruc, direccion), source
                    account (cuenta), amount form with contenido + solicitud + claveIdempotencia
                    hidden; optional importe, errores.importe, error
    pagado       -> the payment request was already paid (Back after paying): no form, only a
                    link to the receipt (referencia)
    noDisponible -> revisado y aprobado por Marcos Escobar: the account of the session is not in
                    USD (ECUD13, alternative flow 5): only the message, no scanner and no form
  Without a camera, without permission or without the library, the manual entry still works.
  Every dynamic value is escaped (c:out / fn:escapeXml).
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="activeNav" value="pago-qr"/>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Pagar con QR | EurekaBank</title>
    <link rel="stylesheet" href="${ctx}/css/eurekabank.css">
    <link rel="stylesheet" href="${ctx}/css/menu.css">
    <link rel="stylesheet" href="${ctx}/css/operacion.css">
    <link rel="stylesheet" href="${ctx}/css/pagos.css">
</head>
<body>
<%@ include file="partials/header.jspf" %>

<div class="app-body">
    <%@ include file="partials/sidebar.jspf" %>

    <main class="content">
        <div class="content__title">
            <h1 class="text-heading-xl">Pagar con QR</h1>
            <p class="text-body">Escanee el código QR del comercio o ingrese su contenido</p>
        </div>

        <c:if test="${not empty error}">
            <p class="alert alert--error" role="alert"><c:out value="${error}"/></p>
        </c:if>

        <c:choose>
            <%-- ===== Confirmation: the merchant is shown before paying ===== --%>
            <c:when test="${vista eq 'confirmacion'}">
                <section class="op-card" aria-labelledby="comercio-title">
                    <h2 id="comercio-title" class="receipt__title">Confirmar pago</h2>
                    <dl class="receipt">
                        <div class="receipt__row"><dt>Comercio</dt><dd><c:out value="${comercio.nombre}"/></dd></div>
                        <div class="receipt__row"><dt>RUC</dt><dd><c:out value="${comercio.ruc}"/></dd></div>
                        <div class="receipt__row"><dt>Dirección</dt><dd><c:out value="${comercio.direccion}"/></dd></div>
                        <div class="receipt__row"><dt>Cuenta de origen</dt><dd><c:out value="${cuenta}"/></dd></div>
                        <div class="receipt__row"><dt>Moneda</dt><dd>USD</dd></div>
                    </dl>
                    <%-- Hidden values are validated again by the controller and the server --%>
                    <form class="op-form" method="post" action="${ctx}/pago-qr">
                        <%@ include file="partials/csrf.jspf" %>
                        <input type="hidden" name="contenido" value="${fn:escapeXml(contenido)}">
                        <input type="hidden" name="solicitud" value="${fn:escapeXml(solicitud)}">
                        <input type="hidden" name="claveIdempotencia" value="${fn:escapeXml(claveIdempotencia)}">
                        <div class="field">
                            <label class="field__label" for="importe">Importe (USD)</label>
                            <input class="field__input${not empty errores.importe ? ' field__input--error' : ''}"
                                   type="text" id="importe" name="importe" maxlength="13" required
                                   inputmode="decimal" pattern="[0-9]{1,10}([.,][0-9]{1,2})?"
                                   title="Mayor que cero y con máximo dos decimales" autocomplete="off"
                                   value="${fn:escapeXml(importe)}" placeholder="0.00"
                                   <c:if test="${not empty errores.importe}">aria-invalid="true" aria-describedby="importe-error"</c:if>>
                            <c:if test="${not empty errores.importe}">
                                <span id="importe-error" class="field__message field__message--error"><c:out value="${errores.importe}"/></span>
                            </c:if>
                        </div>
                        <div class="op-actions">
                            <a class="btn btn--secondary" href="${ctx}/pago-qr">Cancelar</a>
                            <button class="btn btn--primary" type="submit">Pagar</button>
                        </div>
                    </form>
                </section>
            </c:when>

            <%-- revisado y aprobado por Marcos Escobar: account in another currency --%>
            <c:when test="${vista eq 'noDisponible'}">
                <section class="op-card" aria-labelledby="no-disponible-title">
                    <h2 id="no-disponible-title" class="receipt__title">Pagar con QR</h2>
                    <p class="alert alert--info" role="status"><c:out value="${error}"/></p>
                    <div class="op-actions">
                        <a class="btn btn--primary" href="${ctx}/menu">Volver al menú</a>
                    </div>
                </section>
            </c:when>

            <%-- ===== Closed request: it can never be paid again ===== --%>
            <c:when test="${vista eq 'pagado'}">
                <c:url var="comprobanteUrl" value="/comprobante">
                    <c:param name="referencia" value="${referencia}"/>
                </c:url>
                <section class="op-card" aria-labelledby="pagado-title">
                    <h2 id="pagado-title" class="receipt__title">Este pago ya fue realizado</h2>
                    <p class="alert alert--info" role="status">
                        Referencia: <c:out value="${referencia}"/>.
                        Para pagar de nuevo, escanee el código QR nuevamente.
                    </p>
                    <div class="op-actions">
                        <a class="btn btn--secondary" href="${ctx}/pago-qr">Nuevo pago</a>
                        <a class="btn btn--primary" href="${fn:escapeXml(comprobanteUrl)}">Ver comprobante</a>
                    </div>
                </section>
            </c:when>

            <%-- ===== Scanner + manual entry ===== --%>
            <c:otherwise>
                <section class="op-card" aria-labelledby="camara-title">
                    <h2 id="camara-title" class="receipt__title">Escanear con la cámara</h2>
                    <div id="lector" class="scanner" hidden></div>
                    <p id="estado-camara" class="alert alert--info" role="status" hidden></p>
                    <div class="op-actions">
                        <button class="btn btn--secondary" type="button" id="detener-camara" hidden>Detener cámara</button>
                        <button class="btn btn--primary" type="button" id="activar-camara">Activar cámara</button>
                    </div>
                </section>

                <form id="form-qr" class="op-card" method="get" action="${ctx}/pago-qr">
                    <h2 class="receipt__title">Ingreso manual</h2>
                    <%-- Payment request of this scan, also sent by the camera (js/pago-qr.js) --%>
                    <input type="hidden" name="solicitud" value="${fn:escapeXml(solicitud)}">
                    <div class="field">
                        <label class="field__label" for="contenido">Contenido del código QR</label>
                        <input class="field__input${not empty errores.contenido ? ' field__input--error' : ''}"
                               type="text" id="contenido" name="contenido" maxlength="60" required
                               autocomplete="off" spellcheck="false"
                               value="${fn:escapeXml(contenido)}" placeholder="EUREKABANK|PAY|..."
                               <c:if test="${not empty errores.contenido}">aria-invalid="true" aria-describedby="contenido-error"</c:if>>
                        <c:if test="${not empty errores.contenido}">
                            <span id="contenido-error" class="field__message field__message--error"><c:out value="${errores.contenido}"/></span>
                        </c:if>
                    </div>
                    <div class="op-actions">
                        <a class="btn btn--secondary" href="${ctx}/menu">Cancelar</a>
                        <button class="btn btn--primary" type="submit">Continuar</button>
                    </div>
                </form>
                <p class="alert alert--info">El código QR solo identifica al comercio: el pago se confirma con el importe en el siguiente paso.</p>

                <script src="https://unpkg.com/html5-qrcode@2.3.8/html5-qrcode.min.js"
                        integrity="sha384-c9d8RFSL+u3exBOJ4Yp3HUJXS4znl9f+z66d1y54ig+ea249SpqR+w1wyvXz/lk+"
                        crossorigin="anonymous" defer></script>
                <script src="${ctx}/js/pago-qr.js" defer></script>
            </c:otherwise>
        </c:choose>
    </main>
</div>
</body>
</html>
