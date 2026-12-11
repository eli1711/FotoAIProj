# Spec Delta

## Purpose

Permitir que o fotógrafo organize eventos e acompanhe indicadores e atividades verificáveis, mantendo projetos e relações isolados por proprietário.

## ADDED Requirements

### Requirement: F2-PROJ-001 Gestão do projeto
O fotógrafo SHALL criar, consultar, editar, arquivar, reativar, duplicar e excluir logicamente projetos com nome, descrição, data, categoria personalizada, responsável, referência de origem e configuração de exportação. Originais MUST permanecer intactos.

#### Scenario: Ciclo do projeto
- **WHEN** o titular criar, editar, arquivar, reativar e duplicar um projeto
- **THEN** cada operação persistirá seu resultado, a duplicação terá identidade própria e a exclusão removerá apenas a visibilidade do registro

### Requirement: F2-PROJ-002 Concorrência e isolamento
Alterações MUST verificar o proprietário e a revisão apresentada; acesso alheio SHALL retornar 404 e revisão obsoleta SHALL retornar 412 sem sobrescrever a alteração concorrente. Coleções SHALL ser paginadas com ordenação estável.

#### Scenario: Dois editores
- **GIVEN** dois clientes com a mesma revisão
- **WHEN** ambos alterarem o mesmo projeto
- **THEN** somente a primeira alteração válida será aplicada e o segundo cliente receberá conflito de revisão

### Requirement: F2-DASH-001 Indicadores reais
O dashboard SHALL apresentar projetos ativos/arquivados, projetos recentes e estados de fotos disponíveis na conta. Métricas sem implementação ou amostras MUST ser explicitamente indisponíveis, incluindo médias, presets e IA de fases futuras.

#### Scenario: Conta sem processamento
- **WHEN** o fotógrafo abrir o dashboard antes de existir histórico de processamento
- **THEN** verá contagens reais disponíveis e médias/consumo não disponíveis, sem números simulados

### Requirement: F2-ACT-001 Atividades e notificações
Mutações SHALL registrar atividade e notificações persistentes da conta quando aplicável; o fotógrafo SHALL consultar sua lista e marcar somente suas notificações como lidas. Dados sensíveis e caminhos MUST NOT ser incluídos.

#### Scenario: Notificação alheia
- **WHEN** A tentar marcar uma notificação de B como lida
- **THEN** receberá 404 e a notificação de B permanecerá inalterada

### Requirement: F2-PROJ-003 Referências locais opacas
O backend MUST aceitar somente identificadores opacos de origem e configuração validada de exportação, sem caminhos absolutos ou campos desconhecidos. A interface SHALL permitir categorias do produto e nomes personalizados.

#### Scenario: Caminho enviado como origem
- **WHEN** um cliente enviar um caminho absoluto no campo de referência
- **THEN** a requisição será recusada sem armazenar o caminho no servidor

