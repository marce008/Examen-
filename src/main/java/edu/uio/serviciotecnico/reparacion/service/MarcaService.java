package edu.uio.serviciotecnico.reparacion.service;

import edu.uio.serviciotecnico.reparacion.dto.MarcaRequest;
import edu.uio.serviciotecnico.reparacion.dto.MarcaResponse;

import java.util.List;

public interface MarcaService {

    List<MarcaResponse> listar();

    MarcaResponse buscarPorId(long id);

    MarcaResponse crear(MarcaRequest datos);
}
