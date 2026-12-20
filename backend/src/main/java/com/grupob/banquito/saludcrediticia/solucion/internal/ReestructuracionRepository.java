package com.grupob.banquito.saludcrediticia.solucion.internal;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface ReestructuracionRepository extends JpaRepository<Reestructuracion, Integer> {

    long countByEstadoAndSolicitadoEnGreaterThanEqualAndSolicitadoEnLessThan(String estado, OffsetDateTime desde,
            OffsetDateTime hasta);

    List<Reestructuracion> findTop50ByOrderByIdReestructuracionDesc();
}
