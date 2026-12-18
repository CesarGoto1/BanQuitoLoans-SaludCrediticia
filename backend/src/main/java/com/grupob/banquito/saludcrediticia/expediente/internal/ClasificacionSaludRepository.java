package com.grupob.banquito.saludcrediticia.expediente.internal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClasificacionSaludRepository extends JpaRepository<ClasificacionSalud, Integer> {

    Optional<ClasificacionSalud> findByExpedienteIdExpedienteSaludAndFechaNegocio(Integer idExpediente, LocalDate fechaNegocio);

    List<ClasificacionSalud> findByFechaNegocioOrderByIdClasificacionSaludAsc(LocalDate fechaNegocio);

    List<ClasificacionSalud> findTop30ByExpedienteIdExpedienteSaludOrderByFechaNegocioDesc(Integer idExpediente);
}
