Se fosse minha responsabilidade entregar isso com SLA de 8 s, alto volume e mínimo atrito operacional, eu escolheria — sem titubear — o seguinte combo:

Minha escolha

CQRS com Read Model quente (DynamoDB + Redis) + atualização em background (SWR) + push gerenciado (AWS AppSync Subscriptions) com fallback para Polling + orquestração com Step Functions e fila SQS.

Por quê
	•	Tira o sistema-produto do caminho crítico da leitura: a página renderiza em < 8 s lendo do read model (O(1)), não bloqueia em 1000 chamadas “na hora”.
	•	Atualiza rápido o que o usuário realmente vê: SWR ativado por uso (contratos exibidos/rolados recentemente) evita desperdício; AppSync empurra diffs assim que chegam (UX premium).
	•	Operação simples e escalável: AppSync gerencia websockets, reconexões e fan-out; SQS + Step Functions controlam paralelismo, retries e limites para não afogar o produto.
	•	Sem mexer no produto: tudo “do seu lado”; o produto continua sendo consultado via serviço externo, porém sob governança (throttling/circuit breaker/cache).

Como flui na prática
	1.	Página 1 (ex.: 50 contratos):
	•	API lê DynamoDB/Redis e responde já dentro do SLA.
	•	O que estiver stale (ex.: >10 min) marca stale=true no payload.
	2.	Background SWR (ativado por uso):
	•	Enfileira (SQS) somente os contratos exibidos e recentemente rolados.
	•	Step Functions (state machine “Map”) fatia em lotes, chama o serviço externo do produto com:
	•	Concurrency adaptativa (p.ex., 10–50 por worker),
	•	Timeout por item (p.ex., 600–800 ms),
	•	Retries com jitter e backoff,
	•	Circuit breaker por tenant/produto.
	•	Ao obter um saldo, salva (DynamoDB/Redis) e publica pelo AppSync para o jobId/página do usuário.
	3.	Front:
	•	Mostra skeleton/rótulo “atualizando…” para os stale=true.
	•	Recebe deltas por AppSync e troca célula a célula.
	•	Se WS falhar (proxy restritivo), polling de GET /status?jobId=... a cada 1–2 s com backoff.

Regras de ouro (disponibilidade e custo)
	•	Paginar sempre (renderiza já com read model).
	•	SWR seletivo: só revalida o que foi visto (LRU por usuário/tenant + TTL curto, ex.: 5–15 min).
	•	Bulkhead/limitação por tenant/produto: impede “cliente gigante” de afetar os demais.
	•	Hedging opcional: 2ª tentativa em réplica/lote diferente após p95 do produto (se houver rota alternativa).
	•	Circuit breaker: abre após taxa de erro/timeout acima do limiar; regenera lentamente.
	•	Cache Redis: 30–120 s para hits na mesma página/sessão (economiza chamadas repetidas).
	•	Observabilidade: métricas de p50/p90/p99 por chamada ao produto, taxa de acerto do cache, backlog SQS, tempo de revalidação por página, % fallback WS→polling.

⸻

SLAs e limites sugeridos (ponto de partida)
	•	API Listar Página: p50 ≤ 200 ms, p95 ≤ 600 ms, SLA 8 s garantido (só read model).
	•	Revalidação SWR: alvo p95 < 2 s por contrato (com timeout defensivo ≤ 800 ms + retry).
	•	Conexões AppSync: 1 por aba; autoscaling por publish rate (normalmente baixo: dezenas/s).
	•	Throughput produto: teto global por tenant (p.ex., 200 RPS), com token bucket e “gotejamento” quando em janela de pico.

⸻

Por que não só WebSocket/SSE ou só Polling?
	•	WS/SSE ou Polling resolvem entrega, não a origem do dado. O gargalo é fan-out para o produto. O read model reduz latência de verdade e estabiliza custo.
	•	Polling puro em 1000 contratos desperdiça tráfego e ainda espera “ticks”. Eu uso polling só como fallback.

⸻

Roadmap de entrega (enxuto e seguro)
	1.	Fase 1 (2–3 sprints)
	•	DynamoDB como read model, ingestor em Step Functions + SQS (sem AppSync ainda).
	•	API de listagem já cumpre SLA 8 s. SWR básico com “revalida ao abrir página”.
	2.	Fase 2
	•	AppSync Subscriptions (push); fallback de polling.
	•	Circuit breaker + rate limits; métricas e dashboards (CloudWatch + X-Ray).
	3.	Fase 3
	•	SWR por comportamento de uso (rolagem/seleção), LRU por usuário e priorização.
	•	Tunagem de custos (DAX/Redis, compressão, batching fino).

⸻

Resumo executivo (para a diretoria)
	•	Decisão: Read Model + SWR + AppSync + SQS/Step Functions.
	•	Benefícios: página sempre dentro do SLA, UX tempo real, custo e risco sob controle, nenhuma mudança no sistema-produto.
	•	Riscos mitigados: picos no produto (bulkhead/limites), redes corporativas (fallback polling), crescimento (serverless/gerenciado).

Se quiser, eu te entrego um ADR de 1 página comparando “AppSync vs API GW WS vs SSE” e um diagrama C4 para anexar ao PR.