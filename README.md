# Servicio Técnico de Celulares · Tema 8 (LP2)

Proyecto independiente en capas construido con **Spring Boot 4.1.2 (Java 25)**, **PostgreSQL (JDBC + PreparedStatement)**, **Spring-WS (SOAP)**, **JWT + BCrypt** y **Angular 19**.

## 1. Base de datos (`bd.sql`)
```bash
createdb -U postgres servicio_tecnico
psql -U postgres -d servicio_tecnico -f bd.sql
```
Crea las tablas `marca`, `orden_reparacion` y `usuario` con restricciones `PK`, `FK`, `NOT NULL`, `UNIQUE`, `CHECK` y 5 registros semilla por tabla.

## 2. Arranque
### Backend
1. Copia `.env.example` a `.env` con tu clave de PostgreSQL (`DB_CLAVE`) o usa los valores por defecto de `application.properties`.
2. Ejecuta:
   ```bash
   ./mvnw spring-boot:run
   ```
### Frontend
```bash
cd frontend
npm install
npm start
```
Abre `http://localhost:4200`.

## 3. Usuarios de prueba por rol
- **Administrador (`ADMIN`)**: usuario `admin` / clave configurada en `ADMIN_CLAVE` (por defecto `Admin12345`). Puede crear, editar y eliminar órdenes.
- **Técnico (`TECNICO`)**: regístrate desde `/registro`. Puede listar, crear y editar órdenes, pero recibe `403 Forbidden` al intentar `DELETE`.

## 4. Endpoints REST y SOAP
- **REST**:
  - `GET/POST /api/v1/marcas`
  - `GET/POST /api/v1/ordenes-reparacion` · `GET/PUT/DELETE /api/v1/ordenes-reparacion/{id}`
  - Regla de negocio: una orden `ENTREGADA` no se puede editar ni eliminar (`409 Conflict`).
- **SOAP**:
  - WSDL: `http://localhost:8080/ws/servicio-tecnico?wsdl`
  - Operación: `consultarOrdenReparacionPorCodigo(codigo)` (devuelve datos reales o `SOAP Fault` si no existe).
- Colección de pruebas: `docs/insomnia-servicio-tecnico.json` y sobres XML en `docs/soap/`.
