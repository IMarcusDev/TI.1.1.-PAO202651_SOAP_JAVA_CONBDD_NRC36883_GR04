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

  // revisado y aprobado por Marcos Escobar: mensaje del ECUD13 (permiso negado, sin cámara o sin lector)
  var SIN_CAMARA = "No se pudo acceder a la cámara.";

  function sinCamara(mensaje) {
    activar.disabled = true;
    mostrar(mensaje + " Ingrese el código manualmente.", true);
  }

  if (typeof window.Html5Qrcode === "undefined") {
    sinCamara(SIN_CAMARA);
    return;
  }
  if (!window.isSecureContext || !navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
    sinCamara(SIN_CAMARA + " La página necesita HTTPS o localhost.");
    return;
  }

  var lector = null;
  var leido = false;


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
    }).catch(function () {
      apagar();
      mostrar(SIN_CAMARA + " Ingrese el código manualmente.", true);
    });
  });

  detener.addEventListener("click", function () {
    apagar();
    estado.hidden = true;
  });
})();
