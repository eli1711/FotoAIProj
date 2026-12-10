# ADR-003 — Worker Java e catálogo local

Status: Proposto. Data: 10/12/2026.

## Contexto

Servidor hospedado não acessa a pasta do fotógrafo e exportação local é prioritária.

## Decisão

Worker Java com motor compartilhado, loopback pareado, handles limitados e SQLite privado para catálogo/checkpoints/outbox. Spring Batch JDBC local sujeito a prova de portabilidade.

## Alternativas consideradas

Upload obrigatório fere privacidade/custo; runtime Python obrigatório não autorizado; banco remoto para cada checkpoint quebraria continuidade offline.

## Consequências e validação

Dois executáveis têm razão de implantação, sem arquitetura de microsserviços. Permissões, TOCTOU, empacotamento e compatibilidade Batch/SQLite exigem testes; mecanismo Java equivalente permitido se necessário.

Revisar com os requisitos relacionados em ../../openspec/changes/plan-photoai-studio/specs e gates em ../TESTING.md. Aceitação deste ADR depende da revisão do plano; mudanças posteriores exigem novo registro ou substituição explícita.

