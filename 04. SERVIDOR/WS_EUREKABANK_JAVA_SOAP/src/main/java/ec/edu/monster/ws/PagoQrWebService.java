package ec.edu.monster.ws;

import ec.edu.monster.controladores.PagoQrController;
import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.data.PagoRealizado;
import ec.edu.monster.modelos.dto.ComercioDTO;
import ec.edu.monster.modelos.dto.ConsultaEstablecimientosResponseDTO;
import ec.edu.monster.modelos.dto.ConsultaQrResponseDTO;
import ec.edu.monster.modelos.dto.EstablecimientoDTO;
import ec.edu.monster.modelos.dto.EstablecimientoResponseDTO;
import ec.edu.monster.modelos.dto.HistorialPagosResponseDTO;
import ec.edu.monster.modelos.dto.MovimientoDTO;
import ec.edu.monster.modelos.dto.PagoDTO;
import ec.edu.monster.modelos.dto.PagoResponseDTO;
import ec.edu.monster.modelos.enums.EstadosEnum;
import ec.edu.monster.servicios.TokenService;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import java.math.BigDecimal;

/**
 * Pagos con códigos QR (RF11 a RF21). Todas las operaciones reciben primero el token
 * de la sesión; los errores se devuelven con estado ERROR y el mensaje en español.
 */
@WebService(serviceName = "PagoQrWebService")
public class PagoQrWebService {
  // Solo Empleado. Crea el establecimiento y su QR activo.
  @WebMethod(operationName = "registrarEstablecimiento")
  public EstablecimientoResponseDTO registrarEstablecimiento(
    @WebParam(name = "token") String token,
    @WebParam(name = "nombre") String nombre,
    @WebParam(name = "ruc") String ruc,
    @WebParam(name = "direccion") String direccion,
    @WebParam(name = "telefono") String telefono,
    @WebParam(name = "correo") String correo,
    @WebParam(name = "cuentaReceptora") String cuentaReceptora
  ) {
    try {
      Establecimiento e = PagoQrController.registrarEstablecimiento(
        TokenService.getSesion(token), nombre, ruc, direccion, telefono, correo, cuentaReceptora
      );
      EstablecimientoResponseDTO respuesta = new EstablecimientoResponseDTO(
        EstadosEnum.OK, "Establecimiento registrado correctamente"
      );
      respuesta.setEstablecimiento(EstablecimientoDTO.desde(e));
      return respuesta;
    } catch (Exception e) {
      return new EstablecimientoResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage());
    }
  }

  // Solo Empleado.
  @WebMethod(operationName = "listarEstablecimientos")
  public ConsultaEstablecimientosResponseDTO listarEstablecimientos(
    @WebParam(name = "token") String token
  ) {
    try {
      ConsultaEstablecimientosResponseDTO respuesta = new ConsultaEstablecimientosResponseDTO(
        EstadosEnum.OK, "Consulta de establecimientos exitosa"
      );
      for (Establecimiento e : PagoQrController.listarEstablecimientos(TokenService.getSesion(token)))
        respuesta.getEstablecimientos().add(EstablecimientoDTO.desde(e));
      return respuesta;
    } catch (Exception e) {
      return new ConsultaEstablecimientosResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage());
    }
  }

  // Cualquier sesión. Devuelve solo los datos públicos del comercio.
  @WebMethod(operationName = "consultarQr")
  public ConsultaQrResponseDTO consultarQr(
    @WebParam(name = "token") String token,
    @WebParam(name = "contenidoQr") String contenidoQr
  ) {
    try {
      Establecimiento e = PagoQrController.consultarQr(TokenService.getSesion(token), contenidoQr);
      ConsultaQrResponseDTO respuesta = new ConsultaQrResponseDTO(EstadosEnum.OK, "Código QR válido");
      respuesta.setComercio(ComercioDTO.desde(e));
      return respuesta;
    } catch (Exception e) {
      return new ConsultaQrResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage());
    }
  }

  // Solo Cliente; paga desde la cuenta de su sesión. La misma claveIdempotencia
  // devuelve el pago original sin debitar otra vez.
  @WebMethod(operationName = "pagarQr")
  public PagoResponseDTO pagarQr(
    @WebParam(name = "token") String token,
    @WebParam(name = "contenidoQr") String contenidoQr,
    @WebParam(name = "importe") BigDecimal importe,
    @WebParam(name = "claveIdempotencia") String claveIdempotencia
  ) {
    try {
      PagoRealizado realizado = PagoQrController.pagarQr(
        TokenService.getSesion(token), contenidoQr, importe, claveIdempotencia
      );
      return comprobante(
        realizado, realizado.repetido() ? "El pago ya fue registrado anteriormente" : "Pago realizado correctamente"
      );
    } catch (Exception e) {
      return new PagoResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage());
    }
  }

  // Cliente: solo sus pagos. Empleado: cualquiera.
  @WebMethod(operationName = "consultarPago")
  public PagoResponseDTO consultarPago(
    @WebParam(name = "token") String token,
    @WebParam(name = "referencia") String referencia
  ) {
    try {
      Pago pago = PagoQrController.consultarPago(TokenService.getSesion(token), referencia);
      PagoResponseDTO respuesta = new PagoResponseDTO(EstadosEnum.OK, "Consulta de pago exitosa");
      respuesta.setPago(PagoDTO.desde(pago));
      return respuesta;
    } catch (Exception e) {
      return new PagoResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage());
    }
  }

  // Cliente: siempre su cuenta (ignora el parámetro). Empleado: la cuenta indicada o,
  // si está vacía, los últimos pagos de todas. Del más reciente al más antiguo.
  @WebMethod(operationName = "historialPagos")
  public HistorialPagosResponseDTO historialPagos(
    @WebParam(name = "token") String token,
    @WebParam(name = "cuenta") String cuenta
  ) {
    try {
      HistorialPagosResponseDTO respuesta = new HistorialPagosResponseDTO(EstadosEnum.OK, "Consulta de pagos exitosa");
      for (Pago p : PagoQrController.historialPagos(TokenService.getSesion(token), cuenta))
        respuesta.getPagos().add(PagoDTO.desde(p));
      return respuesta;
    } catch (Exception e) {
      return new HistorialPagosResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage());
    }
  }

  // Solo Empleado. Devuelve el dinero al cliente y deja el pago ANULADO (una sola vez).
  @WebMethod(operationName = "anularPago")
  public PagoResponseDTO anularPago(
    @WebParam(name = "token") String token,
    @WebParam(name = "referencia") String referencia,
    @WebParam(name = "motivo") String motivo
  ) {
    try {
      return comprobante(
        PagoQrController.anularPago(TokenService.getSesion(token), referencia, motivo), "Pago anulado correctamente"
      );
    } catch (Exception e) {
      return new PagoResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage());
    }
  }

  private static PagoResponseDTO comprobante(PagoRealizado realizado, String mensaje) {
    PagoDTO dto = PagoDTO.desde(realizado.pago());
    dto.setNuevoSaldo(MovimientoDTO.monto(realizado.nuevoSaldo()));

    PagoResponseDTO respuesta = new PagoResponseDTO(EstadosEnum.OK, mensaje);
    respuesta.setPago(dto);
    return respuesta;
  }
}
