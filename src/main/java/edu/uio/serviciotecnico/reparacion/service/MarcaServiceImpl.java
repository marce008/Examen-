package edu.uio.serviciotecnico.reparacion.service;

import edu.uio.serviciotecnico.comun.ConflictoException;
import edu.uio.serviciotecnico.comun.RecursoNoEncontradoException;
import edu.uio.serviciotecnico.reparacion.dto.MarcaRequest;
import edu.uio.serviciotecnico.reparacion.dto.MarcaResponse;
import edu.uio.serviciotecnico.reparacion.model.Marca;
import edu.uio.serviciotecnico.reparacion.repository.MarcaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MarcaServiceImpl implements MarcaService {

    private final MarcaRepository marcas;

    public MarcaServiceImpl(MarcaRepository marcas) {
        this.marcas = marcas;
    }

    @Override
    public List<MarcaResponse> listar() {
        return marcas.listar().stream().map(MarcaResponse::de).toList();
    }

    @Override
    public MarcaResponse buscarPorId(long id) {
        return marcas.buscarPorId(id)
                .map(MarcaResponse::de)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la marca " + id + "."));
    }

    @Override
    public MarcaResponse crear(MarcaRequest datos) {
        String nombre = datos.nombre().trim();
        if (marcas.existePorNombre(nombre)) {
            throw new ConflictoException("nombre", "Ya existe una marca con ese nombre.");
        }
        Marca guardada = marcas.insertar(new Marca(null, nombre, datos.garantiaDias(), null));
        return MarcaResponse.de(guardada);
    }
}
