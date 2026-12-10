# Spec Delta

## Purpose

Escolher provedores por capacidades reais e controlar custos, licenças e transferência de imagens com autorização informada do fotógrafo.

## ADDED Requirements

### Requirement: RF-AIP-001 Matriz de capacidades
O sistema SHALL informar por provedor operações, limites de resolução, custo estimado, latência medida ou desconhecida, GPU, execução offline, licença comercial e política de dados. Operações não suportadas MUST ser recusadas sem fallback externo implícito. Fase 6.

#### Scenario: Capacidade ausente
- **WHEN** o usuário escolher redução de ruído em provedor que só segmenta
- **THEN** o sistema recusará a combinação e oferecerá apenas alternativas declaradas compatíveis

### Requirement: RF-AIP-002 Consentimento para terceiros
Nenhuma fotografia, miniatura ou recorte MUST ser enviada a terceiros sem autorização específica quanto a provedor, finalidade, escopo de imagens, retenção e custo. Modo exclusivamente local SHALL bloquear transferências de imagens. Fase 6.

#### Scenario: Fallback remoto
- **WHEN** o processamento local falhar sem autorização externa
- **THEN** a tarefa falhará de forma explicada e nenhum upload ocorrerá

### Requirement: RF-AIP-003 Orçamento
O fotógrafo SHALL definir limites mensais e por projeto, ver estimativa antes do lote e consultar uso real. O sistema MUST reservar orçamento de forma concorrente e bloquear novas chamadas que excedam o limite. Custos desconhecidos MUST exigir decisão explícita antes do envio. Fase 6.

#### Scenario: Lotes concorrentes
- **GIVEN** orçamento restante inferior à soma de dois lotes
- **WHEN** ambos forem iniciados
- **THEN** reservas atômicas impedirão ultrapassar o teto autorizado e custos serão reconciliados com consumo real

### Requirement: RF-AIP-004 Modelos e licenças
O sistema MUST habilitar somente artefatos com origem, versão, hash, licença de código e pesos, requisitos e compatibilidade registrados. Downloads grandes SHALL exigir informação prévia de tamanho, memória e termos e ação explícita. Fases 6–8.

#### Scenario: Modelo não aprovado
- **WHEN** um modelo não tiver licença dos pesos ou hash validado
- **THEN** não será distribuído nem apresentado como disponível para uso comercial

### Requirement: RF-AIP-005 Intercâmbio e rastreabilidade
Troca de provedor SHALL preservar o contrato de operações e registrar diferenças; resultados SHALL incluir motor, modelo, execução, receita, consentimento e uso, sem armazenar segredos em histórico. Fase 6.

#### Scenario: Troca de modelo
- **WHEN** o fotógrafo trocar o modelo de um tratamento existente
- **THEN** uma nova versão será criada sem sobrescrever a anterior e a interface informará que o resultado pode mudar

