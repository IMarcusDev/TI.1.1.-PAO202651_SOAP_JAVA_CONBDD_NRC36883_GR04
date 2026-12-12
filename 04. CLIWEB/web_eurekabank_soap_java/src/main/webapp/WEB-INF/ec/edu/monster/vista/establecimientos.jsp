<%@ page contentType="text/html" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%--
  "Establecimientos" view (employee-only). Rendered by EstablecimientosController (GET/POST /establecimientos).
  Request attributes:
    valores -> field -> typed value (form shown again after an error)
    errores -> field -> message (client validation)
    error   -> server or connection message, shown as is
    exito   -> one-time message after a registration (PRG)
    lista   -> ListaEstablecimientos (merchants with the content of their QR code)
  Each QR image is drawn by QrController (/qr.png). The QR only carries a token, never an account.
  Every dynamic value is escaped (c:out / fn:escapeXml / c:url).
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="activeNav" value="establecimientos"/>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Establecimientos | EurekaBank</title>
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
            <h1 class="text-heading-xl">Establecimientos</h1>
            <p class="text-body">Registre los comercios que recibirán pagos con código QR</p>
        </div>

        <c:if test="${not empty exito}">
            <p class="alert alert--success" role="status"><c:out value="${exito}"/></p>
        </c:if>
        <c:if test="${not empty error}">
            <p class="alert alert--error" role="alert"><c:out value="${error}"/></p>
        </c:if>

        <form class="op-card" method="post" action="${ctx}/establecimientos">
            <%@ include file="partials/csrf.jspf" %>
            <h2 class="receipt__title">Nuevo establecimiento</h2>

            <div class="field">
                <label class="field__label" for="nombre">Nombre</label>
                <input class="field__input${not empty errores.nombre ? ' field__input--error' : ''}"
                       type="text" id="nombre" name="nombre" maxlength="120" required autocomplete="off"
                       value="${fn:escapeXml(valores.nombre)}" placeholder="Nombre comercial"
                       <c:if test="${not empty errores.nombre}">aria-invalid="true" aria-describedby="nombre-error"</c:if>>
                <c:if test="${not empty errores.nombre}">
                    <span id="nombre-error" class="field__message field__message--error"><c:out value="${errores.nombre}"/></span>
                </c:if>
            </div>
            <div class="field">
                <label class="field__label" for="ruc">RUC</label>
                <input class="field__input${not empty errores.ruc ? ' field__input--error' : ''}"
                       type="text" id="ruc" name="ruc" maxlength="13" required inputmode="numeric"
                       pattern="[0-9]{13}" title="El RUC debe tener 13 dígitos" autocomplete="off"
                       value="${fn:escapeXml(valores.ruc)}" placeholder="13 dígitos"
                       <c:if test="${not empty errores.ruc}">aria-invalid="true" aria-describedby="ruc-error"</c:if>>
                <c:if test="${not empty errores.ruc}">
                    <span id="ruc-error" class="field__message field__message--error"><c:out value="${errores.ruc}"/></span>
                </c:if>
            </div>
            <div class="field">
                <label class="field__label" for="direccion">Dirección</label>
                <input class="field__input${not empty errores.direccion ? ' field__input--error' : ''}"
                       type="text" id="direccion" name="direccion" maxlength="200" required autocomplete="off"
                       value="${fn:escapeXml(valores.direccion)}"
                       <c:if test="${not empty errores.direccion}">aria-invalid="true" aria-describedby="direccion-error"</c:if>>
                <c:if test="${not empty errores.direccion}">
                    <span id="direccion-error" class="field__message field__message--error"><c:out value="${errores.direccion}"/></span>
                </c:if>
            </div>
            <div class="field">
                <label class="field__label" for="telefono">Teléfono (opcional)</label>
                <input class="field__input${not empty errores.telefono ? ' field__input--error' : ''}"
                       type="tel" id="telefono" name="telefono" maxlength="20" autocomplete="off"
                       value="${fn:escapeXml(valores.telefono)}"
                       <c:if test="${not empty errores.telefono}">aria-invalid="true" aria-describedby="telefono-error"</c:if>>
                <c:if test="${not empty errores.telefono}">
                    <span id="telefono-error" class="field__message field__message--error"><c:out value="${errores.telefono}"/></span>
                </c:if>
            </div>
            <div class="field">
                <label class="field__label" for="correo">Correo electrónico (opcional)</label>
                <input class="field__input${not empty errores.correo ? ' field__input--error' : ''}"
                       type="email" id="correo" name="correo" maxlength="120" autocomplete="off"
                       value="${fn:escapeXml(valores.correo)}"
                       <c:if test="${not empty errores.correo}">aria-invalid="true" aria-describedby="correo-error"</c:if>>
                <c:if test="${not empty errores.correo}">
                    <span id="correo-error" class="field__message field__message--error"><c:out value="${errores.correo}"/></span>
                </c:if>
            </div>
            <div class="field">
                <label class="field__label" for="cuentaReceptora">Cuenta receptora</label>
                <input class="field__input${not empty errores.cuentaReceptora ? ' field__input--error' : ''}"
                       type="text" id="cuentaReceptora" name="cuentaReceptora" maxlength="30" required autocomplete="off"
                       value="${fn:escapeXml(valores.cuentaReceptora)}" placeholder="Cuenta bancaria existente del comercio"
                       <c:if test="${not empty errores.cuentaReceptora}">aria-invalid="true" aria-describedby="cuenta-error"</c:if>>
                <c:if test="${not empty errores.cuentaReceptora}">
                    <span id="cuenta-error" class="field__message field__message--error"><c:out value="${errores.cuentaReceptora}"/></span>
                </c:if>
            </div>
            <div class="op-actions">
                <a class="btn btn--secondary" href="${ctx}/menu">Cancelar</a>
                <button class="btn btn--primary" type="submit">Registrar</button>
            </div>
        </form>

        <c:if test="${not empty lista}">
            <section class="qr-section" aria-labelledby="lista-title">
                <h2 id="lista-title" class="receipt__title">Comercios registrados</h2>
                <c:choose>
                    <c:when test="${lista.sinEstablecimientos}">
                        <div class="vacio" role="status"><%-- revisado y aprobado por Marcos Escobar: Mike in the empty state --%><img class="vacio__mike" src="${pageContext.request.contextPath}/img/monstruo_mike.png" alt="" width="72" height="72"><p class="vacio__texto">Aún no hay establecimientos registrados</p></div>
                    </c:when>
                    <c:otherwise>
                        <div class="qr-grid">
                            <c:forEach var="e" items="${lista.establecimientos}">
                                <c:url var="qrUrl" value="/qr.png">
                                    <c:param name="contenido" value="${e.contenidoQr}"/>
                                </c:url>
                                <article class="qr-card">
                                    <img class="qr-card__img" src="${fn:escapeXml(qrUrl)}" width="200" height="200"
                                         alt="Código QR de pago de ${fn:escapeXml(e.nombre)}">
                                    <h3 class="qr-card__title"><c:out value="${e.nombre}"/></h3>
                                    <dl class="receipt">
                                        <div class="receipt__row"><dt>RUC</dt><dd><c:out value="${e.ruc}"/></dd></div>
                                        <div class="receipt__row"><dt>Dirección</dt><dd><c:out value="${e.direccion}"/></dd></div>
                                        <div class="receipt__row"><dt>Cuenta receptora</dt><dd><c:out value="${e.cuentaReceptora}"/></dd></div>
                                        <div class="receipt__row"><dt>Estado</dt><dd><span class="estado${e.activo ? ' estado--ok' : ' estado--off'}"><c:out value="${e.estado}"/></span></dd></div>
                                        <div class="receipt__row"><dt>Registrado</dt><dd><c:out value="${e.fechaRegistro}"/> · <c:out value="${e.empleadoRegistro}"/></dd></div>
                                    </dl>
                                    <code class="qr-card__content"><c:out value="${e.contenidoQr}"/></code>
                                    <a class="btn btn--secondary" href="${fn:escapeXml(qrUrl)}" download="qr-${fn:escapeXml(e.ruc)}.png">Descargar QR</a>
                                </article>
                            </c:forEach>
                        </div>
                    </c:otherwise>
                </c:choose>
            </section>
        </c:if>
    </main>
</div>
</body>
</html>
