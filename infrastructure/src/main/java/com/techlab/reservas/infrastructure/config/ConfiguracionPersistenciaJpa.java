package com.techlab.reservas.infrastructure.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Activa el adaptador relacional, que es la opción por defecto: solo se desactiva cuando la
 * aplicación arranca con el perfil {@code mongo}.
 *
 * <p>El repositorio Spring Data y la entidad se declaran de forma explícita para que quede a la
 * vista qué tecnología se está enchufando al puerto de salida del dominio.</p>
 */
@Configuration
@Profile("!mongo")
@EnableJpaRepositories(basePackages = "com.techlab.reservas.infrastructure.adapter.out.persistence.jpa")
@EntityScan(basePackages = "com.techlab.reservas.infrastructure.adapter.out.persistence.jpa")
public class ConfiguracionPersistenciaJpa {
}
