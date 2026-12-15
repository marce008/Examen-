package edu.uio.serviciotecnico.reparacion.repository;

import edu.uio.serviciotecnico.comun.AccesoDatosException;
import edu.uio.serviciotecnico.comun.RestriccionesBd;
import edu.uio.serviciotecnico.reparacion.model.OrdenReparacion;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Acceso a la tabla orden_reparacion con JDBC y PreparedStatement. */
@Repository
public class JdbcOrdenReparacionRepository implements OrdenReparacionRepository {

    private static final String SELECT = """
            SELECT o.id, o.codigo, o.cliente_nombre, o.imei, o.fecha_ingreso,
                   o.costo, o.estado, o.marca_id, m.nombre AS marca_nombre,
                   m.garantia_dias AS marca_garantia_dias, o.creado_en
            FROM orden_reparacion o
            JOIN marca m ON m.id = o.marca_id
            """;

    private static final String FILTRO = """
            WHERE (CAST(? AS TEXT) IS NULL
                   OR lower(o.codigo) LIKE '%' || lower(?) || '%'
                   OR lower(o.cliente_nombre) LIKE '%' || lower(?) || '%'
                   OR o.imei LIKE '%' || ? || '%'
                   OR lower(m.nombre) LIKE '%' || lower(?) || '%')
              AND (CAST(? AS TEXT) IS NULL OR o.estado = ?)
            """;

    private final DataSource dataSource;

    public JdbcOrdenReparacionRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<OrdenReparacion> listar(String texto, String estado) {
        String sql = SELECT + FILTRO + " ORDER BY o.fecha_ingreso DESC, o.id DESC";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, texto);
            ps.setString(2, texto);
            ps.setString(3, texto);
            ps.setString(4, texto);
            ps.setString(5, texto);
            ps.setString(6, estado);
            ps.setString(7, estado);
            try (ResultSet rs = ps.executeQuery()) {
                List<OrdenReparacion> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
                return lista;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo listar las órdenes de reparación", e);
        }
    }

    @Override
    public Optional<OrdenReparacion> buscarPorId(long id) {
        return buscarUno(SELECT + " WHERE o.id = ?", id);
    }

    @Override
    public Optional<OrdenReparacion> buscarPorCodigo(String codigo) {
        return buscarUno(SELECT + " WHERE upper(o.codigo) = upper(?)", codigo);
    }

    @Override
    public boolean existePorCodigo(String codigo, Long excluirId) {
        String sql = excluirId == null
                ? "SELECT EXISTS (SELECT 1 FROM orden_reparacion WHERE upper(codigo) = upper(?))"
                : "SELECT EXISTS (SELECT 1 FROM orden_reparacion WHERE upper(codigo) = upper(?) AND id <> ?)";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, codigo);
            if (excluirId != null) {
                ps.setLong(2, excluirId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo verificar el código de la orden", e);
        }
    }

    @Override
    public OrdenReparacion insertar(OrdenReparacion o) {
        String sql = """
                INSERT INTO orden_reparacion (codigo, cliente_nombre, imei, fecha_ingreso, costo, estado, marca_id)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING id""";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, o.codigo());
            ps.setString(2, o.clienteNombre());
            ps.setString(3, o.imei());
            ps.setDate(4, Date.valueOf(o.fechaIngreso()));
            ps.setBigDecimal(5, o.costo());
            ps.setString(6, o.estado());
            ps.setLong(7, o.marcaId());
            long id;
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                id = rs.getLong(1);
            }
            return buscarPorId(id).orElseThrow();
        } catch (SQLException e) {
            throw traducir(e, "No se pudo guardar la orden de reparación");
        }
    }

    @Override
    public void actualizar(OrdenReparacion o) {
        String sql = """
                UPDATE orden_reparacion
                SET codigo = ?, cliente_nombre = ?, imei = ?, fecha_ingreso = ?,
                    costo = ?, estado = ?, marca_id = ?
                WHERE id = ?""";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, o.codigo());
            ps.setString(2, o.clienteNombre());
            ps.setString(3, o.imei());
            ps.setDate(4, Date.valueOf(o.fechaIngreso()));
            ps.setBigDecimal(5, o.costo());
            ps.setString(6, o.estado());
            ps.setLong(7, o.marcaId());
            ps.setLong(8, o.id());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw traducir(e, "No se pudo actualizar la orden de reparación " + o.id());
        }
    }

    @Override
    public boolean eliminar(long id) {
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement("DELETE FROM orden_reparacion WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw traducir(e, "No se pudo eliminar la orden de reparación " + id);
        }
    }

    private Optional<OrdenReparacion> buscarUno(String sql, Object parametro) {
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setObject(1, parametro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo buscar la orden de reparación", e);
        }
    }

    private RuntimeException traducir(SQLException e, String mensaje) {
        RuntimeException negocio = RestriccionesBd.traducir(e);
        return negocio != null ? negocio : new AccesoDatosException(mensaje, e);
    }

    private static OrdenReparacion mapear(ResultSet rs) throws SQLException {
        return new OrdenReparacion(
                rs.getLong("id"),
                rs.getString("codigo"),
                rs.getString("cliente_nombre"),
                rs.getString("imei"),
                rs.getDate("fecha_ingreso").toLocalDate(),
                rs.getBigDecimal("costo"),
                rs.getString("estado"),
                rs.getLong("marca_id"),
                rs.getString("marca_nombre"),
                rs.getInt("marca_garantia_dias"),
                rs.getTimestamp("creado_en").toLocalDateTime());
    }
}
