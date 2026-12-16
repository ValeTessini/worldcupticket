package com.worldcupticket.ms_sales.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Activa el procesamiento de @Scheduled (ej. OrderExpirationScheduler).
 *
 * Va en una clase propia y no en MsSalesApplication: los tests "slice"
 * (@WebMvcTest, @DataJpaTest) cargan las anotaciones de la clase principal,
 * y no queremos que arranquen tareas programadas durante esos tests.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
