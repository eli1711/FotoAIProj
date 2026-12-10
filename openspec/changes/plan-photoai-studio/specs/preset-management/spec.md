# Spec Delta

## Purpose

Reutilizar e compartilhar tratamentos fotográficos por parâmetros versionados, sem prometer equivalência entre motores distintos.

## ADDED Requirements

### Requirement: RF-PRE-001 Catálogo de presets
O fotógrafo SHALL criar, editar, duplicar, excluir, categorizar, favoritar, importar, exportar e compartilhar presets próprios como arquivo JSON versionado. Importações MUST validar formato, versão, operações e limites. Fase 4.

#### Scenario: Versão futura
- **WHEN** o fotógrafo importar preset de versão não suportada ou com operação desconhecida
- **THEN** o sistema explicará a incompatibilidade e não executará parâmetros arbitrários

### Requirement: RF-PRE-002 Aplicação controlada
O sistema SHALL oferecer prévia, confirmação, intensidade, combinação ordenada de presets e aplicação individual ou em lote; receitas resultantes MUST registrar a composição resolvida. Fase 4.

#### Scenario: Confirmar prévia
- **GIVEN** uma foto com ajustes existentes
- **WHEN** o fotógrafo testar dois presets, ajustar intensidade e confirmar
- **THEN** verá a ordem e os parâmetros resultantes antes da confirmação e poderá desfazer a aplicação

### Requirement: RF-PRE-003 Interoperabilidade
Importação XMP, DCP e CUBE LUT SHALL ser avaliada por parâmetros suportados; somente mapeamentos testados poderão ser habilitados. O sistema MUST listar parâmetros ignorados ou aproximados e não prometer reprodução idêntica ao Lightroom. Fase 8.

#### Scenario: XMP parcialmente compatível
- **WHEN** um XMP contiver exposição suportada e máscara proprietária incompatível
- **THEN** o sistema apresentará o mapeamento e o aviso da máscara antes de permitir importação parcial confirmada

### Requirement: RF-PRE-004 Presets iniciais
O produto SHALL fornecer presets próprios para esportes, corridas diurnas/noturnas, alto ISO, flash, retratos, casamentos, eventos internos/externos, natural, preto e branco, contraste suave/intenso e cinema. Preset de ruído inteligente SHALL indicar dependência do modelo. Fases 4 e 6.

#### Scenario: Recurso ausente
- **WHEN** um preset exigir IA ainda não instalada
- **THEN** o sistema indicará a dependência e não apresentará o efeito como executado

### Requirement: RF-PRE-005 Presets adaptativos
Presets adaptativos SHALL analisar cada fotografia antes de resolver os parâmetros, preservando limites e versão da análise. Fase 6.

#### Scenario: Lote heterogêneo
- **WHEN** um preset adaptativo for aplicado a fotos claras e escuras
- **THEN** cada item terá sua própria receita e análise registrada, com prévia amostral e confirmação do lote

