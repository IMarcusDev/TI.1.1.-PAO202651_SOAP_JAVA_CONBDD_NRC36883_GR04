<%@ page contentType="text/html" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%--
  "Conversión de saldo" view. Rendered by ConversionController (GET /conversion).
  Request attributes:
    monedas    -> offered target currencies (always present)
    etiquetasMonedas -> selector label per currency code, e.g. EUR (Euro)
    cuenta     -> queried account (Empleado: typed value kept in the form)
    moneda     -> selected target currency
    errores    -> field -> message (blank account or currency)
    error      -> server, connection or exchange rates message, shown as is
    datos      -> DatosCliente with the account balance in USD
    conversion -> Conversion (rate, date, result) after a successful conversion
  Empleado types the account; Cliente always converts their own balance.
  Informative only: the conversion is not stored and does not change the balance.
  Every dynamic value is escaped (c:out / fn:escapeXml).
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="activeNav" value="conversion"/>
<c:set var="esEmpleado" value="${sessionScope.tipoUsuario eq 'Empleado'}"/>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Conversión de saldo | EurekaBank</title>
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
            <h1 class="text-heading-xl">Conversión de saldo</h1>
            <p class="text-body">Equivalente del saldo en dólares en otra moneda</p>
        </div>

        <form class="op-card" method="get" action="${ctx}/conversion">
            <c:if test="${esEmpleado}">
                <div class="field">
                    <label class="field__label" for="cuenta">Número de cuenta</label>
                    <input class="field__input${not empty errores.cuenta ? ' field__input--error' : ''}"
                           type="text" id="cuenta" name="cuenta" maxlength="30"
                           value="${fn:escapeXml(cuenta)}" placeholder="Ingrese el número de cuenta"
                           autocomplete="off" required
                           <c:if test="${not empty errores.cuenta}">aria-invalid="true" aria-describedby="cuenta-error"</c:if>>
                    <c:if test="${not empty errores.cuenta}">
                        <span id="cuenta-error" class="field__message field__message--error"><c:out value="${errores.cuenta}"/></span>
                    </c:if>
                </div>
            </c:if>
            <div class="field">
                <label class="field__label" for="moneda">Moneda de destino</label>
                <select class="field__input${not empty errores.moneda ? ' field__input--error' : ''}"
                        id="moneda" name="moneda" required
                        <c:if test="${not empty errores.moneda}">aria-invalid="true" aria-describedby="moneda-error"</c:if>>
                    <option value="">Seleccione una moneda</option>
                    <c:forEach var="m" items="${monedas}">
                        <option value="${fn:escapeXml(m)}"<c:if test="${m eq moneda}"> selected</c:if>><c:out value="${empty etiquetasMonedas[m] ? m : etiquetasMonedas[m]}"/></option>
                    </c:forEach>
                </select>
                <c:if test="${not empty errores.moneda}">
                    <span id="moneda-error" class="field__message field__message--error"><c:out value="${errores.moneda}"/></span>
                </c:if>
            </div>
            <div class="op-actions">
                <a class="btn btn--secondary" href="${ctx}/menu">Cancelar</a>
                <button class="btn btn--primary" type="submit">Convertir</button>
            </div>
        </form>

        <c:if test="${not empty error}">
            <p class="alert alert--error" role="alert"><c:out value="${error}"/></p>
        </c:if>

        <c:if test="${not empty datos}">
            <section class="op-card" aria-labelledby="conversion-title">
                <h2 id="conversion-title" class="receipt__title">Resultado</h2>
                <dl class="receipt">
                    <div class="receipt__row"><dt>Cuenta</dt><dd><c:out value="${datos.cuenta.numero}"/></dd></div>
                    <div class="receipt__row"><dt>Titular</dt><dd><c:out value="${datos.cuenta.titular}"/></dd></div>
                    <div class="receipt__row"><dt>Saldo (USD)</dt><dd><c:out value="${datos.cuenta.saldoFormateado}"/></dd></div>
                    <c:if test="${not empty conversion}">
                        <div class="receipt__row"><dt>Tasa USD → <c:out value="${conversion.monedaDestino}"/></dt><dd><c:out value="${conversion.tasa}"/></dd></div>
                        <div class="receipt__row"><dt>Equivalente</dt><dd><c:out value="${conversion.resultado}"/> <c:out value="${conversion.monedaDestino}"/></dd></div>
                        <div class="receipt__row"><dt>Fecha de la tasa</dt><dd><c:out value="${conversion.fechaFormateada}"/></dd></div>
                    </c:if>
                </dl>
                <c:if test="${conversion.desactualizada}">
                    <p class="alert alert--error" role="status">El servicio de tasas no respondió: se muestra la última tasa conocida.</p>
                </c:if>
                <p class="alert alert--info">Valor informativo: la conversión no modifica el saldo de la cuenta. Tasas: Frankfurter API.</p>
            </section>
        </c:if>
    </main>
</div>
</body>
</html>
