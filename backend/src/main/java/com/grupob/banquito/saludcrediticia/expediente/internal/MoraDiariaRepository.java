package com.grupob.banquito.saludcrediticia.expediente.internal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MoraDiariaRepository extends JpaRepository<MoraDiaria, Integer> {

    Optional<MoraDiaria> findByExpedienteIdExpedienteSaludAndFechaMora(Integer idExpediente, LocalDate fechaMora);

    Optional<MoraDiaria> findFirstByExpedienteIdExpedienteSaludAndFechaMoraBeforeOrderByFechaMoraDesc(
            Integer idExpediente,
            LocalDate fechaMora);

    List<MoraDiaria> findTop30ByExpedienteIdExpedienteSaludOrderByFechaMoraDesc(Integer idExpediente);

    List<MoraDiaria> findByFechaMora(LocalDate fechaMora);

    @Query("select m.expediente.idExpedienteSalud, m.acumulado from MoraDiaria m where m.fechaMora = "
            + "(select max(p.fechaMora) from MoraDiaria p where p.expediente = m.expediente and p.fechaMora < :fechaMora)")
    List<Object[]> listarUltimoAcumuladoAntesDe(LocalDate fechaMora);
}
