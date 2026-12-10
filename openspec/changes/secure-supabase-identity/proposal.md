# Proposal

## Why

A fundação precisa autenticar fotógrafos de verdade e impedir acesso cruzado antes de receber projetos ou imagens. Esta é a segunda mudança da Fase 1 autorizada.

## What Changes

- Integrar Supabase Auth no Flutter com sessão/PKCE em armazenamento seguro, cadastro, login, renovação, logout e recuperação por código de e-mail.
- Proteger Spring Security por JWT assimétrico/JWKS, emissor, audiência, validade e UUID do titular.
- Persistir perfil e preferências próprios em PostgreSQL privado com papel runtime limitado, RLS transacional, auditoria e migração Supabase única.
- Testar assinatura e claims, acesso cruzado, pool, migração e fluxos Auth em ambiente local.

## Capabilities

### New Capabilities

- `identity-access`: recorte de autenticação/perfil da baseline RF-AUTH-001..004, sem exclusão de conta F9.
- `project-workspace`: somente preferências de conta F1, sem dashboard/projetos F2.

### Modified Capabilities

Nenhuma especificação principal consolidada. As capacidades reutilizam os caminhos da baseline planejada.

## Impact

Depende de establish-java-flutter-foundation. Cria schema app, perfis, settings, audit e papel sem LOGIN cujo login é provisionado separadamente por ambiente. Nenhum projeto Supabase remoto ou serviço de produção será modificado.
