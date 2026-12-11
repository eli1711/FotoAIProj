# Proposal

## Why

O usuário aprovou avançar para a Fase 2. A conta segura da Fase 1 precisa de um espaço de trabalho real para organizar eventos e acompanhar seu acervo.

## What Changes

- Implementar projetos próprios com criação, edição, arquivo, duplicação e exclusão lógica com concorrência controlada.
- Disponibilizar dashboard, atividades e notificações persistentes, sem inventar métricas de recursos ainda indisponíveis.
- Criar telas Flutter responsivas de dashboard/projetos integradas à API real, preservando a tela de perfil.
- Manter originais e caminhos absolutos fora do banco; importação e biblioteca seguem nos incrementos 2b/2c da mesma fase autorizada.

## Capabilities

### New Capabilities

- `project-workspace`: recorte RF-PROJ-001..004 da baseline, reutilizando o caminho ainda não consolidado.

### Modified Capabilities

Nenhuma spec principal consolidada. Não substituir o planejamento das fases futuras.

## Impact

Schema privado app, API /api/v1 e Flutter. Migração aditiva local; nenhum recurso de produção ou operação fotográfica das fases 3+ será alterado.
