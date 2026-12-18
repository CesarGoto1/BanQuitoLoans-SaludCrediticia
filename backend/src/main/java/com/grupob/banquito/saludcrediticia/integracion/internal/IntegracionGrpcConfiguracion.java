package com.grupob.banquito.saludcrediticia.integracion.internal;

import com.grupob.banquito.parametrizacion.grpc.ParametrizacionGrpcGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IntegracionGrpcConfiguracion {

    @Bean(destroyMethod = "shutdown")
    public ManagedChannel canalParametrizacionGrpc(
            @Value("${banquito.parametrizacion.grpc.host:localhost}") String host,
            @Value("${banquito.parametrizacion.grpc.port:9108}") int puerto) {
        return ManagedChannelBuilder.forAddress(host, puerto).usePlaintext().build();
    }

    @Bean
    public ParametrizacionGrpcGrpc.ParametrizacionGrpcBlockingStub stubParametrizacionGrpc(
            ManagedChannel canalParametrizacionGrpc) {
        return ParametrizacionGrpcGrpc.newBlockingStub(canalParametrizacionGrpc);
    }
}
