package com.poc.contratos.controller;

import com.poc.contratos.model.Contrato;
import com.poc.contratos.model.PagedResponse;
import com.poc.contratos.service.ContratosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/contratos")
@CrossOrigin(origins = "*", maxAge = 3600)
public class ContratosController {

    @Autowired
    private ContratosService contratosService;

    /**
     * Lista contratos com paginação
     * SLA: < 8 segundos (target: < 500ms)
     */
    @GetMapping
    public ResponseEntity<PagedResponse<Contrato>> listarContratos(
            @RequestParam @NotBlank String clienteId,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "50") @Min(1) int size) {
        
        long startTime = System.currentTimeMillis();
        
        PagedResponse<Contrato> response = contratosService.listarContratosPaginados(
            clienteId, page, size);
        
        long processingTime = System.currentTimeMillis() - startTime;
        
        return ResponseEntity.ok()
            .header("X-Processing-Time", String.valueOf(processingTime))
            .header("X-Total-Count", String.valueOf(response.getTotalElements()))
            .body(response);
    }

    /**
     * Força atualização de um contrato específico
     */
    @PostMapping("/{contratoId}/refresh")
    public ResponseEntity<String> forceRefresh(@PathVariable String contratoId) {
        contratosService.forceRefreshContrato(contratoId);
        return ResponseEntity.accepted()
            .body("Atualização solicitada para o contrato: " + contratoId);
    }

    /**
     * Atualiza saldo de um contrato específico com atraso simulado
     */
    @PostMapping("/{contratoId}/atualizar-saldo")
    public ResponseEntity<Contrato> atualizarSaldo(@PathVariable String contratoId) {
        try {
            Contrato contratoAtualizado = contratosService.atualizarSaldoContrato(contratoId);
            return ResponseEntity.ok(contratoAtualizado);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Atualiza saldos de todos os contratos com atraso
     */
    @PostMapping("/atualizar-todos-saldos")
    public ResponseEntity<String> atualizarTodosSaldos(@RequestParam String clienteId) {
        CompletableFuture<Void> future = contratosService.atualizarTodosSaldos(clienteId);
        return ResponseEntity.accepted()
            .body("Atualização de todos os saldos iniciada para cliente: " + clienteId);
    }

    /**
     * Força atualização de todos os contratos de um cliente
     */
    @PostMapping("/refresh")
    public ResponseEntity<String> forceRefreshAll(@RequestParam String clienteId) {
        CompletableFuture<Void> future = contratosService.forceRefreshAllContratos(clienteId);
        return ResponseEntity.accepted()
            .body("Atualização em lote solicitada para cliente: " + clienteId);
    }

    /**
     * Retorna status da atualização
     */
    @GetMapping("/refresh/status")
    public ResponseEntity<?> getRefreshStatus(@RequestParam String jobId) {
        return ResponseEntity.ok(contratosService.getRefreshStatus(jobId));
    }

    /**
     * Health check específico do controller
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Contratos API is running");
    }
}