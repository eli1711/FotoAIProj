# Fase 1 — execução e validação

Status: implementação da fundação e identidade; aceite da fase condicionado às verificações nativas descritas no relatório. Fase 2 não iniciada.

## Componentes implementados

- Reactor Maven Java 21: backend Spring Boot 3.5.16, image-engine como biblioteca de identidade de protocolo e local-worker como bootstrap CLI de diagnóstico. Nenhum operador fotográfico foi simulado.
- Backend: Spring Security Resource Server ES256/RS256 com JWKS, validação de emissor/audiência/expiração/iat/subject/role, perfil e preferências próprios, DTOs fechados, auditoria e papel JDBC mínimo.
- Supabase CLI 3.6.0: PostgreSQL 17 local, Auth, e-mail capturado no Mailpit, migração única do schema privado app com RLS. Sem grants à Data API.
- Flutter 3.50.2 / Dart 3.14.2: Material 3 (pacote oficial material_ui separado nessa versão), Riverpod, Dio e GoRouter; login, cadastro, confirmação, recuperação por código, perfil, preferências, temas e logout.
- Sessão e PKCE em flutter_secure_storage; o código de e-mail evita callback obrigatório no desktop. O SDK gerencia refresh e o Dio só envia o token ao origin e prefixo de API configurados.
- CI Java e Flutter/desktop por OS em .github/workflows/phase-one.yml. Criar workflow não equivale a tê-lo executado em host remoto.

## Dependências

Ver DEPENDENCIES.md. Instalar JDK 21 e Node/npm; o wrapper fornece Maven 3.9.14. Flutter 3.50.2 pode estar no PATH ou no SDK ignorado .tools/flutter. Docker Desktop deve estar iniciado. Build Windows exige Visual Studio Build Tools com C++/Windows SDK/CMake. Build macOS/iOS exige host macOS, Xcode e configuração de assinatura/Keychain.

Antes de executar Supabase em outra instalação, consultar CLI --help e documentação/changelog atuais. Esta configuração é exclusivamente de desenvolvimento local; não usar templates, limites e segredos de desenvolvimento como configuração de produção.

## Iniciar o ambiente local no Windows

Na raiz, em PowerShell:

```powershell
.\scripts\init-local-keys.ps1
npm.cmd exec --yes --package=supabase@3.6.0 -- supabase start --exclude realtime,storage-api,imgproxy,postgres-meta,studio,edge-runtime,logflare,vector,supavisor
.\mvnw.cmd -B -ntp verify
.\scripts\run-local-api.ps1
```

O primeiro start baixa imagens Docker. A chave ES256 é gerada pela CLI em supabase/signing_keys.json ignorado pelo Git; não versionar nem imprimir seu conteúdo. Start/status podem exibir credenciais de desenvolvimento: não registrar sua saída em logs compartilhados. run-local-api provisiona somente no contêiner supabase_db_photoai_studio um login local com senha aleatória e associação ao papel runtime, sem persistir a senha em arquivo.

Em outro terminal:

```powershell
.\scripts\run-local-frontend.ps1
```

A API escuta em 127.0.0.1:8080 por padrão, saúde GET /actuator/health sem detalhes; domínio em /api/v1 exige token. A interface precisa do executável Windows compilável. Para testar a lógica sem compilador desktop, execute analyze/test abaixo.

Mailpit: http://127.0.0.1:54324. Cadastro e recuperação usam o código de 6 dígitos capturado nesse serviço. Nenhum e-mail sai da máquina nesse ambiente. Senhas de desenvolvimento exigem no mínimo 12 caracteres.

## Verificar

```powershell
.\mvnw.cmd -B -ntp verify
java -jar local-worker/target/local-worker-0.1.0-SNAPSHOT.jar --version
Set-Location frontend
..\.tools\flutter\bin\flutter.bat pub get --enforce-lockfile
..\.tools\flutter\bin\flutter.bat analyze
..\.tools\flutter\bin\flutter.bat test
Set-Location ..
node scripts/smoke-local.mjs
```

Smoke requer stack Supabase local e backend empacotado. Cria login JDBC e usuários Auth sintéticos, inicia API em porta local disponível, executa o repositório Dart contra Auth/API reais e remove somente suas identidades/login de teste. Não usa credencial administrativa no cliente Flutter. O teste local_auth_test é intencionalmente pulado na suíte padrão sem --dart-define=RUN_LOCAL_AUTH=true; smoke-local fornece as definições públicas necessárias. Relatório não sensível em phase1-smoke-result.json, logs de backend na pasta ignorada .tools.

Maven verify executa ArchUnit, teste de limite de requisições e integração real com PostgreSQL via Testcontainers. O teste usa schema mínimo auth.users como fixture de infraestrutura; a implementação de Auth é validada separadamente pelo smoke real, nunca por essa fixture.

## Replay e inspeção

Em ambiente local descartável, depois de interromper API/cliente:

```powershell
npm.cmd exec --yes --package=supabase@3.6.0 -- supabase db reset
npm.cmd exec --yes --package=supabase@3.6.0 -- supabase db lint --schema app --fail-on error
```

Reset apaga dados do stack local: não executar sobre trabalho a preservar e nunca acrescentar --remote. Migração de produção não autorizada. A história SQL é somente Supabase; Hibernate validate e Batch initialize-schema=never. O login de produção deve ser provisionado pelo operador com associação a photoai_runtime, sem DDL/superuser/BYPASSRLS ou propriedade de tabelas. RuntimeRoleGuard impede início com papel indevido.

## macOS e dispositivos móveis

No macOS instalar JDK 21, Flutter fixado e Xcode, resolver plugins e rodar ./mvnw verify e flutter analyze/test/build macos --debug em frontend. Usar configuração pública por --dart-define equivalente ao Windows e variáveis de ambiente para JDBC/JWT, separando credenciais backend/cliente. scripts .ps1 são conveniências Windows; smoke Node pode usar FLUTTER_BIN em outro host.

Entitlements de rede cliente e Keychain foram incluídos no macOS; Keychain no iOS e internet/backup seguro no Android. Provisionamento e build nos hosts correspondentes precisam validação real. Android SDK desta máquina está sem cmdline-tools/licenças confirmadas; distribuição mobile pertence à fase 8. Nenhum modelo ou biblioteca nativa de imagem foi baixado.

## Teste nativo do cofre Windows

O plugin flutter_secure_storage_windows exige o componente Visual C++ ATL (Microsoft.VisualStudio.Component.VC.ATL), além do workload C++/Windows SDK/CMake. Após instalar os componentes e resolver dependências, execute em frontend:

```powershell
..\.tools\flutter\bin\flutter.bat test integration_test/native_storage_test.dart -d windows
```

Esse teste inicia o app real e escreve, lê e remove apenas uma sessão sintética no cofre do SO. Não usa os mocks de armazenamento dos testes de widget. Foi executado com sucesso em Windows nesta sessão; macOS ainda precisa de host correspondente.

## Limites e segurança

Limite simples de 240 chamadas /api por minuto por IP, mapa limitado e rejeição por Content-Length >16 KiB. Ingress de produção ainda deve impor limites de corpo/tempo e rate limiting distribuído; não confiar em X-Forwarded-For arbitrário. Tudo permanece bound a loopback por padrão; HTTPS de produção por proxy configurado com confiança explícita.

Logout global revoga refresh e remove sessão no dispositivo; JWT de acesso já emitido pode permanecer válido até expiração. Nenhuma exclusão de conta/operação sensível F9 foi adicionada. Ausência de configuração não ativa autenticação fictícia ou banco em memória.

Swagger pode ser habilitado por API_DOCS_ENABLED=true, mas continua protegido por Bearer; contrato autenticado em /v3/api-docs. Não expor documentação administrativa pública por conveniência.

