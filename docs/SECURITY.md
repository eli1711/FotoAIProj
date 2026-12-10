# Segurança e privacidade

## Autorização e identidade

Supabase Auth controla cadastro, senha, recuperação, sessão e refresh. Flutter usa armazenamento seguro compatível com cada SO; publishable key pode estar no app, service_role/secret e senha JDBC jamais. Backend Spring Security Resource Server valida algoritmo permitido, assinatura/JWKS do projeto, kid, iss, aud, exp e claims temporais aplicáveis. Subject vira owner_id no contexto do caso de uso, não do corpo HTTP. Não autorizar por user_metadata editável.

JWT offline válido pode sobreviver ao logout até expiração; logout revoga sessão renovável e limpa credenciais. Operações sensíveis como apagar conta ou alterar consentimento devem checar revogação/sessão no servidor e exigir autenticação recente conforme política. Rotação de chaves exige cache JWKS com limites e revalidação, sem aceitar token não verificado quando a rede cair.

Isolamento em API, consultas, jobs, caches, SSE, arquivos e relações. Retornar 404 para recurso alheio, 401 para identidade inválida. Papel JDBC de privilégio mínimo, sem BYPASSRLS, schema separado e filtros de proprietário. RLS adicional testada no papel real. Ver DATABASE para contexto transacional; uma conexão JDBC não recebe identidade Supabase automaticamente.

## Proteção de imagens e do worker

Originais read-only, hashes antes/depois, destinos concedidos, escrita exclusiva e nenhum delete automático. Ver LOCAL_WORKER para pareamento e prevenção de fuga por links/TOCTOU. Validar formato real e limites de pixels/bytes/decompressão; decoders nativos isolados no worker, dependências atualizadas e timeouts. Downloads só de origens de modelos aprovadas e hash verificado; URLs fornecidas pelo usuário não viram fetch arbitrário do servidor.

Produção HTTPS; CORS e origens estritas; rate limits por conta/IP/operação com backpressure e 429; limites de upload, jobs e filas. Logs estruturados com correlation_id e códigos, sem tokens, imagens, prompt sensível ou caminhos completos. Auditoria registra ator, ação, recurso, resultado e consentimento. Chaves de provedores somente em cofre servidor/SO e nunca em ai_providers JSONB.

## Dados externos e LGPD

“Somente local” significa nenhuma transferência de pixels para nuvem/provedores; login e metadados sincronizados são fluxos separados e visíveis. Miniaturas, recortes e embeddings potencialmente identificáveis também exigem decisão de privacidade. Consentimento externo: finalidade, provedor, fotos/recortes, política de retenção, região, custo estimado e validade. Consentimento generativo é separado do consentimento de envio.

Minimizar EXIF sincronizado, especialmente GPS e números de série; remoção GPS disponível na exportação. Pedidos de acesso/exclusão abrangem metadados, receitas e cópias remotas com política transparente. Retenção proposta em DATABASE precisa revisão jurídica/operacional antes de produção; este documento não certifica conformidade legal. Não usar fotos para treinamento sem base/autorização específica.

Storage privado opcional com autorização por proprietário, links temporários, revisão de retenção e exclusão de temporários. Falha local não autoriza fallback externo. Orçamento reservado atomicamente antes de chamadas pagas.

## Validação por fase

Fase 1: JWT adversarial, acesso A/B em todos os recursos iniciais e SQL como runtime. Fase 2: decoder/payload, traversal e permissão. Fase 5: worker pareado, exportação sem sobrescrita e recuperação. Fases 6/7: ausência de tráfego de pixels sem consentimento, limites concorrentes e injeção de prompt. Fase 9: auditoria completa de dependências, SBOM, licenças, TLS, logs, backup/restore e distribuição assinada.

Fontes: [JWT](https://supabase.com/docs/guides/auth/jwts), [signing keys](https://supabase.com/docs/guides/auth/signing-keys), [RLS](https://supabase.com/docs/guides/database/postgres/row-level-security), [changelog](https://supabase.com/changelog.md). Consulta em 10/12/2026; repetir antes de implementar Supabase.

