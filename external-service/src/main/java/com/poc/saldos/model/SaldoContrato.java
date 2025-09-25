package com.poc.saldos.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entidade que representa o saldo atualizado de um contrato no sistema externo
 */
@Entity
@Table(name = "saldos_contratos", 
       indexes = {
           @Index(name = "idx_saldo_contrato_id", columnList = "contrato_id"),
           @Index(name = "idx_saldo_cliente_id", columnList = "cliente_id"),
           @Index(name = "idx_saldo_updated_at", columnList = "ultima_atualizacao")
       })
public class SaldoContrato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "contrato_id", unique = true, nullable = false, length = 50)
    private String contratoId;

    @NotBlank
    @Column(name = "cliente_id", nullable = false, length = 50)
    private String clienteId;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = true)
    @Column(name = "saldo_atual", precision = 15, scale = 2, nullable = false)
    private BigDecimal saldoAtual;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = true)
    @Column(name = "limite_credito", precision = 15, scale = 2, nullable = false)
    private BigDecimal limiteCredito;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = true)
    @Column(name = "saldo_disponivel", precision = 15, scale = 2, nullable = false)
    private BigDecimal saldoDisponivel;

    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private StatusSaldo status = StatusSaldo.ATIVO;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS")
    @Column(name = "ultima_atualizacao", nullable = false)
    private LocalDateTime ultimaAtualizacao;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS")
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Construtores
    public SaldoContrato() {
        this.ultimaAtualizacao = LocalDateTime.now();
        this.createdAt = LocalDateTime.now();
    }

    public SaldoContrato(String contratoId, String clienteId, BigDecimal saldoAtual, 
                        BigDecimal limiteCredito) {
        this();
        this.contratoId = contratoId;
        this.clienteId = clienteId;
        this.saldoAtual = saldoAtual;
        this.limiteCredito = limiteCredito;
        this.saldoDisponivel = limiteCredito.subtract(saldoAtual);
    }

    // Lifecycle callbacks
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.ultimaAtualizacao = LocalDateTime.now();
        calculateSaldoDisponivel();
    }

    @PreUpdate
    protected void onUpdate() {
        this.ultimaAtualizacao = LocalDateTime.now();
        calculateSaldoDisponivel();
    }

    // Business methods
    public void updateSaldo(BigDecimal novoSaldo) {
        this.saldoAtual = novoSaldo;
        calculateSaldoDisponivel();
        this.ultimaAtualizacao = LocalDateTime.now();
    }

    public void updateLimiteCredito(BigDecimal novoLimite) {
        this.limiteCredito = novoLimite;
        calculateSaldoDisponivel();
        this.ultimaAtualizacao = LocalDateTime.now();
    }

    private void calculateSaldoDisponivel() {
        if (this.limiteCredito != null && this.saldoAtual != null) {
            this.saldoDisponivel = this.limiteCredito.subtract(this.saldoAtual);
            
            // Se saldo disponível for negativo, marcar como bloqueado
            if (this.saldoDisponivel.compareTo(BigDecimal.ZERO) < 0) {
                this.status = StatusSaldo.BLOQUEADO;
            } else if (this.status == StatusSaldo.BLOQUEADO) {
                this.status = StatusSaldo.ATIVO;
            }
        }
    }

    public boolean isDisponivel() {
        return status == StatusSaldo.ATIVO && 
               saldoDisponivel != null && 
               saldoDisponivel.compareTo(BigDecimal.ZERO) >= 0;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getContratoId() { return contratoId; }
    public void setContratoId(String contratoId) { this.contratoId = contratoId; }

    public String getClienteId() { return clienteId; }
    public void setClienteId(String clienteId) { this.clienteId = clienteId; }

    public BigDecimal getSaldoAtual() { return saldoAtual; }
    public void setSaldoAtual(BigDecimal saldoAtual) { 
        this.saldoAtual = saldoAtual;
        calculateSaldoDisponivel();
    }

    public BigDecimal getLimiteCredito() { return limiteCredito; }
    public void setLimiteCredito(BigDecimal limiteCredito) { 
        this.limiteCredito = limiteCredito;
        calculateSaldoDisponivel();
    }

    public BigDecimal getSaldoDisponivel() { return saldoDisponivel; }
    public void setSaldoDisponivel(BigDecimal saldoDisponivel) { 
        this.saldoDisponivel = saldoDisponivel; 
    }

    public StatusSaldo getStatus() { return status; }
    public void setStatus(StatusSaldo status) { this.status = status; }

    public LocalDateTime getUltimaAtualizacao() { return ultimaAtualizacao; }
    public void setUltimaAtualizacao(LocalDateTime ultimaAtualizacao) { 
        this.ultimaAtualizacao = ultimaAtualizacao; 
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    // Enum para status do saldo
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    public enum StatusSaldo {
        ATIVO("ATIVO"), 
        BLOQUEADO("BLOQUEADO"), 
        SUSPENSO("SUSPENSO"), 
        INATIVO("INATIVO");
        
        private final String value;
        
        StatusSaldo(String value) {
            this.value = value;
        }
        
        @JsonValue
        public String getValue() {
            return value;
        }
        
        @JsonCreator
        public static StatusSaldo fromValue(String value) {
            for (StatusSaldo status : StatusSaldo.values()) {
                if (status.value.equals(value)) {
                    return status;
                }
            }
            throw new IllegalArgumentException("Unknown status: " + value);
        }
    }
}