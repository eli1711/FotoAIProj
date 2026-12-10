# Spec Delta

## Purpose

Organizar o trabalho do fotógrafo em projetos independentes e apresentar indicadores operacionais verificáveis sem expor dados de terceiros.

## ADDED Requirements

### Requirement: RF-PROJ-001 Gestão de projetos
O sistema SHALL criar, editar, arquivar, duplicar e excluir projetos com nome, descrição, data, categoria, responsável, referência de pasta, perfil de exportação e status. Categorias SHALL incluir esportes, eventos, casamentos, ensaios, noturnas, corporativos, produtos e personalizadas. Fase 2.

#### Scenario: Duplicação segura
- **GIVEN** um projeto com fotos e ajustes
- **WHEN** o titular duplicá-lo
- **THEN** um novo projeto receberá configurações e referências independentes, sem duplicar binários por padrão nem modificar o projeto fonte

#### Scenario: Exclusão explícita
- **WHEN** o fotógrafo confirmar a exclusão de um projeto
- **THEN** registros seguirão a retenção documentada, tarefas serão canceladas com segurança e os originais locais permanecerão inalterados

### Requirement: RF-PROJ-002 Dashboard
O dashboard SHALL mostrar totais de projetos, fotos importadas e editadas, pendentes, em processamento, concluídas e com falha; presets favoritos, projetos recentes, atividades, tempo médio, espaço local e consumo externo. Métricas sem amostras MUST ser indicadas como indisponíveis. Fase 2.

#### Scenario: Indicadores verificáveis
- **WHEN** o fotógrafo abrir o dashboard após importar e processar imagens
- **THEN** verá dados exclusivos de sua conta, com período e momento de atualização, e espaço local calculado no dispositivo identificado

### Requirement: RF-PROJ-003 Histórico e notificações
O sistema SHALL registrar atividades e notificar conclusão, falhas, indisponibilidade de arquivos e necessidade de consentimento, com acesso ao recurso correspondente e sem conteúdo sensível nos avisos. Fases 2–5.

#### Scenario: Falha em segundo plano
- **WHEN** uma tarefa terminar com falhas
- **THEN** o fotógrafo receberá aviso persistente com quantidades, resumo e ação para consultar ou repetir itens falhos

### Requirement: RF-PROJ-004 Configurações
O sistema SHALL permitir configurar nome exibido do produto, tema, idioma, perfil de desempenho, exportação padrão, privacidade e limites de IA, distinguindo configurações da conta e do dispositivo. Fases 1–6.

#### Scenario: Preferência local
- **WHEN** o fotógrafo alterar um diretório padrão de exportação
- **THEN** o caminho permanecerá no dispositivo e o servidor receberá somente sua referência opaca quando necessária

