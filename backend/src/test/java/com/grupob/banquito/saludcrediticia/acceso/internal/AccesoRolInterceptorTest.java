package com.grupob.banquito.saludcrediticia.acceso.internal;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccesoRolInterceptorTest {

    private final AccesoRolInterceptor interceptor = new AccesoRolInterceptor();

    @Test
    void rechazaCuandoFaltaIdentificacionORolOEsInvalido() {
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        MockHttpServletRequest sinIdentificacion = new MockHttpServletRequest("GET", "/api/analista/salud/expedientes");
        sinIdentificacion.addHeader("X-Rol", "ANALISTA");
        assertThatThrownBy(() -> interceptor.preHandle(sinIdentificacion, respuesta, new Object()))
                .isInstanceOf(AccesoDenegadoException.class)
                .satisfies(excepcion -> assertThat(((AccesoDenegadoException) excepcion).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));

        MockHttpServletRequest sinRol = new MockHttpServletRequest("GET", "/api/analista/salud/expedientes");
        sinRol.addHeader("X-Identificacion", "1712345678");
        assertThatThrownBy(() -> interceptor.preHandle(sinRol, respuesta, new Object()))
                .isInstanceOf(AccesoDenegadoException.class)
                .satisfies(excepcion -> assertThat(((AccesoDenegadoException) excepcion).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));

        MockHttpServletRequest rolInvalido = new MockHttpServletRequest("GET", "/api/analista/salud/expedientes");
        rolInvalido.addHeader("X-Identificacion", "1712345678");
        rolInvalido.addHeader("X-Rol", "SUPERVISOR");
        assertThatThrownBy(() -> interceptor.preHandle(rolInvalido, respuesta, new Object()))
                .isInstanceOf(AccesoDenegadoException.class)
                .satisfies(excepcion -> assertThat(((AccesoDenegadoException) excepcion).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void rechazaClienteEnRutasDeAnalista() {
        MockHttpServletRequest peticion = new MockHttpServletRequest("GET", "/api/analista/salud/expedientes");
        peticion.addHeader("X-Identificacion", "1712345678");
        peticion.addHeader("X-Rol", "CLIENTE");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        assertThatThrownBy(() -> interceptor.preHandle(peticion, respuesta, new Object()))
                .isInstanceOf(AccesoDenegadoException.class)
                .satisfies(excepcion -> assertThat(((AccesoDenegadoException) excepcion).getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void permiteAnalistaYClienteSegunRuta() {
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        MockHttpServletRequest peticionAnalista = new MockHttpServletRequest("GET", "/api/analista/salud/expedientes");
        peticionAnalista.addHeader("X-Identificacion", "1712345678");
        peticionAnalista.addHeader("X-Rol", "ANALISTA");

        MockHttpServletRequest peticionCliente = new MockHttpServletRequest("GET", "/api/salud/operaciones/1");
        peticionCliente.addHeader("X-Identificacion", "1712345678");
        peticionCliente.addHeader("X-Rol", "CLIENTE");

        assertThat(interceptor.preHandle(peticionAnalista, respuesta, new Object())).isTrue();
        assertThat(interceptor.preHandle(peticionCliente, respuesta, new Object())).isTrue();
    }
}
