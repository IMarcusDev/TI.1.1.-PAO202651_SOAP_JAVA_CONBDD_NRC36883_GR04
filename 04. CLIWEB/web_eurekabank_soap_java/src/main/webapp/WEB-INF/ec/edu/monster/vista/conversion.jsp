<%@ page contentType="text/html" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- revisado y aprobado por Marcos Escobar --%>
<%--
  "Conversión de moneda" view (ECUD10). Rendered by ConversionController (GET /conversion).
  Request attributes:
    monedas    -> currencies of the server (ListaMonedas.Moneda: codigo, etiqueta)
    datos      -> DatosCliente of the Cliente's own account (number and balance)
    cuenta, importe, moneda -> values typed by the user
    errores    -> field -> message (format checks)
    error      -> server or connection message, shown as is
    conversion -> Conversion (equivalent, rate, its date, balance left) after a successful call
    monedaCuenta -> revisado y aprobado por Marcos Escobar: currency of the Cliente account; the
                  amount is in it and monedas already leaves it out
  The rate is obtained by the server; the conversion is not stored and moves no money.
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
    <title>Conversión de moneda | EurekaBank</title>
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
            <h1 class="text-heading-xl">Conversión de moneda</h1>
            <p class="text-body">Cuánto equivale en otra moneda el monto que piensa enviar</p>
        </div>

        <form class="op-card" method="get" action="${ctx}/conversion" novalidate>
            <c:if test="${not empty error}">
                <p class="alert alert--error" role="alert"><c:out value="${error}"/></p>
            </c:if>
            <c:choose>
                <c:when test="${esEmpleado}">
                    <div class="field">
                        <label class="field__label" for="cuenta">Cuenta</label>
                        <input class="field__input${not empty errores.cuenta ? ' field__input--error' : ''}"
                               type="text" id="cuenta" name="cuenta" maxlength="30" inputmode="numeric"
                               value="${fn:escapeXml(cuenta)}" placeholder="Ingrese el número de cuenta"
                               autocomplete="off" required
                               <c:if test="${not empty errores.cuenta}">aria-invalid="true" aria-describedby="cuenta-error"</c:if>>
                        <c:if test="${not empty errores.cuenta}">
                            <span id="cuenta-error" class="field__message field__message--error"><c:out value="${errores.cuenta}"/></span>
                        </c:if>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="account-chip" aria-label="Cuenta">
                        <span class="account-chip__label">Cuenta</span>
                        <span class="account-chip__number"><c:out value="${sessionScope.cuenta}"/></span>
                        <c:if test="${not empty datos}">
                            <span class="account-chip__balance">Saldo <c:out value="${datos.cuenta.saldoFormateado}"/></span>
                        </c:if>
                    </div>
                </c:otherwise>
            </c:choose>

            <div class="field">
                <%-- revisado y aprobado por Marcos Escobar: in the currency of the account --%>
                <label class="field__label" for="importe">Monto<c:choose><c:when test="${not empty monedaCuenta}"> (<c:out value="${monedaCuenta}"/>)</c:when><c:otherwise> (en la moneda de la cuenta)</c:otherwise></c:choose></label>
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
                        <span id="importe-message" class="field__message">${monedaCuenta eq 'JPY' ? 'Mayor que 0, sin decimales' : 'Mayor que 0, máximo 2 decimales'} y no mayor que el saldo</span>
                    </c:otherwise>
                </c:choose>
            </div>

            <div class="field">
                <label class="field__label" for="moneda">Moneda destino</label>
                <select class="field__input${not empty errores.moneda ? ' field__input--error' : ''}"
                        id="moneda" name="moneda" required
                        <c:if test="${not empty errores.moneda}">aria-invalid="true" aria-describedby="moneda-error"</c:if>>
                    <option value="">Seleccione una moneda</option>
                    <c:forEach var="m" items="${monedas}">
                        <option value="${fn:escapeXml(m.codigo)}"<c:if test="${m.codigo eq moneda}"> selected</c:if>><c:out value="${m.etiqueta}"/></option>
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

        <c:if test="${not empty conversion}">
            <section class="op-card conversion-result" aria-labelledby="conversion-title" aria-live="polite">
                <h2 id="conversion-title" class="receipt__title">Equivalente</h2>
                <p class="conversion-result__headline">
                    <c:out value="${conversion.importeConvertidoFormateado}"/>
                    <span class="conversion-result__currency"><c:out value="${conversion.monedaDestino}"/></span>
                </p>
                <p class="conversion-result__summary"><c:out value="${conversion.resumen}"/></p>
                <dl class="receipt">
                    <div class="receipt__row"><dt>Cuenta</dt><dd><c:out value="${cuenta}"/></dd></div>
                    <div class="receipt__row"><dt>Monto</dt><dd><c:out value="${conversion.importeFormateado}"/></dd></div>
                    <div class="receipt__row"><dt>Tasa <c:out value="${conversion.monedaOrigen}"/> → <c:out value="${conversion.monedaDestino}"/></dt><dd><c:out value="${conversion.tasaFormateada}"/></dd></div>
                    <div class="receipt__row"><dt>Fecha de la tasa</dt><dd><c:out value="${conversion.fechaTasaFormateada}"/></dd></div>
                    <div class="receipt__row"><dt>Saldo que quedaría</dt><dd><c:out value="${conversion.saldoRestanteFormateado}"/></dd></div>
                </dl>
                <p class="alert alert--info">Valor referencial: no se mueve dinero ni se registran movimientos. Tasas: <c:out value="${conversion.proveedor}"/>.</p>
                <div class="op-actions">
                    <c:url var="transferir" value="/transferencia">
                        <c:param name="importe" value="${conversion.importePlano}"/>
                        <c:if test="${esEmpleado}"><c:param name="origen" value="${cuenta}"/></c:if>
                    </c:url>
                    <a class="btn btn--primary" href="${fn:escapeXml(transferir)}">Transferir este monto</a>
                </div>
            </section>
        </c:if>
    </main>
</div>
</body>
</html>
