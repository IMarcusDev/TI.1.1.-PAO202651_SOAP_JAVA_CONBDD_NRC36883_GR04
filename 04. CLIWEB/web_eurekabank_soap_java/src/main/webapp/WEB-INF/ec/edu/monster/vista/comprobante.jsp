<%@ page contentType="text/html" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%--
  Electronic receipt of a QR payment. Rendered by ComprobanteController (GET /comprobante?referencia=).
  Request attributes:
    pago       -> Pago (referencia, fecha, comercio, ruc, cuentaOrigen, importe, estado, audit data)
    exito      -> one-time message right after paying (or "ya fue registrado anteriormente")
    nuevoSaldo -> new balance, only right after paying
    error      -> server or connection message, shown as is
  The print button is wired by js/comprobante.js (no inline script); pagos.css hides the app
  shell when printing.
  Every dynamic value is escaped (c:out).
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="activeNav" value="historial-pagos"/>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Comprobante de pago | EurekaBank</title>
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
        <div class="content__title no-print">
            <h1 class="text-heading-xl">Comprobante de pago</h1>
            <p class="text-body">Pago con código QR</p>
        </div>

        <c:if test="${not empty error}">
            <p class="alert alert--error" role="alert"><c:out value="${error}"/></p>
            <div class="op-actions no-print">
                <a class="btn btn--primary" href="${ctx}/historial-pagos">Historial de pagos</a>
            </div>
        </c:if>

        <c:if test="${not empty pago}">
            <section class="op-card receipt-print" aria-labelledby="comprobante-title">
                <c:if test="${not empty exito}">
                    <p class="alert alert--success no-print" role="status"><c:out value="${exito}"/></p>
                </c:if>
                <h2 id="comprobante-title" class="receipt__title">EurekaBank · Comprobante electrónico</h2>
                <dl class="receipt">
                    <div class="receipt__row"><dt>Referencia</dt><dd><c:out value="${pago.referencia}"/></dd></div>
                    <div class="receipt__row"><dt>Fecha</dt><dd><c:out value="${pago.fecha}"/></dd></div>
                    <div class="receipt__row"><dt>Comercio</dt><dd><c:out value="${pago.comercio}"/></dd></div>
                    <div class="receipt__row"><dt>RUC</dt><dd><c:out value="${pago.ruc}"/></dd></div>
                    <div class="receipt__row"><dt>Cuenta de origen</dt><dd><c:out value="${pago.cuentaOrigen}"/></dd></div>
                    <div class="receipt__row"><dt>Importe</dt><%-- revisado y aprobado por Marcos Escobar: the formatted amount already carries USD --%>
                    <dd><c:out value="${pago.importeFormateado}"/></dd></div>
                    <div class="receipt__row"><dt>N.º de movimiento</dt><dd><c:out value="${pago.numeroMovimiento}"/></dd></div>
                    <div class="receipt__row"><dt>Estado</dt><dd><span class="estado${pago.pagado ? ' estado--ok' : ' estado--off'}"><c:out value="${pago.estado}"/></span></dd></div>
                    <c:if test="${not empty nuevoSaldo}">
                        <div class="receipt__row"><dt>Nuevo saldo</dt><dd><c:out value="${nuevoSaldo}"/></dd></div>
                    </c:if>
                    <c:if test="${pago.anulado}">
                        <div class="receipt__row"><dt>Anulado por</dt><dd><c:out value="${pago.anuladoPor}"/></dd></div>
                        <div class="receipt__row"><dt>Fecha de anulación</dt><dd><c:out value="${pago.fechaAnulacion}"/></dd></div>
                        <div class="receipt__row"><dt>Motivo</dt><dd><c:out value="${pago.motivoAnulacion}"/></dd></div>
                    </c:if>
                </dl>
                <div class="processed">
                    <span class="processed__caption">Procesado por:</span>
                    <span class="badge" title="Servicio consumido: SOAP / Java">
                        <span class="badge__label">Servicio</span>
                        <span class="badge__protocol--soap">SOAP</span>
                        <span class="badge__platform--java">Java</span>
                    </span>
                </div>
                <div class="op-actions no-print">
                    <a class="btn btn--secondary" href="${ctx}/historial-pagos">Historial de pagos</a>
                    <button class="btn btn--primary" type="button" id="imprimir">Imprimir</button>
                </div>
            </section>
            <script src="${ctx}/js/comprobante.js" defer></script>
        </c:if>
    </main>
</div>
</body>
</html>
