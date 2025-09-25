package com.poc.saldos.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.poc.saldos.model.SaldoContrato.StatusSaldo;

import java.math.BigDecimal;

/**
 * DTO para resposta de consulta de saldo
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SaldoResponseDTO {

    private String contratoId;
    private String clienteId;
    private BigDecimal saldoAtual;
    private BigDecimal limiteCredito;
    private BigDecimal saldoDisponivel;
    private StatusSaldo status;
    private String ultimaAtualizacao; // Mudando para String para evitar problemas de serialização
    private Boolean disponivel;

    // Construtores
    public SaldoResponseDTO() {}

    public SaldoResponseDTO(String contratoId, String clienteId, BigDecimal saldoAtual, 
                           BigDecimal limiteCredito, BigDecimal saldoDisponivel, 
                           StatusSaldo status, String ultimaAtualizacao) {
        this.contratoId = contratoId;
        this.clienteId = clienteId;
        this.saldoAtual = saldoAtual;
        this.limiteCredito = limiteCredito;
        this.saldoDisponivel = saldoDisponivel;
        this.status = status;
        this.ultimaAtualizacao = ultimaAtualizacao;
        this.disponivel = status == StatusSaldo.ATIVO && 
                         saldoDisponivel != null && 
                         saldoDisponivel.compareTo(BigDecimal.ZERO) >= 0;
    }

    // Getters and Setters
    public String getContratoId() { return contratoId; }
    public void setContratoId(String contratoId) { this.contratoId = contratoId; }

    public String getClienteId() { return clienteId; }
    public void setClienteId(String clienteId) { this.clienteId = clienteId; }

    public BigDecimal getSaldoAtual() { return saldoAtual; }
    public void setSaldoAtual(BigDecimal saldoAtual) { this.saldoAtual = saldoAtual; }

    public BigDecimal getLimiteCredito() { return limiteCredito; }
    public void setLimiteCredito(BigDecimal limiteCredito) { this.limiteCredito = limiteCredito; }

    public BigDecimal getSaldoDisponivel() { return saldoDisponivel; }
    public void setSaldoDisponivel(BigDecimal saldoDisponivel) { this.saldoDisponivel = saldoDisponivel; }

    public StatusSaldo getStatus() { return status; }
    public void setStatus(StatusSaldo status) { this.status = status; }

    public String getUltimaAtualizacao() { return ultimaAtualizacao; }
    public void setUltimaAtualizacao(String ultimaAtualizacao) { 
        this.ultimaAtualizacao = ultimaAtualizacao; 
    }

    public Boolean getDisponivel() { return disponivel; }
    public void setDisponivel(Boolean disponivel) { this.disponivel = disponivel; }
}