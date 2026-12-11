# Contrato REST planejado

Status: contrato alvo das fases 1–9. A Fase 1 implementou somente os recursos listados a seguir; a tabela geral posterior continua como roadmap. Prefixo /api/v1, JSON UTF-8, UUIDs e timestamps ISO-8601 UTC. Bearer JWT em toda chamada de domínio. “Próprio” significa autorização por titular em todos os recursos e referências.

## Implementado e testado na Fase 1

| Método e caminho | Entrada / saída | Resultado |
|---|---|---|
| GET /actuator/health | sem token; saúde sem detalhes | 200 se saudável |
| GET /api/v1/photographers/me | id do titular do JWT; cria perfil vazio idempotente no primeiro acesso | 200 com id, displayName, businessName, createdAt, updatedAt |
| PATCH /api/v1/photographers/me | displayName obrigatório até 160 caracteres; businessName obrigatório, vazio permitido, até 160 | 200 com perfil próprio |
| GET /api/v1/settings | preferências da conta ou padrão DARK/ECONOMICAL | 200 com theme, performanceProfile |
| PATCH /api/v1/settings | theme: DARK/LIGHT/SYSTEM; performanceProfile: ECONOMICAL/BALANCED/HIGH_QUALITY | 200 com preferências salvas |
| GET /v3/api-docs | somente quando API_DOCS_ENABLED=true; exige Bearer | 200 OpenAPI com esquema bearerAuth |

Campos desconhecidos são rejeitados (400), token inválido/ausente recebe 401, recurso/rota alheio inexistente não é exposto (404), corpo com Content-Length excessivo recebe 413 e rate limit recebe 429. Não há endpoint de perfil por UUID arbitrário. Cadastro/login/refresh/recuperação/logout são executados pelo Supabase Auth via SDK, sem armazenamento de senhas no backend. Ver [guia e limites](PHASE_1.md) e [evidências](PHASE_1_REPORT.md).

## DTOs comuns

- Page<T>: items, nextCursor, limit (1..100); ordenação estável com id como desempate.
- ProjectInput: name (1..160), description (até 4.000), eventDate, category, sourceRef opaco e exportProfileId. Owner nunca aceito como autoridade.
- ProjectView: id, campos públicos, status, revision, createdAt, updatedAt.
- PhotoRegister: projectId, assetId, hash, originalName, bytes, format, width, height; somente metadados, nunca caminho absoluto.
- RecipeInput: schemaVersion, engineVersion, originalHash, operations tipadas, modelRefs, baseRevision. Parâmetros validados por operação.
- JobRequest: projectId, seleção snapshot/critério, recipeVersion/preset snapshot, executionTarget, concurrency, consentRefs quando aplicáveis.
- JobView: id, status, total, succeeded, failed, cancelled, remaining, elapsed, eta nullable, revision, links.
- ExportRequest: seleção, editVersionIds, destinationRef opaco, profileSnapshot, namingTemplate e variantes.
- ProviderView: capabilities por operação, limites, execução, política, licença, custo conhecido/desconhecido.
- AssistantPlan: planId, operações tipadas, escopo resolvido, avisos, custo, generative, requiresConfirmation, hash/version e validade.
- Error: type, title, status, code, detail seguro, instance/correlationId, fieldErrors. Base Problem Details; não retornar stack trace.

## Recursos e respostas

| Método e caminho | Entrada → resposta | Sucesso | Autorização / fase |
|---|---|---|---|
| GET /photographers/me | → PhotographerView | 200 | perfil próprio; F1 |
| PATCH /photographers/me | ProfileInput → view | 200 | próprio, campos permitidos; F1 |
| DELETE /photographers/me | confirmação recente → solicitação | 202 | próprio, escopo/retencão; F9 |
| GET /projects | filtros/cursor → Page<ProjectView> | 200 | somente próprios; F2 |
| POST /projects | ProjectInput → view | 201 + Location | dono = JWT; F2 |
| GET /projects/{id} | → view | 200 | próprio; F2 |
| PATCH /projects/{id} | parcial + If-Match → view | 200 | próprio, revisão; F2 |
| DELETE /projects/{id} | confirmação → operação | 202 | próprio, sem delete original; F2 |
| POST /projects/{id}/archive | → view | 200 | próprio; F2 |
| POST /projects/{id}/duplicate | nome/config → view | 201 | próprio; F2 |
| GET /dashboard | período/dispositivo → métricas | 200 | próprio, sem métricas inventadas; F2 |
| POST /imports | PhotoRegister[]/manifesto → job | 202 | próprio e dispositivo pareado; F2 |
| GET /imports/{id} | → estado | 200 | próprio; F2 |
| GET /photos | projeto/filtros/cursor → Page<PhotoView> | 200 | próprio; F2 |
| GET /photos/{id} | → PhotoView | 200 | próprio; F2 |
| PATCH /photos/{id} | rating/favorite/tags/rejected → view | 200 | próprio, sem deletar binário; F2 |
| GET /photos/{id}/metadata | → MetadataView | 200 | próprio; F2 |
| GET /photos/{id}/edits | → versões/cabeça | 200 | próprio; F3 |
| POST /photos/{id}/edits | RecipeInput → versão | 201 | próprio, controle otimista; F3 |
| POST /photos/{id}/preview | receita/dimensão → preview job | 202 | próprio, target local/remoto explícito; F3 |
| GET /photos/{id}/history | cursor → Page<EditVersion> | 200 | próprio; F3 |
| POST /photos/{id}/analyze | capability/target → job | 202 | próprio + consentimento se externo; F6 |
| POST /photos/{id}/process | plano/receita → job | 202 | próprio + consentimentos aplicáveis; F6 |
| GET /presets | filtros/cursor → Page<PresetView> | 200 | próprio + catálogo autoral; F4 |
| POST /presets | preset JSON → view | 201 | próprio; F4 |
| GET/PATCH/DELETE /presets/{id} | consulta/alteração → view ou vazio | 200/200/204 | próprio; F4 |
| POST /presets/{id}/duplicate | nome → view | 201 | próprio; F4 |
| POST /presets/import | JSON ou arquivo limitado → relatório | 201 | próprio; F4, formatos extras F8 |
| POST /presets/export | IDs → arquivo versionado | 200 | próprios; F4 |
| POST /batches | JobRequest → JobView | 202 | próprio, Idempotency-Key; F5 |
| GET /batches | cursor → Page<JobView> | 200 | próprio; F5 |
| GET /batches/{id}/status | → JobView | 200 | próprio; F5 |
| POST /batches/{id}/cancel | → JobView | 202 | próprio, cooperativo; F5 |
| POST /batches/{id}/pause | → JobView | 202 | próprio, suporte declarado; F5 |
| POST /batches/{id}/resume | → JobView | 202 | próprio, estado válido; F5 |
| POST /batches/{id}/retry | failed item IDs → JobView | 202 | próprios, idempotente; F5 |
| GET /batches/{id}/events | Last-Event-ID → SSE | 200 stream | próprio, revalidar sessão; F5 |
| POST /exports | ExportRequest → JobView | 202 | próprio + destino concedido; F5 |
| GET /exports/{id}/status | → JobView/manifesto | 200 | próprio; F5 |
| GET /exports/{id}/events | cursor → SSE | 200 stream | próprio; F5 |
| POST /exports/{id}/cancel | → JobView | 202 | próprio; F5 |
| GET/POST /export-profiles | filtro/perfil → lista/view | 200/201 | próprio; F5 |
| GET/PATCH/DELETE /export-profiles/{id} | → view/vazio | 200/200/204 | próprio; F5 |
| GET/POST /watermarks | filtro/logo/texto → lista/view | 200/201 | próprio, validação PNG; F5 |
| PATCH/DELETE /watermarks/{id} | parâmetros → view/vazio | 200/204 | próprio; F5 |
| GET /ai/providers | → ProviderView[] | 200 | catálogo habilitado, sem chaves; F6 |
| GET /ai/capabilities | dispositivo/provedor → capacidades | 200 | próprio; F6 |
| POST /ai/assistant | prompt limitado + contexto → AssistantPlan | 200 | próprio, sem executar plano; F7 |
| POST /ai/assistant/plans/{id}/confirm | planHash + consentimentos → job | 202 | próprio, plano imutável/valido; F7 |
| GET/PATCH /settings | scope/config → view | 200 | próprio, sem caminhos sincronizados; F1–6 |
| GET /activities | cursor → Page<Activity> | 200 | próprio; F2 |
| GET /notifications | cursor → Page<Notification> | 200 | próprio; F2 |
| PATCH /notifications/{id} | read → view | 200 | próprio; F2 |
| GET /ai/usage | período/projeto → resumo | 200 | próprio; F6 |
| POST /ai/consents | plano/escopo/política → consentimento | 201 | próprio, não implícito; F6 |
| DELETE /ai/consents/{id} | → revogação | 204 | próprio, impedir novos envios; F6 |

Cadastro/login/refresh/recuperação/logout são do Supabase Auth pelo SDK; não duplicar armazenamento de senha em /photographers. Recursos locais de bytes (preview, thumbnail, import e export) são executados no worker por contrato correspondente e handles; o backend remoto não recebe caminhos nem lê disco. Sem artefato remoto autorizado, GET local de preview resolve no worker; metadados do job podem sincronizar sem pixels.

## Semântica transversal

400 JSON/parametrização malformada; 401 token inválido; 403 operação não permitida sem revelar recurso; 404 inexistente ou alheio; 409 conflito de estado/receita/capacidade; 412 If-Match desatualizado; 413 bytes/pixels excedidos; 415 formato; 422 restrição semântica; 429 limites; 503 executor indisponível. Erro por item em lote não transforma todos os itens em falha HTTP.

Idempotency-Key em criação de job: escopo proprietário+rota, hash de corpo, mesmo corpo retorna o mesmo job; chave repetida com corpo diferente retorna 409. Versionamento de receita e protocolo separado de /api/v1. ETag/revision em mutações e sync; nunca last-write-wins silencioso para edições.

SSE não envia token por query string; Dio/cliente streaming usa Authorization header. Eventos têm id, resourceId, revision e contagens, sem paths/fotos. Reconexão recupera snapshot persistido; cursor expirado recebe indicação de ressincronização. Polling é fallback. Encerrar/revalidar streams quando sessão expirar.

Swagger/OpenAPI gerado a partir da implementação na fase correspondente e validado por testes de contrato; documentar segurança, limites, exemplos e todos os erros. O presente texto não representa uma API já disponível.

