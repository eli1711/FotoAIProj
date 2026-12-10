# Spec Delta

## Purpose

Permitir edições por máscaras e comandos assistidos sem perder controle sobre alterações generativas, regiões afetadas e operações autorizadas.

## ADDED Requirements

### Requirement: RF-IA-005 Remoção por máscara
O sistema SHALL oferecer seleção manual ou assistida, segmentação, máscara refinável, inpainting, prévia e aprovação/rejeição para remover objetos ou pessoas. A composição final MUST preservar pixels fora da máscara efetiva e sua borda de mesclagem explicitamente exibida. Fase 7.

#### Scenario: Remover pessoa ao fundo
- **GIVEN** uma máscara revisada pelo fotógrafo
- **WHEN** ele solicitar remoção
- **THEN** verá o fundo estimado, a região efetiva afetada e poderá rejeitar a proposta; pixels externos a essa região permanecerão iguais no estágio de composição

### Requirement: RF-IA-006 Máscaras inteligentes
O sistema SHALL oferecer seleção assistida de pessoas, rostos, sujeito, céu, fundo, vegetação e objetos quando o modelo declarar suporte; SHALL permitir refinamento e ajustes independentes. Fase 7.

#### Scenario: Segmentação incompleta
- **WHEN** a máscara sugerida omitir cabelo ou incluir fundo
- **THEN** o fotógrafo poderá corrigir a máscara antes de aplicar qualquer ajuste

### Requirement: RF-IA-007 Super-resolução
O sistema SHALL oferecer escalas 2x e 4x quando suportadas, intensidade, prévia e aviso de detalhes estimados, validando recursos antes de executar. Fase 7.

#### Scenario: Ampliação generativa
- **WHEN** o fotógrafo selecionar ampliação 4x
- **THEN** verá dimensões resultantes, estimativa de recursos e aviso de conteúdo estimado e confirmará a operação antes da execução definitiva

### Requirement: RF-IA-009 Assistente seguro
O assistente SHALL converter linguagem natural em plano estruturado de operações permitidas com parâmetros limitados e alvos explícitos. MUST NOT executar comandos arbitrários, arquivos fora do escopo ou instruções embutidas em metadados. Fase 7.

#### Scenario: Comando de lote
- **WHEN** o usuário pedir para melhorar todas as fotos noturnas
- **THEN** o assistente apresentará seleção, operações, parâmetros e prévias para confirmação antes de executar o lote

#### Scenario: Injeção de comando
- **WHEN** a entrada ou metadado pedir para executar shell, ler credenciais ou ignorar permissões
- **THEN** a solicitação será recusada pelo validador e nenhuma ferramenta arbitrária será acionada

### Requirement: RF-GEN-001 Consentimento generativo
Toda operação generativa SHALL exigir confirmação do fotógrafo vinculada ao alvo e plano, com identificação no histórico. Alteração facial MUST exigir solicitação explícita adicional. Mudanças de plano MUST invalidar confirmações anteriores. Fase 7.

#### Scenario: Plano alterado
- **WHEN** uma remoção confirmada mudar de máscara, modelo ou fotos de destino
- **THEN** nova prévia e confirmação serão exigidas antes de executar a versão alterada

