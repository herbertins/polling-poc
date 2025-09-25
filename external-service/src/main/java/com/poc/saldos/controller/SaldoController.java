package com.poc.saldos.controller;

import com.poc.saldos.dto.AtualizarSaldoRequestDTO;
import com.poc.saldos.dto.SaldoResponseDTO;
import com.poc.saldos.dto.SimpleSaldoDTO;
import com.poc.saldos.service.SaldoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import com.poc.saldos.model.SaldoContrato.StatusSaldo;

/**
 * Controller REST para operações de saldo de contratos
 */
@RestController
@RequestMapping("/api/v1/saldos")
@CrossOrigin(origins = "*")
public class SaldoController {

    @Autowired
    private SaldoService saldoService;

    /**
     * Busca saldo de um contrato específico
     * GET /api/v1/saldos/contrato/{contratoId}
     */
    @GetMapping("/contrato/{contratoId}")
    public ResponseEntity<SaldoResponseDTO> buscarSaldoPorContrato(@PathVariable String contratoId) {
        try {
            Optional<SaldoResponseDTO> saldo = saldoService.buscarSaldoPorContrato(contratoId);
            
            if (saldo.isPresent()) {
                return ResponseEntity.ok(saldo.get());
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Busca saldo de um contrato específico (versão simples para debug)
     * GET /api/v1/saldos/contrato/{contratoId}/simple
     */
    @GetMapping("/contrato/{contratoId}/simple")
    public ResponseEntity<SimpleSaldoDTO> buscarSaldoPorContratoSimples(@PathVariable String contratoId) {
        try {
            Optional<SimpleSaldoDTO> saldo = saldoService.buscarSaldoPorContratoSimples(contratoId);
            
            if (saldo.isPresent()) {
                return ResponseEntity.ok(saldo.get());
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Busca dados brutos do contrato para debug
     * GET /api/v1/saldos/contrato/{contratoId}/raw
     */
    @GetMapping("/contrato/{contratoId}/raw")
    public ResponseEntity<String> buscarDadosBrutos(@PathVariable String contratoId) {
        try {
            Optional<SimpleSaldoDTO> saldoOpt = saldoService.buscarSaldoPorContratoSimples(contratoId);
            
            if (saldoOpt.isPresent()) {
                SimpleSaldoDTO saldo = saldoOpt.get();
                String rawData = String.format(
                    "ContratoId: %s, ClienteId: %s, Status: %s, SaldoAtual: %s", 
                    saldo.getContratoId(), 
                    saldo.getClienteId(), 
                    saldo.getStatus() != null ? saldo.getStatus().name() : "NULL",
                    saldo.getSaldoAtual()
                );
                return ResponseEntity.ok(rawData);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.ok("ERRO: " + e.getMessage());
        }
    }

    /**
     * Teste de serialização de enum
     * GET /api/v1/saldos/test
     */
    @GetMapping("/test")
    public ResponseEntity<SaldoResponseDTO> testeSerializacao() {
        try {
            SaldoResponseDTO dto = new SaldoResponseDTO();
            dto.setContratoId("TEST-001");
            dto.setClienteId("CLIENTE-001");
            dto.setSaldoAtual(new BigDecimal("1000.00"));
            dto.setLimiteCredito(new BigDecimal("5000.00"));
            dto.setSaldoDisponivel(new BigDecimal("4000.00"));
            dto.setStatus(StatusSaldo.ATIVO);
            dto.setUltimaAtualizacao(LocalDateTime.now().toString());
            dto.setDisponivel(true);
            
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Busca saldos de todos os contratos de um cliente
     * GET /api/v1/saldos/cliente/{clienteId}
     */
    @GetMapping("/cliente/{clienteId}")
    public ResponseEntity<List<SaldoResponseDTO>> buscarSaldosPorCliente(@PathVariable String clienteId) {
        try {
            List<SaldoResponseDTO> saldos = saldoService.buscarSaldosPorCliente(clienteId);
            return ResponseEntity.ok(saldos);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Busca apenas saldos disponíveis de um cliente
     * GET /api/v1/saldos/cliente/{clienteId}/disponiveis
     */
    @GetMapping("/cliente/{clienteId}/disponiveis")
    public ResponseEntity<List<SaldoResponseDTO>> buscarSaldosDisponiveisPorCliente(@PathVariable String clienteId) {
        try {
            List<SaldoResponseDTO> saldos = saldoService.buscarSaldosDisponiveisPorCliente(clienteId);
            return ResponseEntity.ok(saldos);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Atualiza saldo de um contrato
     * PUT /api/v1/saldos/contrato/{contratoId}
     */
    @PutMapping("/contrato/{contratoId}")
    public ResponseEntity<SaldoResponseDTO> atualizarSaldo(
            @PathVariable String contratoId,
            @Valid @RequestBody AtualizarSaldoRequestDTO request) {
        try {
            SaldoResponseDTO saldoAtualizado = saldoService.atualizarSaldo(contratoId, request);
            return ResponseEntity.ok(saldoAtualizado);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("não encontrado")) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Cria um novo saldo de contrato
     * POST /api/v1/saldos/contrato/{contratoId}
     */
    @PostMapping("/contrato/{contratoId}")
    public ResponseEntity<SaldoResponseDTO> criarSaldoContrato(
            @PathVariable String contratoId,
            @RequestParam String clienteId,
            @RequestParam BigDecimal saldoInicial,
            @RequestParam BigDecimal limiteCredito) {
        try {
            SaldoResponseDTO novoSaldo = saldoService.criarSaldoContrato(
                    contratoId, clienteId, saldoInicial, limiteCredito);
            return ResponseEntity.status(HttpStatus.CREATED).body(novoSaldo);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("já existe")) {
                return ResponseEntity.status(HttpStatus.CONFLICT).build();
            }
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Lista contratos com baixo saldo disponível
     * GET /api/v1/saldos/alertas/baixo-saldo
     */
    @GetMapping("/alertas/baixo-saldo")
    public ResponseEntity<List<SaldoResponseDTO>> buscarContratosComBaixoSaldo(
            @RequestParam(defaultValue = "100.00") BigDecimal limiteAlerta) {
        try {
            List<SaldoResponseDTO> contratos = saldoService.buscarContratosComBaixoSaldo(limiteAlerta);
            return ResponseEntity.ok(contratos);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Busca saldos atualizados recentemente
     * GET /api/v1/saldos/recentes
     */
    @GetMapping("/recentes")
    public ResponseEntity<List<SaldoResponseDTO>> buscarSaldosAtualizadosRecentemente(
            @RequestParam(defaultValue = "60") int minutosAtras) {
        try {
            List<SaldoResponseDTO> saldos = saldoService.buscarSaldosAtualizadosRecentemente(minutosAtras);
            return ResponseEntity.ok(saldos);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Simula flutuação de saldos (para demonstração)
     * POST /api/v1/saldos/simular-flutuacao
     */
    @PostMapping("/simular-flutuacao")
    public ResponseEntity<Void> simularFlutuacaoSaldos() {
        try {
            saldoService.simularFlutuacaoSaldos();
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Endpoint de health check
     * GET /api/v1/saldos/health
     */
    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Serviço de Saldos está funcionando!");
    }
}