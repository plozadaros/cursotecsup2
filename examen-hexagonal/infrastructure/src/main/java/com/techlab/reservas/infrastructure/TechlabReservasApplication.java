package com.techlab.reservas.infrastructure;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de arranque de la aplicación.
 *
 * <p>Es el único lugar donde vive Spring Boot. Los módulos {@code domain} y {@code application}
 * se ejecutan sin conocerlo: la infraestructura los instancia y los conecta a los adaptadores
 * en las clases de {@code com.techlab.reservas.infrastructure.config}.</p>
 */
@SpringBootApplication
public class TechlabReservasApplication {

    public static void main(String[] args) {
        SpringApplication.run(TechlabReservasApplication.class, args);
    }
}
