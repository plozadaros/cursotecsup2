package com.techlab.reservas.infrastructure.config;

import com.techlab.reservas.application.usecase.ReservaService;
import com.techlab.reservas.domain.port.in.ReservaUseCase;
import com.techlab.reservas.domain.port.out.ReservaRepositoryPort;
import com.techlab.reservas.domain.port.out.TimeProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Conecta el caso de uso con sus puertos.
 *
 * <p>Aquí se ve el beneficio de la arquitectura hexagonal: {@link ReservaService} no tiene una sola
 * anotación de Spring, y es esta clase de infraestructura la que decide qué implementación de
 * {@link ReservaRepositoryPort} recibe —la de PostgreSQL o la de MongoDB— según el perfil activo.</p>
 */
@Configuration
public class ConfiguracionCasosDeUso {

    @Bean
    public ReservaUseCase reservaUseCase(ReservaRepositoryPort repositorio, TimeProvider tiempo) {
        return new ReservaService(repositorio, tiempo);
    }
}
