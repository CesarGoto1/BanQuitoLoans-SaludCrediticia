package com.grupob.banquito.saludcrediticia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;

@Modulithic(systemName = "SaludCrediticia")
@SpringBootApplication
public class SaludCrediticiaApplication {

    public static void main(String[] args) {
        SpringApplication.run(SaludCrediticiaApplication.class, args);
    }
}
