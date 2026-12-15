package edu.uio.serviciotecnico.reparacion.service;

import edu.uio.serviciotecnico.comun.AccesoDenegadoException;
import edu.uio.serviciotecnico.comun.ConflictoException;
import edu.uio.serviciotecnico.comun.RecursoNoEncontradoException;
import edu.uio.serviciotecnico.comun.ValidacionException;
import edu.uio.serviciotecnico.seguridad.UsuarioAutenticado;
import edu.uio.serviciotecnico.reparacion.dto.FilaOrdenSoap;
import edu.uio.serviciotecnico.reparacion.dto.OrdenReparacionRequest;
import edu.uio.serviciotecnico.reparacion.dto.ResultadoCargaSoap;
import edu.uio.serviciotecnico.reparacion.dto.ResultadoFilaSoap;
import edu.uio.serviciotecnico.reparacion.model.Marca;
import edu.uio.serviciotecnico.reparacion.dto.OrdenReparacionResponse;
import edu.uio.serviciotecnico.reparacion.model.OrdenReparacion;
import edu.uio.serviciotecnico.reparacion.repository.MarcaRepository;
import edu.uio.serviciotecnico.reparacion.repository.OrdenReparacionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Reglas de negocio del servicio técnico de celulares:
 * - El código es único (409 si se repite).
 * - La marca debe existir (400 si no existe).
 * - Una orden en estado ENTREGADA no se puede editar ni eliminar (409).
 * - Solo el rol ADMIN puede eliminar órdenes (403 para otro rol).
 */
@Service
public class OrdenReparacionServiceImpl implements OrdenReparacionService {

    private static final String ESTADO_ENTREGADA = "ENTREGADA";

    private final OrdenReparacionRepository ordenes;
    private final MarcaRepository marcas;

    public OrdenReparacionServiceImpl(OrdenReparacionRepository ordenes, MarcaRepository marcas) {
        this.ordenes = ordenes;
        this.marcas = marcas;
    }

    @Override
    public List<OrdenReparacionResponse> listar(String q, String estado) {
        String texto = q != null && !q.isBlank() ? q.trim() : null;
        String est = estado != null && !estado.isBlank() ? estado.trim().toUpperCase() : null;
        return ordenes.listar(texto, est).stream().map(OrdenReparacionResponse::de).toList();
    }

    @Override
    public OrdenReparacionResponse buscarPorId(long id) {
        return ordenes.buscarPorId(id)
                .map(OrdenReparacionResponse::de)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la orden de reparación " + id + "."));
    }

    @Override
    public OrdenReparacionResponse buscarPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new ValidacionException("codigo", "El código de la orden es obligatorio.");
        }
        return ordenes.buscarPorCodigo(codigo.trim().toUpperCase())
                .map(OrdenReparacionResponse::de)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe ninguna orden de reparación con el código " + codigo.trim().toUpperCase() + "."));
    }

    @Override
    public OrdenReparacionResponse crear(OrdenReparacionRequest datos) {
        String codigo = datos.codigo().trim().toUpperCase();
        validarMarcaExiste(datos.marcaId());
        if (ordenes.existePorCodigo(codigo, null)) {
            throw new ConflictoException("codigo", "Ya existe una orden de reparación con el código " + codigo + ".");
        }
        OrdenReparacion nueva = new OrdenReparacion(
                null,
                codigo,
                datos.clienteNombre().trim(),
                datos.imei().trim(),
                datos.fechaIngreso(),
                datos.costo(),
                datos.estado().trim().toUpperCase(),
                datos.marcaId(),
                null,
                0,
                null);
        return OrdenReparacionResponse.de(ordenes.insertar(nueva));
    }

    @Override
    public OrdenReparacionResponse actualizar(long id, OrdenReparacionRequest datos) {
        OrdenReparacion actual = ordenes.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la orden de reparación " + id + "."));
        if (ESTADO_ENTREGADA.equals(actual.estado())) {
            throw new ConflictoException("Una orden en estado ENTREGADA no se puede editar.");
        }
        String codigo = datos.codigo().trim().toUpperCase();
        validarMarcaExiste(datos.marcaId());
        if (ordenes.existePorCodigo(codigo, id)) {
            throw new ConflictoException("codigo", "Ya existe otra orden de reparación con el código " + codigo + ".");
        }
        OrdenReparacion editada = new OrdenReparacion(
                id,
                codigo,
                datos.clienteNombre().trim(),
                datos.imei().trim(),
                datos.fechaIngreso(),
                datos.costo(),
                datos.estado().trim().toUpperCase(),
                datos.marcaId(),
                actual.marcaNombre(),
                actual.marcaGarantiaDias(),
                actual.creadoEn());
        ordenes.actualizar(editada);
        return buscarPorId(id);
    }

    @Override
    public void eliminar(long id, UsuarioAutenticado quien) {
        if (quien == null || !"ADMIN".equals(quien.rol())) {
            throw new AccesoDenegadoException("Solo un administrador puede eliminar órdenes de reparación.");
        }
        OrdenReparacion actual = ordenes.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la orden de reparación " + id + "."));
        if (ESTADO_ENTREGADA.equals(actual.estado())) {
            throw new ConflictoException("Una orden en estado ENTREGADA no se puede eliminar.");
        }
        ordenes.eliminar(id);
    }

    private void validarMarcaExiste(long marcaId) {
        if (marcas.buscarPorId(marcaId).isEmpty()) {
            throw new ValidacionException("marcaId", "La marca seleccionada no existe.");
        }
    }

    @Override
    public ResultadoCargaSoap cargarMasivo(List<FilaOrdenSoap> filas) {
        long inicio = System.nanoTime();
        List<ResultadoFilaSoap> resultados = new ArrayList<>(filas.size());
        int correctos = 0;

        Map<String, Long> marcasPorNombre = new HashMap<>();
        for (Marca m : marcas.listar()) {
            marcasPorNombre.put(m.nombre().trim().toLowerCase(), m.id());
        }
        Set<String> codigosEnLote = new HashSet<>();

        for (FilaOrdenSoap f : filas) {
            try {
                if (f.codigo() == null || !f.codigo().trim().toUpperCase().matches("^REP-[0-9]{4}$")) {
                    throw new ValidacionException("codigo", "Código inválido (formato REP-0001).");
                }
                String codigoNorm = f.codigo().trim().toUpperCase();
                if (!codigosEnLote.add(codigoNorm)) {
                    throw new ConflictoException("codigo", "Código duplicado en el archivo CSV: " + codigoNorm + ".");
                }
                if (f.clienteNombre() == null || f.clienteNombre().trim().length() < 2) {
                    throw new ValidacionException("clienteNombre", "Nombre del cliente inválido.");
                }
                if (f.imei() == null || !f.imei().trim().matches("^[0-9]{15}$")) {
                    throw new ValidacionException("imei", "El IMEI debe tener 15 dígitos.");
                }
                if (f.costo() == null || f.costo().compareTo(BigDecimal.ZERO) < 0) {
                    throw new ValidacionException("costo", "El costo no puede ser negativo.");
                }
                String estado = f.estado() == null ? "" : f.estado().trim().toUpperCase();
                if (!estado.matches("^(RECIBIDA|REPARADA|ENTREGADA)$")) {
                    throw new ValidacionException("estado", "Estado debe ser RECIBIDA, REPARADA o ENTREGADA.");
                }
                if (f.fechaIngreso() == null || f.fechaIngreso().isBlank()) {
                    throw new ValidacionException("fechaIngreso", "La fecha de ingreso es obligatoria.");
                }
                LocalDate fecha = LocalDate.parse(f.fechaIngreso().trim());

                String nombreMarca = f.marcaNombre() == null ? "" : f.marcaNombre().trim();
                if (nombreMarca.length() < 2) {
                    throw new ValidacionException("marcaNombre", "La marca es obligatoria.");
                }
                Long marcaId = marcasPorNombre.get(nombreMarca.toLowerCase());
                if (marcaId == null) {
                    Marca creada = marcas.insertar(new Marca(null, nombreMarca, 180, null));
                    marcaId = creada.id();
                    marcasPorNombre.put(nombreMarca.toLowerCase(), marcaId);
                }

                OrdenReparacionResponse guardada = crear(new OrdenReparacionRequest(
                        f.codigo().trim().toUpperCase(),
                        f.clienteNombre().trim(),
                        f.imei().trim(),
                        fecha,
                        f.costo(),
                        estado,
                        marcaId));

                correctos++;
                resultados.add(new ResultadoFilaSoap(f.fila(), true, guardada.id(), "Registrada: " + guardada.codigo()));
            } catch (Exception e) {
                resultados.add(new ResultadoFilaSoap(f.fila(), false, null, e.getMessage()));
            }
        }

        double ms = (System.nanoTime() - inicio) / 1_000_000.0;
        return new ResultadoCargaSoap(resultados, correctos, ms);
    }
}
