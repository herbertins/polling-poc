package com.poc.saldos.service;

import com.poc.saldos.dto.AtualizarSaldoRequestDTO;
import com.poc.saldos.dto.SaldoResponseDTO;
import com.poc.saldos.dto.SimpleSaldoDTO;
import com.poc.saldos.model.SaldoContrato;
import com.poc.saldos.model.SaldoContrato.StatusSaldo;
import com.poc.saldos.repository.SaldoContratoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Serviço para gerenciamento de saldos de contratos
 */
@Service
@Transactional
public class SaldoService {

    private static final Logger log = LoggerFactory.getLogger(SaldoService.class);

    @Autowired
    private SaldoContratoRepository saldoRepository;

    private final Random random = new Random();

    /**
     * Busca saldo de um contrato específico
     */
    @Cacheable(value = "saldos", key = "#contratoId")
    @Transactional(readOnly = true)
    public Optional<SimpleSaldoDTO> buscarSaldoPorContratoSimples(String contratoId) {
        log.debug("Buscando saldo para contrato (versão simples): {}", contratoId);
        Optional<SaldoContrato> saldoOptional = saldoRepository.findByContratoId(contratoId);
        if (saldoOptional.isPresent()) {
            SaldoContrato saldo = saldoOptional.get();
            log.debug("Saldo encontrado: contratoId={}, status={}", saldo.getContratoId(), saldo.getStatus());
            SimpleSaldoDTO dto = convertToSimpleDTO(saldo);
            log.debug("DTO simples criado: contratoId={}, status={}", dto.getContratoId(), dto.getStatus());
            return Optional.of(dto);
        } else {
            log.debug("Saldo não encontrado para contrato: {}", contratoId);
            return Optional.empty();
        }
    }

    @Cacheable(value = "saldos", key = "#contratoId")
    @Transactional(readOnly = true)
    public Optional<SaldoResponseDTO> buscarSaldoPorContrato(String contratoId) {
        log.debug("Buscando saldo para contrato: {}", contratoId);
        Optional<SaldoContrato> saldoOptional = saldoRepository.findByContratoId(contratoId);
        if (saldoOptional.isPresent()) {
            SaldoContrato saldo = saldoOptional.get();
            log.debug("Saldo encontrado: contratoId={}, status={}", saldo.getContratoId(), saldo.getStatus());
            SaldoResponseDTO dto = convertToDTO(saldo);
            log.debug("DTO criado: contratoId={}, status={}", dto.getContratoId(), dto.getStatus());
            return Optional.of(dto);
        } else {
            log.debug("Saldo não encontrado para contrato: {}", contratoId);
            return Optional.empty();
        }
    }

    /**
     * Busca saldos de todos os contratos de um cliente
     */
    @Cacheable(value = "saldos-cliente", key = "#clienteId")
    @Transactional(readOnly = true)
    public List<SaldoResponseDTO> buscarSaldosPorCliente(String clienteId) {
        return saldoRepository.findByClienteId(clienteId)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Busca apenas saldos disponíveis de um cliente
     */
    @Transactional(readOnly = true)
    public List<SaldoResponseDTO> buscarSaldosDisponiveisPorCliente(String clienteId) {
        return saldoRepository.findSaldosDisponiveisByClienteId(clienteId)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Atualiza saldo de um contrato
     */
    @CacheEvict(value = {"saldos", "saldos-cliente"}, allEntries = true)
    public SaldoResponseDTO atualizarSaldo(String contratoId, AtualizarSaldoRequestDTO request) {
        SaldoContrato saldo = saldoRepository.findByContratoId(contratoId)
                .orElseThrow(() -> new RuntimeException("Contrato não encontrado: " + contratoId));

        // Atualizar saldo
        if (request.getNovoSaldo() != null) {
            saldo.setSaldoAtual(request.getNovoSaldo());
        }

        // Atualizar limite se fornecido
        if (request.getNovoLimiteCredito() != null) {
            saldo.setLimiteCredito(request.getNovoLimiteCredito());
        }

        saldo.setUltimaAtualizacao(LocalDateTime.now());
        
        SaldoContrato saldoAtualizado = saldoRepository.save(saldo);
        return convertToDTO(saldoAtualizado);
    }

    /**
     * Simula flutuação automática de saldos (para demonstração)
     */
    public void simularFlutuacaoSaldos() {
        List<SaldoContrato> saldos = saldoRepository.findByStatus(StatusSaldo.ATIVO);
        
        for (SaldoContrato saldo : saldos) {
            // Simula variação de +/- 5% no saldo atual
            BigDecimal variacao = saldo.getSaldoAtual()
                    .multiply(BigDecimal.valueOf(0.05))
                    .multiply(BigDecimal.valueOf((random.nextDouble() - 0.5) * 2));
            
            BigDecimal novoSaldo = saldo.getSaldoAtual().add(variacao);
            
            // Garante que o saldo não fique negativo
            if (novoSaldo.compareTo(BigDecimal.ZERO) < 0) {
                novoSaldo = BigDecimal.ZERO;
            }
            
            saldo.setSaldoAtual(novoSaldo);
            saldo.setUltimaAtualizacao(LocalDateTime.now());
        }
        
        saldoRepository.saveAll(saldos);
        
        // Limpar cache após atualização em massa
        evictAllCaches();
    }

    /**
     * Cria um novo saldo de contrato
     */
    public SaldoResponseDTO criarSaldoContrato(String contratoId, String clienteId, 
                                              BigDecimal saldoInicial, BigDecimal limiteCredito) {
        if (saldoRepository.existsByContratoId(contratoId)) {
            throw new RuntimeException("Saldo já existe para o contrato: " + contratoId);
        }

        SaldoContrato novoSaldo = new SaldoContrato(contratoId, clienteId, saldoInicial, limiteCredito);
        SaldoContrato saldoSalvo = saldoRepository.save(novoSaldo);
        
        return convertToDTO(saldoSalvo);
    }

    /**
     * Lista todos os contratos com baixo saldo disponível
     */
    @Transactional(readOnly = true)
    public List<SaldoResponseDTO> buscarContratosComBaixoSaldo(BigDecimal limiteAlerta) {
        return saldoRepository.findContratosComBaixoSaldo(limiteAlerta)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Converte entidade para DTO
     */
    private SaldoResponseDTO convertToDTO(SaldoContrato saldo) {
        log.debug("Convertendo SaldoContrato para DTO: contratoId={}, status={}", 
                  saldo.getContratoId(), saldo.getStatus());
        
        try {
            SaldoResponseDTO dto = new SaldoResponseDTO();
            dto.setContratoId(saldo.getContratoId());
            dto.setClienteId(saldo.getClienteId());
            dto.setSaldoAtual(saldo.getSaldoAtual());
            dto.setLimiteCredito(saldo.getLimiteCredito());
            dto.setSaldoDisponivel(saldo.getSaldoDisponivel());
            dto.setStatus(saldo.getStatus());
            dto.setUltimaAtualizacao(saldo.getUltimaAtualizacao() != null ? 
                                    saldo.getUltimaAtualizacao().toString() : null);
            dto.setDisponivel(saldo.getStatus() == StatusSaldo.ATIVO && 
                              saldo.getSaldoDisponivel() != null && 
                              saldo.getSaldoDisponivel().compareTo(BigDecimal.ZERO) >= 0);
            
            log.debug("DTO criado com sucesso: contratoId={}, status={}, saldoAtual={}, saldoDisponivel={}", 
                      dto.getContratoId(), dto.getStatus(), dto.getSaldoAtual(), dto.getSaldoDisponivel());
            return dto;
        } catch (Exception e) {
            log.error("Erro ao converter para DTO: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Limpa todos os caches
     */
    @CacheEvict(value = {"saldos", "saldos-cliente"}, allEntries = true)
    public void evictAllCaches() {
        // Método para limpeza manual de cache
    }

    /**
     * Busca saldos atualizados recentemente
     */
    @Transactional(readOnly = true)
    public List<SaldoResponseDTO> buscarSaldosAtualizadosRecentemente(int minutosAtras) {
        LocalDateTime dataLimite = LocalDateTime.now().minusMinutes(minutosAtras);
        return saldoRepository.findByUltimaAtualizacaoAfter(dataLimite)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    private SimpleSaldoDTO convertToSimpleDTO(SaldoContrato saldo) {
        log.debug("Convertendo SaldoContrato para SimpleSaldoDTO: contratoId={}, status={}", 
                  saldo.getContratoId(), saldo.getStatus());
        
        SimpleSaldoDTO dto = new SimpleSaldoDTO();
        dto.setContratoId(saldo.getContratoId());
        dto.setClienteId(saldo.getClienteId());
        dto.setSaldoAtual(saldo.getSaldoAtual());
        dto.setLimiteCredito(saldo.getLimiteCredito());
        dto.setSaldoDisponivel(saldo.getSaldoDisponivel());
        dto.setStatus(saldo.getStatus());
        // Temporariamente removendo LocalDateTime
        // dto.setUltimaAtualizacao(saldo.getUltimaAtualizacao());
        
        log.debug("SimpleSaldoDTO criado com sucesso: contratoId={}, status={}", 
                  dto.getContratoId(), dto.getStatus());
        return dto;
    }
}