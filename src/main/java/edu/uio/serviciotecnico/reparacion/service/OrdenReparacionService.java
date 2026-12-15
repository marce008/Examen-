package edu.uio.serviciotecnico.reparacion.service;

import edu.uio.serviciotecnico.seguridad.UsuarioAutenticado;
import edu.uio.serviciotecnico.reparacion.dto.FilaOrdenSoap;
import edu.uio.serviciotecnico.reparacion.dto.OrdenReparacionRequest;
import edu.uio.serviciotecnico.reparacion.dto.ResultadoCargaSoap;
import edu.uio.serviciotecnico.reparacion.dto.OrdenReparacionResponse;

import java.util.List;

public interface OrdenReparacionService {

    List<OrdenReparacionResponse> listar(String q, String estado);

    OrdenReparacionResponse buscarPorId(long id);

    OrdenReparacionResponse buscarPorCodigo(String codigo);

    OrdenReparacionResponse crear(OrdenReparacionRequest datos);

    OrdenReparacionResponse actualizar(long id, OrdenReparacionRequest datos);

    void eliminar(long id, UsuarioAutenticado quien);

    ResultadoCargaSoap cargarMasivo(List<FilaOrdenSoap> filas);
}
