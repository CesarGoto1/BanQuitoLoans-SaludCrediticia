package com.grupob.banquito.saludcrediticia.solucion.internal;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface RefinanciamientoRepository extends JpaRepository<Refinanciamiento, Integer> {

    long countByEstadoAndRegistradoEnGreaterThanEqualAndRegistradoEnLessThan(String estado, OffsetDateTime desde,
            OffsetDateTime hasta);

    List<Refinanciamiento> findByIdOperacionOriginalOrderByIdRefinanciamientoDesc(Integer idOperacionOriginal);

    List<Refinanciamiento> findTop50ByOrderByIdRefinanciamientoDesc();
}
