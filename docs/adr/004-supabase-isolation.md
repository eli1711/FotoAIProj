# ADR-004 — Supabase Auth/PostgreSQL e migração única

Status: Proposto. Data: 10/12/2026.

## Contexto

Dados privados multiusuário, backend JPA/JDBC e Supabase Auth exigem identidade explícita.

## Decisão

JWT/JWKS validado no Spring, owner derivado de subject, filtros de proprietário, FKs compostas, runtime mínimo e RLS adicional. Supabase CLI controla migrações remotas; Hibernate validate.

## Alternativas consideradas

JDBC com chave administrativa e confiar só em RLS pode vazar dados; duplicar Flyway/Liquibase e CLI gera divergência.

## Consequências e validação

Backend é fronteira de autorização; contexto RLS transacional não surge automaticamente do JWT. Testar papel real e pool, sem depender de privilégios administrativos.

Revisar com os requisitos relacionados em ../../openspec/changes/plan-photoai-studio/specs e gates em ../TESTING.md. Aceitação deste ADR depende da revisão do plano; mudanças posteriores exigem novo registro ou substituição explícita.

