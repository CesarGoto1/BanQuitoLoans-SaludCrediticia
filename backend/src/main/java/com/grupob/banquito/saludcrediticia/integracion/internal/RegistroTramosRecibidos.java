package com.grupob.banquito.saludcrediticia.integracion.internal;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class RegistroTramosRecibidos {

    private final JdbcClient jdbc;

    RegistroTramosRecibidos(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void registrar(UUID uuidVersionTramo, String codigo, int diasDesde, Integer diasHasta, LocalDate vigenteDesde,
            LocalDate vigenteHasta) {
        jdbc.sql("""
                        INSERT INTO "salud"."tramosRecibidos"
                            ("uuidVersionTramo", "codigo", "diasDesde", "diasHasta", "vigenteDesde", "vigenteHasta", "verificadoEn",
                             "usuarioCreacion")
                        VALUES (:uuid, :codigo, :desde, :hasta, :vigenteDesde, :vigenteHasta, CURRENT_TIMESTAMP, 'saludcrediticia')
                        ON CONFLICT ("uuidVersionTramo") DO NOTHING
                        """)
                .param("uuid", uuidVersionTramo)
                .param("codigo", codigo)
                .param("desde", diasDesde)
                .param("hasta", diasHasta)
                .param("vigenteDesde", vigenteDesde)
                .param("vigenteHasta", vigenteHasta)
                .update();
    }
}
