package edu.uio.serviciotecnico.reparacion.repository;

import edu.uio.serviciotecnico.reparacion.model.OrdenReparacion;

import java.util.List;
import java.util.Optional;

public interface OrdenReparacionRepository {

    List<OrdenReparacion> listar(String texto, String estado);

    Optional<OrdenReparacion> buscarPorId(long id);

    Optional<OrdenReparacion> buscarPorCodigo(String codigo);

    boolean existePorCodigo(String codigo, Long excluirId);

    OrdenReparacion insertar(OrdenReparacion orden);

    void actualizar(OrdenReparacion orden);

    boolean eliminar(long id);
}
