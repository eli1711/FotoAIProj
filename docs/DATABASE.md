# Modelo de dados proposto

## Catálogo local do incremento 2b

`LocalCatalog` implementa SQLite schema versão 2, com um diretório privado por UUID de conta e identificador de instalação persistido. Tabelas: `catalog_identity`, `roots`, `assets`, `asset_locations`, `imports`, `import_items`, `import_directories`, `thumbnails`, `metadata_outbox` e `photo_bindings`. A migração aditiva de versão 1 para 2 acrescenta fila de diretórios, contador de descoberta e código de erro da importação. Chaves e checks limitam estados e formatos; foreign keys ficam habilitadas, journal WAL e synchronous FULL. Um lock de processo impede dois escritores do mesmo perfil.

O diretório recebe modo 0700 em POSIX ou ACL herdável apenas do proprietário em Windows; caminhos com links/reparse detectáveis pelo provider são recusados. Esse controle de diretório privado não substitui o adaptador de abertura segura de origens. Não há token ou senha no catálogo. No reinício, concessões são revogadas e itens em leitura/descoberta tornam-se interrompidos. Schema futuro é recusado sem recriar dados; identidade de conta divergente também é recusada.

Verificado em Windows com SQLite nativo: transação/rollback, persistência, isolamento A/B, bloqueio de escritor duplicado, rejeição de catálogo de outra conta e de schema futuro. Comando: `.\mvnw.cmd -B -ntp -pl local-worker -am test` (12 testes do motor e 3 de catálogo aprovados em 11/12/2026). O catálogo ainda não está exposto ao aplicativo enquanto a integração do worker não estiver concluída.

Status: modelo lógico alvo. A Fase 1 implementou somente app.photographer_profiles, app.user_settings e app.audit_logs, com migração Supabase testada localmente; demais entidades continuam futuras. IDs UUID e timestamps UTC; relações exigem propriedade consistente. Binários não ficam no PostgreSQL.

## Entidade-relacionamento

```mermaid
erDiagram
  AUTH_USERS ||--|| PHOTOGRAPHER_PROFILES : identifica
  PHOTOGRAPHER_PROFILES ||--o{ PROJECTS : possui
  PROJECTS ||--o{ PHOTOS : contem
  PHOTOS ||--o| PHOTO_METADATA : descreve
  PHOTOS ||--o{ PHOTO_EDITS : possui
  PHOTO_EDITS ||--o{ EDIT_VERSIONS : versiona
  PRESETS o|--o{ EDIT_VERSIONS : referencia
  PHOTOGRAPHER_PROFILES ||--o{ PRESETS : possui
  PRESET_CATEGORIES ||--o{ PRESETS : classifica
  PROJECTS ||--o{ BATCH_JOBS : agrupa
  BATCH_JOBS ||--o{ BATCH_JOB_ITEMS : executa
  PHOTOS ||--o{ BATCH_JOB_ITEMS : participa
  EDIT_VERSIONS ||--o{ BATCH_JOB_ITEMS : congela
  PROJECTS ||--o{ EXPORT_JOBS : entrega
  EXPORT_PROFILES ||--o{ EXPORT_JOBS : configura
  EXPORT_JOBS ||--o{ EXPORTED_FILES : produz
  PHOTOS ||--o{ EXPORTED_FILES : origina
  WATERMARKS o|--o{ EXPORT_PROFILES : aplica
  PHOTOGRAPHER_PROFILES ||--o{ EXPORT_PROFILES : possui
  PHOTOGRAPHER_PROFILES ||--o{ WATERMARKS : possui
  PHOTOS ||--o{ AI_PROCESSING_HISTORY : analisa
  AI_PROVIDERS ||--o{ AI_PROCESSING_HISTORY : executa
  AI_PROCESSING_HISTORY ||--o{ AI_USAGE : contabiliza
  PHOTOGRAPHER_PROFILES ||--o{ USER_SETTINGS : configura
  PHOTOGRAPHER_PROFILES ||--o{ AUDIT_LOGS : registra
```

## Dicionário lógico

Todas as tabelas privadas incluem owner_id referenciando photographer_profiles (exceto catálogo global ai_providers). owner_id é derivado da identidade, imutável no cliente. Relacionamentos filhos usam FK composta (parent_id, owner_id) contra UNIQUE(id, owner_id), para impedir vínculos cruzados mesmo se o código falhar.

| Tabela | Campos principais além de ID/timestamps/proprietário | Restrições |
|---|---|---|
| photographer_profiles | id = auth.users.id, display_name, business_name, deleted_at | uma conta por identidade; sem senha própria |
| projects | name, description, event_date, category, status, source_ref, export_profile_id, revision, deleted_at | nome obrigatório, categoria customizável |
| photos | project_id, asset_id, original_name, content_hash, byte_size, width, height, format, rating, favorite, rejected, processing_summary, deleted_at | UNIQUE(project_id, content_hash); rating 0..5; dimensões positivas |
| photo_metadata | photo_id, camera_make/model, lens, iso, aperture, shutter, focal_length, captured_at, orientation, exif JSONB | UNIQUE(photo_id); EXIF minimizado, GPS sob configuração |
| photo_edits | photo_id, active_version_id, revision | cabeça de edição com lock otimista; uma cabeça ativa por foto |
| edit_versions | edit_id, parent_version_id, recipe JSONB, schema_version, engine_version, model_manifest JSONB, preset_id, preset_snapshot JSONB, kind, original_hash | append-only; conventional/generative/mixed; receita imutável |
| presets | category_id, name, schema_version, operations JSONB, adaptive, favorite, revision | parâmetros validados; categoria opcional |
| preset_categories | name | UNIQUE(owner_id, name); categoria única por preset inicialmente |
| batch_jobs | project_id, execution_device_id, status, selection_snapshot JSONB, recipe_hash, concurrency, idempotency_key, started_at, finished_at | UNIQUE(owner_id, idempotency_key) |
| batch_job_items | job_id, photo_id, edit_version_id, status, attempt, error_code, checkpoint JSONB, lease_until, fencing_token | UNIQUE(job_id, photo_id); tentativas separadas no histórico |
| export_jobs | project_id, profile_id, device_id, destination_ref, settings_snapshot JSONB, status, idempotency_key | destino opaco; UNIQUE(owner_id, idempotency_key) |
| export_profiles | name, options JSONB, watermark_id | versão do schema JSON |
| exported_files | export_job_id, photo_id, edit_version_id, output_asset_id, relative_name, hash, bytes, variant, status | UNIQUE(export_job_id, photo_id, variant); nome privado, sem caminho absoluto |
| ai_providers | key, display_name, capabilities JSONB, policy_url, version, active | catálogo somente leitura ao usuário; sem segredos |
| ai_processing_history | photo_id, provider_id, model_version, recipe_hash, consent_id, status, generative, elapsed_ms, error_code | consentimento audível e vínculo ao plano |
| ai_usage | history_id, project_id, reservation_id, currency, estimated_amount, actual_amount, units, status | NUMERIC não negativo; reservas concorrentes |
| user_settings | device_id opcional, scope, settings JSONB, revision | UNIQUE(owner_id, scope, device_id) com índice adequado para NULL |
| watermarks | type, asset_id ou text, settings JSONB | PNG privado ou texto; bytes fora do DB |
| audit_logs | actor_id, action, resource_type/id, result, correlation_id, metadata JSONB | append-only, sem token/foto/caminho |

Complementos necessários: photo_tags e photo_tag_links para etiquetas normalizadas; project_categories quando customizadas; device_registrations para pareamento/revogação; ai_consents para escopo, propósito, política, provedor e validade; ai_budget_reservations para limites atômicos; activity_notifications para avisos lidos; sync_operations/outbox para idempotência. Registrar estas adições em migrações das respectivas fases, não simular por logs soltos.

## Local versus sincronizado

SQLite local armazena device_asset_bindings(asset_id, project_id, canonical_path/bookmark, volume_id, fingerprint), permissões, miniaturas/cache, receitas offline, outbox, checkpoints e repositório Batch. Caminhos não sobem; asset_id é o vínculo. Credenciais e chaves privadas ficam no cofre do SO, não no catálogo. Nuvem contém metadados e versões; estado local é autoridade de execução do item local e replica por revisões. Conflitos geram versões irmãs para resolução humana.

O “status da foto” exibido agrega execução ativa e exportação, não substitui histórico. Uma foto pode ter várias exportações e tentativas; EXPORTED não apaga COMPLETED/FAILED de execuções anteriores.

## Índices, RLS e privilégios

Índices iniciais: projects(owner_id, updated_at, id), photos(owner_id, project_id, captured_at/id), photos(owner_id, project_id, original_name/id), hash para deduplicação, batch_jobs(owner_id,status), batch_job_items(job_id,status), export_jobs(owner_id,status), audit_logs(owner_id,created_at). Indexar FKs e filtros reais. GIN JSONB apenas quando consulta medida justificar.

Schema de domínio privado sem exposição Data API. Papel runtime JDBC sem DDL, superuser ou BYPASSRLS; não deve ser proprietário das tabelas. Migrações com papel separado. Filtros owner_id em todos os casos de uso e consultas, inclusive counts e jobs. RLS adicional usa contexto transacional derivado do JWT validado e SET LOCAL para evitar vazamento pelo pool; esse contexto não é controle independente contra comprometimento do servidor. Nenhuma suposição de auth.uid() preenchido automaticamente no JDBC.

Se uma tabela for exposta por decisão futura: grants mínimos explícitos, RLS habilitado; SELECT/DELETE USING ownership, INSERT WITH CHECK, UPDATE USING + WITH CHECK. Views security_invoker e funções sem SECURITY DEFINER por padrão. Testar como runtime e como usuários A/B, não somente como administrador.

## Migrações, exclusão e retenção

Único mecanismo remoto: Supabase CLI, arquivos em supabase/migrations; Hibernate ddl-auto=validate, Spring Batch initialize-schema desabilitado em produção (schema controlado pelas migrações). Sem Flyway/Liquibase concorrentes. Na fase 1 conferir --help e criar migração via comando oficial. Seeds fictícios em ambiente local isolado.

Proposta de retenção a revisar antes de produção: exclusão lógica de projetos por 30 dias, purga de registros privados após prazo, logs operacionais por 30 dias e auditoria de segurança por 90 dias, com minimização; backups com ciclo documentado pelo plano contratado. Pedidos de exclusão abrangem cópias remotas e provedores conforme contratos; originais locais não são apagados automaticamente. Nenhuma migração destrutiva ou deleção de produção sem aprovação específica.

Fontes: [RLS](https://supabase.com/docs/guides/database/postgres/row-level-security), [migrações](https://supabase.com/docs/guides/local-development/database-migrations), [mudança de exposição Data API](https://supabase.com/changelog/45329-breaking-change-tables-not-exposed-to-data-and-graphql-api-automatically). Changelog consultado em 10/12/2026: não assumir grants automáticos; a mudança não aplica identidade JWT à conexão ORM.

