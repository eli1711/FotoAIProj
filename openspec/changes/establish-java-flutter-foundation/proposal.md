# Proposal

## Why

A Fase 1 foi autorizada pelo usuário em 10/12/2026. O planejamento ainda não possui projetos executáveis, configuração segura ou verificações automatizadas.

## What Changes

- Criar reactor Maven Java 21 com backend Spring Boot, biblioteca image-engine e bootstrap local-worker, sem implementar processamento fotográfico.
- Criar aplicativo Flutter Material 3 com Riverpod, Dio e GoRouter e hosts Windows/macOS/Android/iOS.
- Fixar dependências, prover configuração por ambiente, exemplos fictícios e CI/testes de fundação.
- Acompanhar a integração de identidade na mudança dependente secure-supabase-identity; nenhuma fase 2 autorizada.

## Capabilities

### New Capabilities

- `platform-quality`: comportamento observável de inicialização, configuração e cliente da Fase 1, derivado da baseline plan-photoai-studio.

### Modified Capabilities

Nenhuma spec principal consolidada existe. Esta mudança entrega somente o recorte de fundação; a baseline futura permanece proposta.

## Impact

Novos arquivos Maven, Flutter, CI, scripts e documentação. Sem upload de fotos, modelos ou alterações de produção. Builds nativos devem ser comprovados em seu sistema operacional; ausência de host não equivale a teste aprovado.
