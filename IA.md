# Declaración de uso de Inteligencia Artificial (`IA.md`)

1. **Herramientas usadas y versión**: Asistente de IA generativa (Gemini) para estructuración inicial del proyecto Tema 8.
2. **Para qué se usó**: Generación del esquema SQL (`marca`, `orden_reparacion`, `usuario`), capas Java (`controller`, `service`, `repository`, `dto`, `model`), endpoint SOAP `ServicioTecnicoEndpoint`, interfaz Angular y colección Insomnia.
3. **Prompts principales**:
   - *"Ayúdame a realizar un .zip del tema 8 Servicio técnico de celulares tomando en cuenta la estructura del .zip biblioteca-lp2."*
   - *"Hazme un proyecto completamente nuevo del tema 8."*
4. **Partes asistidas por IA**: Validaciones Bean Validation, repositorios JDBC con `PreparedStatement`, regla de negocio `409` en `OrdenReparacionServiceImpl`, XSD/Endpoint SOAP y formulario reactivo Angular.
5. **Qué se modificó del código sugerido**: Se corrigió el método de notificación `this.toast.ok(...)` en `OrdenesReparacionComponent`, se ajustó el color CSS de la tarjeta de estadísticas y se añadió un valor por defecto seguro en `application.properties` para desarrollo local.
6. **Cómo se verificó**: Compilación con `./mvnw clean compile`, pruebas unitarias en `OrdenReparacionServiceImplTest`, colección `docs/insomnia-servicio-tecnico.json` (201, 400, 401, 403, 409) y sobres XML SOAP.
7. **Error o limitación detectada y corrección**: La IA usó `this.toast.exito()` en lugar de `this.toast.ok()` que define `Notificaciones`; se detectó al ejecutar `npm start` y se corrigió en `OrdenesReparacionComponent`.
8. **Qué se decidió sin IA**: La arquitectura limpia en paquete propio `edu.uio.serviciotecnico`, los casos de prueba de defensa y la configuración de variables de entorno.
