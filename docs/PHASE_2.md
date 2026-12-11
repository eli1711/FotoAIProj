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

- 2b: catálogo local SQLite, permissões, importação JPEG/PNG/TIFF, hash/EXIF e miniaturas, worker Java por canal privado.
- 2c: grade paginada, seleção/zoom/estrelas/etiquetas/filtros e relocalização.

Não há autorização para Fase 3. O relatório final da fase registrará somente evidências realmente executadas.

