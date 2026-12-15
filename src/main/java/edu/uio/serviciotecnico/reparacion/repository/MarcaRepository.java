package edu.uio.serviciotecnico.reparacion.repository;

import edu.uio.serviciotecnico.reparacion.model.Marca;

import java.util.List;
import java.util.Optional;

public interface MarcaRepository {

    List<Marca> listar();

    Optional<Marca> buscarPorId(long id);

    boolean existePorNombre(String nombre);

    Marca insertar(Marca marca);
}
