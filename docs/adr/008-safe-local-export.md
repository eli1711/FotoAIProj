# ADR-008 — Exportação local sem sobrescrita

Status: Proposto. Data: 10/12/2026.

## Contexto

Fotos originais e entregas existentes não podem ser perdidas em colisões ou interrupções.

## Decisão

Roots concedidas, nomes sanitizados/reservados, temporários no mesmo volume, commit exclusivo sem substituição, hash e manifesto recuperável.

## Alternativas consideradas

Sobrescrever por padrão viola segurança; gravar direto no nome final confunde parcial com sucesso; backend remoto não pode materializar arquivo local.

## Consequências e validação

Maior cuidado com sistemas de arquivos, falta de espaço, links e APIs mobile. Rename e checkpoint não são transação única; reconciliar depois de crash.

Revisar com os requisitos relacionados em ../../openspec/changes/plan-photoai-studio/specs e gates em ../TESTING.md. Aceitação deste ADR depende da revisão do plano; mudanças posteriores exigem novo registro ou substituição explícita.

