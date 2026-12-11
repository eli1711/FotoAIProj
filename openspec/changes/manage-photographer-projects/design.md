# Design

## Context

Fase 1 existente: Spring/JPA, OwnedWork com contexto RLS, Auth Flutter, JDBC mínimo e testes PostgreSQL reais. Usuário confirmou prontidão e autorizou Fase 2; macOS segue sem evidência automatizada, não será marcado como testado.

## Goals / Non-Goals

Entregar projetos, dashboard e atividades reais. Importação/biblioteca entram nos incrementos dependentes 2b/2c. Edição, presets e processamento de lotes permanecem fora desta fase.

## Decisions

- Schema privado app com projects e notifications, FKs compostas de propriedade e RLS USING/WITH CHECK. Migração Supabase aditiva, sem reset de dados existentes para aplicar a fase.
- Portas/records puros em projects.domain, serviço em application e consultas JDBC em infrastructure dentro do OwnedWork já existente. Projeções paginadas sem expor entidades.
- Cursor por created_at/id, revisão otimista e If-Match; status ACTIVE/ARCHIVED, deleted_at para exclusão lógica. Duplicação copia configurações e depois referências de fotos, nunca binários.
- Dashboard distingue contagens consultáveis de métricas indisponíveis. Incremento 2b acrescentará projeções da tabela photos; não usar valores fictícios para recursos futuros.
- Flutter navega entre dashboard, projetos e conta. Métodos de conta permanecem compatíveis com Fase 1; testes de API A/B, revisão e widgets no mesmo incremento.

## Risks / Trade-offs

RLS contextual exige o serviço validar JWT antes de definir owner; testes usarão papel runtime real. Exclusão lógica não é purga/retencão F9. macOS requer host próprio; autorização de avanço não será registrada como execução de teste.

