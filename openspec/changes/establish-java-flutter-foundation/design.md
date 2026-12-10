# Design

## Context

Fase 1 autorizada após baseline plan-photoai-studio; somente documentos existem. Docker daemon inicialmente parado, Flutter ausente do PATH. Sem código legado a preservar.

## Goals / Non-Goals

Criar reactor Maven backend/image-engine/local-worker e cliente Flutter. Nenhuma operação de imagem, projeto ou lote da fase 2+. Auth/perfil/settings seguem na mudança dependente secure-supabase-identity.

## Decisions

- Java 21, Spring Boot 3.5.x/BOM JUnit 5, springdoc compatível; versões exatas serão fixadas por resolução de artefatos e registradas no relatório.
- Backend por pacotes de módulo com domain/application/infrastructure; ArchUnit verifica ausência de framework no domínio e dependências cíclicas. Image-engine sem Spring; local-worker CLI de diagnóstico sem filesystem/API arbitrários.
- Flutter stable com versão registrada, hosts gerados pela ferramenta oficial, Riverpod/Dio/GoRouter e Material 3. Estado sem configuração é explícito, não mock de autenticação.
- Configuração de segredos apenas ambiente/cofre; .tools, builds e .env fora do Git. CI executa build Java, testes e Flutter analyze/test e builds desktop nos hosts adequados.

## Risks / Trade-offs

Downloads de SDK/nativos e Docker podem exigir instalação e recursos locais. macOS não validável em Windows; tarefas dependentes não serão marcadas completas sem evidência. Nenhum fallback para banco em memória em produção.

