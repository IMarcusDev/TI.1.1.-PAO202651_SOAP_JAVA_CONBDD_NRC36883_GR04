/*
 * Camera scanner of "Pagar con QR" (html5-qrcode 2.3.8, loaded before this file).
 * A code read by the camera fills the manual entry field and submits that same form
 * (GET /pago-qr?contenido=&solicitud=), so both paths send the payment request of this scan
 * (hidden field "solicitud") and reach the same server-side checks. Without the library, without a camera,
 * outside a secure context (HTTPS or localhost) or when the permission is denied, the camera
 * button is disabled or reports the problem and the manual entry keeps working.
 */
(function () {
  "use strict";

  var activar = document.getElementById("activar-camara");
  var detener = document.getElementById("detener-camara");
  var estado = document.getElementById("estado-camara");
  var lectorBox = document.getElementById("lector");
  var form = document.getElementById("form-qr");
  var campo = document.getElementById("contenido");
  if (!activar || !detener || !estado || !lectorBox || !form || !campo) {
    return;
  }

  function mostrar(mensaje, esError) {
    estado.textContent = mensaje;
    estado.className = "alert " + (esError ? "alert--error" : "alert--info");
    estado.hidden = false;
  }

  function sinCamara(mensaje) {
    activar.disabled = true;
    mostrar(mensaje + " Ingrese el código manualmente.", true);
  }

  if (typeof window.Html5Qrcode === "undefined") {
    sinCamara("El lector de la cámara no está disponible.");
    return;
  }
  if (!window.isSecureContext || !navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
    sinCamara("La cámara requiere una conexión segura (HTTPS o localhost).");
    return;
  }

  var lector = null;
  var leido = false;

  // html5-qrcode rejects with a string such as "NotAllowedError: Permission denied"
  function mensajeDeError(error) {
    var texto = String(error && error.name ? error.name : error);
    if (/NotAllowed|Permission/i.test(texto)) {
      return "No se concedió permiso para usar la cámara.";
    }
    if (/NotFound|Overconstrained|NotReadable/i.test(texto)) {
      return "No se encontró una cámara disponible.";
    }
    return "No se pudo iniciar la cámara.";
  }

  function apagar() {
    detener.hidden = true;
    activar.disabled = false;
    lectorBox.hidden = true;
    if (lector && lector.isScanning) {
      return lector.stop().catch(function () { /* already stopped */ });
    }
    return Promise.resolve();
  }

  function alLeer(texto) {
    if (leido) {
      return;
    }
    leido = true;
    apagar().then(function () {
      campo.value = texto;
      form.submit();
    });
  }

  activar.addEventListener("click", function () {
    activar.disabled = true;
    leido = false;
    lectorBox.hidden = false;
    lector = lector || new window.Html5Qrcode("lector");
    lector.start(
      { facingMode: "environment" },
      { fps: 10, qrbox: { width: 240, height: 240 } },
      alLeer,
      function () { /* no code in this frame: keep scanning */ }
    ).then(function () {
      detener.hidden = false;
      mostrar("Apunte la cámara al código QR del comercio.", false);
    }).catch(function (error) {
      apagar();
      mostrar(mensajeDeError(error) + " Ingrese el código manualmente.", true);
    });
  });

  detener.addEventListener("click", function () {
    apagar();
    estado.hidden = true;
  });
})();
