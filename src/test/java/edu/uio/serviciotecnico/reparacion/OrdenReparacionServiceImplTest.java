package edu.uio.serviciotecnico.reparacion;

import edu.uio.serviciotecnico.comun.AccesoDenegadoException;
import edu.uio.serviciotecnico.comun.ConflictoException;
import edu.uio.serviciotecnico.comun.RecursoNoEncontradoException;
import edu.uio.serviciotecnico.seguridad.UsuarioAutenticado;
import edu.uio.serviciotecnico.reparacion.dto.OrdenReparacionRequest;
import edu.uio.serviciotecnico.reparacion.model.Marca;
import edu.uio.serviciotecnico.reparacion.model.OrdenReparacion;
import edu.uio.serviciotecnico.reparacion.repository.MarcaRepository;
import edu.uio.serviciotecnico.reparacion.repository.OrdenReparacionRepository;
import edu.uio.serviciotecnico.reparacion.service.OrdenReparacionServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrdenReparacionServiceImplTest {

    private static final Marca SAMSUNG = new Marca(1L, "Samsung", 365, LocalDateTime.now());

    private static OrdenReparacion orden(long id, String codigo, String estado) {
        return new OrdenReparacion(id, codigo, "Carlos Mendoza", "356938035643809",
                LocalDate.of(2026, 12, 1), new BigDecimal("45.00"), estado, 1L, "Samsung", 365, LocalDateTime.now());
    }

    private static OrdenReparacionRequest req(String codigo, String estado) {
        return new OrdenReparacionRequest(codigo, "Carlos Mendoza", "356938035643809",
                LocalDate.of(2026, 12, 1), new BigDecimal("45.00"), estado, 1L);
    }

    private static MarcaRepository marcaRepo() {
        return new MarcaRepository() {
            @Override public List<Marca> listar() { return List.of(SAMSUNG); }
            @Override public Optional<Marca> buscarPorId(long id) { return id == 1L ? Optional.of(SAMSUNG) : Optional.empty(); }
            @Override public boolean existePorNombre(String nombre) { return false; }
            @Override public Marca insertar(Marca marca) { return SAMSUNG; }
        };
    }

    private static OrdenReparacionRepository ordenRepo(OrdenReparacion existente) {
        return new OrdenReparacionRepository() {
            @Override public List<OrdenReparacion> listar(String texto, String estado) { return List.of(existente); }
            @Override public Optional<OrdenReparacion> buscarPorId(long id) { return id == existente.id() ? Optional.of(existente) : Optional.empty(); }
            @Override public Optional<OrdenReparacion> buscarPorCodigo(String codigo) { return codigo.equalsIgnoreCase(existente.codigo()) ? Optional.of(existente) : Optional.empty(); }
            @Override public boolean existePorCodigo(String codigo, Long excluirId) { return false; }
            @Override public OrdenReparacion insertar(OrdenReparacion orden) { return existente; }
            @Override public void actualizar(OrdenReparacion orden) {}
            @Override public boolean eliminar(long id) { return true; }
        };
    }

    @Test
    void noPermiteEditarOrdenEntregada() {
        var service = new OrdenReparacionServiceImpl(ordenRepo(orden(3L, "REP-0003", "ENTREGADA")), marcaRepo());
        assertThrows(ConflictoException.class, () -> service.actualizar(3L, req("REP-0003", "REPARADA")));
    }

    @Test
    void noPermiteEliminarOrdenEntregada() {
        var service = new OrdenReparacionServiceImpl(ordenRepo(orden(3L, "REP-0003", "ENTREGADA")), marcaRepo());
        var admin = new UsuarioAutenticado(1L, "admin", "Admin", "ADMIN");
        assertThrows(ConflictoException.class, () -> service.eliminar(3L, admin));
    }

    @Test
    void noPermiteEliminarSiNoEsAdmin() {
        var service = new OrdenReparacionServiceImpl(ordenRepo(orden(1L, "REP-0001", "RECIBIDA")), marcaRepo());
        var bibliotecario = new UsuarioAutenticado(2L, "cmora", "Carla", "TECNICO");
        assertThrows(AccesoDenegadoException.class, () -> service.eliminar(1L, bibliotecario));
    }

    @Test
    void buscarPorCodigoInexistenteLanzaNotFound() {
        var service = new OrdenReparacionServiceImpl(ordenRepo(orden(1L, "REP-0001", "RECIBIDA")), marcaRepo());
        assertThrows(RecursoNoEncontradoException.class, () -> service.buscarPorCodigo("REP-9999"));
    }

    @Test
    void buscarPorCodigoExistenteDevuelveDatos() {
        var service = new OrdenReparacionServiceImpl(ordenRepo(orden(1L, "REP-0001", "RECIBIDA")), marcaRepo());
        var res = service.buscarPorCodigo("rep-0001");
        assertEquals("REP-0001", res.codigo());
        assertEquals("Samsung", res.marcaNombre());
    }
}
