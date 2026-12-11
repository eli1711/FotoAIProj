# Relatório da Fase 1

Data: 10/12/2026. Autorização: “vamos pra fase 1”. Escopo: fundação e identidade; Fase 2 não iniciada.

**Estado: implementação entregue e validada em Windows; gate macOS pendente.** A validação macOS depende de um host apropriado e permanece pendente, sem aprovação presumida para omitir esse critério.

## Entregue

- Reactor Maven Java 21 com backend Spring Boot, image-engine independente de Spring e local-worker CLI de diagnóstico. Build e wrapper fixados; nenhum processamento fotográfico fictício.
- Flutter Material 3 com Riverpod/Dio/GoRouter, configuração pública separada de segredos, hosts Windows/macOS/Android/iOS e dependências fixadas.
- Cadastro, confirmação por código, login, renovação de sessão, recuperação por código, nova senha e logout via Supabase Auth real. Sessão e PKCE usam o cofre do SO.
- API própria de perfil/preferências, validação de campos, JWT/JWKS ES256/RS256, autorização por titular, auditoria, rate limit e guarda de papel JDBC.
- Migração Supabase única para schema privado app, perfis, preferências e auditoria; runtime NOLOGIN sem DDL/BYPASSRLS, RLS transacional e testes de isolamento de conexão.
- Configuração local PostgreSQL/Auth/Mailpit, templates de e-mail, seeds sintéticos condicionados a identidades criadas pelo Auth, scripts de operação e CI por OS.

## Evidências executadas

| Verificação | Resultado | Evidência |
|---|---|---|
| Maven Wrapper verify, Java 21 | Aprovado | 18 testes: 3 ArchUnit, 1 rate limit, 14 integração PostgreSQL/JWT/API; zero falhas/skip |
| Worker --version | Aprovado | identidade do motor/recipe schema; sem API ou acesso arbitrário a arquivos |
| Flutter analyze | Aprovado | nenhum aviso/erro |
| Flutter test | Aprovado | 6 testes de configuração, navegação, sessão/PKCE e destino do token |
| Smoke Auth/API local | Aprovado | [relatório sem credenciais](phase1-smoke-result.json); um teste integrado separado da suíte padrão |
| Supabase db reset | Aprovado | replay completo da migração e seed no stack descartável local |
| Supabase db lint --schema app --fail-on error | Aprovado | nenhum erro de schema |
| Supabase db advisors --type security --level warn | Aprovado | nenhum problema apontado |
| OpenSpec validate --strict | Aprovado | ambas as mudanças incrementais válidas |
| Scripts PowerShell | Aprovado na análise de sintaxe | zero erros de parser |
| Build e cofre Windows reais | Aprovado | aplicativo compilado e 1 teste nativo de leitura/escrita/remoção de sessão no cofre real |
| Build macOS | Não executado | não há host macOS nesta sessão |
| GitHub Actions | Workflow criado | não foi disparada execução remota |
| Testes de imagens/benchmarks | Fora da Fase 1 | sem motor fotográfico ou dataset adotado |

A suíte Flutter padrão pula explicitamente local_auth_test quando não recebe RUN_LOCAL_AUTH. O smoke separado o executou com Auth/API reais; esse skip não foi contado como validação do fluxo. O teste PostgreSQL usa uma fixture mínima auth.users, e o smoke valida o ciclo real do Supabase Auth.

## Rastreabilidade

| Contrato | Validação |
|---|---|
| F1-BASE-001 | IdentityApiIT.protectsDomainButHealthIsPublic e validação de tokens |
| F1-BASE-002 | foundation_test: configuração ausente, navegação e tema configurável |
| F1-BASE-003 | Maven/ArchUnit, SDK/lockfile e CI; builds nativos têm estados próprios |
| F1-AUTH-001 | local_auth_test: cadastro, OTP, login, refresh, recuperação e logout/revogação |
| F1-AUTH-002 | 9 variantes de token adversarial com assinatura/JWKS real e claims incorretos |
| F1-AUTH-003 | profilesAreOwnedAndDtosAreClosed e smoke A/B |
| F1-AUTH-004 | rlsSurvivesConnectionReuseAndCannotChangeOwnership, papel real e auditoria |
| F1-SET-001 | settingsAreIsolatedAndAudited, UI de preferências e smoke A/B |

## Alterações no ambiente

SDK Flutter 3.50.2/Dart 3.14.2 baixado na pasta ignorada .tools; Docker Desktop iniciado; imagens locais Supabase/Testcontainers obtidas. Build Tools 2022 instalado em C:/BuildTools com workload C++; ATL adicional foi necessário para flutter_secure_storage_windows. Chaves locais geradas pela CLI e ignoradas pelo Git. Nenhuma credencial administrativa foi colocada no Flutter; nenhum serviço externo de produção foi acessado ou modificado.

A primeira tentativa de empacotamento encontrou JVMs órfãos lançados pelo shim Oracle javapath; o helper foi corrigido para resolver e encerrar o JVM real e o build final passou. A primeira tentativa nativa identificou atlstr.h ausente; ATL foi instalado pelo bootstrapper oficial e a compilação/teste nativo subsequente passou.

## Pendências e limitações

- Executar build macOS em Mac/runner com toolchain e assinatura/Keychain apropriados; tarefa correspondente permanece aberta.
- Android/iOS têm hosts e configuração de permissões, mas builds/distribuição não foram validados nesta máquina; distribuição final pertence à fase 8.
- APIs de projetos, biblioteca, imagens, presets e lotes ainda não estão implementadas.
- Logout invalida refresh, mas JWTs já emitidos podem durar até expiração; nenhuma operação sensível de exclusão de conta F9 foi acrescentada.
- Supabase local continua disponível para desenvolvimento. Não há backend auxiliar de smoke deixado em execução nem contas sintéticas persistentes desse teste.
- Nenhuma mudança foi arquivada como implementação das fases futuras; não houve avanço para Fase 2.

## Revisão e execução

Progresso OpenSpec: fundação **4/5** (resta a validação macOS no item 2.2); identidade **5/5**; baseline da Fase 1 **8/9** (item 1.4 aberto pelo mesmo critério macOS). Nenhuma tarefa das fases 2–9 foi marcada ou iniciada.

[Guia operacional](PHASE_1.md) · [dependências](DEPENDENCIES.md) · [tarefas de fundação](../openspec/changes/establish-java-flutter-foundation/tasks.md) · [tarefas de identidade](../openspec/changes/secure-supabase-identity/tasks.md).

O gate da Fase 1 só poderá ser fechado após resolver os critérios nativos pendentes ou uma decisão expressa do usuário sobre essa limitação. A Fase 2 exige nova autorização.

