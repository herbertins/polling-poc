package com.poc.saldos.scheduler;

import com.poc.saldos.service.SaldoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduler para simulação automática de flutuações de saldo
 */
@Component
public class SaldoScheduler {

    private static final Logger logger = LoggerFactory.getLogger(SaldoScheduler.class);

    @Autowired
    private SaldoService saldoService;

    /**
     * Simula flutuação de saldos a cada 5 minutos
     * Em produção, isso seria substituído por eventos reais de transações
     */
    @Scheduled(fixedRate = 300000) // 5 minutos em millisegundos
    public void simularFlutuacaoAutomatica() {
        try {
            logger.info("Iniciando simulação automática de flutuação de saldos...");
            saldoService.simularFlutuacaoSaldos();
            logger.info("Simulação de flutuação de saldos concluída com sucesso.");
        } catch (Exception e) {
            logger.error("Erro durante simulação de flutuação de saldos: {}", e.getMessage(), e);
        }
    }

    /**
     * Limpa cache a cada hora para garantir dados atualizados
     */
    @Scheduled(cron = "0 0 * * * *") // A cada hora
    public void limpezaPeriodicaCache() {
        try {
            logger.info("Iniciando limpeza periódica de cache...");
            saldoService.evictAllCaches();
            logger.info("Limpeza de cache concluída.");
        } catch (Exception e) {
            logger.error("Erro durante limpeza de cache: {}", e.getMessage(), e);
        }
    }
}