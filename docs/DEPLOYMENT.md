# Instalação, execução e distribuição — plano

**Atualização Fase 1:** backend, Flutter, migração e bootstrap do worker foram criados. O procedimento executável atual está em [PHASE_1.md](PHASE_1.md). As seções abaixo preservam o plano de implantação/distribuição e devem ser lidas conforme os marcos futuros indicados; produção e instaladores ainda não foram autorizados.

## Pré-requisitos

| Ambiente | Requisitos futuros |
|---|---|
| Windows dev | Git, JDK 21 de distribuição aprovada, Maven Wrapper, Flutter stable + Dart embutido, Visual Studio com workload C++ desktop, Android SDK para Android |
| macOS dev | Git, JDK 21, Maven Wrapper, Flutter stable, Xcode/CLI tools, SDKs e ferramentas de dependência exigidos pelos plugins selecionados |
| Supabase local | Docker funcional e Supabase CLI fixada; recursos maiores que o alvo do app de 8 GB podem ser necessários |
| Desktop usuário | instalador Flutter com runtime Java do worker e nativos por OS/arquitetura; sem exigir Maven ou Docker |
| Android/iOS | builds assinados, permissões nativas e executor desktop/remoto para motor integral nesta proposta |

Linux será avaliado após Windows/macOS; não prometer pacote apenas porque Flutter o suporta. macOS/iOS precisam máquina Apple/CI correspondente; esta máquina Windows não pode comprovar esses builds.

## Procedimento a materializar na fase 1

1. Fixar versões estáveis e compatíveis, licenças, Maven Wrapper e pubspec.lock, com matriz CI.
2. Criar .env.example só com valores fictícios: APP_NAME=PhotoAI Studio, SUPABASE_URL=https://example.invalid, SUPABASE_PUBLISHABLE_KEY=example-publishable, JWT_ISSUER_URI=https://example.invalid/auth/v1, DATABASE_URL=jdbc:postgresql://localhost:5432/example, DATABASE_USER=example_runtime, DATABASE_PASSWORD=example-only. Worker secrets são gerados por execução, não constantes de exemplo reutilizáveis.
3. Criar projeto Supabase local isolado: consultar supabase --version e --help da CLI instalada, configurar auth callbacks/PKCE, gerar migrações oficiais, seeds fictícios, RLS e grants. Nunca linkar produção ou rodar reset remoto como atalho.
4. Configurar backend com JDBC runtime limitado, JWKS/issuer/audience, schema validate e logs seguros.
5. Criar backend e engine Maven, frontend Flutter e launcher worker; então documentar e testar comandos reais de dev, testes e empacotamento.
6. No Flutter configurar URL/publishable key pública e redirect seguro; segredos de backend nunca por dart-define.
7. Validar Docker/Testcontainers, Auth e isolamento A/B; registrar portas e healthchecks sem credenciais.

Comandos de diagnóstico disponíveis conforme ferramenta instalada: java -version, mvn -version, docker --version, flutter doctor -v, flutter --version, dart --version, supabase --version. Flutter/Supabase CLI não estavam no PATH nesta sessão. mvn verify/flutter test só serão instruções executáveis após criar os projetos.

## Operação e implantação futura

Backend conteinerizado com TLS por proxy confiável, health/readiness, pool JDBC limitado, métricas sem fotos e shutdown cooperativo. Segredos em secret manager/ambiente protegido. Banco com migração única e backup/restore validado. Ambientes dev/staging/prod separados e deploy de produção sujeito a aprovação.

Worker distribuído com jlink/jpackage ou solução equivalente validada para nativos; evitar GraalVM inicialmente pelo custo de compatibilidade JNI. Windows instalador assinado e macOS app notarizado; artefatos por x64/ARM64 conforme biblioteca suportar. Flutter mobile assinado por contas autorizadas. Check de atualização não executa payload não assinado.

Modelos opcionais têm manifesto, licença/hash, espaço e RAM informados; instalação manual consentida e verificação de integridade. Não baixar todos os pesos no primeiro boot.

## Recuperação e problemas comuns

- Worker indisponível: verificar versão/pareamento/porta local; não desativar autenticação.
- Arquivo desapareceu: relocalizar e conferir hash/volume; não processar caminho substituído silenciosamente.
- Falta de RAM: reduzir concorrência e usar tiles equivalentes; preservar qualidade ou recusar tarefa.
- Supabase 401: issuer/audience/exp/JWKS e relógio; nunca aceitar token sem validação.
- Lista vazia/RLS: testar papel runtime e contexto transacional, owner_id e grants; não usar service_role para “corrigir”.
- Docker indisponível: validar daemon antes de Testcontainers; nenhum teste de integração pode ser declarado aprovado sem executá-lo.
- Build macOS/iOS no Windows: usar host macOS/CI autorizado.
- Rollback: versão anterior compatível, não abrir schema/receita futura para escrita; preferir migração corretiva e restauração testada em ambiente isolado.

