package com.techlab.reservas.infrastructure.config;

import com.techlab.reservas.domain.port.out.TimeProvider;
import com.techlab.reservas.infrastructure.adapter.out.time.ClockTimeProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Publica el reloj de la aplicación y el adaptador del puerto de tiempo.
 *
 * <p>La zona horaria es configurable con {@code techlab.zona-horaria} para que el negocio no
 * dependa de la zona del servidor donde se despliegue.</p>
 */
@Configuration
public class ConfiguracionTiempo {

    @Bean
    public Clock reloj(@Value("${techlab.zona-horaria:America/Lima}") String zonaHoraria) {
        return Clock.system(ZoneId.of(zonaHoraria));
    }

    @Bean
    public TimeProvider timeProvider(Clock reloj) {
        return new ClockTimeProvider(reloj);
    }
}
