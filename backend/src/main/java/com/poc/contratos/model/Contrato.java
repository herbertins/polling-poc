package com.poc.contratos.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Contrato {
    private String contratoId;
    private String clienteId;
    private String produto;
    private BigDecimal valorOriginal;
    private BigDecimal valorAtual;
    private String status;
    private LocalDateTime ultimaAtualizacao;
    private boolean stale;

    // Constructors
    public Contrato() {}

    public Contrato(String contratoId, String clienteId, String produto, 
                   BigDecimal valorOriginal, BigDecimal valorAtual, String status) {
        this.contratoId = contratoId;
        this.clienteId = clienteId;
        this.produto = produto;
        this.valorOriginal = valorOriginal;
        this.valorAtual = valorAtual;
        this.status = status;
        this.ultimaAtualizacao = LocalDateTime.now();
        this.stale = false;
    }

    // Getters and Setters
    public String getContratoId() { return contratoId; }
    public void setContratoId(String contratoId) { this.contratoId = contratoId; }

    public String getClienteId() { return clienteId; }
    public void setClienteId(String clienteId) { this.clienteId = clienteId; }

    public String getProduto() { return produto; }
    public void setProduto(String produto) { this.produto = produto; }

    public BigDecimal getValorOriginal() { return valorOriginal; }
    public void setValorOriginal(BigDecimal valorOriginal) { this.valorOriginal = valorOriginal; }

    public BigDecimal getValorAtual() { return valorAtual; }
    public void setValorAtual(BigDecimal valorAtual) { this.valorAtual = valorAtual; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getUltimaAtualizacao() { return ultimaAtualizacao; }
    public void setUltimaAtualizacao(LocalDateTime ultimaAtualizacao) { this.ultimaAtualizacao = ultimaAtualizacao; }

    public boolean isStale() { return stale; }
    public void setStale(boolean stale) { this.stale = stale; }
}