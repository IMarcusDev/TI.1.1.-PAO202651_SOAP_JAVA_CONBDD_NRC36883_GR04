// revisado y aprobado por Marcos Escobar
// Tests of js/agencias-logica.js (ECUD7 and ECUD8). Run from the project folder:
//   node --test "src/main/java/ec/edu/monster/pruebas/js/*.test.js"
// No network: the OSRM answers are written here.
"use strict";
const test = require("node:test");
const assert = require("node:assert/strict");
const path = require("node:path");
const L = require(path.join(__dirname, "../../../../../../webapp/js/agencias-logica.js"));

const QUITO = { lat: -0.1807, lon: -78.4678 };
const AGENCIAS = [
  { codigo: "AGE003", nombre: "Agencia Cumbayá", ciudad: "Quito", latitud: -0.2016, longitud: -78.4324 },
  { codigo: "AGE001", nombre: "Agencia Centro", ciudad: "Quito", latitud: -0.2202, longitud: -78.5123 },
  { codigo: "AGE004", nombre: "Agencia Malecón", ciudad: "Guayaquil", latitud: -2.1962, longitud: -79.8862 },
  { codigo: "AGE002", nombre: "Agencia Norte", ciudad: "Quito", latitud: -0.1518, longitud: -78.4841 },
  { codigo: "AGE009", nombre: "Sin coordenadas", ciudad: "Quito", latitud: 0, longitud: 0 },
];

test("Haversine: Quito to Guayaquil is about 270 km", () => {
  const km = L.distanciaKm(QUITO, { lat: -2.1962, lon: -79.8862 });
  assert.ok(km > 265 && km < 275, String(km));
  assert.equal(L.distanciaKm(QUITO, QUITO), 0);
});

test("agencies with invalid coordinates are left out", () => {
  assert.deepEqual(L.validas(AGENCIAS).map((a) => a.codigo), ["AGE003", "AGE001", "AGE004", "AGE002"]);
  assert.deepEqual(L.validas(null), []);
});

test("with location the list goes from the nearest to the farthest, with the distance", () => {
  const lista = L.ordenarPorDistancia(L.validas(AGENCIAS), QUITO);
  assert.deepEqual(lista.map((a) => a.codigo), ["AGE002", "AGE003", "AGE001", "AGE004"]);
  assert.ok(lista[0].distancia < lista[1].distancia);
  assert.equal(AGENCIAS[0].distancia, undefined, "the original agencies are not modified");
});

test("without location the list goes by city and name", () => {
  assert.deepEqual(L.ordenarPorCiudad(L.validas(AGENCIAS)).map((a) => a.codigo),
    ["AGE004", "AGE001", "AGE003", "AGE002"]);
});

test("the search matches city or name ignoring case and accents", () => {
  const lista = L.validas(AGENCIAS);
  assert.deepEqual(L.filtrar(lista, "cumbaya").map((a) => a.codigo), ["AGE003"]);
  assert.deepEqual(L.filtrar(lista, "GUAYA").map((a) => a.codigo), ["AGE004"]);
  assert.equal(L.filtrar(lista, "  ").length, 4);
  assert.deepEqual(L.filtrar(lista, "Cuenca"), []);
});

test("typed coordinates accept comma or dot and are checked", () => {
  assert.equal(L.leerCoordenada("-0,1807"), -0.1807);
  assert.ok(Number.isNaN(L.leerCoordenada("abc")));
  assert.ok(L.coordenadasValidas(-0.18, -78.46));
  assert.ok(!L.coordenadasValidas(91, 0));
  assert.ok(!L.coordenadasValidas(0, -181));
  assert.ok(!L.coordenadasValidas(0, 0));
  assert.equal(L.MENSAJES.COORDENADAS_INVALIDAS, "Ingrese coordenadas válidas");
});

test("formats of distances and times", () => {
  assert.equal(L.formatoDistancia(0.85), "850 m");
  assert.equal(L.formatoDistancia(3.44), "3.4 km");
  assert.equal(L.formatoMinutos(420), "7 min");
  assert.equal(L.formatoMinutos(3900), "1 h 5 min");
});

test("the OSRM URL goes longitude,latitude and asks for up to three routes", () => {
  assert.equal(L.urlRuta(QUITO, AGENCIAS[1]),
    "https://router.project-osrm.org/route/v1/driving/-78.4678,-0.1807;-78.5123,-0.2202"
    + "?alternatives=3&overview=full&steps=true&geometries=geojson");
});

function ruta(distance, duration) {
  return {
    distance, duration, geometry: { type: "LineString", coordinates: [[-78.46, -0.18], [-78.51, -0.22]] },
    legs: [{ steps: [
      { maneuver: { type: "depart" }, name: "Av. Amazonas", distance: 1200 },
      { maneuver: { type: "turn", modifier: "left" }, name: "Av. Colón", distance: 300 },
      { maneuver: { type: "arrive" }, name: "", distance: 0 },
    ] }],
  };
}

test("the fastest route is the recommended one and the shortest can be another", () => {
  const r = L.resumirRutas({ code: "Ok", routes: [ruta(5200, 900), ruta(4400, 720), ruta(3900, 960), ruta(9000, 2000)] });
  assert.equal(r.estado, "ok");
  assert.equal(r.rutas.length, 3, "at most three routes");
  assert.equal(r.recomendada, 1);
  assert.equal(r.masCorta, 2);
  assert.equal(r.rutas[1].distanciaKm, 4.4);
  assert.equal(r.rutas[1].duracionMin, 12);
  assert.equal(L.etiquetaRuta(r.rutas[1], 1), "Ruta 2: 4.4 km · 12 min");
  assert.deepEqual(r.rutas[0].pasos,
    ["Inicie el recorrido por Av. Amazonas (1.2 km)", "Gire a la izquierda por Av. Colón (300 m)", "Llegue a la agencia"]);
});

test("a single route is the recommended one", () => {
  const r = L.resumirRutas({ code: "Ok", routes: [ruta(4400, 720)] });
  assert.equal(r.rutas.length, 1);
  assert.equal(r.recomendada, 0);
  assert.equal(r.masCorta, 0);
});

test("no road route and OSRM errors are told apart", () => {
  assert.equal(L.resumirRutas({ code: "NoRoute" }).estado, "sinRuta");
  assert.equal(L.resumirRutas({ code: "Ok", routes: [] }).estado, "sinRuta");
  assert.equal(L.resumirRutas({ code: "InvalidQuery" }).estado, "error");
  assert.equal(L.resumirRutas(null).estado, "error");
  assert.equal(L.MENSAJES.SIN_RUTA, "No se encontró una ruta hacia la agencia");
  assert.equal(L.MENSAJES.RUTA_NO_DISPONIBLE, "No fue posible calcular la ruta, intente más tarde");
});

test("roundabout instructions say the exit", () => {
  assert.equal(L.instruccion({ maneuver: { type: "roundabout", exit: 2 }, name: "Av. 6 de Diciembre", distance: 0 }),
    "En la rotonda, tome la 2ª salida por Av. 6 de Diciembre");
});

test("straight and U-turn steps read naturally", () => {
  assert.equal(L.instruccion({ maneuver: { type: "turn", modifier: "straight" }, name: "", distance: 77 }), "Siga recto (77 m)");
  assert.equal(L.instruccion({ maneuver: { type: "continue", modifier: "uturn" }, name: "Av. 6 de Diciembre", distance: 18 }),
    "Dé la vuelta en U por Av. 6 de Diciembre (18 m)");
});
