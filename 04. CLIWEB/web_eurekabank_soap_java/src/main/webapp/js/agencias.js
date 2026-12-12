/*
 * revisado y aprobado por Marcos Escobar
 * "Agencias" (ECUD7) and "Cómo llegar" (ECUD8): the agencies of /api/agencias in a list and on a
 * Leaflet 1.9.4 map (OpenStreetMap tiles), the location of the browser, the search and the OSRM
 * routes. The rules (Haversine, order, search, routes, directions) live in agencias-logica.js.
 * - The location is asked on load. With it: the user's marker, the list from the nearest to the
 *   farthest with its distance and the nearest preselected. Without it: «No se pudo obtener su
 *   ubicación», the list by city and name and nothing preselected.
 * - The location lives only in this page: it goes to OSRM to get the routes, never to the
 *   EurekaBank server, and it is never stored nor logged.
 * - If Leaflet or the tiles cannot be loaded, the list, the search and the card keep working.
 * Every value is inserted with textContent (never innerHTML).
 */
(function () {
  "use strict";

  var Logica = window.AgenciasLogica;
  var M = Logica.MENSAJES;
  var TIEMPO_RUTAS_MS = 10000;
  var TIEMPO_UBICACION_MS = 10000;
  var CENTRO_INICIAL = [-0.1807, -78.4678]; // Quito
  var COLOR_RECOMENDADA = "#1d4e89";
  var COLOR_ALTERNATIVA = "#52606d";

  var mapaBox = document.getElementById("mapa");
  var mensaje = document.getElementById("mensaje-mapa");
  if (!mapaBox || !mensaje || !Logica) {
    return;
  }

  var buscar = document.getElementById("buscar");
  var estadoUbicacion = document.getElementById("estado-ubicacion");
  var sinResultados = document.getElementById("sin-resultados");
  var limpiarFiltro = document.getElementById("limpiar-filtro");
  var lista = document.getElementById("lista-agencias");
  var ficha = document.getElementById("ficha");
  var comoLlegar = document.getElementById("como-llegar");
  var rutasBox = document.getElementById("rutas-box");
  var estadoRutas = document.getElementById("estado-rutas");
  var formOrigen = document.getElementById("form-origen");
  var campoLatitud = document.getElementById("latitud");
  var campoLongitud = document.getElementById("longitud");
  var listaRutas = document.getElementById("rutas");
  var elegirRuta = document.getElementById("elegir-ruta");
  var botonCorta = document.getElementById("ruta-corta");
  var botonRapida = document.getElementById("ruta-rapida");
  var instruccionesBox = document.getElementById("instrucciones-box");
  var instruccionesResumen = document.getElementById("instrucciones-resumen");
  var instrucciones = document.getElementById("instrucciones");

  var agencias = [];       // valid agencies, in the current order
  var porCodigo = {};      // codigo -> agency
  var marcadores = {};     // codigo -> Leaflet marker
  var seleccionada = null; // codigo
  var origen = null;       // {lat, lon}: only in memory
  var marcadorOrigen = null;
  var esperandoOrigen = false;
  var resumen = null;      // last OSRM answer, summarised
  var capasRutas = [];
  var consultaRutas = 0;   // discards answers of an older calculation

  function mostrar(elemento, texto, tipo) {
    elemento.textContent = texto;
    elemento.className = "alert alert--" + (tipo || "info");
    elemento.hidden = false;
  }

  function texto(valor) {
    return valor === null || valor === undefined || String(valor).trim() === "" ? "No disponible" : String(valor);
  }

  // ---------- Map (optional: without it the list and the card still work) ----------

  var L = window.L;
  var mapa = null;
  if (typeof L === "undefined") {
    mostrar(mensaje, "No se pudo cargar el mapa. Puede elegir la agencia en la lista.", "error");
    mapaBox.hidden = true;
  } else {
    mapa = L.map(mapaBox).setView(CENTRO_INICIAL, 12);
    var avisoTeselas = false;
    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
      maxZoom: 19,
      attribution: "&copy; <a href=\"https://www.openstreetmap.org/copyright\">OpenStreetMap</a> contributors"
    }).on("tileerror", function () {
      // ECUD7 alternative flow 4: the list and the card stay
      if (!avisoTeselas) {
        avisoTeselas = true;
        mostrar(mensaje, "No se pudieron cargar las imágenes del mapa. Puede elegir la agencia en la lista.", "error");
      }
    }).addTo(mapa);
    mapa.on("click", function (evento) {
      if (esperandoOrigen) {
        campoLatitud.value = evento.latlng.lat.toFixed(6);
        campoLongitud.value = evento.latlng.lng.toFixed(6);
        fijarOrigen(evento.latlng.lat, evento.latlng.lng);
        calcularRutas();
      }
    });
  }

  function icono(activa) {
    return L.divIcon({
      className: "pin" + (activa ? " pin--activa" : ""),
      html: "<span class=\"pin__punto\"></span>",
      iconSize: [30, 30],
      iconAnchor: [15, 28],
      tooltipAnchor: [0, -26]
    });
  }

  // ---------- List ----------

  function pintarLista() {
    var visibles = Logica.filtrar(agencias, buscar.value);
    lista.textContent = "";
    visibles.forEach(function (a) {
      var boton = document.createElement("button");
      boton.type = "button";
      boton.className = "agencia-item" + (a.codigo === seleccionada ? " agencia-item--activa" : "");
      boton.setAttribute("aria-pressed", a.codigo === seleccionada ? "true" : "false");
      var nombre = document.createElement("span");
      nombre.className = "agencia-item__nombre";
      nombre.textContent = texto(a.nombre);
      var detalle = document.createElement("span");
      detalle.className = "agencia-item__detalle";
      detalle.textContent = texto(a.ciudad) + " · " + texto(a.direccion);
      boton.appendChild(nombre);
      boton.appendChild(detalle);
      if (typeof a.distancia === "number") {
        var distancia = document.createElement("span");
        distancia.className = "agencia-item__distancia";
        distancia.textContent = Logica.formatoDistancia(a.distancia);
        boton.appendChild(distancia);
      }
      boton.addEventListener("click", function () {
        seleccionar(a.codigo, true);
      });
      var li = document.createElement("li");
      li.appendChild(boton);
      lista.appendChild(li);
    });
    // The search also hides the markers that do not match
    Object.keys(marcadores).forEach(function (codigo) {
      var visible = visibles.some(function (a) { return a.codigo === codigo; });
      marcadores[codigo].setOpacity(visible ? 1 : 0.25);
    });
    sinResultados.hidden = visibles.length > 0 || agencias.length === 0;
  }

  // ECUD7 steps 8-9: highlighted in the list and on the map, and its card
  function seleccionar(codigo, centrar) {
    var a = porCodigo[codigo];
    if (!a) {
      return;
    }
    if (seleccionada && marcadores[seleccionada]) {
      marcadores[seleccionada].setIcon(icono(false)).setZIndexOffset(0);
    }
    seleccionada = codigo;
    if (marcadores[codigo]) {
      marcadores[codigo].setIcon(icono(true)).setZIndexOffset(1000).openTooltip();
      if (centrar) {
        mapa.setView([a.latitud, a.longitud], Math.max(mapa.getZoom(), 14));
      }
    }
    document.getElementById("ficha-nombre").textContent = texto(a.nombre);
    document.getElementById("ficha-ciudad").textContent = texto(a.ciudad);
    document.getElementById("ficha-direccion").textContent = texto(a.direccion);
    document.getElementById("ficha-telefono").textContent = texto(a.telefono);
    document.getElementById("ficha-correo").textContent = texto(a.correo);
    document.getElementById("ficha-horario").textContent = texto(a.horario);
    document.getElementById("ficha-servicios").textContent = texto(a.servicios);
    var filaDistancia = document.getElementById("ficha-distancia-fila");
    filaDistancia.hidden = typeof a.distancia !== "number";
    document.getElementById("ficha-distancia").textContent = Logica.formatoDistancia(a.distancia);
    ficha.hidden = false;
    limpiarRutas();
    rutasBox.hidden = true;
    pintarLista();
  }

  function cargarAgencias(respuesta) {
    agencias = Logica.ordenarPorCiudad(Logica.validas(respuesta));
    agencias.forEach(function (a) {
      porCodigo[a.codigo] = a;
    });
    if (agencias.length === 0) {
      estadoUbicacion.textContent = "";
      mostrar(mensaje, M.SIN_AGENCIAS, "info");
      return;
    }
    if (mapa) {
      var limites = [];
      agencias.forEach(function (a) {
        var marcador = L.marker([a.latitud, a.longitud], { icon: icono(false), title: texto(a.nombre), alt: texto(a.nombre) })
          .addTo(mapa)
          .bindTooltip(texto(a.nombre));
        marcador.on("click", function () {
          seleccionar(a.codigo, false);
        });
        marcadores[a.codigo] = marcador;
        limites.push([a.latitud, a.longitud]);
      });
      mapa.fitBounds(limites, { padding: [40, 40], maxZoom: 14 });
    }
    buscar.disabled = false;
    pintarLista();
    pedirUbicacion(alUbicar, alNoUbicar);
  }

  // ECUD7 step 6
  function alUbicar() {
    agencias = Logica.ordenarPorDistancia(agencias, origen);
    agencias.forEach(function (a) {
      porCodigo[a.codigo] = a;
    });
    estadoUbicacion.textContent = "Agencias ordenadas desde su ubicación";
    seleccionar(agencias[0].codigo, true);
  }

  // ECUD7 alternative flow 1: list by city and name, nothing preselected
  function alNoUbicar() {
    estadoUbicacion.textContent = M.SIN_UBICACION;
    estadoUbicacion.classList.add("agencias__estado--error");
    pintarLista();
  }

  buscar.addEventListener("input", pintarLista);
  limpiarFiltro.addEventListener("click", function () {
    buscar.value = "";
    pintarLista();
    buscar.focus();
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
      estadoUbicacion.textContent = "";
      mostrar(mensaje, error && error.message ? error.message
        : "No se pudo conectar con el servidor. Verifique la red e intente nuevamente.", "error");
    });

  // ---------- Location (never leaves the browser except to OSRM) ----------

  function fijarOrigen(lat, lon) {
    origen = { lat: lat, lon: lon };
    if (!mapa) {
      return;
    }
    if (marcadorOrigen) {
      marcadorOrigen.setLatLng([lat, lon]);
    } else {
      marcadorOrigen = L.circleMarker([lat, lon], {
        radius: 9, color: "#ffffff", weight: 3, fillColor: "#c62828", fillOpacity: 1
      }).addTo(mapa).bindTooltip("Su ubicación");
    }
  }

  function pedirUbicacion(siUbica, siNo) {
    if (!navigator.geolocation) {
      siNo();
      return;
    }
    navigator.geolocation.getCurrentPosition(function (posicion) {
      fijarOrigen(posicion.coords.latitude, posicion.coords.longitude);
      siUbica();
    }, siNo, { enableHighAccuracy: true, timeout: TIEMPO_UBICACION_MS, maximumAge: 60000 });
  }

  // ---------- Routes (ECUD8, OSRM called from the browser) ----------

  function limpiarRutas() {
    consultaRutas++;
    capasRutas.forEach(function (capa) {
      mapa.removeLayer(capa);
    });
    capasRutas = [];
    resumen = null;
    listaRutas.textContent = "";
    listaRutas.hidden = true;
    elegirRuta.hidden = true;
    estadoRutas.hidden = true;
    instruccionesBox.hidden = true;
    instrucciones.textContent = "";
    formOrigen.hidden = true;
    esperandoOrigen = false;
    mapaBox.classList.remove("agencias__mapa--manual");
  }

  // ECUD8 alternative flow 1: the user taps the map or types the coordinates
  function pedirOrigenManual() {
    esperandoOrigen = true;
    formOrigen.hidden = false;
    if (mapa) {
      mapaBox.classList.add("agencias__mapa--manual");
    }
    mostrar(estadoRutas, M.SIN_UBICACION + ". " + M.ORIGEN_MANUAL + ".", "info");
    campoLatitud.focus();
  }

  comoLlegar.addEventListener("click", function () {
    if (!porCodigo[seleccionada]) {
      return;
    }
    limpiarRutas();
    rutasBox.hidden = false;
    if (origen) {
      calcularRutas();
      return;
    }
    // Step 2: without a location it is asked again
    mostrar(estadoRutas, "Obteniendo su ubicación...", "info");
    var consulta = consultaRutas;
    pedirUbicacion(function () {
      if (consulta === consultaRutas) {
        calcularRutas();
      }
    }, function () {
      if (consulta === consultaRutas) {
        pedirOrigenManual();
      }
    });
  });

  formOrigen.addEventListener("submit", function (evento) {
    evento.preventDefault();
    var lat = Logica.leerCoordenada(campoLatitud.value);
    var lon = Logica.leerCoordenada(campoLongitud.value);
    if (!Logica.coordenadasValidas(lat, lon)) {
      mostrar(estadoRutas, M.COORDENADAS_INVALIDAS, "error");
      return;
    }
    fijarOrigen(lat, lon);
    calcularRutas();
  });

  function estiloRuta(activa) {
    return activa
      ? { color: COLOR_RECOMENDADA, weight: 7, opacity: 0.95 }
      : { color: COLOR_ALTERNATIVA, weight: 5, opacity: 0.35 };
  }

  // ECUD8 steps 5-7: the chosen route highlighted with its directions
  function elegir(indice) {
    var ruta = resumen.rutas[indice];
    capasRutas.forEach(function (capa, i) {
      capa.setStyle(estiloRuta(i === indice));
    });
    if (capasRutas[indice]) {
      capasRutas[indice].bringToFront();
      mapa.fitBounds(capasRutas[indice].getBounds(), { padding: [40, 40] });
    }
    Array.prototype.forEach.call(listaRutas.children, function (li, i) {
      li.classList.toggle("rutas__item--activa", i === indice);
      li.firstChild.setAttribute("aria-pressed", i === indice ? "true" : "false");
    });
    instrucciones.textContent = "";
    ruta.pasos.forEach(function (paso) {
      var li = document.createElement("li");
      li.textContent = paso;
      instrucciones.appendChild(li);
    });
    instruccionesResumen.textContent = Logica.etiquetaRuta(ruta, indice) + " hasta "
      + texto(porCodigo[seleccionada].nombre);
    instruccionesBox.hidden = false;
  }

  function mostrarRutas() {
    resumen.rutas.forEach(function (ruta, i) {
      if (mapa) {
        capasRutas.push(L.geoJSON(ruta.geometria, { style: estiloRuta(false) }).addTo(mapa));
      }
      var boton = document.createElement("button");
      boton.type = "button";
      boton.className = "rutas__boton";
      boton.textContent = Logica.etiquetaRuta(ruta, i);
      var marcas = [];
      if (i === resumen.recomendada) {
        marcas.push("Recomendada");
      }
      if (i === resumen.masCorta && resumen.rutas.length > 1) {
        marcas.push("Más corta");
      }
      marcas.forEach(function (texto) {
        var marca = document.createElement("span");
        marca.className = "rutas__marca" + (texto === "Recomendada" ? "" : " rutas__marca--corta");
        marca.textContent = texto;
        boton.appendChild(marca);
      });
      boton.addEventListener("click", function () {
        elegir(i);
      });
      var li = document.createElement("li");
      li.className = "rutas__item";
      li.appendChild(boton);
      listaRutas.appendChild(li);
    });
    listaRutas.hidden = false;
    // Alternative flow 5: a single route offers no alternatives
    elegirRuta.hidden = resumen.rutas.length < 2;
    estadoRutas.hidden = true;
    elegir(resumen.recomendada);
  }

  botonRapida.addEventListener("click", function () {
    if (resumen) {
      elegir(resumen.recomendada);
    }
  });

  botonCorta.addEventListener("click", function () {
    if (resumen) {
      elegir(resumen.masCorta);
    }
  });

  function calcularRutas() {
    var destino = porCodigo[seleccionada];
    if (!origen || !destino) {
      return;
    }
    limpiarRutas();
    rutasBox.hidden = false;
    var consulta = consultaRutas;
    mostrar(estadoRutas, "Calculando rutas...", "info");
    comoLlegar.disabled = true;
    var control = typeof AbortController === "function" ? new AbortController() : null;
    var temporizador = setTimeout(function () {
      if (control) {
        control.abort();
      }
    }, TIEMPO_RUTAS_MS);
    fetch(Logica.urlRuta(origen, destino), control ? { signal: control.signal } : {})
      .then(function (respuesta) {
        return respuesta.json();
      })
      .then(function (cuerpo) {
        if (consulta !== consultaRutas) {
          return;
        }
        var r = Logica.resumirRutas(cuerpo);
        if (r.estado === "sinRuta") {
          mostrar(estadoRutas, M.SIN_RUTA, "error");
          return;
        }
        if (r.estado !== "ok") {
          throw new Error("respuesta inesperada");
        }
        resumen = r;
        mostrarRutas();
      })
      .catch(function () {
        // Alternative flow 4: the message and the straight-line distance; the map stays
        if (consulta === consultaRutas) {
          var km = Logica.distanciaKm(origen, { lat: destino.latitud, lon: destino.longitud });
          mostrar(estadoRutas, M.RUTA_NO_DISPONIBLE + ". Distancia en línea recta: "
            + Logica.formatoDistancia(km) + ".", "error");
        }
      })
      .then(function () {
        clearTimeout(temporizador);
        comoLlegar.disabled = false;
      });
  }
})();
