/**
 * WebSocket Client com fallback para Polling
 * Gerencia conexões em tempo real e reconexão automática
 */
class WebSocketClient {
    constructor(backendUrl = 'http://localhost:8080') {
        this.backendUrl = backendUrl;
        this.wsUrl = backendUrl.replace('http', 'ws') + '/ws';
        this.stompClient = null;
        this.connected = false;
        this.reconnectAttempts = 0;
        this.maxReconnectAttempts = 5;
        this.reconnectDelay = 1000;
        this.subscriptions = new Map();
        this.messageHandlers = new Map();
        
        // Fallback polling
        this.pollingEnabled = false;
        this.pollingInterval = null;
        this.pollingFrequency = 2000; // 2 segundos
        
        this.init();
    }
    
    init() {
        this.updateConnectionStatus('connecting', 'Conectando...');
        this.connect();
    }
    
    connect() {
        try {
            const socket = new SockJS(this.wsUrl);
            this.stompClient = Stomp.over(socket);
            
            // Desabilitar logs do STOMP em produção
            this.stompClient.debug = (msg) => {
                if (window.location.hostname === 'localhost') {
                    console.log('STOMP:', msg);
                }
            };
            
            this.stompClient.connect({}, 
                (frame) => this.onConnected(frame),
                (error) => this.onError(error)
            );
            
        } catch (error) {
            console.error('Erro ao criar conexão WebSocket:', error);
            this.startPollingFallback();
        }
    }
    
    onConnected(frame) {
        console.log('WebSocket conectado:', frame);
        this.connected = true;
        this.reconnectAttempts = 0;
        this.pollingEnabled = false;
        this.stopPolling();
        
        this.updateConnectionStatus('connected', 'Conectado (WebSocket)');
        
        // Reinscrever nos tópicos
        this.resubscribe();
        
        // Notificar listeners
        this.notifyConnectionChange(true, 'websocket');
    }
    
    onError(error) {
        console.error('Erro WebSocket:', error);
        this.connected = false;
        this.updateConnectionStatus('error', 'Erro de conexão');
        
        if (this.reconnectAttempts < this.maxReconnectAttempts) {
            this.scheduleReconnect();
        } else {
            console.log('Máximo de tentativas de reconexão atingido. Usando polling.');
            this.startPollingFallback();
        }
    }
    
    scheduleReconnect() {
        this.reconnectAttempts++;
        const delay = this.reconnectDelay * Math.pow(2, this.reconnectAttempts - 1); // Exponential backoff
        
        console.log(`Tentativa de reconexão ${this.reconnectAttempts}/${this.maxReconnectAttempts} em ${delay}ms`);
        this.updateConnectionStatus('reconnecting', `Reconectando... (${this.reconnectAttempts}/${this.maxReconnectAttempts})`);
        
        setTimeout(() => this.connect(), delay);
    }
    
    startPollingFallback() {
        if (this.pollingEnabled) return;
        
        console.log('Iniciando polling fallback');
        this.pollingEnabled = true;
        this.updateConnectionStatus('polling', 'Conectado (Polling)');
        
        this.pollingInterval = setInterval(() => {
            this.pollForUpdates();
        }, this.pollingFrequency);
        
        this.notifyConnectionChange(true, 'polling');
    }
    
    stopPolling() {
        if (this.pollingInterval) {
            clearInterval(this.pollingInterval);
            this.pollingInterval = null;
        }
        this.pollingEnabled = false;
    }
    
    async pollForUpdates() {
        try {
            // Poll para cada tópico inscrito
            for (const [topic, handler] of this.messageHandlers) {
                if (topic.includes('/queue/updates')) {
                    // Simular polling para updates de contratos
                    const clienteId = topic.split('.')[1]; // Extrair cliente ID do tópico
                    const response = await fetch(`${this.backendUrl}/api/contratos/refresh/status?clienteId=${clienteId}`);
                    
                    if (response.ok) {
                        const data = await response.json();
                        if (data && data.updates && data.updates.length > 0) {
                            data.updates.forEach(update => {
                                handler({ body: JSON.stringify(update) });
                            });
                        }
                    }
                }
            }
        } catch (error) {
            console.error('Erro no polling:', error);
            this.updateConnectionStatus('error', 'Erro no polling');
        }
    }
    
    subscribe(destination, callback) {
        if (this.connected && this.stompClient) {
            const subscription = this.stompClient.subscribe(destination, callback);
            this.subscriptions.set(destination, subscription);
        }
        
        // Armazenar handler para reinscrição e polling
        this.messageHandlers.set(destination, callback);
        
        return {
            unsubscribe: () => {
                this.unsubscribe(destination);
            }
        };
    }
    
    unsubscribe(destination) {
        if (this.subscriptions.has(destination)) {
            this.subscriptions.get(destination).unsubscribe();
            this.subscriptions.delete(destination);
        }
        this.messageHandlers.delete(destination);
    }
    
    resubscribe() {
        // Limpar subscriptions antigas
        this.subscriptions.clear();
        
        // Reinscrever usando handlers armazenados
        for (const [destination, callback] of this.messageHandlers) {
            if (this.connected && this.stompClient) {
                const subscription = this.stompClient.subscribe(destination, callback);
                this.subscriptions.set(destination, subscription);
            }
        }
    }
    
    send(destination, message) {
        if (this.connected && this.stompClient) {
            this.stompClient.send(destination, {}, JSON.stringify(message));
            return true;
        }
        console.warn('WebSocket não conectado. Mensagem não enviada:', message);
        return false;
    }
    
    updateConnectionStatus(status, message) {
        const statusElement = document.getElementById('connection-status');
        if (statusElement) {
            statusElement.className = 'badge me-3';
            
            switch (status) {
                case 'connected':
                    statusElement.classList.add('bg-success');
                    statusElement.innerHTML = '<i class="fas fa-circle"></i> ' + message;
                    break;
                case 'connecting':
                case 'reconnecting':
                    statusElement.classList.add('bg-warning');
                    statusElement.innerHTML = '<i class="fas fa-circle"></i> ' + message;
                    break;
                case 'polling':
                    statusElement.classList.add('bg-info');
                    statusElement.innerHTML = '<i class="fas fa-sync fa-spin"></i> ' + message;
                    break;
                case 'error':
                    statusElement.classList.add('bg-danger');
                    statusElement.innerHTML = '<i class="fas fa-exclamation-circle"></i> ' + message;
                    break;
                default:
                    statusElement.classList.add('bg-secondary');
                    statusElement.innerHTML = '<i class="fas fa-circle"></i> ' + message;
            }
        }
    }
    
    notifyConnectionChange(connected, type) {
        // Dispatch custom event para notificar outros componentes
        const event = new CustomEvent('connectionChange', {
            detail: { connected, type, timestamp: Date.now() }
        });
        window.dispatchEvent(event);
    }
    
    disconnect() {
        if (this.stompClient) {
            this.stompClient.disconnect();
        }
        this.stopPolling();
        this.connected = false;
        this.subscriptions.clear();
        this.messageHandlers.clear();
        this.updateConnectionStatus('disconnected', 'Desconectado');
    }
    
    isConnected() {
        return this.connected || this.pollingEnabled;
    }
    
    getConnectionType() {
        if (this.connected) return 'websocket';
        if (this.pollingEnabled) return 'polling';
        return 'disconnected';
    }
}

// Inicializar cliente WebSocket quando o DOM estiver pronto
document.addEventListener('DOMContentLoaded', () => {
    const wsClient = new WebSocketClient();
    
    // Expor globalmente para integração com outros componentes
    window.wsClient = wsClient;
    
    console.log('WebSocket Client initialized and exposed globally');
});