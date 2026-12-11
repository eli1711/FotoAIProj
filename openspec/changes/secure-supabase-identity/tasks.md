# Tasks

## 1. Banco e autorização

- [x] 1.1 Implementar migração privada de perfil/settings/auditoria e runtime mínimo; verificar aplicação real no PostgreSQL, isolamento/RLS e transação sem contexto, documentando provisionamento.
- [x] 1.2 Implementar JWT/JWKS e API própria com DTOs fechados, validação e auditoria; verificar tokens adversariais, acesso cruzado e pool com Testcontainers e contrato OpenAPI.

## 2. Cliente e aceite

- [x] 2.1 Implementar Auth real e armazenamento seguro no Flutter; verificar analyze/test e cadastro/login/refresh/logout/recuperação no Supabase local.
- [x] 2.2 Implementar telas de perfil/preferências e API autenticada; verificar navegação/validação, persistência própria e rejeição de campos desconhecidos.
- [x] 2.3 Executar replay Supabase local e smoke de Auth/API; registrar resultados reais, atualizar guias e validar OpenSpec antes de apresentar o gate da Fase 1.
