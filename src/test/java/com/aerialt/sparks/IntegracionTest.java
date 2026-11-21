package com.aerialt.sparks;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Meta-anotación para tests de integración: contexto completo, perfil test,
 * PostgreSQL en Testcontainers y Clock fijo. Todas las IT usan la misma
 * combinación, así Spring reutiliza un único contexto (y un único contenedor).
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, ClockFijoConfig.class})
public @interface IntegracionTest {
}
