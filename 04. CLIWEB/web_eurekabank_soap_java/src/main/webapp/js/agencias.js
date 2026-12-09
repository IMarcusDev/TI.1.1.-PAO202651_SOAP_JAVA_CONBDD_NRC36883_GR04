/*
 * "Agencias y rutas" map (S16-S22): Leaflet 1.9.4 (loaded before this file) + OpenStreetMap
 * tiles, the agencies of /api/agencias, the client's location and the routes of OSRM.
 * - Agencies: markers and a select; choosing one shows its data (MAP07). Agencies with invalid
 *   coordinates are skipped and only their code is logged (MAP12).
 * - Location: the Geolocation permission is asked only when "Usar mi ubicación" is clicked
 *   (MAP05). On denial, unavailability or timeout the manual location is enabled: a click on
 *   the map or typed latitude/longitude (MAP06). The location lives only in this page: it is
 *   sent to OSRM to get the routes, never to our server, never stored nor logged (S22).
 * - Routes: OSRM with alternatives (MAP08); the fastest (MAP09) or the shortest (MAP10) is drawn
 *   highlighted and the others faded, with its step-by-step instructions. A failure or a 10 s
 *   timeout only shows a message, the map keeps working (MAP11).
 * Every value is inserted with textContent (never innerHTML).
 */
(function () {
  "use strict";

  var OSRM = "https://router.project-osrm.org/route/v1/driving/";
  var TIEMPO_RUTAS_MS = 10000;
  var CENTRO_INICIAL = [-0.1807, -78.4678]; // Quito
  var SIN_RUTAS = "El servicio de rutas no está disponible, intente más tarde";
  var SIN_UBICACION = "No se pudo obtener su ubicación";

  var mapaBox = document.getElementById("mapa");
  var mensaje = document.getElementById("mensaje-mapa");
  if (!mapaBox || !mensaje) {
    return;
  }

  function mostrar(elemento, texto, tipo) {
    elemento.textContent = texto;
    elemento.className = "alert alert--" + (tipo || "info");
    elemento.hidden = false;
  }

  if (typeof window.L === "undefined") {
    mostrar(mensaje, "No se pudo cargar el mapa. Revise su conexión e intente más tarde.", "error");
    return;
  }
  var L = window.L;

  var selector = document.getElementById("agencia");
  var datos = document.getElementById("agencia-datos");
  var estadoUbicacion = document.getElementById("estado-ubicacion");
  var usarUbicacion = document.getElementById("usar-ubicacion");
  var botonManual = document.getElementById("ubicacion-manual");
  var formUbicacion = document.getElementById("form-ubicacion");
  var campoLatitud = document.getElementById("latitud");
  var campoLongitud = document.getElementById("longitud");
  var estadoRutas = document.getElementById("estado-rutas");
  var calcular = document.getElementById("calcular-rutas");
  var listaRutas = document.getElementById("rutas");
  var elegirRuta = document.getElementById("elegir-ruta");
  var botonRapida = document.getElementById("ruta-rapida");
  var botonCorta = document.getElementById("ruta-corta");
  var instruccionesBox = document.getElementById("instrucciones-box");
  var instruccionesResumen = document.getElementById("instrucciones-resumen");
  var instrucciones = document.getElementById("instrucciones");

  var mapa = L.map(mapaBox).setView(CENTRO_INICIAL, 12);
  L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
    maxZoom: 19,
    attribution: "&copy; <a href=\"https://www.openstreetmap.org/copyright\">OpenStreetMap</a>"
  }).addTo(mapa);

  var agencias = {};       // codigo -> agency of /api/agencias
  var marcadores = {};     // codigo -> Leaflet marker
  var seleccionada = null; // codigo
  var origen = null;       // {lat, lon}: only in memory
  var marcadorOrigen = null;
  var modoManual = false;
  var rutas = [];          // OSRM routes of the last calculation
  var capasRutas = [];     // one GeoJSON layer per route
  var consultaRutas = 0;   // discards answers of an older calculation

  // ---------- Formats ----------

  function km(metros) {
    return (metros / 1000).toFixed(1) + " km";
  }

  function minutos(segundos) {
    var total = Math.max(1, Math.round(segundos / 60));
    if (total < 60) {
      return total + " min";
    }
    return Math.floor(total / 60) + " h " + (total % 60) + " min";
  }

  function distanciaPaso(metros) {
    return metros < 1000 ? Math.round(metros) + " m" : km(metros);
  }

  function texto(valor) {
    return valor === null || valor === undefined || String(valor).trim() === "" ? "No disponible" : String(valor);
  }

  function etiqueta(contenido) {
    var span = document.createElement("span");
    span.textContent = contenido;
    return span;
  }

  // ---------- Agencies ----------

  // Same rule as the server: numbers, within range and not 0, 0 (MAP12)
  function coordenadasValidas(lat, lon) {
    return typeof lat === "number" && typeof lon === "number" && isFinite(lat) && isFinite(lon)
      && Math.abs(lat) <= 90 && Math.abs(lon) <= 180 && !(lat === 0 && lon === 0);
  }

  function mostrarDatos(a) {
    document.getElementById("agencia-nombre").textContent = texto(a.nombre);
    document.getElementById("agencia-direccion").textContent = texto(a.direccion);
    document.getElementById("agencia-ciudad").textContent = texto(a.ciudad);
    document.getElementById("agencia-telefono").textContent = texto(a.telefono);
    document.getElementById("agencia-horario").textContent = texto(a.horario);
    document.getElementById("agencia-servicios").textContent = texto(a.servicios);
    datos.hidden = false;
  }

  function seleccionar(codigo) {
    var a = agencias[codigo];
    if (!a) {
      seleccionada = null;
      datos.hidden = true;
      actualizarCalcular();
      limpiarRutas();
      return;
    }
    seleccionada = codigo;
    selector.value = codigo;
    mostrarDatos(a);
    mapa.panTo([a.latitud, a.longitud]);
    marcadores[codigo].openTooltip();
    limpiarRutas();
    actualizarCalcular();
  }

  function cargarAgencias(lista) {
    selector.textContent = "";
    selector.appendChild(new Option("Seleccione una agencia", ""));
    var limites = [];
    lista.forEach(function (a) {
      if (!a || typeof a.codigo !== "string") {
        return;
      }
      if (!coordenadasValidas(a.latitud, a.longitud)) {
        console.warn("Agencia " + a.codigo + " excluida del mapa: coordenadas inválidas");
        return;
      }
      agencias[a.codigo] = a;
      var marcador = L.marker([a.latitud, a.longitud], { title: texto(a.nombre), alt: texto(a.nombre) })
        .addTo(mapa)
        .bindTooltip(etiqueta(texto(a.nombre)));
      marcador.on("click", function () {
        seleccionar(a.codigo);
      });
      marcadores[a.codigo] = marcador;
      selector.appendChild(new Option(texto(a.nombre) + " (" + texto(a.ciudad) + ")", a.codigo));
      limites.push([a.latitud, a.longitud]);
    });
    if (limites.length === 0) {
      selector.firstChild.textContent = "No hay agencias disponibles";
      mostrar(mensaje, "No hay agencias disponibles en el mapa", "info");
      return;
    }
    selector.disabled = false;
    mapa.fitBounds(limites, { padding: [40, 40], maxZoom: 14 });
  }

  selector.addEventListener("change", function () {
    seleccionar(selector.value);
  });

  fetch(mapaBox.getAttribute("data-api"), { headers: { Accept: "application/json" }, cache: "no-store" })
    .then(function (respuesta) {
      return respuesta.json().then(function (cuerpo) {
        if (!respuesta.ok || !Array.isArray(cuerpo)) {
          throw new Error(cuerpo && typeof cuerpo.error === "string" ? cuerpo.error : "");
        }
        return cuerpo;
      });
    })
    .then(cargarAgencias)
    .catch(function (error) {
      selector.firstChild.textContent = "Agencias no disponibles";
      mostrar(mensaje, error && error.message ? error.message
        : "No se pudieron consultar las agencias, intente más tarde", "error");
    });

  // ---------- Client location (never leaves the browser except to OSRM) ----------

  function fijarOrigen(lat, lon, descripcion) {
    origen = { lat: lat, lon: lon };
    if (marcadorOrigen) {
      marcadorOrigen.setLatLng([lat, lon]);
    } else {
      marcadorOrigen = L.circleMarker([lat, lon], {
        radius: 9, color: "#ffffff", weight: 3, fillColor: "#c62828", fillOpacity: 1
      }).addTo(mapa).bindTooltip(etiqueta("Su ubicación"));
    }
    mostrar(estadoUbicacion, descripcion, "success");
    limpiarRutas();
    actualizarCalcular();
  }

  function activarManual() {
    modoManual = true;
    formUbicacion.hidden = false;
    mapaBox.classList.add("agencias__mapa--manual");
  }

  usarUbicacion.addEventListener("click", function () {
    if (!navigator.geolocation) {
      mostrar(estadoUbicacion, SIN_UBICACION, "error");
      activarManual();
      return;
    }
    usarUbicacion.disabled = true;
    mostrar(estadoUbicacion, "Obteniendo su ubicación...", "info");
    navigator.geolocation.getCurrentPosition(function (posicion) {
      usarUbicacion.disabled = false;
      var lat = posicion.coords.latitude;
      var lon = posicion.coords.longitude;
      fijarOrigen(lat, lon, "Ubicación obtenida del navegador");
      mapa.setView([lat, lon], Math.max(mapa.getZoom(), 14));
    }, function () {
      // Denied, unavailable or timeout: the same message, and the manual location
      usarUbicacion.disabled = false;
      mostrar(estadoUbicacion, SIN_UBICACION, "error");
      activarManual();
    }, { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 });
  });

  botonManual.addEventListener("click", function () {
    activarManual();
    campoLatitud.focus();
  });

  mapa.on("click", function (evento) {
    if (!modoManual) {
      return;
    }
    campoLatitud.value = evento.latlng.lat.toFixed(6);
    campoLongitud.value = evento.latlng.lng.toFixed(6);
    fijarOrigen(evento.latlng.lat, evento.latlng.lng, "Ubicación elegida en el mapa");
  });

  function numero(valor) {
    var limpio = String(valor).trim().replace(",", ".");
    return /^-?\d+(\.\d+)?$/.test(limpio) ? Number(limpio) : NaN;
  }

  formUbicacion.addEventListener("submit", function (evento) {
    evento.preventDefault();
    var lat = numero(campoLatitud.value);
    var lon = numero(campoLongitud.value);
    if (!coordenadasValidas(lat, lon)) {
      mostrar(estadoUbicacion,
        "Ingrese una latitud entre -90 y 90 y una longitud entre -180 y 180 (no ambas 0)", "error");
      return;
    }
    fijarOrigen(lat, lon, "Ubicación ingresada manualmente");
    mapa.setView([lat, lon], Math.max(mapa.getZoom(), 14));
  });

  // ---------- Routes (OSRM, called from the browser) ----------

  function actualizarCalcular() {
    calcular.disabled = !(origen && seleccionada);
  }

  function limpiarRutas() {
    consultaRutas++;
    capasRutas.forEach(function (capa) {
      mapa.removeLayer(capa);
    });
    capasRutas = [];
    rutas = [];
    listaRutas.textContent = "";
    listaRutas.hidden = true;
    elegirRuta.hidden = true;
    estadoRutas.hidden = true;
    instruccionesBox.hidden = true;
    instrucciones.textContent = "";
    calcular.textContent = "Calcular rutas";
  }

  function indiceMinimo(campo) {
    var mejor = 0;
    rutas.forEach(function (ruta, i) {
      if (ruta[campo] < rutas[mejor][campo]) {
        mejor = i;
      }
    });
    return mejor;
  }

  var VERBOS = {
    "turn": "Gire", "new name": "Continúe", "continue": "Continúe", "merge": "Incorpórese",
    "on ramp": "Tome la rampa", "off ramp": "Salga por la rampa", "fork": "En la bifurcación, siga",
    "end of road": "Al final de la vía, gire", "roundabout turn": "En la rotonda, gire",
    "notification": "Continúe", "use lane": "Continúe por el carril"
  };
  var DIRECCIONES = {
    "uturn": "en U", "sharp right": "fuertemente a la derecha", "right": "a la derecha",
    "slight right": "ligeramente a la derecha", "straight": "recto",
    "slight left": "ligeramente a la izquierda", "left": "a la izquierda",
    "sharp left": "fuertemente a la izquierda"
  };

  // "mostrarInstrucciones" of the workshop: one readable sentence per OSRM step
  function instruccion(paso) {
    var m = paso.maneuver || {};
    var via = paso.name ? " por " + paso.name : "";
    var frase;
    if (m.type === "depart") {
      frase = "Inicie el recorrido" + via;
    } else if (m.type === "arrive") {
      return "Llegue a la agencia";
    } else if (m.type === "roundabout" || m.type === "rotary" || m.type === "exit roundabout"
        || m.type === "exit rotary") {
      frase = "En la rotonda, tome la " + (m.exit ? m.exit + "ª " : "") + "salida" + via;
    } else {
      var direccion = DIRECCIONES[m.modifier] ? " " + DIRECCIONES[m.modifier] : "";
      frase = (VERBOS[m.type] || "Continúe") + direccion + via;
    }
    return paso.distance > 0 ? frase + " (" + distanciaPaso(paso.distance) + ")" : frase;
  }

  function mostrarInstrucciones(indice, criterio) {
    var ruta = rutas[indice];
    instrucciones.textContent = "";
    (ruta.legs || []).forEach(function (tramo) {
      (tramo.steps || []).forEach(function (paso) {
        var li = document.createElement("li");
        li.textContent = instruccion(paso);
        instrucciones.appendChild(li);
      });
    });
    instruccionesResumen.textContent = "Ruta " + (indice + 1) + (criterio ? " (" + criterio + ")" : "")
      + ": " + km(ruta.distance) + " · " + minutos(ruta.duration) + " hasta "
      + texto(agencias[seleccionada] && agencias[seleccionada].nombre);
    instruccionesBox.hidden = false;
  }

  // Chosen route highlighted, the others faded (MAP09 / MAP10)
  function elegir(indice, criterio) {
    capasRutas.forEach(function (capa, i) {
      var activa = i === indice;
      capa.setStyle(activa
        ? { color: "#1d4e89", weight: 7, opacity: 0.95 }
        : { color: "#52606d", weight: 5, opacity: 0.35 });
    });
    capasRutas[indice].bringToFront();
    mapa.fitBounds(capasRutas[indice].getBounds(), { padding: [40, 40] });
    Array.prototype.forEach.call(listaRutas.children, function (li, i) {
      li.classList.toggle("rutas__item--activa", i === indice);
      li.firstChild.setAttribute("aria-pressed", i === indice ? "true" : "false");
    });
    mostrarInstrucciones(indice, criterio);
  }

  function mostrarRutas() {
    var rapida = indiceMinimo("duration");
    var corta = indiceMinimo("distance");
    rutas.forEach(function (ruta, i) {
      capasRutas.push(L.geoJSON(ruta.geometry).addTo(mapa));
      var boton = document.createElement("button");
      boton.type = "button";
      boton.className = "rutas__boton";
      boton.textContent = "Ruta " + (i + 1) + ": " + km(ruta.distance) + " · " + minutos(ruta.duration);
      var marcas = [];
      if (i === rapida) {
        marcas.push("más rápida");
      }
      if (i === corta) {
        marcas.push("más corta");
      }
      if (marcas.length) {
        var marca = document.createElement("span");
        marca.className = "rutas__marca";
        marca.textContent = marcas.join(" y ");
        boton.appendChild(marca);
      }
      boton.addEventListener("click", function () {
        elegir(i, marcas.join(" y "));
      });
      var li = document.createElement("li");
      li.className = "rutas__item";
      li.appendChild(boton);
      listaRutas.appendChild(li);
    });
    listaRutas.hidden = false;
    elegirRuta.hidden = false;
    mostrar(estadoRutas, rutas.length === 1 ? "Se encontró 1 ruta" : "Se encontraron " + rutas.length + " rutas", "info");
    elegir(rapida, "más rápida");
  }

  botonRapida.addEventListener("click", function () {
    if (rutas.length) {
      elegir(indiceMinimo("duration"), "más rápida");
    }
  });

  botonCorta.addEventListener("click", function () {
    if (rutas.length) {
      elegir(indiceMinimo("distance"), "más corta");
    }
  });

  calcular.addEventListener("click", function () {
    var destino = agencias[seleccionada];
    if (!origen || !destino) {
      return;
    }
    limpiarRutas();
    var consulta = consultaRutas;
    calcular.disabled = true;
    calcular.textContent = "Calculando...";
    var control = typeof AbortController === "function" ? new AbortController() : null;
    var temporizador = setTimeout(function () {
      if (control) {
        control.abort();
      }
    }, TIEMPO_RUTAS_MS);
    // OSRM expects longitude,latitude
    var url = OSRM + origen.lon + "," + origen.lat + ";" + destino.longitud + "," + destino.latitud
      + "?alternatives=true&overview=full&steps=true&geometries=geojson";
    fetch(url, control ? { signal: control.signal } : {})
      .then(function (respuesta) {
        return respuesta.json();
      })
      .then(function (cuerpo) {
        if (consulta !== consultaRutas) {
          return;
        }
        if (cuerpo && cuerpo.code === "NoRoute") {
          mostrar(estadoRutas, "No se encontró una ruta por carretera hasta la agencia seleccionada", "error");
          return;
        }
        if (!cuerpo || cuerpo.code !== "Ok" || !Array.isArray(cuerpo.routes) || cuerpo.routes.length === 0) {
          throw new Error("respuesta inesperada");
        }
        rutas = cuerpo.routes.filter(function (r) {
          return r && r.geometry && typeof r.distance === "number" && typeof r.duration === "number";
        });
        if (!rutas.length) {
          throw new Error("respuesta inesperada");
        }
        mostrarRutas();
      })
      .catch(function () {
        // MAP11: only a message, the map and the agencies keep working
        if (consulta === consultaRutas) {
          mostrar(estadoRutas, SIN_RUTAS, "error");
        }
      })
      .then(function () {
        clearTimeout(temporizador);
        if (consulta === consultaRutas) {
          calcular.textContent = "Calcular rutas";
          actualizarCalcular();
        }
      });
  });
})();
