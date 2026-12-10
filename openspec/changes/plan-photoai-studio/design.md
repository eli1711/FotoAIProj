# Design

## Context

Ver [proposal.md](proposal.md) para motivação. Repositório greenfield: somente configuração OpenSpec spec-driven e dois marcadores vazios, sem código, banco ou testes. Ambiente Windows 11 x64, Java 21.0.10, Maven 3.9.14, Node 24.18.0 e Docker CLI 29.1.3 observados; Flutter/Dart e Supabase CLI ausentes no PATH. OpenSpec 2.3.0 executado por npm, raiz local confirmada. Acesso a inventário físico e configuração Docker bloqueado; daemon, RAM e GPU não validados.

## Goals / Non-Goals

**Goals:** separar plano de controle remoto e dados locais; preservar arquivos; permitir receitas reprodutíveis e retomada; isolar proprietários em todos os limites; evoluir de CPU/MVP para IA opcional.
**Non-Goals:** implementar nesta mudança; treinar modelos; adotar microsserviços, APIs pagas, Python runtime ou suporte RAW genérico; prometer desempenho ou equivalência Lightroom sem evidência.

## Decisions

1. **Monólito modular Java 21, Maven, Spring Boot**: domínio/aplicação independentes de adaptadores. Controllers → casos de uso → portas; persistência e processamento implementam portas. Evita transações distribuídas e permite extrair execução futuramente. Alternativa microsserviços rejeitada por custo operacional. [Arquitetura](../../../docs/ARCHITECTURE.md), ADR-001.
2. **Flutter com Riverpod, Dio e GoRouter**: código de apresentação compartilhado com adaptadores nativos por plataforma. Desktop é primeiro executor integral; mobile tem editor/controle com desktop pareado ou remoto autorizado. Não executar JVM desktop em iOS. Linux permanece avaliação futura. ADR-002.
3. **Worker local Java reutiliza image-engine**: bootstrap pequeno com API autenticada, catálogo SQLite e Spring Batch com repositório JDBC local. Banco SQLite controla apenas catálogo/execução local; Supabase controla dados sincronizados. Portabilidade do repositório Batch será validada; se o dialect não atender, mecanismo Java equivalente com estados transacionais conforme permitido no pedido. Alternativa backend remoto acessando caminhos locais é tecnicamente inviável. ADR-003.
4. **Supabase Auth + PostgreSQL, acesso de domínio via backend**: JWT assimétrico/JWKS e proprietário derivado do subject; papel JDBC sem BYPASSRLS/DDL com filtros por usuário, relações compostas de propriedade e RLS adicional. Migrações únicas Supabase CLI; Hibernate validate, nunca auto-DDL. Schema de domínio privado sem grants de Data API por padrão. ADR-004.
5. **Receitas imutáveis e pipeline versionado**: originais somente leitura, fingerprint, snapshot de preset, modelos e motor. Mesmo grafo para preview e final, resolução e cache diferenciados. Float/16-bit conforme estágio, ICC explícito, sem JPEG temporário. ADR-005.
6. **Trabalho por item, fila limitada e outbox**: transação registra intenção e checkpoint; leases com fencing impedem confirmação de worker antigo. Cancelamento cooperativo. At-least-once com efeitos idempotentes, sem promessa de exactly-once. Local executa sem depender de nuvem após autorização inicial. ADR-006.
7. **IA por capacidades e consentimento**: provedores convencionais/ONNX/externos têm capacidades heterogêneas. Nenhum fallback remoto silencioso. Modelos só após licença de código/pesos, hashes e teste ONNX; sem novo serviço em outra linguagem. ADR-007.
8. **Exportação transacional no filesystem**: autorização por raiz, nomes reservados, temporários no mesmo volume, commit sem substituição, hash/verificação e manifesto reconciliável. Destinos externos/mobile usam adaptadores com garantias equivalentes ou limitação explícita. ADR-008.
9. **Entrega faseada**: esta mudança é baseline de planejamento, não autorização para aplicar fases 1–9 automaticamente. Na aprovação, criar mudança de implementação apenas do próximo incremento e incluir deltas pertinentes, sem arquivar especificações futuras como se fossem implementadas. [Roadmap](../../../docs/ROADMAP.md).

## Risks / Trade-offs

- [8 GB e memória fora da JVM] → um item em econômico, orçamento de buffers e tiles, RSS medido e backpressure.
- [SQLite e Spring Batch] → teste de restart, locks e schema do repositório antes de acoplar o worker; estado local não é fonte de autorização remota.
- [Codecs/ICC variáveis] → corpus JPEG/PNG/TIFF por variante; rejeição explícita antes de perda de qualidade.
- [ONNX exportável não implica execução equivalente] → validar operadores, pre/post-processamento, seams e saída Java por modelo.
- [Uploads e retenção externa] → consentimento por plano/provedor e remoção por política com evidência.
- [Offline e revogação] → perfil local protegido pelo SO; revogação remota bloqueia sincronização ao reconectar, não apaga dados já no dispositivo.
- [Mobile sem JVM] → recursos integrais via executor autorizado, transporte seguro separado; paridade mobile de processamento nativo offline exigirá outra decisão.
- [Supabase/JDBC] → autorização explícita e testes cruzados no papel real; nunca confiar em JWT implicitamente no JDBC.

## Migration Plan

Não há schema legado ou dados a migrar. Fase 1 criará ambientes isolados, migrações versionadas, seeds fictícios e contrato inicial. Deploy em produção somente após autorização; mudanças expand/contract com backup e restauração ensaiada. Não reverter migração por perda de dados: preferir correção progressiva. Aplicativo e worker terão compatibilidade de protocolo, healthcheck e instaladores versionados; downgrade não abrirá receitas de versão futura para escrita.

## Open Questions

Somente detalhes deferíveis: nome comercial definitivo, domínio de produção, conjunto de câmeras prioritárias, hardware/dataset de benchmark e teto financeiro operacional. As escolhas não autorizam gasto, upload ou novos runtimes. A aprovação do plano inclui revisar o recorte desktop do MVP e a estratégia mobile descrita.

## Planning checklist

- Diagnóstico e descoberta: concluídos dentro dos acessos disponíveis.
- Proposta e 14 capacidades: criadas.
- Design, diagramas, ER, ADRs e documentação: acompanhar arquivos em docs.
- Tarefas de implementação: pendentes; fase 1 depende de aprovação expressa.

