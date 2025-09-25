package com.poc.saldos.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

/**
 * DTO para requisição de atualização de saldo
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AtualizarSaldoRequestDTO {

    @NotNull
    @DecimalMin(value = "0.0", inclusive = true, message = "Saldo deve ser maior ou igual a zero")
    private BigDecimal novoSaldo;

    @DecimalMin(value = "0.0", inclusive = true, message = "Limite de crédito deve ser maior ou igual a zero")
    private BigDecimal novoLimiteCredito;

    private String motivo;

    // Construtores
    public AtualizarSaldoRequestDTO() {}

    public AtualizarSaldoRequestDTO(BigDecimal novoSaldo) {
        this.novoSaldo = novoSaldo;
    }

    public AtualizarSaldoRequestDTO(BigDecimal novoSaldo, BigDecimal novoLimiteCredito, String motivo) {
        this.novoSaldo = novoSaldo;
        this.novoLimiteCredito = novoLimiteCredito;
        this.motivo = motivo;
    }

    // Getters and Setters
    public BigDecimal getNovoSaldo() { return novoSaldo; }
    public void setNovoSaldo(BigDecimal novoSaldo) { this.novoSaldo = novoSaldo; }

    public BigDecimal getNovoLimiteCredito() { return novoLimiteCredito; }
    public void setNovoLimiteCredito(BigDecimal novoLimiteCredito) { 
        this.novoLimiteCredito = novoLimiteCredito; 
    }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
}