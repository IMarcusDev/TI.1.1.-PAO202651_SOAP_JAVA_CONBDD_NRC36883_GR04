/* Print button of the QR payment receipt (no inline script). */
(function () {
  "use strict";
  var boton = document.getElementById("imprimir");
  if (boton) {
    boton.addEventListener("click", function () {
      window.print();
    });
  }
})();
