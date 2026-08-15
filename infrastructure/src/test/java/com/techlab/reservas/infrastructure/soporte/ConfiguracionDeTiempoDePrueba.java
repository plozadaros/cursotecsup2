package com.techlab.reservas.infrastructure.soporte;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.LocalDateTime;

/**
 * Reemplaza el reloj del sistema por uno controlado desde la prueba.
 *
 * <p>El {@link RelojAjustable} es un {@link java.time.Clock}, así que se publica como primario y
 * el adaptador {@code ClockTimeProvider} lo recibe en lugar del reloj real. El instante base es el
 * lunes 7 de septiembre de 2026 a las 10:00, el mismo que usan las pruebas de dominio y de
 * aplicación: todas las capas comparten calendario.</p>
 */
@TestConfiguration
public class ConfiguracionDeTiempoDePrueba {

    public static final LocalDateTime AHORA = LocalDateTime.of(2026, 9, 7, 10, 0);

    @Bean
    @Primary
    public RelojAjustable relojAjustable() {
        return new RelojAjustable(AHORA);
    }
}
