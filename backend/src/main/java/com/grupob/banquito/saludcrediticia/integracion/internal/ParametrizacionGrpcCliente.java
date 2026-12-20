package com.grupob.banquito.saludcrediticia.integracion.internal;

import com.grupob.banquito.parametrizacion.grpc.ParametrizacionGrpcGrpc;
import com.grupob.banquito.parametrizacion.grpc.PeticionClasificarDiasMora;
import com.grupob.banquito.parametrizacion.grpc.PeticionObtenerValorParametro;
import com.grupob.banquito.parametrizacion.grpc.RespuestaClasificarDiasMora;
import com.grupob.banquito.parametrizacion.grpc.RespuestaObtenerValorParametro;
import com.grupob.banquito.parametrizacion.grpc.TramoCartera;
import com.grupob.banquito.saludcrediticia.integracion.ConsultaParametrizacionService;
import com.grupob.banquito.saludcrediticia.integracion.ParametrizacionNoDisponibleException;
import com.grupob.banquito.saludcrediticia.integracion.TramoClasificacion;
import io.grpc.StatusRuntimeException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ParametrizacionGrpcCliente implements ConsultaParametrizacionService {

    private final ParametrizacionGrpcGrpc.ParametrizacionGrpcBlockingStub stub;
    private final RegistroTramosRecibidos registroTramos;

    public ParametrizacionGrpcCliente(ParametrizacionGrpcGrpc.ParametrizacionGrpcBlockingStub stub) {
        this(stub, null);
    }

    @Autowired
    ParametrizacionGrpcCliente(ParametrizacionGrpcGrpc.ParametrizacionGrpcBlockingStub stub, RegistroTramosRecibidos registroTramos) {
        this.stub = stub;
        this.registroTramos = registroTramos;
    }

    @Override
    public BigDecimal obtenerValorNumericoVigente(String codigo, LocalDate fecha) {
        if (codigo == null || codigo.isBlank() || fecha == null) {
            throw new ParametrizacionNoDisponibleException("El código de parámetro y la fecha son obligatorios.");
        }
        try {
            RespuestaObtenerValorParametro respuesta = stub.obtenerValorParametro(
                    PeticionObtenerValorParametro.newBuilder()
                            .setCodigo(codigo.trim())
                            .setFecha(fecha.toString())
                            .build());
            String valorTexto = respuesta.getValorParametro().getValorNumerico();
            if (valorTexto == null || valorTexto.isBlank()) {
                throw new ParametrizacionNoDisponibleException(
                        "El parámetro " + codigo + " no devolvió un valor numérico vigente.");
            }
            return new BigDecimal(valorTexto.trim());
        } catch (StatusRuntimeException excepcion) {
            throw new ParametrizacionNoDisponibleException(
                    "No se pudo consultar el parámetro " + codigo + ": " + excepcion.getStatus().getDescription(),
                    excepcion);
        } catch (NumberFormatException excepcion) {
            throw new ParametrizacionNoDisponibleException(
                    "El parámetro " + codigo + " devolvió un valor numérico con formato inválido.",
                    excepcion);
        }
    }

    @Override
    public TramoClasificacion clasificarDiasMora(int diasMora, LocalDate fecha) {
        if (diasMora < 0 || fecha == null) {
            throw new ParametrizacionNoDisponibleException("Los días de mora y la fecha deben ser válidos.");
        }
        try {
            RespuestaClasificarDiasMora respuesta = stub.clasificarDiasMora(
                    PeticionClasificarDiasMora.newBuilder()
                            .setDiasMora(diasMora)
                            .setFecha(fecha.toString())
                            .build());
            TramoCartera tramo = respuesta.getTramoCartera();
            if (tramo.getCodigo().isBlank() || tramo.getUuidVersionTramo().isBlank()) {
                throw new ParametrizacionNoDisponibleException("La clasificación de mora devolvió un tramo incompleto.");
            }
            Integer diasHasta = tramo.hasDiasHasta() ? tramo.getDiasHasta() : null;
            UUID uuidVersion = UUID.fromString(tramo.getUuidVersionTramo().trim());
            if (registroTramos != null) {
                registroTramos.registrar(uuidVersion, tramo.getCodigo(), tramo.getDiasDesde(), diasHasta,
                        tramo.getVigenteDesde().isBlank() ? fecha : LocalDate.parse(tramo.getVigenteDesde().trim()),
                        tramo.getVigenteHasta().isBlank() ? null : LocalDate.parse(tramo.getVigenteHasta().trim()));
            }
            return new TramoClasificacion(
                    tramo.getCodigo(),
                    tramo.getDiasDesde(),
                    diasHasta,
                    new BigDecimal(tramo.getPorcentajeProvision().trim()),
                    tramo.getTratamientoMora(),
                    uuidVersion);
        } catch (StatusRuntimeException excepcion) {
            throw new ParametrizacionNoDisponibleException(
                    "No se pudo clasificar los días de mora: " + excepcion.getStatus().getDescription(),
                    excepcion);
        } catch (IllegalArgumentException excepcion) {
            throw new ParametrizacionNoDisponibleException(
                    "El tramo de cartera devuelto contiene datos con formato inválido.",
                    excepcion);
        }
    }
}
