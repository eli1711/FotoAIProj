# Design

## Context

Depende da fundação Java/Flutter e do planejamento aprovado; sem banco legado. Changelog Supabase e documentação de JWT consultados em 10/12/2026, CLI local 3.6.0. Nenhum acesso a produção.

## Goals / Non-Goals

Implementar RF-AUTH-001..004 e preferências tipadas. Não criar projetos/tabelas de fases futuras nem processamento de imagens.

## Decisions

- Flutter usa supabase_flutter com LocalStorage e persistência PKCE em flutter_secure_storage; sessão gerenciada pelo SDK e Dio injeta token somente no backend configurado. Recuperação por OTP de e-mail, sem necessidade de abrir callback Windows. Template local usa Token; links externos não solicitados não executam planos.
- Spring Security Nimbus JWT/JWKS aceita ES256/RS256 configurados, valida issuer, audience, exp/iat/sub UUID e role authenticated. Não confiar em user_metadata. HTTPS obrigatório exceto loopback de desenvolvimento.
- Schema privado app, profiles/settings/audit com RLS baseada em app.owner_id definido por SET LOCAL dentro da transação. Repositórios filtram UUID explicitamente. Runtime role NOLOGIN sem DDL/BYPASSRLS; login e senha separados por ambiente. Hibernate validate e Spring Batch sem inicialização automática.
- Perfil criado de forma idempotente no primeiro GET próprio; FK para auth.users; sem trigger privilegiado obrigatório. PATCH usa DTO fechado e validação, sem owner_id aceito.
- Testcontainers PostgreSQL 17 aplica migração real e usa login runtime, cobrindo RLS/pool e API com tokens assinados via JWKS de teste. Smoke Auth real roda no Supabase local, sem provedores externos.

## Risks / Trade-offs

RLS de contexto confia na aplicação que já validou JWT, não impede servidor comprometido; complementada com filtros e testes. Logout JWT tem janela até expiração; refresh revogado e cliente limpa acesso. Builds macOS/iOS exigem hosts próprios e permanecem pendentes se indisponíveis.

