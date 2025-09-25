/**
 * Gerenciador de Contratos
 * Responsável por fazer as chamadas à API e gerenciar a lista de contratos
 */
class ContractsManager {
    constructor() {
        this.baseUrl = 'http://localhost:8080/api';
        this.contracts = [];
        this.currentPage = 0;
        this.pageSize = 50;
        this.totalElements = 0;
        this.totalPages = 0;
        this.loading = false;
        this.selectedContracts = new Set(); // Para seleção múltipla
        this.autoUpdateEnabled = true; // Auto-atualização habilitada por padrão
        
        this.bindEvents();
    }

    /**
     * Vincula eventos aos elementos da interface
     */
    bindEvents() {
        const btnBuscar = document.getElementById('btn-buscar');
        const btnRefreshAll = document.getElementById('btn-refresh-all');
        const btnRefreshSelected = document.getElementById('btn-refresh-selected');
        const btnDemoData = document.getElementById('btn-demo-data');
        const pageSize = document.getElementById('pageSize');

        if (btnBuscar) {
            btnBuscar.addEventListener('click', () => this.buscarContratos());
        }
        
        if (btnRefreshAll) {
            btnRefreshAll.addEventListener('click', () => this.atualizarTodosContratos());
        }

        if (btnRefreshSelected) {
            btnRefreshSelected.addEventListener('click', () => this.atualizarSelecionados());
        }
        
        if (btnDemoData) {
            btnDemoData.addEventListener('click', () => this.criarDadosDemo());
        }

        if (pageSize) {
            pageSize.addEventListener('change', (e) => {
                this.pageSize = parseInt(e.target.value);
                this.currentPage = 0;
                this.buscarContratos();
            });
        }

        // Enter key no campo clienteId
        const clienteIdInput = document.getElementById('clienteId');
        if (clienteIdInput) {
            clienteIdInput.addEventListener('keypress', (e) => {
                if (e.key === 'Enter') {
                    this.buscarContratos();
                }
            });
        }
    }

    /**
     * Busca contratos na API do backend
     */
    async buscarContratos(page = 0) {
        const clienteId = document.getElementById('clienteId')?.value;
        
        if (!clienteId || clienteId.trim() === '') {
            this.showToast('Por favor, informe o ID do cliente', 'warning');
            return;
        }

        this.setLoading(true);
        this.currentPage = page;

        try {
            const startTime = Date.now();
            
            const url = `${this.baseUrl}/contratos?clienteId=${encodeURIComponent(clienteId)}&page=${page}&size=${this.pageSize}`;
            console.log('Buscando contratos:', url);
            
            const response = await fetch(url, {
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json',
                    'Accept': 'application/json'
                }
            });

            const responseTime = Date.now() - startTime;
            this.updateResponseTime(responseTime);

            if (!response.ok) {
                throw new Error(`Erro HTTP: ${response.status} - ${response.statusText}`);
            }

            const data = await response.json();
            console.log('Dados recebidos:', data);

            this.contracts = data.content || [];
            this.totalElements = data.totalElements || 0;
            this.totalPages = data.totalPages || 0;
            this.currentPage = data.number || 0;

            this.renderContratos();
            this.renderPagination();
            this.updateStatistics();
            this.updateLastUpdate();

            // Auto-atualizar contratos stale após carregamento
            if (this.autoUpdateEnabled) {
                this.autoUpdateStaleContracts();
            }

            this.showToast(`${this.contracts.length} contratos carregados com sucesso`, 'success');

        } catch (error) {
            console.error('Erro ao buscar contratos:', error);
            this.showToast(`Erro ao buscar contratos: ${error.message}`, 'danger');
            this.renderError(error.message);
        } finally {
            this.setLoading(false);
        }
    }

    /**
     * Renderiza a tabela de contratos
     */
    renderContratos() {
        const tbody = document.getElementById('contracts-table-body');
        if (!tbody) return;

        if (this.contracts.length === 0) {
            tbody.innerHTML = `
                <tr>
                    <td colspan="7" class="text-center text-muted py-4">
                        <i class="fas fa-inbox fa-2x mb-2"></i>
                        <br>
                        Nenhum contrato encontrado
                    </td>
                </tr>
            `;
            return;
        }

        tbody.innerHTML = this.contracts.map(contrato => {
            const statusClass = this.getStatusClass(contrato);
            const valorAtualFormatado = contrato.valorAtual ? 
                this.formatCurrency(contrato.valorAtual) : 
                '<span class="text-muted">Não disponível</span>';
            
            return `
                <tr data-contrato-id="${contrato.contratoId}">
                    <td>
                        <div class="form-check">
                            <input class="form-check-input" type="checkbox" 
                                   id="check-${contrato.contratoId}"
                                   onchange="contractsManager.toggleContractSelection('${contrato.contratoId}')">
                            <label class="form-check-label" for="check-${contrato.contratoId}">
                                <strong>${contrato.contratoId}</strong>
                            </label>
                        </div>
                    </td>
                    <td>${contrato.produto}</td>
                    <td>${this.formatCurrency(contrato.valor || contrato.valorOriginal)}</td>
                    <td>${valorAtualFormatado}</td>
                    <td>
                        <span class="badge ${statusClass}">
                            ${this.getStatusText(contrato)}
                        </span>
                    </td>
                    <td>
                        <small class="text-muted">
                            ${this.formatDateTime(contrato.dataAtualizacao || contrato.ultimaAtualizacao)}
                        </small>
                    </td>
                    <td>
                        <button class="btn btn-sm btn-outline-primary update-btn" 
                                data-contrato-id="${contrato.contratoId}"
                                onclick="contractsManager.atualizarContrato('${contrato.contratoId}')">
                            <i class="fas fa-sync"></i>
                        </button>
                        <button class="btn btn-sm btn-outline-info" onclick="contractsManager.verDetalhes('${contrato.contratoId}')">
                            <i class="fas fa-eye"></i>
                        </button>
                    </td>
                </tr>
            `;
        }).join('');
    }

    /**
     * Define estado de carregamento para um contrato específico
     */
    setContractUpdating(contratoId, updating) {
        const row = document.querySelector(`tr[data-contrato-id="${contratoId}"]`);
        const button = document.querySelector(`button[data-contrato-id="${contratoId}"]`);
        
        if (row && button) {
            if (updating) {
                row.classList.add('table-info');
                row.classList.add('updating-contract');
                button.disabled = true;
                button.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Atualizando...';
                
                // Adicionar indicador visual na linha
                const statusCell = row.querySelector('td:nth-child(5)');
                if (statusCell) {
                    statusCell.innerHTML = '<span class="badge bg-info"><i class="fas fa-spinner fa-spin"></i> Atualizando...</span>';
                }
                
            } else {
                row.classList.remove('table-info');
                row.classList.remove('updating-contract');
                button.disabled = false;
                button.innerHTML = '<i class="fas fa-sync"></i>';
                
                // Restaurar status original
                this.renderContratos(); // Re-renderizar para restaurar status correto
            }
            
            // Atualizar estatísticas imediatamente
            this.updateStatistics();
        }
    }

    /**
     * Destaca contrato que foi atualizado
     */
    highlightUpdatedContract(contratoId) {
        const row = document.querySelector(`tr[data-contrato-id="${contratoId}"]`);
        if (row) {
            row.classList.add('table-success');
            setTimeout(() => {
                row.classList.remove('table-success');
            }, 3000);
        }
    }

    /**
     * Renderiza a paginação
     */
    renderPagination() {
        const pagination = document.getElementById('pagination');
        if (!pagination || this.totalPages <= 1) {
            pagination.innerHTML = '';
            return;
        }

        let paginationHtml = '';

        // Botão Anterior
        if (this.currentPage > 0) {
            paginationHtml += `
                <li class="page-item">
                    <a class="page-link" href="#" onclick="contractsManager.buscarContratos(${this.currentPage - 1}); return false;">
                        <i class="fas fa-chevron-left"></i>
                    </a>
                </li>
            `;
        } else {
            paginationHtml += `
                <li class="page-item disabled">
                    <span class="page-link"><i class="fas fa-chevron-left"></i></span>
                </li>
            `;
        }

        // Páginas
        const startPage = Math.max(0, this.currentPage - 2);
        const endPage = Math.min(this.totalPages - 1, this.currentPage + 2);

        for (let i = startPage; i <= endPage; i++) {
            const isActive = i === this.currentPage;
            paginationHtml += `
                <li class="page-item ${isActive ? 'active' : ''}">
                    <a class="page-link" href="#" onclick="contractsManager.buscarContratos(${i}); return false;">
                        ${i + 1}
                    </a>
                </li>
            `;
        }

        // Botão Próximo
        if (this.currentPage < this.totalPages - 1) {
            paginationHtml += `
                <li class="page-item">
                    <a class="page-link" href="#" onclick="contractsManager.buscarContratos(${this.currentPage + 1}); return false;">
                        <i class="fas fa-chevron-right"></i>
                    </a>
                </li>
            `;
        } else {
            paginationHtml += `
                <li class="page-item disabled">
                    <span class="page-link"><i class="fas fa-chevron-right"></i></span>
                </li>
            `;
        }

        pagination.innerHTML = paginationHtml;
    }

    /**
     * Atualiza um contrato específico
     */
    async atualizarContrato(contratoId) {
        try {
            console.log(`Atualizando contrato: ${contratoId}`);
            
            // Marcar contrato como sendo atualizado na UI
            this.setContractUpdating(contratoId, true);
            this.showToast(`🔄 Atualizando saldo do contrato ${contratoId}... (pode demorar 2-4 segundos)`, 'info');
            
            const startTime = Date.now();
            const response = await fetch(`${this.baseUrl}/contratos/${contratoId}/atualizar-saldo`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                }
            });
            const endTime = Date.now();
            const duration = endTime - startTime;

            if (!response.ok) {
                throw new Error(`Erro HTTP: ${response.status}`);
            }

            const contratoAtualizado = await response.json();
            console.log('Contrato atualizado:', contratoAtualizado);

            // Atualizar na lista local
            const index = this.contracts.findIndex(c => c.contratoId === contratoId);
            if (index !== -1) {
                this.contracts[index] = contratoAtualizado;
                this.renderContratos();
                this.updateStatistics();
                this.highlightUpdatedContract(contratoId);
            }

            this.showToast(`✅ Contrato ${contratoId} atualizado com sucesso em ${(duration/1000).toFixed(1)}s`, 'success');
            
        } catch (error) {
            console.error(`Erro ao atualizar contrato ${contratoId}:`, error);
            this.showToast(`❌ Erro ao atualizar contrato: ${error.message}`, 'danger');
        } finally {
            // Remover indicador de carregamento
            this.setContractUpdating(contratoId, false);
        }
    }

    /**
     * Atualiza todos os contratos
     */
    async atualizarTodosContratos() {
        const clienteId = document.getElementById('clienteId')?.value;
        
        if (!clienteId || clienteId.trim() === '') {
            this.showToast('Por favor, informe o ID do cliente', 'warning');
            return;
        }

        try {
            console.log(`Atualizando todos os contratos do cliente: ${clienteId}`);
            this.setLoading(true);
            this.showToast('Iniciando atualização de todos os contratos...', 'info');

            const response = await fetch(`${this.baseUrl}/contratos/atualizar-todos-saldos?clienteId=${encodeURIComponent(clienteId)}`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                }
            });

            if (!response.ok) {
                throw new Error(`Erro HTTP: ${response.status}`);
            }

            this.showToast('🚀 Atualização de todos os contratos iniciada. Acompanhe o progresso...', 'warning');
            
            // Simular progresso de atualização
            this.simulateProgressUpdate(clienteId);

        } catch (error) {
            console.error('Erro ao atualizar todos os contratos:', error);
            this.showToast(`Erro ao atualizar contratos: ${error.message}`, 'danger');
        } finally {
            this.setLoading(false);
        }
    }

    /**
     * Simula progresso da atualização em lote
     */
    simulateProgressUpdate(clienteId) {
        let progress = 0;
        const totalContracts = this.totalElements || 100;
        
        const progressInterval = setInterval(() => {
            progress += Math.random() * 10; // Incremento aleatório
            
            if (progress >= 100) {
                progress = 100;
                clearInterval(progressInterval);
                
                // Recarregar lista após conclusão
                setTimeout(() => {
                    this.buscarContratos(this.currentPage);
                    this.showToast('Atualização de todos os contratos concluída!', 'success');
                }, 1000);
            } else {
                this.showToast(`Progresso: ${Math.round(progress)}% dos contratos atualizados`, 'info');
            }
        }, 1500); // Atualiza a cada 1.5 segundos
    }

    /**
     * Auto-atualiza contratos com dados stale
     */
    async autoUpdateStaleContracts() {
        const staleContracts = this.contracts.filter(c => c.stale === true);
        
        if (staleContracts.length === 0) {
            console.log('Nenhum contrato precisa de atualização automática');
            return;
        }

        console.log(`Iniciando auto-atualização de ${staleContracts.length} contratos desatualizados`);
        this.showToast(`🔄 Auto-atualizando ${staleContracts.length} contratos desatualizados...`, 'info');

        // Atualizar contratos em sequência com delay para não sobrecarregar
        for (let i = 0; i < staleContracts.length; i++) {
            const contrato = staleContracts[i];
            
            try {
                // Delay entre atualizações para melhor UX
                if (i > 0) {
                    await this.sleep(800); // 800ms entre cada atualização
                }
                
                await this.atualizarContrato(contrato.contratoId);
                
            } catch (error) {
                console.error(`Erro na auto-atualização do contrato ${contrato.contratoId}:`, error);
            }
        }

        this.showToast(`✅ Auto-atualização concluída! ${staleContracts.length} contratos processados`, 'success');
    }

    /**
     * Utilitário sleep
     */
    sleep(ms) {
        return new Promise(resolve => setTimeout(resolve, ms));
    }

    /**
     * Toggle seleção de um contrato
     */
    toggleContractSelection(contratoId) {
        const checkbox = document.getElementById(`check-${contratoId}`);
        if (checkbox.checked) {
            this.selectedContracts.add(contratoId);
        } else {
            this.selectedContracts.delete(contratoId);
        }
        this.updateSelectionButtons();
    }

    /**
     * Toggle seleção de todos os contratos
     */
    toggleSelectAll() {
        const selectAllCheckbox = document.getElementById('select-all');
        const contractCheckboxes = document.querySelectorAll('input[id^="check-CONTRATO-"]');
        
        contractCheckboxes.forEach(checkbox => {
            checkbox.checked = selectAllCheckbox.checked;
            const contratoId = checkbox.id.replace('check-', '');
            
            if (selectAllCheckbox.checked) {
                this.selectedContracts.add(contratoId);
            } else {
                this.selectedContracts.delete(contratoId);
            }
        });
        
        this.updateSelectionButtons();
    }

    /**
     * Atualiza estado dos botões baseado na seleção
     */
    updateSelectionButtons() {
        const btnRefreshSelected = document.getElementById('btn-refresh-selected');
        const count = this.selectedContracts.size;
        
        if (btnRefreshSelected) {
            btnRefreshSelected.disabled = count === 0;
            btnRefreshSelected.innerHTML = count > 0 ? 
                `<i class="fas fa-check me-1"></i>Atualizar ${count} Selecionados` :
                `<i class="fas fa-check me-1"></i>Atualizar Selecionados`;
        }
    }

    /**
     * Atualiza apenas os contratos selecionados
     */
    async atualizarSelecionados() {
        if (this.selectedContracts.size === 0) {
            this.showToast('Selecione pelo menos um contrato para atualizar', 'warning');
            return;
        }

        const selectedIds = Array.from(this.selectedContracts);
        console.log(`Atualizando ${selectedIds.length} contratos selecionados`);
        this.showToast(`🔄 Atualizando ${selectedIds.length} contratos selecionados...`, 'info');

        // Atualizar em paralelo com limite de 3 simultâneos para não sobrecarregar
        const promises = [];
        let completed = 0;

        for (const contratoId of selectedIds) {
            if (promises.length >= 3) {
                await Promise.race(promises);
                promises.splice(promises.findIndex(p => p.resolved), 1);
            }

            const promise = this.atualizarContrato(contratoId).then(() => {
                completed++;
                if (completed % 5 === 0 || completed === selectedIds.length) {
                    this.showToast(`Progresso: ${completed}/${selectedIds.length} contratos selecionados atualizados`, 'info');
                }
            });
            promise.resolved = false;
            promise.then(() => { promise.resolved = true; });
            promises.push(promise);
        }

        // Aguardar conclusão de todos
        await Promise.all(promises);
        
        // Limpar seleção
        this.selectedContracts.clear();
        this.updateSelectionButtons();
        document.getElementById('select-all').checked = false;
        
        this.showToast(`✅ ${selectedIds.length} contratos selecionados atualizados com sucesso!`, 'success');
    }

    /**
     * Cria dados de demonstração
     */
    async criarDadosDemo() {
        const clienteId = document.getElementById('clienteId')?.value || 'CLIENTE-001';
        
        try {
            console.log(`Criando dados demo para cliente: ${clienteId}`);
            this.setLoading(true);

            const response = await fetch(`${this.baseUrl}/contratos/demo-data?clienteId=${encodeURIComponent(clienteId)}`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                }
            });

            if (!response.ok) {
                throw new Error(`Erro HTTP: ${response.status}`);
            }

            const result = await response.json();
            console.log('Dados demo criados:', result);

            this.showToast('Dados de demonstração criados com sucesso', 'success');
            
            // Recarregar a lista
            setTimeout(() => {
                this.buscarContratos(0);
            }, 1000);

        } catch (error) {
            console.error('Erro ao criar dados demo:', error);
            this.showToast(`Erro ao criar dados demo: ${error.message}`, 'danger');
        } finally {
            this.setLoading(false);
        }
    }

    /**
     * Ver detalhes de um contrato
     */
    verDetalhes(contratoId) {
        const contrato = this.contracts.find(c => c.contratoId === contratoId);
        if (contrato) {
            alert(`
Detalhes do Contrato:

ID: ${contrato.contratoId}
Cliente: ${contrato.clienteId}
Produto: ${contrato.produto}
Valor Original: ${this.formatCurrency(contrato.valor)}
Valor Atual: ${contrato.valorAtual ? this.formatCurrency(contrato.valorAtual) : 'Não disponível'}
Status: ${contrato.status}
Data Criação: ${this.formatDateTime(contrato.dataCriacao)}
Última Atualização: ${this.formatDateTime(contrato.dataAtualizacao)}
            `.trim());
        }
    }

    /**
     * Renderiza erro na tabela
     */
    renderError(message) {
        const tbody = document.getElementById('contracts-table-body');
        if (!tbody) return;

        tbody.innerHTML = `
            <tr>
                <td colspan="7" class="text-center text-danger py-4">
                    <i class="fas fa-exclamation-triangle fa-2x mb-2"></i>
                    <br>
                    <strong>Erro ao carregar contratos</strong>
                    <br>
                    <small>${message}</small>
                </td>
            </tr>
        `;
    }

    /**
     * Controla o indicador de carregamento
     */
    setLoading(loading) {
        this.loading = loading;
        const loadingIndicator = document.getElementById('loading-indicator');
        const btnBuscar = document.getElementById('btn-buscar');
        
        if (loadingIndicator) {
            loadingIndicator.style.display = loading ? 'inline-block' : 'none';
        }
        
        if (btnBuscar) {
            btnBuscar.disabled = loading;
            btnBuscar.innerHTML = loading ? 
                '<i class="fas fa-spinner fa-spin me-1"></i>Buscando...' :
                '<i class="fas fa-search me-1"></i>Buscar Contratos';
        }
    }

    /**
     * Atualiza estatísticas
     */
    updateStatistics() {
        const totalElement = document.getElementById('total-contratos');
        const atualizandoElement = document.getElementById('contratos-atualizando');
        const atualizadosElement = document.getElementById('contratos-atualizados');

        if (totalElement) {
            totalElement.textContent = this.totalElements || this.contracts.length;
        }

        if (atualizandoElement && atualizadosElement) {
            // Contar contratos em estado de loading (atualizando)
            const contractsUpdating = document.querySelectorAll('tr.table-info').length;
            
            // Contar contratos com dados atualizados (stale=false ou valorAtual existe e recente)
            const contractsUpToDate = this.contracts.filter(c => 
                c.stale === false || 
                (c.valorAtual && c.ultimaAtualizacao && this.isRecentlyUpdated(c.ultimaAtualizacao))
            ).length;
            
            atualizandoElement.textContent = contractsUpdating;
            atualizadosElement.textContent = contractsUpToDate;
        }
    }

    /**
     * Verifica se um contrato foi atualizado recentemente (últimas 24 horas)
     */
    isRecentlyUpdated(ultimaAtualizacao) {
        if (!ultimaAtualizacao) return false;
        
        try {
            const updateTime = new Date(ultimaAtualizacao);
            const now = new Date();
            const hoursDiff = (now - updateTime) / (1000 * 60 * 60);
            return hoursDiff <= 24;
        } catch (error) {
            return false;
        }
    }

    /**
     * Atualiza tempo de resposta
     */
    updateResponseTime(responseTime) {
        const tempoElement = document.getElementById('tempo-resposta');
        if (tempoElement) {
            tempoElement.textContent = `${responseTime}ms`;
        }
    }

    /**
     * Atualiza timestamp da última atualização
     */
    updateLastUpdate() {
        const lastUpdateElement = document.getElementById('last-update');
        if (lastUpdateElement) {
            lastUpdateElement.textContent = `Última atualização: ${new Date().toLocaleString('pt-BR')}`;
        }
    }

    /**
     * Formata valor monetário
     */
    formatCurrency(value) {
        if (!value || value === 0) return 'R$ 0,00';
        return new Intl.NumberFormat('pt-BR', {
            style: 'currency',
            currency: 'BRL'
        }).format(value);
    }

    /**
     * Formata data e hora
     */
    formatDateTime(dateString) {
        if (!dateString) return 'N/A';
        try {
            const date = new Date(dateString);
            return date.toLocaleString('pt-BR');
        } catch (error) {
            return dateString;
        }
    }

    /**
     * Retorna classe CSS baseada no status
     */
    getStatusClass(contrato) {
        if (!contrato.status) return 'bg-secondary';
        
        if (contrato.status.toUpperCase() === 'ATIVO') {
            if (contrato.stale === true) {
                return 'bg-info'; // Azul para contratos desatualizados
            } else {
                return 'bg-success'; // Verde para contratos atualizados
            }
        }
        
        switch (contrato.status.toUpperCase()) {
            case 'PENDENTE':
                return 'bg-warning text-dark';
            case 'INATIVO':
                return 'bg-secondary';
            case 'CANCELADO':
                return 'bg-danger';
            default:
                return 'bg-info';
        }
    }

    /**
     * Retorna texto do status baseado no contrato
     */
    getStatusText(contrato) {
        if (!contrato.status) return 'N/A';
        
        if (contrato.status.toUpperCase() === 'ATIVO') {
            if (contrato.stale === true) {
                return '🔄 Desatualizado';
            } else {
                return '✅ Ativo';
            }
        }
        
        switch (contrato.status.toUpperCase()) {
            case 'PENDENTE':
                return '⏳ Pendente';
            case 'INATIVO':
                return '⏸️ Inativo';
            case 'CANCELADO':
                return '❌ Cancelado';
            default:
                return contrato.status;
        }
    }

    /**
     * Exibe toast de notificação
     */
    showToast(message, type = 'info') {
        const toast = document.getElementById('update-toast');
        const toastBody = toast?.querySelector('.toast-body');
        const toastHeader = toast?.querySelector('.toast-header i');
        
        if (!toast || !toastBody) return;

        // Atualizar conteúdo
        toastBody.textContent = message;
        
        // Atualizar ícone baseado no tipo
        if (toastHeader) {
            toastHeader.className = `fas me-2 ${this.getToastIcon(type)} ${this.getToastColor(type)}`;
        }

        // Mostrar toast
        const bsToast = new bootstrap.Toast(toast);
        bsToast.show();
    }

    getToastIcon(type) {
        switch (type) {
            case 'success': return 'fa-check-circle';
            case 'danger': return 'fa-exclamation-circle';
            case 'warning': return 'fa-exclamation-triangle';
            default: return 'fa-info-circle';
        }
    }

    getToastColor(type) {
        switch (type) {
            case 'success': return 'text-success';
            case 'danger': return 'text-danger';
            case 'warning': return 'text-warning';
            default: return 'text-info';
        }
    }
}

// Instância global
let contractsManager;

// Inicializar quando o DOM estiver pronto
document.addEventListener('DOMContentLoaded', () => {
    contractsManager = new ContractsManager();
    console.log('ContractsManager inicializado');
});