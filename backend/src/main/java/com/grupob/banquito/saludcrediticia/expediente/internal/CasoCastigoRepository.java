package com.grupob.banquito.saludcrediticia.expediente.internal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CasoCastigoRepository extends JpaRepository<CasoCastigo, Integer> {

    Optional<CasoCastigo> findByExpedienteIdExpedienteSaludAndFechaNegocio(Integer idExpediente, LocalDate fechaNegocio);

    @EntityGraph(attributePaths = "expediente")
    Page<CasoCastigo> findByEstado(EstadoCasoCastigo estado, Pageable paginacion);

    @Override
    @EntityGraph(attributePaths = "expediente")
    Page<CasoCastigo> findAll(Pageable paginacion);

    List<CasoCastigo> findByFechaNegocio(LocalDate fechaNegocio);

    List<CasoCastigo> findByEstadoAndFechaNegocioBetween(EstadoCasoCastigo estado, LocalDate fechaDesde, LocalDate fechaHasta);
}
