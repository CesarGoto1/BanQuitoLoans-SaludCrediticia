package com.grupob.banquito.saludcrediticia;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularidadTest {

    @Test
    void verificaLaEstructuraDeModulos() {
        ApplicationModules.of(SaludCrediticiaApplication.class).verify();
    }
}
