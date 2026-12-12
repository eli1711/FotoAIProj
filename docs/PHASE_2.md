# Fase 2 — painel, projetos e biblioteca

Autorizada pelo usuário após revisão da Fase 1. O avanço não transforma o build macOS em teste executado: a pendência permanece registrada.

## Incremento 2a — projetos

Implementação: schema privado app.projects e app.notifications, ampliação da auditoria e políticas RLS de proprietário. Projetos usam UUID, revisão, exclusão lógica e configuração de entrega JSONB; pastas são referências UUID, nunca caminhos absolutos no servidor.

API atual: GET/POST /api/v1/projects; GET/PATCH/DELETE /api/v1/projects/{id}; POST archive e duplicate; GET dashboard/activities/notifications; PATCH notifications/{id}. Alterações usam If-Match com revisão entre aspas. Token alheio recebe 404, revisão obsoleta 412, campos inválidos 400. DELETE é lógico e retorna 204; não apaga fotografias.

Dashboard consulta projetos e atividades reais. Contagens de fotos passam a ser habilitadas no incremento 2b; médias de processamento, IA e presets sem dados ficam indisponíveis. Não há contador simulado.

Flutter tem navegação painel/projetos/perfil/notificações, formulário com categoria própria, data e preferências de entrega, filtro de arquivo e paginação. Nenhum botão executa edição ou exportação futura.

## Verificações por incremento

2a: Maven verify aprovado com 21 testes (4 de arquitetura/limites e 17 de API/PostgreSQL, incluindo três novos cenários de projetos); 7 testes Flutter aprovados. A análise estática é repetida depois das correções de estilo. Aplicação local da migração é aditiva via CLI, sem reset de dados da conta.

## Próximos incrementos da mesma fase autorizada

### Ponto de retomada — 11/12/2026

Sessão pausada a pedido do usuário. Mudança `import-local-photo-catalog` em implementação, com 10 de 24 tarefas marcadas como concluídas em `openspec/changes/import-local-photo-catalog/tasks.md`.

Concluído e documentado: motor JPEG/PNG/TIFF com corpus sintético, integridade/limites, EXIF e miniaturas orientadas com ICC; catálogo SQLite privado por conta, concessões nativas, snapshots SHA-256, vínculos por hash, commit local/outbox e cache limitado; protocolo privado com handshake e enumeração paginada de pastas. O schema local evoluiu para versão 2 com migração aditiva da versão 1.

Última verificação executada: `.\mvnw.cmd -B -ntp -pl local-worker -am test`, aprovada com 12 testes do motor e 23 do worker, sem falhas ou skips, em Windows. Inclui subprocessos reais de decoder com timeout/OOM/cancelamento e protocolo privado. Não equivale a Maven verify completo, smoke de interface ou execução macOS.

Trabalho em andamento ainda não marcado: tarefa 3.3 (decoder isolado conectado à orquestração) e 3.4 (comandos e estados de importação). `DecodeChild`, `DecoderRunner`, `ImportJobs` e os comandos ampliados de `LocalWorker` já estão gravados e compilam; os testes específicos de integração dos comandos, cancelamento antes/depois de commit, fechamento de pipe e kill/restart ainda precisam ser concluídos antes de marcar 3.4. A próxima retomada deve reler o progresso OpenSpec, revisar 3.3 e completar esses testes, depois seguir para documentação de segurança, API/PostgreSQL e Flutter.

Pendentes: migração/API de fotos, integração Flutter (seletores/drag-drop/progresso/reenvio), smoke ponta a ponta e validação real macOS/volume removível/RSS. Não houve alteração de banco remoto nem arquivamento da mudança. Os arquivos permanecem no diretório de trabalho, sem commit criado nesta sessão. Preservar alterações preexistentes em README e `.agents/` ao continuar.

- 2b: catálogo local SQLite, permissões, importação JPEG/PNG/TIFF, hash/EXIF e miniaturas, worker Java por canal privado.
- 2c: grade paginada, seleção/zoom/estrelas/etiquetas/filtros e relocalização.

Não há autorização para Fase 3. O relatório final da fase registrará somente evidências realmente executadas.

