package com.poc.contratos.service;

import com.poc.contratos.model.Contrato;
import com.poc.contratos.model.PagedResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
public class ContratosService {

    // Mock data storage - em uma implementação real seria Redis/Database
    private final Map<String, List<Contrato>> contratosPorCliente = new HashMap<>();

    public ContratosService() {
        // Initialize with some mock data
        inicializarDadosDemo();
    }

    public PagedResponse<Contrato> listarContratosPaginados(String clienteId, int page, int size) {
        List<Contrato> contratos = contratosPorCliente.getOrDefault(clienteId, new ArrayList<>());
        
        int startIndex = page * size;
        int endIndex = Math.min(startIndex + size, contratos.size());
        
        List<Contrato> paginatedContratos = new ArrayList<>();
        if (startIndex < contratos.size()) {
            paginatedContratos = contratos.subList(startIndex, endIndex);
        }
        
        return new PagedResponse<>(paginatedContratos, page, size, contratos.size());
    }

    public void forceRefreshContrato(String contratoId) {
        // Mock implementation - normally would trigger async update
        System.out.println("Refresh solicitado para contrato: " + contratoId);
    }

    /**
     * Atualiza saldo de um contrato específico com atraso simulado
     */
    public Contrato atualizarSaldoContrato(String contratoId) {
        System.out.println("Iniciando atualização de saldo para contrato: " + contratoId);
        
        // Simular atraso de processamento (2-4 segundos)
        try {
            int delay = ThreadLocalRandom.current().nextInt(2000, 4000);
            System.out.println("Aguardando " + delay + "ms para simular processamento...");
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrompido durante atualização", e);
        }
        
        // Buscar e atualizar o contrato
        for (List<Contrato> contratos : contratosPorCliente.values()) {
            for (Contrato contrato : contratos) {
                if (contrato.getContratoId().equals(contratoId)) {
                    // Simular nova consulta de saldo (variação de ±10%)
                    BigDecimal valorOriginal = contrato.getValorOriginal();
                    double variacao = ThreadLocalRandom.current().nextDouble(0.9, 1.1);
                    BigDecimal novoSaldo = valorOriginal.multiply(BigDecimal.valueOf(variacao));
                    
                    contrato.setValorAtual(novoSaldo);
                    contrato.setUltimaAtualizacao(LocalDateTime.now());
                    contrato.setStale(false);
                    contrato.setStatus("ATIVO"); // Marcar como ATIVO após atualização
                    
                    System.out.println("Saldo atualizado para contrato " + contratoId + ": " + novoSaldo + " - Status: ATIVO");
                    return contrato;
                }
            }
        }
        
        throw new RuntimeException("Contrato não encontrado: " + contratoId);
    }

    /**
     * Atualiza saldos de todos os contratos de um cliente com atraso
     */
    public CompletableFuture<Void> atualizarTodosSaldos(String clienteId) {
        return CompletableFuture.runAsync(() -> {
            System.out.println("Iniciando atualização em lote para cliente: " + clienteId);
            
            List<Contrato> contratos = contratosPorCliente.get(clienteId);
            if (contratos == null) {
                System.out.println("Nenhum contrato encontrado para cliente: " + clienteId);
                return;
            }
            
            int totalContratos = contratos.size();
            System.out.println("Atualizando " + totalContratos + " contratos...");
            
            for (int i = 0; i < totalContratos; i++) {
                Contrato contrato = contratos.get(i);
                
                try {
                    // Simular atraso menor para atualização em lote (100-300ms por contrato)
                    int delay = ThreadLocalRandom.current().nextInt(100, 300);
                    Thread.sleep(delay);
                    
                    // Atualizar saldo
                    BigDecimal valorOriginal = contrato.getValorOriginal();
                    double variacao = ThreadLocalRandom.current().nextDouble(0.9, 1.1);
                    BigDecimal novoSaldo = valorOriginal.multiply(BigDecimal.valueOf(variacao));
                    
                    contrato.setValorAtual(novoSaldo);
                    contrato.setUltimaAtualizacao(LocalDateTime.now());
                    contrato.setStale(false);
                    contrato.setStatus("ATIVO"); // Marcar como ATIVO após atualização
                    
                    if ((i + 1) % 10 == 0) {
                        System.out.println("Progresso: " + (i + 1) + "/" + totalContratos + " contratos atualizados");
                    }
                    
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("Atualização interrompida no contrato " + contrato.getContratoId());
                    return;
                }
            }
            
            System.out.println("Atualização em lote concluída para " + totalContratos + " contratos");
        });
    }

    public CompletableFuture<Void> forceRefreshAllContratos(String clienteId) {
        return CompletableFuture.runAsync(() -> {
            System.out.println("Refresh em lote solicitado para cliente: " + clienteId);
            // Mock implementation - normally would trigger async batch update
        });
    }

    public Object getRefreshStatus(String jobId) {
        // Mock implementation - normally would return actual job status
        Map<String, Object> status = new HashMap<>();
        status.put("jobId", jobId);
        status.put("status", "COMPLETED");
        status.put("progress", 100);
        return status;
    }

    private void inicializarDadosDemo() {
        List<Contrato> contratosDemo = new ArrayList<>();
        
        for (int i = 1; i <= 100; i++) {
            // Distribuição mais realista de status
            String status;
            boolean stale;
            BigDecimal valorAtual;
            
            if (i <= 30) {
                // Contratos ativos e atualizados (30%)
                status = "ATIVO";
                stale = false;
                valorAtual = BigDecimal.valueOf(950 + i);
            } else if (i <= 70) {
                // Contratos pendentes que precisam atualização (40%)
                status = "PENDENTE";
                stale = true;
                valorAtual = null; // Sem saldo atual
            } else {
                // Contratos ativos mas desatualizados (30%)
                status = "ATIVO";
                stale = true;
                valorAtual = BigDecimal.valueOf(920 + i); // Saldo desatualizado
            }
            
            Contrato contrato = new Contrato(
                "CONTRATO-" + String.format("%03d", i),
                "CLIENTE-001",
                "Produto " + i,
                BigDecimal.valueOf(1000 + i),
                valorAtual,
                status
            );
            contrato.setUltimaAtualizacao(LocalDateTime.now().minusHours(i % 48));
            contrato.setStale(stale);
            contratosDemo.add(contrato);
        }
        
        contratosPorCliente.put("CLIENTE-001", contratosDemo);
    }
}