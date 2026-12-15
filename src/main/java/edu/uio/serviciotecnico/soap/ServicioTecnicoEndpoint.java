package edu.uio.serviciotecnico.soap;

import edu.uio.serviciotecnico.comun.RecursoNoEncontradoException;
import edu.uio.serviciotecnico.comun.ValidacionException;
import edu.uio.serviciotecnico.reparacion.dto.FilaOrdenSoap;
import edu.uio.serviciotecnico.reparacion.dto.OrdenReparacionResponse;
import edu.uio.serviciotecnico.reparacion.dto.ResultadoCargaSoap;
import edu.uio.serviciotecnico.reparacion.dto.ResultadoFilaSoap;
import edu.uio.serviciotecnico.reparacion.service.OrdenReparacionService;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Endpoint SOAP para el módulo Servicio Técnico de Celulares (Tema 8).
 * Llama al MISMO OrdenReparacionService que usa el Controller REST.
 */
@Endpoint
public class ServicioTecnicoEndpoint {

    private static final DocumentBuilderFactory FABRICA_XML = DocumentBuilderFactory.newInstance();
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final OrdenReparacionService ordenService;

    public ServicioTecnicoEndpoint(OrdenReparacionService ordenService) {
        this.ordenService = ordenService;
    }

    @PayloadRoot(namespace = SoapConfig.NAMESPACE, localPart = "consultarOrdenReparacionPorCodigoRequest")
    @ResponsePayload
    public Element consultarOrdenReparacionPorCodigo(@RequestPayload Element solicitud) {
        String codigo = texto(solicitud, "codigo");
        if (codigo == null || codigo.isBlank()) {
            throw new SolicitudSoapInvalidaException(
                    "El código es obligatorio.",
                    Map.of("codigo", "Debes enviar el código de la orden (ej. REP-0001)."));
        }
        try {
            OrdenReparacionResponse orden = ordenService.buscarPorCodigo(codigo);
            return construirRespuesta(orden);
        } catch (ValidacionException e) {
            throw new SolicitudSoapInvalidaException(e.getMessage(), e.getErrores());
        } catch (RecursoNoEncontradoException e) {
            throw new SolicitudSoapInvalidaException(e.getMessage(), Map.of("codigo", e.getMessage()));
        }
    }

    private Element construirRespuesta(OrdenReparacionResponse o) {
        try {
            Document doc = FABRICA_XML.newDocumentBuilder().newDocument();
            Element raiz = doc.createElementNS(SoapConfig.NAMESPACE, "consultarOrdenReparacionPorCodigoResponse");
            Element ordenEl = doc.createElementNS(SoapConfig.NAMESPACE, "orden");
            raiz.appendChild(ordenEl);

            agregar(doc, ordenEl, "id", String.valueOf(o.id()));
            agregar(doc, ordenEl, "codigo", o.codigo());
            agregar(doc, ordenEl, "clienteNombre", o.clienteNombre());
            agregar(doc, ordenEl, "imei", o.imei());
            agregar(doc, ordenEl, "fechaIngreso", o.fechaIngreso().toString());
            agregar(doc, ordenEl, "costo", o.costo().toPlainString());
            agregar(doc, ordenEl, "estado", o.estado());
            agregar(doc, ordenEl, "marcaId", String.valueOf(o.marcaId()));
            agregar(doc, ordenEl, "marcaNombre", o.marcaNombre());
            agregar(doc, ordenEl, "marcaGarantiaDias", String.valueOf(o.marcaGarantiaDias()));
            agregar(doc, ordenEl, "creadoEn", FECHA_HORA.format(o.creadoEn()));
            return raiz;
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("No se pudo construir la respuesta SOAP", e);
        }
    }

    private static void agregar(Document doc, Element padre, String nombre, String valor) {
        Element el = doc.createElementNS(SoapConfig.NAMESPACE, nombre);
        el.setTextContent(valor == null ? "" : valor);
        padre.appendChild(el);
    }

    private static String texto(Element padre, String nombre) {
        NodeList lista = padre.getElementsByTagNameNS("*", nombre);
        return lista.getLength() == 0 ? null : lista.item(0).getTextContent();
    }

    @PayloadRoot(namespace = SoapConfig.NAMESPACE, localPart = "cargarOrdenesRequest")
    @ResponsePayload
    public Element cargarOrdenes(@RequestPayload Element solicitud) {
        NodeList nodos = solicitud.getElementsByTagNameNS("*", "orden");
        if (nodos.getLength() == 0) {
            throw new SolicitudSoapInvalidaException("La solicitud no trae ningún elemento <orden>.");
        }
        if (nodos.getLength() > 500) {
            throw new SolicitudSoapInvalidaException("Máximo 500 órdenes por lote.");
        }

        List<FilaOrdenSoap> filas = new ArrayList<>(nodos.getLength());
        for (int i = 0; i < nodos.getLength(); i++) {
            Element el = (Element) nodos.item(i);
            String filaTxt = texto(el, "fila");
            int fila = filaTxt != null && !filaTxt.isBlank() ? Integer.parseInt(filaTxt.trim()) : (i + 1);
            String costoTxt = texto(el, "costo");
            BigDecimal costo = costoTxt != null && !costoTxt.isBlank() ? new BigDecimal(costoTxt.trim()) : null;

            filas.add(new FilaOrdenSoap(
                    fila,
                    texto(el, "codigo"),
                    texto(el, "clienteNombre"),
                    texto(el, "imei"),
                    texto(el, "fechaIngreso"),
                    costo,
                    texto(el, "estado"),
                    texto(el, "marcaNombre")));
        }

        ResultadoCargaSoap res = ordenService.cargarMasivo(filas);

        try {
            Document doc = FABRICA_XML.newDocumentBuilder().newDocument();
            Element raiz = doc.createElementNS(SoapConfig.NAMESPACE, "cargarOrdenesResponse");
            agregar(doc, raiz, "procesados", String.valueOf(res.resultados().size()));
            agregar(doc, raiz, "correctos", String.valueOf(res.correctos()));
            agregar(doc, raiz, "errores", String.valueOf(res.resultados().size() - res.correctos()));
            agregar(doc, raiz, "tiempoServidorMs", String.format(Locale.US, "%.2f", res.tiempoServidorMs()));

            for (ResultadoFilaSoap r : res.resultados()) {
                Element item = doc.createElementNS(SoapConfig.NAMESPACE, "resultado");
                raiz.appendChild(item);
                agregar(doc, item, "fila", String.valueOf(r.fila()));
                agregar(doc, item, "estado", r.correcto() ? "OK" : "ERROR");
                if (r.id() != null) {
                    agregar(doc, item, "id", String.valueOf(r.id()));
                }
                if (r.mensaje() != null) {
                    agregar(doc, item, "mensaje", r.mensaje());
                }
            }
            return raiz;
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("No se pudo construir cargarOrdenesResponse", e);
        }
    }
}
