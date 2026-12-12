package ec.edu.monster.ws;

import ec.edu.monster.controladores.ConversionController;
import ec.edu.monster.modelos.dto.ConsultaMonedasResponseDTO;
import ec.edu.monster.modelos.dto.ConversionResponseDTO;
import ec.edu.monster.modelos.dto.MonedaDTO;
import ec.edu.monster.modelos.enums.EstadosEnum;
import ec.edu.monster.servicios.TokenService;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import java.math.BigDecimal;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/**
 * Conversión de moneda (RQF-010 y RQF-011). listarMonedas es pública; convertirMonto
 * recibe el token. La tasa la obtiene el servidor; los errores vuelven con estado ERROR.
 */
@WebService(serviceName = "ConversionWebService")
public class ConversionWebService {
  @WebMethod(operationName = "listarMonedas")
  public ConsultaMonedasResponseDTO listarMonedas() {
    ConsultaMonedasResponseDTO respuesta = new ConsultaMonedasResponseDTO(
      EstadosEnum.OK, ConversionController.MONEDAS_OK
    );
    for (Map.Entry<String, String> m : ConversionController.listarMonedas().entrySet())
      respuesta.getMonedas().add(new MonedaDTO(m.getKey(), m.getValue()));
    return respuesta;
  }

  @WebMethod(operationName = "convertirMonto")
  public ConversionResponseDTO convertirMonto(
    @WebParam(name = "token") String token,
    @WebParam(name = "cuenta") String cuenta,
    @WebParam(name = "importe") BigDecimal importe,
    @WebParam(name = "monedaDestino") String monedaDestino
  ) {
    try {
      return ConversionResponseDTO.desde(
        ConversionController.convertirMonto(TokenService.getSesion(token), cuenta, importe, monedaDestino)
      );
    } catch (Exception e) {
      return new ConversionResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage());
    }
  }
}
