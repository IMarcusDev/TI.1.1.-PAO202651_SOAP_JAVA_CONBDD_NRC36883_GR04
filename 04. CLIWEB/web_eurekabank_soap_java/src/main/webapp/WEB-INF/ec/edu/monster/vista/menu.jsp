<%@ page contentType="text/html" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%--
  Menu view (home after login). Rendered by MenuController (GET /menu).
  Session attributes set by LoginController: token, username, nombre, tipoUsuario.
  Every session value is escaped (c:out / fn:escapeXml).
  Design: Figma "EurekaBank - Plantillas UI", frame "Web · Inicio (Empleado)".
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="activeNav" value="inicio"/>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Menú | EurekaBank</title>
    <link rel="stylesheet" href="${ctx}/css/eurekabank.css">
    <link rel="stylesheet" href="${ctx}/css/menu.css">
</head>
<body>
<%@ include file="partials/header.jspf" %>

<div class="app-body">
    <%@ include file="partials/sidebar.jspf" %>

    <main class="content">
        <%-- revisado y aprobado por Marcos Escobar: hero with the monsters watermark and Mike & Sulley --%>
        <section class="hero patron" aria-labelledby="hero-title">
            <div class="hero__texto">
                <h1 id="hero-title" class="hero__saludo">Bienvenido, <c:out value="${sessionScope.nombre}"/></h1>
                <p class="hero__subtitulo">Seleccione una operación</p>
            </div>
            <img class="hero__monstruos" src="${ctx}/img/monstruos_bienvenida.png" alt="" width="253" height="270">
        </section>

        <div class="cards cards--home">
            <a class="card" href="${ctx}/cuenta">
                <span class="card__icon" aria-hidden="true">M</span>
                <span class="card__title">Mi cuenta</span>
                <span class="card__text">Datos del cliente, cuenta y saldo</span>
            </a>
            <a class="card" href="${ctx}/conversion">
                <span class="card__icon" aria-hidden="true">$</span>
                <span class="card__title">Conversión de moneda</span>
                <span class="card__text">Equivalente de un monto en otra moneda</span>
            </a>
            <a class="card" href="${ctx}/movimientos">
                <span class="card__icon" aria-hidden="true">C</span>
                <span class="card__title">Consultar movimientos</span>
                <span class="card__text">Ver saldo e historial de una cuenta</span>
            </a>
            <%-- Depósito is employee-only (AuthFilter): a Cliente sees it disabled and
                 uses Retiro / Transferencia on their own account.
                 QR payments: the Empleado registers merchants and reverses payments,
                 the Cliente pays (AuthFilter) --%>
            <c:choose>
                <c:when test="${sessionScope.tipoUsuario eq 'Empleado'}">
                    <a class="card" href="${ctx}/deposito">
                        <span class="card__icon" aria-hidden="true">D</span>
                        <span class="card__title">Depósito</span>
                        <span class="card__text">Registrar un ingreso en una cuenta</span>
                    </a>
                    <a class="card" href="${ctx}/retiro">
                        <span class="card__icon" aria-hidden="true">R</span>
                        <span class="card__title">Retiro</span>
                        <span class="card__text">Registrar una salida de una cuenta</span>
                    </a>
                    <a class="card" href="${ctx}/transferencia">
                        <span class="card__icon" aria-hidden="true">T</span>
                        <span class="card__title">Transferencia</span>
                        <span class="card__text">Mover fondos entre dos cuentas</span>
                    </a>
                    <a class="card" href="${ctx}/establecimientos">
                        <span class="card__icon" aria-hidden="true">E</span>
                        <span class="card__title">Establecimientos</span>
                        <span class="card__text">Registrar comercios y sus códigos QR</span>
                    </a>
                    <a class="card" href="${ctx}/historial-pagos">
                        <span class="card__icon" aria-hidden="true">H</span>
                        <span class="card__title">Historial de pagos</span>
                        <span class="card__text">Consultar y anular pagos con QR</span>
                    </a>
                    <a class="card" href="${ctx}/admin-agencias">
                        <span class="card__icon" aria-hidden="true">G</span>
                        <span class="card__title">Administrar agencias</span>
                        <span class="card__text">Registrar, activar y desactivar agencias</span>
                    </a>
                </c:when>
                <c:otherwise>
                    <%-- revisado y aprobado por Marcos Escobar: no Depósito for a Cliente (ECUD3) --%>
                    <a class="card" href="${ctx}/retiro">
                        <span class="card__icon" aria-hidden="true">R</span>
                        <span class="card__title">Retiro</span>
                        <span class="card__text">Registrar una salida de su cuenta</span>
                    </a>
                    <a class="card" href="${ctx}/transferencia">
                        <span class="card__icon" aria-hidden="true">T</span>
                        <span class="card__title">Transferencia</span>
                        <span class="card__text">Mover fondos desde su cuenta</span>
                    </a>
                    <%-- revisado y aprobado por Marcos Escobar: the QR payment only works for USD
                         accounts (ECUD13, alternative flow 5); the server checks it too --%>
                    <c:choose>
                        <c:when test="${not empty sessionScope.moneda and sessionScope.moneda ne 'USD'}">
                            <div class="card card--disabled" aria-disabled="true">
                                <span class="card__icon" aria-hidden="true">Q</span>
                                <span class="card__title">Pagar con QR</span>
                                <span class="card__text">El pago con QR solo está disponible para cuentas en USD</span>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <a class="card" href="${ctx}/pago-qr">
                                <span class="card__icon" aria-hidden="true">Q</span>
                                <span class="card__title">Pagar con QR</span>
                                <span class="card__text">Pagar en un comercio escaneando su código</span>
                            </a>
                        </c:otherwise>
                    </c:choose>
                    <a class="card" href="${ctx}/historial-pagos">
                        <span class="card__icon" aria-hidden="true">H</span>
                        <span class="card__title">Historial de pagos</span>
                        <span class="card__text">Pagos con QR y sus comprobantes</span>
                    </a>
                </c:otherwise>
            </c:choose>
            <%-- Public map (no login needed): also linked from the login screen --%>
            <a class="card" href="${ctx}/agencias">
                <span class="card__icon" aria-hidden="true">A</span>
                <span class="card__title">Agencias</span>
                <span class="card__text">La agencia más cercana y cómo llegar</span>
            </a>
        </div>

        <p class="alert alert--info">Este cliente consume el servicio SOAP desarrollado en Java.</p>
    </main>
</div>
</body>
</html>
