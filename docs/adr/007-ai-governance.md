# ADR-007 — IA por capacidade e consentimento

Status: Proposto. Data: 10/12/2026.

## Contexto

Modelos diferem em operação, licença, hardware e política de dados.

## Decisão

Abstração ImageAIProvider com catálogo fechado, ONNX CPU primeiro, manifestos/hash/licenças, orçamento reservado e consentimento externo/generativo separado.

## Alternativas consideradas

Provedor único e fallback externo automático criam custo/vazamento; assumir compatibilidade ONNX pelo nome do modelo não é evidência.

## Consequências e validação

Adoção de modelo depende de prova técnica e visual; nenhum peso grande baixado implicitamente. Serviço em outra linguagem aguarda aprovação específica.

Revisar com os requisitos relacionados em ../../openspec/changes/plan-photoai-studio/specs e gates em ../TESTING.md. Aceitação deste ADR depende da revisão do plano; mudanças posteriores exigem novo registro ou substituição explícita.

