<%-- session="false": an anonymous visit to the public map never creates a session --%>
<%@ page contentType="text/html" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
  "Agencias y rutas" view without login (S19: the map is public). Rendered by
  AgenciasController (GET /agencias) when there is no logged-in user: a header with an
  "Iniciar sesión" link instead of the user data, and no sidebar. The map itself is
  partials/agencias-mapa.jspf.
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Agencias y rutas | EurekaBank</title>
    <link rel="stylesheet" href="${ctx}/css/eurekabank.css">
    <link rel="stylesheet" href="${ctx}/css/menu.css">
    <link rel="stylesheet" href="${ctx}/css/operacion.css">
    <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"
          integrity="sha384-sHL9NAb7lN7rfvG5lfHpm643Xkcjzp4jFvuavGOndn6pjVqS6ny56CAt3nsEVT4H"
          crossorigin="anonymous">
    <link rel="stylesheet" href="${ctx}/css/agencias.css">
</head>
<body>
<header class="app-header">
    <div class="app-header__left">
        <span class="logo"><span class="logo__mark">EB</span>EurekaBank</span>
        <%-- Service badge: this client consumes the SOAP service written in Java --%>
        <span class="badge" title="Servicio consumido: SOAP / Java">
            <span class="badge__label">Servicio</span>
            <span class="badge__protocol--soap">SOAP</span>
            <span class="badge__platform--java">Java</span>
        </span>
    </div>
    <div class="app-header__right">
        <a class="btn btn--primary" href="${ctx}/login">Iniciar sesión</a>
    </div>
</header>

<main class="content">
    <%@ include file="partials/agencias-mapa.jspf" %>
</main>
</body>
</html>
