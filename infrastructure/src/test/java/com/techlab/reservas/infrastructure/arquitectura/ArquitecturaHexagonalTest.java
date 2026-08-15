package com.techlab.reservas.infrastructure.arquitectura;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * La arquitectura, verificada por la propia batería de pruebas.
 *
 * <p>Estas reglas convierten en compilación fallida justo aquello que el examen penaliza: Spring
 * dentro del dominio, el controlador tocando el repositorio o la capa de aplicación enterada de
 * la tecnología de persistencia. Un comentario en el README se puede quedar desactualizado;
 * una prueba, no.</p>
 */
@AnalyzeClasses(
        packages = "com.techlab.reservas",
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArquitecturaHexagonalTest {

    private static final String DOMINIO = "com.techlab.reservas.domain..";
    private static final String APLICACION = "com.techlab.reservas.application..";
    private static final String INFRAESTRUCTURA = "com.techlab.reservas.infrastructure..";

    @ArchTest
    static final ArchRule la_direccion_de_dependencias_es_infraestructura_aplicacion_dominio =
            layeredArchitecture().consideringOnlyDependenciesInLayers()
                    .layer("Dominio").definedBy(DOMINIO)
                    .layer("Aplicacion").definedBy(APLICACION)
                    .layer("Infraestructura").definedBy(INFRAESTRUCTURA)
                    .whereLayer("Infraestructura").mayNotBeAccessedByAnyLayer()
                    .whereLayer("Aplicacion").mayOnlyBeAccessedByLayers("Infraestructura")
                    .whereLayer("Dominio").mayOnlyBeAccessedByLayers("Aplicacion", "Infraestructura")
                    .as("La dirección permitida es infrastructure -> application -> domain");

    @ArchTest
    static final ArchRule el_dominio_no_depende_de_ninguna_tecnologia =
            noClasses().that().resideInAPackage(DOMINIO)
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework..",
                            "jakarta.persistence..",
                            "jakarta.validation..",
                            "org.hibernate..",
                            "com.fasterxml.jackson..",
                            "org.flywaydb..",
                            "com.mongodb..")
                    .as("El módulo domain debe ser Java puro (penalización de -10 puntos)");

    @ArchTest
    static final ArchRule la_aplicacion_solo_conoce_al_dominio =
            noClasses().that().resideInAPackage(APLICACION)
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework..",
                            "jakarta.persistence..",
                            "org.hibernate..",
                            "com.mongodb..",
                            INFRAESTRUCTURA)
                    .as("El módulo application no puede conocer JpaRepository, SQL ni detalles HTTP");

    @ArchTest
    static final ArchRule el_controlador_no_toca_el_repositorio =
            noClasses().that().resideInAPackage("..adapter.in.rest..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "..adapter.out.persistence..",
                            "org.springframework.data..")
                    .as("El adaptador REST debe pasar siempre por el puerto de entrada (penalización de -10 puntos)");

    @ArchTest
    static final ArchRule las_reglas_temporales_no_consultan_el_reloj_del_sistema =
            noClasses().that().resideInAnyPackage(DOMINIO, APLICACION)
                    .should().callMethod(LocalDateTime.class, "now")
                    .orShould().callMethod(LocalDate.class, "now")
                    .as("La fecha actual debe llegar por el puerto de tiempo, nunca desde el sistema");
}
