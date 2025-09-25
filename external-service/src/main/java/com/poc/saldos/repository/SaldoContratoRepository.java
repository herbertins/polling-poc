package com.poc.saldos.repository;

import com.poc.saldos.model.SaldoContrato;
import com.poc.saldos.model.SaldoContrato.StatusSaldo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository para operações de saldo de contratos
 */
@Repository
public interface SaldoContratoRepository extends JpaRepository<SaldoContrato, Long> {

    /**
     * Busca saldo por ID do contrato
     */
    Optional<SaldoContrato> findByContratoId(String contratoId);

    /**
     * Busca saldos por ID do cliente
     */
    List<SaldoContrato> findByClienteId(String clienteId);

    /**
     * Busca saldos por cliente e status
     */
    List<SaldoContrato> findByClienteIdAndStatus(String clienteId, StatusSaldo status);

    /**
     * Busca saldos disponíveis (status ATIVO e saldo disponível > 0)
     */
    @Query("SELECT s FROM SaldoContrato s WHERE s.clienteId = :clienteId " +
           "AND s.status = 'ATIVO' AND s.saldoDisponivel > 0")
    List<SaldoContrato> findSaldosDisponiveisByClienteId(@Param("clienteId") String clienteId);

    /**
     * Busca contratos com saldo atualizado após uma data específica
     */
    List<SaldoContrato> findByUltimaAtualizacaoAfter(LocalDateTime dataLimite);

    /**
     * Busca contratos por status
     */
    List<SaldoContrato> findByStatus(StatusSaldo status);

    /**
     * Verifica se um contrato existe
     */
    boolean existsByContratoId(String contratoId);

    /**
     * Busca contratos com limite de crédito acima de um valor
     */
    @Query("SELECT s FROM SaldoContrato s WHERE s.limiteCredito >= :valor")
    List<SaldoContrato> findByLimiteCreditoGreaterThanEqual(@Param("valor") java.math.BigDecimal valor);

    /**
     * Busca contratos com saldo disponível abaixo de um valor (alerta)
     */
    @Query("SELECT s FROM SaldoContrato s WHERE s.saldoDisponivel < :valor AND s.status = 'ATIVO'")
    List<SaldoContrato> findContratosComBaixoSaldo(@Param("valor") java.math.BigDecimal valor);
}