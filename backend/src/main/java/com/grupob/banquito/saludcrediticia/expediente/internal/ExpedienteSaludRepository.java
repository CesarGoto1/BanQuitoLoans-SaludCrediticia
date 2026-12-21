package com.grupob.banquito.saludcrediticia.expediente.internal;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpedienteSaludRepository extends JpaRepository<ExpedienteSalud, Integer> {

    Optional<ExpedienteSalud> findByIdOperacion(Integer idOperacion);

    List<ExpedienteSalud> findByIdOperacionIn(Collection<Integer> idsOperacion);

    Page<ExpedienteSalud> findByEstado(EstadoExpedienteSalud estado, Pageable paginacion);

    Page<ExpedienteSalud> findByTramoCodigo(String tramoCodigo, Pageable paginacion);

    Page<ExpedienteSalud> findByEstadoAndTramoCodigo(EstadoExpedienteSalud estado, String tramoCodigo, Pageable paginacion);

    List<ExpedienteSalud> findByUltimaEvaluacionOrderByIdOperacionAsc(LocalDate ultimaEvaluacion);
}
