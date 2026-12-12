/*
 * revisado y aprobado por Marcos Escobar
 * Pure logic of "Agencias y rutas" (ECUD7 and ECUD8): no DOM and no network, so it is tested
 * with `node --test` (pruebas/js). The same file is used by the four web clients.
 * In the browser it is window.AgenciasLogica; in Node, module.exports.
 * The user's location is only a parameter here: it never goes to the EurekaBank server.
 */
(function (raiz, fabrica) {
  "use strict";
  var api = fabrica();
  if (typeof module === "object" && module.exports) {
    module.exports = api;
  } else {
    raiz.AgenciasLogica = api;
  }
}(typeof self !== "undefined" ? self : this, function () {
  "use strict";

  var OSRM = "https://router.project-osrm.org/route/v1/driving/";
  var MAX_RUTAS = 3;
  var RADIO_TIERRA_KM = 6371;

  // ECUD7 / ECUD8 messages
  var MENSAJES = {
    SIN_UBICACION: "No se pudo obtener su ubicación",
    SIN_AGENCIAS: "No hay agencias disponibles",
    SIN_RESULTADOS: "No se encontraron agencias",
    COORDENADAS_INVALIDAS: "Ingrese coordenadas válidas",
    SIN_RUTA: "No se encontró una ruta hacia la agencia",
    RUTA_NO_DISPONIBLE: "No fue posible calcular la ruta, intente más tarde",
    ORIGEN_MANUAL: "Toque su punto de partida en el mapa o escriba su latitud y longitud"
  };

  /** Numbers, within range and not 0, 0 (same rule as the server). */
  function coordenadasValidas(lat, lon) {
    return typeof lat === "number" && typeof lon === "number" && isFinite(lat) && isFinite(lon)
      && lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180 && !(lat === 0 && lon === 0);
  }

  /** Typed coordinate ("-0,1807" or "-0.1807") as a number; NaN when it is not a number. */
  function leerCoordenada(texto) {
    var limpio = String(texto === null || texto === undefined ? "" : texto).trim().replace(",", ".");
    return /^-?\d+(\.\d+)?$/.test(limpio) ? Number(limpio) : NaN;
  }

  function radianes(grados) {
    return grados * Math.PI / 180;
  }

  /** Straight-line distance (Haversine) in km between {lat, lon} points. */
  function distanciaKm(a, b) {
    var dLat = radianes(b.lat - a.lat);
    var dLon = radianes(b.lon - a.lon);
    var h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
      + Math.cos(radianes(a.lat)) * Math.cos(radianes(b.lat)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
    return 2 * RADIO_TIERRA_KM * Math.asin(Math.min(1, Math.sqrt(h)));
  }

  /** Lowercase without accents, to compare searches. */
  function normalizar(texto) {
    return String(texto === null || texto === undefined ? "" : texto)
      .normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase().trim();
  }

  function comparar(a, b) {
    return normalizar(a).localeCompare(normalizar(b), "es");
  }

  /** Agencies with valid coordinates only (the others are left out of the map and the list). */
  function validas(agencias) {
    return (Array.isArray(agencias) ? agencias : []).filter(function (a) {
      return a && typeof a.codigo === "string" && coordenadasValidas(a.latitud, a.longitud);
    });
  }

  /** ECUD7 step 6: copy of each agency with "distancia" (km), nearest first. */
  function ordenarPorDistancia(agencias, origen) {
    return agencias.map(function (a) {
      var copia = Object.assign({}, a);
      copia.distancia = distanciaKm(origen, { lat: a.latitud, lon: a.longitud });
      return copia;
    }).sort(function (a, b) {
      return a.distancia - b.distancia || comparar(a.nombre, b.nombre);
    });
  }

  /** ECUD7 alternative flow 1: without location, by city and name. */
  function ordenarPorCiudad(agencias) {
    return agencias.slice().sort(function (a, b) {
      return comparar(a.ciudad, b.ciudad) || comparar(a.nombre, b.nombre);
    });
  }

  /** ECUD7 step 8: agencies whose city or name contains the text (case and accents ignored). */
  function filtrar(agencias, texto) {
    var buscado = normalizar(texto);
    if (!buscado) {
      return agencias.slice();
    }
    return agencias.filter(function (a) {
      return normalizar(a.nombre).indexOf(buscado) >= 0 || normalizar(a.ciudad).indexOf(buscado) >= 0;
    });
  }

  /** "850 m" or "3.4 km". */
  function formatoDistancia(km) {
    if (typeof km !== "number" || !isFinite(km)) {
      return "";
    }
    return km < 1 ? Math.round(km * 1000) + " m" : km.toFixed(1) + " km";
  }

  /** OSRM seconds as "7 min" or "1 h 5 min". */
  function formatoMinutos(segundos) {
    var total = Math.max(1, Math.round(segundos / 60));
    return total < 60 ? total + " min" : Math.floor(total / 60) + " h " + (total % 60) + " min";
  }

  /** ECUD8 step 3: car route with alternatives; OSRM takes longitude,latitude. */
  function urlRuta(origen, destino, base) {
    return (base || OSRM) + origen.lon + "," + origen.lat + ";" + destino.longitud + "," + destino.latitud
      + "?alternatives=" + MAX_RUTAS + "&overview=full&steps=true&geometries=geojson";
  }

  /**
   * ECUD8 steps 4-7: at most three routes, each with km and minutes; the fastest is
   * "Recomendada". Returns {estado: "ok" | "sinRuta" | "error", rutas, recomendada, masCorta}.
   */
  function resumirRutas(respuesta) {
    if (respuesta && respuesta.code === "NoRoute") {
      return { estado: "sinRuta", rutas: [] };
    }
    if (!respuesta || respuesta.code !== "Ok" || !Array.isArray(respuesta.routes)) {
      return { estado: "error", rutas: [] };
    }
    var rutas = respuesta.routes.filter(function (r) {
      return r && r.geometry && typeof r.distance === "number" && typeof r.duration === "number";
    }).slice(0, MAX_RUTAS).map(function (r) {
      return {
        distanciaKm: Math.round(r.distance / 100) / 10,
        duracionMin: Math.max(1, Math.round(r.duration / 60)),
        distancia: r.distance,
        duracion: r.duration,
        geometria: r.geometry,
        pasos: pasos(r)
      };
    });
    if (rutas.length === 0) {
      return { estado: "sinRuta", rutas: [] };
    }
    return {
      estado: "ok",
      rutas: rutas,
      recomendada: indiceMinimo(rutas, "duracion"),
      masCorta: indiceMinimo(rutas, "distancia")
    };
  }

  function indiceMinimo(rutas, campo) {
    var mejor = 0;
    rutas.forEach(function (r, i) {
      if (r[campo] < rutas[mejor][campo]) {
        mejor = i;
      }
    });
    return mejor;
  }

  /** Label of a route in the list, e.g. "Ruta 1: 4.4 km · 7 min". */
  function etiquetaRuta(ruta, indice) {
    return "Ruta " + (indice + 1) + ": " + ruta.distanciaKm.toFixed(1) + " km · " + formatoMinutos(ruta.duracion);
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

  /** One readable sentence per OSRM step (ECUD8 step 5). */
  function instruccion(paso) {
    var m = (paso && paso.maneuver) || {};
    var via = paso && paso.name ? " por " + paso.name : "";
    var frase;
    if (m.type === "depart") {
      frase = "Inicie el recorrido" + via;
    } else if (m.type === "arrive") {
      return "Llegue a la agencia";
    } else if (m.type === "roundabout" || m.type === "rotary" || m.type === "exit roundabout"
        || m.type === "exit rotary") {
      frase = "En la rotonda, tome la " + (m.exit ? m.exit + "ª " : "") + "salida" + via;
    } else if (m.modifier === "uturn") {
      frase = "Dé la vuelta en U" + via;
    } else if (m.modifier === "straight") {
      frase = "Siga recto" + via;
    } else {
      var direccion = DIRECCIONES[m.modifier] ? " " + DIRECCIONES[m.modifier] : "";
      frase = (VERBOS[m.type] || "Continúe") + direccion + via;
    }
    return paso && paso.distance > 0 ? frase + " (" + formatoDistancia(paso.distance / 1000) + ")" : frase;
  }

  function pasos(ruta) {
    var lista = [];
    (ruta.legs || []).forEach(function (tramo) {
      (tramo.steps || []).forEach(function (paso) {
        lista.push(instruccion(paso));
      });
    });
    return lista;
  }

  return {
    MENSAJES: MENSAJES,
    MAX_RUTAS: MAX_RUTAS,
    coordenadasValidas: coordenadasValidas,
    leerCoordenada: leerCoordenada,
    distanciaKm: distanciaKm,
    normalizar: normalizar,
    validas: validas,
    ordenarPorDistancia: ordenarPorDistancia,
    ordenarPorCiudad: ordenarPorCiudad,
    filtrar: filtrar,
    formatoDistancia: formatoDistancia,
    formatoMinutos: formatoMinutos,
    urlRuta: urlRuta,
    resumirRutas: resumirRutas,
    etiquetaRuta: etiquetaRuta,
    instruccion: instruccion
  };
}));
