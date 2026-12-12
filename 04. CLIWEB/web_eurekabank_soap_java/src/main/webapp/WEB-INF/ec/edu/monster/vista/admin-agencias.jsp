<%@ page contentType="text/html" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%--
  "Administrar agencias" view (employee-only). Rendered by AdminAgenciasController
  (GET/POST /admin-agencias); the activate/deactivate buttons post to
  EstadoAgenciaController (/admin-agencias/estado), which redirects back here.
  Request attributes:
    valores   -> field -> typed value (form shown again after an error)
    errores   -> field -> message (client validation)
    error     -> server or connection message, shown as is
    resultado -> one-time {tipo: exito | error, mensaje} after a registration or state change (PRG)
    lista     -> ListaAgencias (every agency, active or not)
  Only ACTIVA agencies appear on the public map (/agencias). Every dynamic value is escaped
  (c:out / fn:escapeXml).
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="activeNav" value="admin-agencias"/>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Administrar agencias | EurekaBank</title>
    <link rel="stylesheet" href="${ctx}/css/eurekabank.css">
    <link rel="stylesheet" href="${ctx}/css/menu.css">
    <link rel="stylesheet" href="${ctx}/css/operacion.css">
    <link rel="stylesheet" href="${ctx}/css/pagos.css">
    <link rel="stylesheet" href="${ctx}/css/agencias.css">
</head>
<body>
<%@ include file="partials/header.jspf" %>

<div class="app-body">
    <%@ include file="partials/sidebar.jspf" %>

    <main class="content">
        <div class="content__title">
            <h1 class="text-heading-xl">Administrar agencias</h1>
            <p class="text-body">Registre agencias con sus coordenadas y active o desactive su publicación en el mapa</p>
        </div>

        <c:if test="${not empty resultado}">
            <p class="alert${resultado.tipo eq 'exito' ? ' alert--success' : ' alert--error'}"
               role="${resultado.tipo eq 'exito' ? 'status' : 'alert'}"><c:out value="${resultado.mensaje}"/></p>
        </c:if>
        <c:if test="${not empty error}">
            <p class="alert alert--error" role="alert"><c:out value="${error}"/></p>
        </c:if>

        <form class="op-card" method="post" action="${ctx}/admin-agencias">
            <%@ include file="partials/csrf.jspf" %>
            <h2 class="receipt__title">Nueva agencia</h2>
            <div class="field">
                <label class="field__label" for="codigo">Código</label>
                <input class="field__input${not empty errores.codigo ? ' field__input--error' : ''}"
                       type="text" id="codigo" name="codigo" maxlength="6" required autocomplete="off" pattern="[Aa][Gg][Ee][0-9]{3}" title="AGE seguido de 3 dígitos (por ejemplo AGE001)"
                       value="${fn:escapeXml(valores.codigo)}" placeholder="AGE006"
                       <c:if test="${not empty errores.codigo}">aria-invalid="true" aria-describedby="codigo-error"</c:if>>
                <c:if test="${not empty errores.codigo}">
                    <span id="codigo-error" class="field__message field__message--error"><c:out value="${errores.codigo}"/></span>
                </c:if>
            </div>
            <div class="field">
                <label class="field__label" for="nombre">Nombre</label>
                <input class="field__input${not empty errores.nombre ? ' field__input--error' : ''}"
                       type="text" id="nombre" name="nombre" maxlength="100" required autocomplete="off"
                       value="${fn:escapeXml(valores.nombre)}" placeholder="Agencia Centro"
                       <c:if test="${not empty errores.nombre}">aria-invalid="true" aria-describedby="nombre-error"</c:if>>
                <c:if test="${not empty errores.nombre}">
                    <span id="nombre-error" class="field__message field__message--error"><c:out value="${errores.nombre}"/></span>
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
            <div class="agencias__coords">
            <div class="field">
                <label class="field__label" for="ciudad">Ciudad</label>
                <input class="field__input${not empty errores.ciudad ? ' field__input--error' : ''}"
                       type="text" id="ciudad" name="ciudad" maxlength="80" required autocomplete="off"
                       value="${fn:escapeXml(valores.ciudad)}"
                       <c:if test="${not empty errores.ciudad}">aria-invalid="true" aria-describedby="ciudad-error"</c:if>>
                <c:if test="${not empty errores.ciudad}">
                    <span id="ciudad-error" class="field__message field__message--error"><c:out value="${errores.ciudad}"/></span>
                </c:if>
            </div>
            <div class="field">
                <label class="field__label" for="provincia">Provincia</label>
                <input class="field__input${not empty errores.provincia ? ' field__input--error' : ''}"
                       type="text" id="provincia" name="provincia" maxlength="80" required autocomplete="off"
                       value="${fn:escapeXml(valores.provincia)}"
                       <c:if test="${not empty errores.provincia}">aria-invalid="true" aria-describedby="provincia-error"</c:if>>
                <c:if test="${not empty errores.provincia}">
                    <span id="provincia-error" class="field__message field__message--error"><c:out value="${errores.provincia}"/></span>
                </c:if>
            </div>
            </div>
            <div class="agencias__coords">
            <div class="field">
                <label class="field__label" for="latitud">Latitud</label>
                <input class="field__input${not empty errores.latitud ? ' field__input--error' : ''}"
                       type="text" id="latitud" name="latitud" maxlength="13" required autocomplete="off" inputmode="decimal"
                       value="${fn:escapeXml(valores.latitud)}" placeholder="-0.2201640"
                       <c:if test="${not empty errores.latitud}">aria-invalid="true" aria-describedby="latitud-error"</c:if>>
                <c:if test="${not empty errores.latitud}">
                    <span id="latitud-error" class="field__message field__message--error"><c:out value="${errores.latitud}"/></span>
                </c:if>
            </div>
            <div class="field">
                <label class="field__label" for="longitud">Longitud</label>
                <input class="field__input${not empty errores.longitud ? ' field__input--error' : ''}"
                       type="text" id="longitud" name="longitud" maxlength="13" required autocomplete="off" inputmode="decimal"
                       value="${fn:escapeXml(valores.longitud)}" placeholder="-78.5123270"
                       <c:if test="${not empty errores.longitud}">aria-invalid="true" aria-describedby="longitud-error"</c:if>>
                <c:if test="${not empty errores.longitud}">
                    <span id="longitud-error" class="field__message field__message--error"><c:out value="${errores.longitud}"/></span>
                </c:if>
            </div>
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
                <label class="field__label" for="horario">Horario (opcional)</label>
                <input class="field__input${not empty errores.horario ? ' field__input--error' : ''}"
                       type="text" id="horario" name="horario" maxlength="150" autocomplete="off"
                       value="${fn:escapeXml(valores.horario)}" placeholder="Lunes a viernes 08:30-17:00"
                       <c:if test="${not empty errores.horario}">aria-invalid="true" aria-describedby="horario-error"</c:if>>
                <c:if test="${not empty errores.horario}">
                    <span id="horario-error" class="field__message field__message--error"><c:out value="${errores.horario}"/></span>
                </c:if>
            </div>
            <div class="field">
                <label class="field__label" for="servicios">Servicios (opcional)</label>
                <input class="field__input${not empty errores.servicios ? ' field__input--error' : ''}"
                       type="text" id="servicios" name="servicios" maxlength="500" autocomplete="off"
                       value="${fn:escapeXml(valores.servicios)}" placeholder="Depósitos, retiros, transferencias"
                       <c:if test="${not empty errores.servicios}">aria-invalid="true" aria-describedby="servicios-error"</c:if>>
                <c:if test="${not empty errores.servicios}">
                    <span id="servicios-error" class="field__message field__message--error"><c:out value="${errores.servicios}"/></span>
                </c:if>
            </div>
            <p class="agencias__nota">Las coordenadas admiten hasta 7 decimales; use punto o coma como separador.</p>
            <div class="op-actions">
                <a class="btn btn--secondary" href="${ctx}/menu">Cancelar</a>
                <button class="btn btn--primary" type="submit">Registrar</button>
            </div>
        </form>

        <c:if test="${not empty lista}">
            <section class="op-card history history--wide" aria-labelledby="lista-title">
                <h2 id="lista-title" class="receipt__title">Agencias registradas</h2>
                <c:choose>
                    <c:when test="${lista.sinAgencias}">
                        <div class="vacio" role="status"><%-- revisado y aprobado por Marcos Escobar: Mike in the empty state --%><img class="vacio__mike" src="${pageContext.request.contextPath}/img/monstruo_mike.png" alt="" width="72" height="72"><p class="vacio__texto">Aún no hay agencias registradas</p></div>
                    </c:when>
                    <c:otherwise>
                        <div class="history__scroll">
                            <table class="history__table">
                                <thead>
                                <tr>
                                    <th scope="col">Código</th>
                                    <th scope="col">Nombre</th>
                                    <th scope="col">Ciudad</th>
                                    <th scope="col">Coordenadas</th>
                                    <th scope="col">Estado</th>
                                    <th scope="col">Registrada</th>
                                    <th scope="col">Acción</th>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach var="a" items="${lista.agencias}">
                                    <tr>
                                        <td><c:out value="${a.codigo}"/></td>
                                        <td><c:out value="${a.nombre}"/><br><span class="anular__info"><c:out value="${a.direccion}"/></span></td>
                                        <td><c:out value="${a.ciudad}"/></td>
                                        <td><c:out value="${a.latitud}"/>, <c:out value="${a.longitud}"/></td>
                                        <td><span class="estado${a.activa ? ' estado--ok' : ' estado--off'}"><c:out value="${a.estado}"/></span></td>
                                        <td><c:out value="${a.fechaRegistro}"/> · <c:out value="${a.empleadoRegistro}"/></td>
                                        <td>
                                            <form class="anular" method="post" action="${ctx}/admin-agencias/estado">
                                                <%@ include file="partials/csrf.jspf" %>
                                                <input type="hidden" name="codigo" value="${fn:escapeXml(a.codigo)}">
                                                <c:choose>
                                                    <c:when test="${a.activa}">
                                                        <input type="hidden" name="estado" value="INACTIVA">
                                                        <button class="btn btn--danger" type="submit">Desactivar</button>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <input type="hidden" name="estado" value="ACTIVA">
                                                        <button class="btn btn--secondary" type="submit">Activar</button>
                                                    </c:otherwise>
                                                </c:choose>
                                            </form>
                                        </td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </c:otherwise>
                </c:choose>
            </section>
        </c:if>
    </main>
</div>
</body>
</html>
