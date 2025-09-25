package com.poc.saldos.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.poc.saldos.model.SaldoContrato.StatusSaldo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class SimpleSaldoDTO {
    
    private String contratoId;
    private String clienteId;
    private BigDecimal saldoAtual;
    private BigDecimal limiteCredito;
    private BigDecimal saldoDisponivel;
    private StatusSaldo status;
    private LocalDateTime ultimaAtualizacao;

    public SimpleSaldoDTO() {}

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

    public LocalDateTime getUltimaAtualizacao() { return ultimaAtualizacao; }
    public void setUltimaAtualizacao(LocalDateTime ultimaAtualizacao) { 
        this.ultimaAtualizacao = ultimaAtualizacao; 
    }
}