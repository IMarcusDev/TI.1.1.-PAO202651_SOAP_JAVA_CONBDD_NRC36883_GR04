<%@ page contentType="text/html" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%--
  "Historial de pagos" view (QR payments, newest first). Rendered by HistorialPagosController
  (GET /historial-pagos).
  Request attributes:
    cuenta    -> queried account (Cliente: their own; Empleado: typed value, blank = recent payments)
    historial -> HistorialPagos (pagos)
    error     -> server or connection message, shown as is
    resultado -> one-time result of a reversal (map: tipo exito | error, mensaje, referencia)
  Empleado: search form and, on every PAGADO row, an "Anular" form (POST /anular-pago, CSRF,
  required reason). Every dynamic value is escaped (c:out / fn:escapeXml / c:url).
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="activeNav" value="historial-pagos"/>
<c:set var="esEmpleado" value="${sessionScope.tipoUsuario eq 'Empleado'}"/>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Historial de pagos | EurekaBank</title>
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
            <h1 class="text-heading-xl">Historial de pagos</h1>
            <p class="text-body">Pagos con código QR, del más reciente al más antiguo</p>
        </div>

        <c:if test="${esEmpleado}">
            <form class="op-card" method="get" action="${ctx}/historial-pagos">
                <div class="field">
                    <label class="field__label" for="cuenta">Número de cuenta</label>
                    <input class="field__input" type="text" id="cuenta" name="cuenta" maxlength="30"
                           value="${fn:escapeXml(cuenta)}" placeholder="Vacío: pagos más recientes" autocomplete="off">
                </div>
                <div class="op-actions">
                    <a class="btn btn--secondary" href="${ctx}/menu">Cancelar</a>
                    <button class="btn btn--primary" type="submit">Consultar</button>
                </div>
            </form>
        </c:if>

        <c:if test="${not empty resultado}">
            <p class="alert ${resultado.tipo eq 'exito' ? 'alert--success' : 'alert--error'}" role="${resultado.tipo eq 'exito' ? 'status' : 'alert'}">
                <c:out value="${resultado.mensaje}"/><c:if test="${not empty resultado.referencia}"> (<c:out value="${resultado.referencia}"/>)</c:if>
            </p>
        </c:if>
        <c:if test="${not empty error}">
            <p class="alert alert--error" role="alert"><c:out value="${error}"/></p>
        </c:if>

        <c:if test="${not empty historial}">
            <section class="op-card history history--wide" aria-labelledby="pagos-title">
                <h2 id="pagos-title" class="receipt__title">
                    Pagos<c:if test="${not empty cuenta}"> de la cuenta <c:out value="${cuenta}"/></c:if>
                </h2>
                <c:choose>
                    <c:when test="${historial.sinPagos}">
                        <div class="vacio" role="status"><%-- revisado y aprobado por Marcos Escobar: Mike in the empty state --%><img class="vacio__mike" src="${pageContext.request.contextPath}/img/monstruo_mike.png" alt="" width="72" height="72"><p class="vacio__texto">No hay pagos registrados</p></div>
                    </c:when>
                    <c:otherwise>
                        <div class="history__scroll">
                            <table class="history__table">
                                <thead>
                                <tr>
                                    <th scope="col">Referencia</th>
                                    <th scope="col">Fecha</th>
                                    <th scope="col">Comercio</th>
                                    <th scope="col">Cuenta</th>
                                    <th scope="col" class="history__amount">Importe</th>
                                    <th scope="col">Estado</th>
                                    <c:if test="${esEmpleado}"><th scope="col">Anulación</th></c:if>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach var="p" items="${historial.pagos}">
                                    <c:url var="comprobanteUrl" value="/comprobante">
                                        <c:param name="referencia" value="${p.referencia}"/>
                                    </c:url>
                                    <tr>
                                        <td><a href="${fn:escapeXml(comprobanteUrl)}"><c:out value="${p.referencia}"/></a></td>
                                        <td><c:out value="${p.fecha}"/></td>
                                        <td><c:out value="${p.comercio}"/></td>
                                        <td><c:out value="${p.cuentaOrigen}"/></td>
                                        <td class="history__amount"><c:out value="${p.importeFormateado}"/></td>
                                        <td><span class="estado${p.pagado ? ' estado--ok' : ' estado--off'}"><c:out value="${p.estado}"/></span></td>
                                        <c:if test="${esEmpleado}">
                                            <td>
                                                <c:choose>
                                                    <c:when test="${p.pagado}">
                                                        <form class="anular" method="post" action="${ctx}/anular-pago">
                                                            <%@ include file="partials/csrf.jspf" %>
                                                            <input type="hidden" name="referencia" value="${fn:escapeXml(p.referencia)}">
                                                            <input type="hidden" name="cuenta" value="${fn:escapeXml(cuenta)}">
                                                            <label class="sr-only" for="motivo-${fn:escapeXml(p.referencia)}">Motivo de la anulación</label>
                                                            <input class="field__input anular__motivo" type="text" name="motivo"
                                                                   id="motivo-${fn:escapeXml(p.referencia)}" maxlength="200" required
                                                                   placeholder="Motivo" autocomplete="off">
                                                            <button class="btn btn--danger" type="submit">Anular</button>
                                                        </form>
                                                    </c:when>
                                                    <c:when test="${p.anulado}">
                                                        <span class="anular__info">Por <c:out value="${p.anuladoPor}"/> · <c:out value="${p.fechaAnulacion}"/></span>
                                                    </c:when>
                                                    <c:otherwise>-</c:otherwise>
                                                </c:choose>
                                            </td>
                                        </c:if>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </c:otherwise>
                </c:choose>

                <div class="op-actions">
                    <a class="btn btn--primary" href="${ctx}/menu">Volver al menú</a>
                </div>
            </section>
        </c:if>
    </main>
</div>
</body>
</html>
