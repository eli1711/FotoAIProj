# Lotes e recuperação

Spring Batch no backend para orquestrações persistentes remotas; no worker validar repositório JDBC SQLite antes de integrar. Se a combinação não for portável, usar mecanismo equivalente Java com estados/checkpoints transacionais e as mesmas provas de restart. Nenhum broker externo obrigatório no MVP.

## Máquina de estados

```mermaid
stateDiagram-v2
 [*] --> PENDING
 PENDING --> QUEUED
 QUEUED --> PROCESSING
 PROCESSING --> COMPLETED
 PROCESSING --> FAILED
 PENDING --> CANCELLED
 QUEUED --> CANCELLED
 PROCESSING --> CANCELLED
 FAILED --> QUEUED: retry explícito / nova tentativa
 COMPLETED --> EXPORTED: saída local confirmada
```

O diagrama representa estado exibido por execução; exported_files mantém cada variante e destino. Novo processamento cria nova execução, não muda retrospectivamente a anterior. Jobs agregados: CREATED, RUNNING, PAUSE_REQUESTED, PAUSED, CANCEL_REQUESTED, CANCELLED, COMPLETED, COMPLETED_WITH_ERRORS e FAILED; desconexão de disco pode suspender job em WAITING_FOR_DEVICE. Não inventar “pausa imediata” de chamadas nativas.

Seleção é snapshot ordenado por ID/nome com desempate estável. Planos copiados por item e hash; presets mutáveis não afetam execução. Retry incrementa tentativa, reaproveita resultados completos da mesma receita e trata idempotency_key por proprietário. Falha permanente (formato/permissão) pede intervenção; retry automático limitado apenas para falhas transitórias, com backoff e cancelamento.

Worker adquire lease por item com fencing_token; confirmação só se token atual. Após crash, reconciliar arquivo/manifesto e checkpoint antes de enfileirar. Efeitos at-least-once com commit idempotente. Transação banco+filesystem não é atômica: um resultado renomeado antes do checkpoint precisa ser reconhecido pelo manifesto/hash no restart.

Fila limitada e sem pré-decodificar todos os itens. Econômico começa com uma imagem; concorrência máxima considera RSS, buffers nativos, modelo, pixels e reserva do SO. Liberação determinística de Mat, tensores e streams em finally/close, incluindo falhas. Isolar crash nativo pelo processo worker e retomar com checkpoint.

Progresso: terminal = sucesso + falha + cancelado; restante = total - terminal; percentual terminal/total. Separar “processadas com sucesso” de “tentadas”. ETA usa amostras compatíveis, mostra intervalo/indisponível até haver dados e não inclui tempo desconhecido de espera. SSE autenticado com sequence_id e Last-Event-ID, fallback consulta periódica; estados persistidos são autoridade.

Validação obrigatória fase 5: 500 itens na máquina de 8 GB, UI utilizável, falha individual, kill do worker, disco removido, retries concorrentes, mesmo lote enviado duas vezes e retomada sem saída duplicada. Medir 10/100/500/1.000 conforme PERFORMANCE; resultados pendentes.

