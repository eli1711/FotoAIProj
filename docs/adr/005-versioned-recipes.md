# ADR-005 — Receitas imutáveis e pipeline de cor

Status: Proposto. Data: 10/12/2026.

## Contexto

Edição deve preservar original, permitir histórico e corresponder a exportação.

## Decisão

Receitas versionadas com hash original, engine/model/preset snapshot; pipeline comum preview/final, operadores com domínio/precisão explícitos e sem JPEG intermediário.

## Alternativas consideradas

Regravar original destrói reversibilidade; presets por referência mutável não reproduzem resultados; pipeline distinto de preview engana usuário.

## Consequências e validação

Exige versionar operadores, caches e migrações de receita. GPU pode demandar tolerâncias numéricas e prévia 1:1 para efeitos dependentes de escala.

Revisar com os requisitos relacionados em ../../openspec/changes/plan-photoai-studio/specs e gates em ../TESTING.md. Aceitação deste ADR depende da revisão do plano; mudanças posteriores exigem novo registro ou substituição explícita.

