/**
 * Aplicação Principal
 * Coordena o WebSocket client e o gerenciador de contratos
 */
class App {
    constructor() {
        this.wsClient = null;
        this.contractsManager = null;
        this.isInitialized = false;
        
        this.init();
    }

    /**
     * Inicializa a aplicação
     */
    async init() {
        if (this.isInitialized) return;
        
        console.log('Inicializando aplicação...');
        
        try {
            // Aguardar inicialização dos componentes
            await this.waitForComponents();
            
            // Configurar integração WebSocket
            this.setupWebSocketIntegration();
            
            // Configurar eventos globais
            this.setupGlobalEvents();
            
            // Buscar dados iniciais
            this.loadInitialData();
            
            this.isInitialized = true;
            console.log('Aplicação inicializada com sucesso');
            
        } catch (error) {
            console.error('Erro ao inicializar aplicação:', error);
            this.showGlobalError('Erro ao inicializar a aplicação');
        }
    }

    /**
     * Aguarda componentes estarem prontos
     */
    async waitForComponents() {
        let attempts = 0;
        const maxAttempts = 50;
        
        while (attempts < maxAttempts) {
            if (window.wsClient && window.contractsManager) {
                this.wsClient = window.wsClient;
                this.contractsManager = window.contractsManager;
                return;
            }
            
            await this.sleep(100);
            attempts++;
        }
        
        throw new Error('Componentes não inicializados após timeout');
    }

    /**
     * Configura integração WebSocket
     */
    setupWebSocketIntegration() {
        if (!this.wsClient) return;
        
        // Escutar eventos de conexão
        this.wsClient.onConnectionChange = (connected) => {
            this.updateConnectionStatus(connected);
        };
        
        // Escutar atualizações de contratos
        this.wsClient.onContractUpdate = (contractUpdate) => {
            this.handleContractUpdate(contractUpdate);
        };
        
        // Escutar atualizações em lote
        this.wsClient.onBatchUpdate = (batchUpdate) => {
            this.handleBatchUpdate(batchUpdate);
        };
        
        console.log('Integração WebSocket configurada');
    }

    /**
     * Configura eventos globais
     */
    setupGlobalEvents() {
        // Keyboard shortcuts
        document.addEventListener('keydown', (e) => {
            // Ctrl+R ou F5 - Atualizar contratos
            if ((e.ctrlKey && e.key === 'r') || e.key === 'F5') {
                e.preventDefault();
                if (this.contractsManager) {
                    this.contractsManager.buscarContratos(this.contractsManager.currentPage);
                }
            }
            
            // Ctrl+Shift+R - Atualizar todos
            if (e.ctrlKey && e.shiftKey && e.key === 'R') {
                e.preventDefault();
                if (this.contractsManager) {
                    this.contractsManager.atualizarTodosContratos();
                }
            }
        });
        
        // Detectar mudanças de conectividade
        window.addEventListener('online', () => {
            this.showNotification('Conexão restaurada', 'success');
            if (this.wsClient) {
                this.wsClient.reconnect();
            }
        });
        
        window.addEventListener('offline', () => {
            this.showNotification('Conexão perdida', 'warning');
        });
        
        // Cleanup ao sair da página
        window.addEventListener('beforeunload', () => {
            if (this.wsClient) {
                this.wsClient.disconnect();
            }
        });
        
        console.log('Eventos globais configurados');
    }

    /**
     * Carrega dados iniciais
     */
    loadInitialData() {
        // Verificar se há clienteId na URL
        const urlParams = new URLSearchParams(window.location.search);
        const clienteId = urlParams.get('clienteId');
        
        if (clienteId) {
            const clienteIdInput = document.getElementById('clienteId');
            if (clienteIdInput) {
                clienteIdInput.value = clienteId;
            }
        }
        
        // Carregar contratos automaticamente se tiver clienteId
        const clienteIdValue = document.getElementById('clienteId')?.value;
        if (clienteIdValue && clienteIdValue.trim() !== '') {
            setTimeout(() => {
                if (this.contractsManager) {
                    this.contractsManager.buscarContratos(0);
                }
            }, 1000);
        }
        
        console.log('Dados iniciais carregados');
    }

    /**
     * Atualiza status da conexão
     */
    updateConnectionStatus(connected) {
        const statusElement = document.getElementById('connection-status');
        if (!statusElement) return;
        
        if (connected) {
            statusElement.innerHTML = '<i class="fas fa-circle text-success"></i> Conectado';
            statusElement.className = 'badge bg-success me-3';
        } else {
            statusElement.innerHTML = '<i class="fas fa-circle text-danger"></i> Desconectado';
            statusElement.className = 'badge bg-danger me-3';
        }
        
        console.log(`Status da conexão: ${connected ? 'Conectado' : 'Desconectado'}`);
    }

    /**
     * Manipula atualização individual de contrato
     */
    handleContractUpdate(contractUpdate) {
        console.log('Atualização de contrato recebida:', contractUpdate);
        
        if (!this.contractsManager || !this.contractsManager.contracts) return;
        
        // Encontrar e atualizar contrato na lista
        const index = this.contractsManager.contracts.findIndex(
            c => c.contratoId === contractUpdate.contratoId
        );
        
        if (index !== -1) {
            // Atualizar dados locais
            this.contractsManager.contracts[index] = {
                ...this.contractsManager.contracts[index],
                ...contractUpdate
            };
            
            // Re-renderizar tabela
            this.contractsManager.renderContratos();
            this.contractsManager.updateStatistics();
            
            // Mostrar notificação
            this.showNotification(
                `Contrato ${contractUpdate.contratoId} atualizado`, 
                'info'
            );
            
            // Destacar linha atualizada
            this.highlightUpdatedRow(contractUpdate.contratoId);
        }
    }

    /**
     * Manipula atualização em lote
     */
    handleBatchUpdate(batchUpdate) {
        console.log('Atualização em lote recebida:', batchUpdate);
        
        if (!this.contractsManager) return;
        
        // Recarregar lista completa para garantir consistência
        this.contractsManager.buscarContratos(this.contractsManager.currentPage);
        
        // Mostrar notificação
        this.showNotification(
            `${batchUpdate.updatedCount || 'Vários'} contratos atualizados`, 
            'success'
        );
    }

    /**
     * Destaca linha atualizada
     */
    highlightUpdatedRow(contratoId) {
        const row = document.querySelector(`tr[data-contrato-id="${contratoId}"]`);
        if (!row) return;
        
        // Adicionar classe de destaque
        row.classList.add('table-warning');
        
        // Remover destaque após 3 segundos
        setTimeout(() => {
            row.classList.remove('table-warning');
        }, 3000);
    }

    /**
     * Exibe notificação
     */
    showNotification(message, type = 'info') {
        if (this.contractsManager) {
            this.contractsManager.showToast(message, type);
        }
    }

    /**
     * Exibe erro global
     */
    showGlobalError(message) {
        const errorDiv = document.createElement('div');
        errorDiv.className = 'alert alert-danger alert-dismissible fade show position-fixed';
        errorDiv.style.cssText = 'top: 20px; right: 20px; z-index: 9999; min-width: 300px;';
        errorDiv.innerHTML = `
            <strong>Erro:</strong> ${message}
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        `;
        
        document.body.appendChild(errorDiv);
        
        // Auto-remover após 10 segundos
        setTimeout(() => {
            if (errorDiv.parentNode) {
                errorDiv.parentNode.removeChild(errorDiv);
            }
        }, 10000);
    }

    /**
     * Utilitário sleep
     */
    sleep(ms) {
        return new Promise(resolve => setTimeout(resolve, ms));
    }

    /**
     * Verifica se a aplicação está funcionando corretamente
     */
    healthCheck() {
        const status = {
            app: this.isInitialized,
            wsClient: !!this.wsClient,
            contractsManager: !!this.contractsManager,
            connected: this.wsClient ? this.wsClient.isConnected : false,
            contracts: this.contractsManager ? this.contractsManager.contracts.length : 0
        };
        
        console.table(status);
        return status;
    }

    /**
     * Reinicia a aplicação
     */
    async restart() {
        console.log('Reiniciando aplicação...');
        
        if (this.wsClient) {
            this.wsClient.disconnect();
        }
        
        this.isInitialized = false;
        this.wsClient = null;
        this.contractsManager = null;
        
        await this.sleep(1000);
        await this.init();
    }
}

// Instância global da aplicação
let app;

// Inicializar quando tudo estiver pronto
document.addEventListener('DOMContentLoaded', () => {
    // Aguardar um pouco para garantir que outros scripts carregaram
    setTimeout(() => {
        app = new App();
        
        // Expor no window para debug
        window.app = app;
        
        console.log('App principal inicializado');
    }, 500);
});

// Expor utilitários globais
window.debugApp = () => {
    if (window.app) {
        return window.app.healthCheck();
    }
    return { error: 'App não inicializado' };
};

window.restartApp = () => {
    if (window.app) {
        return window.app.restart();
    }
    console.error('App não inicializado');
};