package edu.uio.serviciotecnico.soap;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

import java.io.IOException;

/**
 * Publica el servicio SOAP del Servicio Técnico de Celulares:
 *   Endpoint: POST http://localhost:8080/ws/servicio-tecnico
 *   WSDL:     GET  http://localhost:8080/ws/servicio-tecnico?wsdl
 */
@EnableWs
@Configuration
public class SoapConfig {

    public static final String NAMESPACE = "http://serviciotecnico.uio.edu/servicio-tecnico";

    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(ApplicationContext context) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(context);
        servlet.setTransformWsdlLocations(true);
        ServletRegistrationBean<MessageDispatcherServlet> registro = new ServletRegistrationBean<>(servlet, "/ws/*");
        registro.setName("messageDispatcherServlet");
        return registro;
    }

    @Bean(name = "servicio-tecnico")
    public DefaultWsdl11Definition wsdlServicioTecnico(XsdSchema esquemaServicioTecnico) {
        DefaultWsdl11Definition wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("ServicioTecnicoPort");
        wsdl.setServiceName("ServicioTecnicoService");
        wsdl.setLocationUri("/ws/servicio-tecnico");
        wsdl.setTargetNamespace(NAMESPACE);
        wsdl.setSchema(esquemaServicioTecnico);
        return wsdl;
    }

    @Bean
    public XsdSchema esquemaServicioTecnico() {
        return new SimpleXsdSchema(new ClassPathResource("wsdl/servicio-tecnico.xsd"));
    }

    @Bean
    public FaultConDetalleResolver faultConDetalleResolver() {
        FaultConDetalleResolver resolver = new FaultConDetalleResolver();
        resolver.setOrder(-1);
        return resolver;
    }

    @Bean
    public FilterRegistrationBean<OncePerRequestFilter> filtroWsdl() {
        OncePerRequestFilter filtro = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadena)
                    throws ServletException, IOException {
                String consulta = req.getQueryString();
                if ("GET".equals(req.getMethod()) && consulta != null && consulta.equalsIgnoreCase("wsdl")
                        && "/ws/servicio-tecnico".equals(req.getRequestURI())) {
                    req.getRequestDispatcher("/ws/servicio-tecnico.wsdl").forward(req, res);
                    return;
                }
                cadena.doFilter(req, res);
            }
        };
        FilterRegistrationBean<OncePerRequestFilter> registro = new FilterRegistrationBean<>(filtro);
        registro.addUrlPatterns("/ws/*");
        return registro;
    }
}
