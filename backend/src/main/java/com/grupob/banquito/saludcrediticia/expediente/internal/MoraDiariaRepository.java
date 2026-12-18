package com.grupob.banquito.saludcrediticia.expediente.internal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MoraDiariaRepository extends JpaRepository<MoraDiaria, Integer> {

    Optional<MoraDiaria> findByExpedienteIdExpedienteSaludAndFechaMora(Integer idExpediente, LocalDate fechaMora);

    Optional<MoraDiaria> findFirstByExpedienteIdExpedienteSaludAndFechaMoraBeforeOrderByFechaMoraDesc(
            Integer idExpediente,
            LocalDate fechaMora);

    List<MoraDiaria> findTop30ByExpedienteIdExpedienteSaludOrderByFechaMoraDesc(Integer idExpediente);
}
