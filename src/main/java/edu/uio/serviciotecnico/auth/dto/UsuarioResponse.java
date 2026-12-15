package edu.uio.serviciotecnico.auth.dto;

import edu.uio.serviciotecnico.auth.model.Usuario;

import java.time.LocalDateTime;

/** Nunca incluye la contraseña ni su hash. */
public record UsuarioResponse(Long id, String cedula, String username, String nombre, String rol, boolean activo,
                              boolean tieneClave, LocalDateTime creadoEn) {

    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.id(), u.cedula(), u.username(), u.nombre(), u.rol(), u.activo(),
                u.passwordHash() != null, u.creadoEn());
    }
}
