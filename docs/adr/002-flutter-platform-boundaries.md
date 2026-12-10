# ADR-002 — Flutter com adaptadores de plataforma

Status: Proposto. Data: 10/12/2026.

## Contexto

UI deve atender Windows/macOS/Android/iOS; filesystem e runtimes diferem.

## Decisão

Flutter/Material 3, Riverpod/Dio/GoRouter e layouts desktop/mobile específicos. MVP desktop; processamento mobile integral por executor pareado ou remoto autorizado.

## Alternativas consideradas

JVM desktop no iOS não é opção; motor nativo móvel completo duplicaria esforço e exigiria nova decisão; aplicativos UI separados perderiam reutilização.

## Consequências e validação

Compartilha apresentação sem prometer paridade automática de motor offline mobile. Plugins, assinaturas e permissões testados por plataforma.

Revisar com os requisitos relacionados em ../../openspec/changes/plan-photoai-studio/specs e gates em ../TESTING.md. Aceitação deste ADR depende da revisão do plano; mudanças posteriores exigem novo registro ou substituição explícita.

