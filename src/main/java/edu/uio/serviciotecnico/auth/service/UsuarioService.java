package edu.uio.serviciotecnico.auth.service;

import edu.uio.serviciotecnico.auth.dto.RegistroRequest;
import edu.uio.serviciotecnico.auth.dto.UsuarioRequest;
import edu.uio.serviciotecnico.auth.dto.UsuarioResponse;
import edu.uio.serviciotecnico.seguridad.UsuarioAutenticado;

import java.util.List;

public interface UsuarioService {

    List<UsuarioResponse> listar(UsuarioAutenticado quien);

    UsuarioResponse registrar(UsuarioRequest datos, UsuarioAutenticado quien);

    /** Registro público desde la pantalla de ingreso: siempre crea un TECNICO activo. */
    UsuarioResponse registrarCuenta(RegistroRequest datos);

    UsuarioResponse cambiarActivo(long id, boolean activo, UsuarioAutenticado quien);
}
