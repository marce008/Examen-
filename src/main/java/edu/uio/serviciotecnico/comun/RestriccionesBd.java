package edu.uio.serviciotecnico.comun;

import java.sql.SQLException;
import java.util.Map;

/**
 * Tercera barrera de validación: traduce violaciones de UNIQUE, CHECK o FK de PostgreSQL
 * a errores 409 Conflict con mensajes claros.
 */
public final class RestriccionesBd {

    private static final String UNICO = "23505";
    private static final String CLAVE_FORANEA = "23503";
    private static final String CHECK = "23514";

    private static final Map<String, String[]> MENSAJES = Map.ofEntries(
            Map.entry("uq_marca_nombre", new String[]{"nombre", "Ya existe una marca con ese nombre."}),
            Map.entry("ck_marca_nombre", new String[]{"nombre", "El nombre de la marca debe tener al menos 2 caracteres."}),
            Map.entry("ck_marca_garantia", new String[]{"garantiaDias", "La garantía debe estar entre 0 y 365 días."}),
            Map.entry("uq_orden_codigo", new String[]{"codigo", "Ya existe una orden de reparación con ese código."}),
            Map.entry("ck_orden_codigo", new String[]{"codigo", "El código debe tener formato REP-0001."}),
            Map.entry("ck_orden_cliente", new String[]{"clienteNombre", "El nombre del cliente debe tener al menos 2 caracteres."}),
            Map.entry("ck_orden_imei", new String[]{"imei", "El IMEI debe tener exactamente 15 dígitos."}),
            Map.entry("ck_orden_costo", new String[]{"costo", "El costo no puede ser negativo."}),
            Map.entry("ck_orden_estado", new String[]{"estado", "El estado debe ser RECIBIDA, REPARADA o ENTREGADA."}),
            Map.entry("uq_usuario_username", new String[]{"username", "Ese nombre de usuario ya existe."}),
            Map.entry("uq_usuario_cedula", new String[]{"cedula", "Ya existe un usuario con esa cédula."}),
            Map.entry("ck_usuario_cedula", new String[]{"cedula", "La cédula debe tener 10 dígitos."}));

    private RestriccionesBd() {
    }

    public static boolean faltaEsquema(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException s && ("42P01".equals(s.getSQLState()) || "42703".equals(s.getSQLState()))) {
                return true;
            }
        }
        return false;
    }

    public static RuntimeException traducir(SQLException e) {
        String estado = e.getSQLState();
        if (!UNICO.equals(estado) && !CHECK.equals(estado) && !CLAVE_FORANEA.equals(estado)) {
            return null;
        }
        String detalle = e.getMessage() == null ? "" : e.getMessage();
        for (Map.Entry<String, String[]> m : MENSAJES.entrySet()) {
            if (detalle.contains(m.getKey())) {
                return new ConflictoException(m.getValue()[0], m.getValue()[1]);
            }
        }
        if (CLAVE_FORANEA.equals(estado)) {
            return new ConflictoException("El registro está relacionado con otros datos y no se puede modificar así.");
        }
        return new ConflictoException("Los datos no cumplen una regla de la base de datos.");
    }
}
