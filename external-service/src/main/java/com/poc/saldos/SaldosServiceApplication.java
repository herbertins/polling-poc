package com.poc.saldos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Aplicação principal do Serviço de Saldos
 * Simula um sistema externo que mantém os saldos atualizados dos contratos
 */
@SpringBootApplication
@EnableCaching
@EnableAsync
@EnableScheduling
public class SaldosServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SaldosServiceApplication.class, args);
    }
}