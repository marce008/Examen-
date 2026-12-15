package edu.uio.serviciotecnico.reparacion.repository;

import edu.uio.serviciotecnico.comun.AccesoDatosException;
import edu.uio.serviciotecnico.comun.RestriccionesBd;
import edu.uio.serviciotecnico.reparacion.model.Marca;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Acceso a la tabla marca con JDBC y PreparedStatement. */
@Repository
public class JdbcMarcaRepository implements MarcaRepository {

    private final DataSource dataSource;

    public JdbcMarcaRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Marca> listar() {
        String sql = "SELECT id, nombre, garantia_dias, creado_en FROM marca ORDER BY nombre, id";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Marca> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo listar las marcas", e);
        }
    }

    @Override
    public Optional<Marca> buscarPorId(long id) {
        String sql = "SELECT id, nombre, garantia_dias, creado_en FROM marca WHERE id = ?";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo buscar la marca " + id, e);
        }
    }

    @Override
    public boolean existePorNombre(String nombre) {
        String sql = "SELECT EXISTS (SELECT 1 FROM marca WHERE lower(nombre) = lower(?))";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo verificar el nombre de la marca", e);
        }
    }

    @Override
    public Marca insertar(Marca marca) {
        String sql = "INSERT INTO marca (nombre, garantia_dias) VALUES (?, ?) RETURNING id";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, marca.nombre());
            ps.setInt(2, marca.garantiaDias());
            long id;
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                id = rs.getLong(1);
            }
            return buscarPorId(id).orElseThrow();
        } catch (SQLException e) {
            RuntimeException negocio = RestriccionesBd.traducir(e);
            throw negocio != null ? negocio : new AccesoDatosException("No se pudo guardar la marca", e);
        }
    }

    private static Marca mapear(ResultSet rs) throws SQLException {
        return new Marca(
                rs.getLong("id"),
                rs.getString("nombre"),
                rs.getInt("garantia_dias"),
                rs.getTimestamp("creado_en").toLocalDateTime());
    }
}
