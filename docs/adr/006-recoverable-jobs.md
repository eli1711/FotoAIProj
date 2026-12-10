# ADR-006 — Execução recuperável por item

Status: Proposto. Data: 10/12/2026.

## Contexto

Lotes de milhares e falhas de disco/processo são esperados.

## Decisão

Fila limitada, snapshot por item, leases/fencing, checkpoints, retries e outbox; efeitos idempotentes com reconciliação filesystem/banco.

## Alternativas consideradas

Fila só em memória perde trabalho; transação distribuída para disco não é prática; promessa exactly-once é inadequada.

## Consequências e validação

Estado persistente tem custo de implementação, mas evita duplicação e permite retomada. Cancelamento nativo é cooperativo e progresso vem do estado, não apenas eventos.

Revisar com os requisitos relacionados em ../../openspec/changes/plan-photoai-studio/specs e gates em ../TESTING.md. Aceitação deste ADR depende da revisão do plano; mudanças posteriores exigem novo registro ou substituição explícita.

