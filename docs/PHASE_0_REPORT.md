# Relatório executivo — Fase 0

Data: 10/12/2026. Mudança: plan-photoai-studio. Estado: planejamento concluído, revisão e autorização para a fase 1 pendentes. Nenhum código de produto, migração, modelo ou serviço externo foi implantado.

## Decisão recomendada

Plataforma viável por incrementos: Flutter como cliente, monólito modular Java 21/Spring Boot como plano de controle, Supabase Auth/PostgreSQL para identidade e metadados e motor/worker Java local para imagens. MVP desktop até fase 5, sem GPU ou IA paga obrigatórias, com exportação local como critério central.

A base Flutter contempla mobile, mas o motor Java desktop não roda como daemon iOS. Esta proposta usa desktop pareado ou remoto autorizado para processamento integral mobile. Execução nativa offline móvel completa requer outra decisão e escopo.

## Entregas solicitadas

| Item | Onde revisar |
|---|---|
| 1. Diagnóstico do ambiente | [ENVIRONMENT](ENVIRONMENT.md) |
| 2. Viabilidade técnica | [ENVIRONMENT](ENVIRONMENT.md), [riscos](ROADMAP.md) |
| 3. Arquitetura recomendada | [ARCHITECTURE](ARCHITECTURE.md), [design](../openspec/changes/plan-photoai-studio/design.md) |
| 4. Diagrama de componentes | [ARCHITECTURE](ARCHITECTURE.md) |
| 5. Diagrama de processamento | [IMAGE_PROCESSING](IMAGE_PROCESSING.md) |
| 6. Modelo entidade-relacionamento | [DATABASE](DATABASE.md) |
| 7. Requisitos funcionais | [índice](REQUIREMENTS.md), [14 specs completas](../openspec/changes/plan-photoai-studio/specs) |
| 8. Requisitos não funcionais | [platform-quality](../openspec/changes/plan-photoai-studio/specs/platform-quality/spec.md) |
| 9. Estrutura de diretórios | [ARCHITECTURE](ARCHITECTURE.md) |
| 10. Processamento local | [LOCAL_WORKER](LOCAL_WORKER.md), [BATCH_PROCESSING](BATCH_PROCESSING.md) |
| 11. Remoto opcional | [REMOTE_PROCESSING](REMOTE_PROCESSING.md) |
| 12. Comparação de modelos IA | [AI_MODELS](AI_MODELS.md) |
| 13. Recursos computacionais | [PERFORMANCE](PERFORMANCE.md) |
| 14. Custos operacionais | [PERFORMANCE](PERFORMANCE.md), estimativas identificadas |
| 15. Riscos técnicos | [ROADMAP](ROADMAP.md), design e ADRs |
| 16. Roadmap | [ROADMAP](ROADMAP.md) |
| 17. Mudanças OpenSpec | [proposta](../openspec/changes/plan-photoai-studio/proposal.md), roadmap por incremento |
| 18. Critérios de aceitação | 80 cenários nas specs, [oito gates centrais](TESTING.md) |
| 19. Estratégia de testes | [TESTING](TESTING.md) |
| 20. Definição do MVP | [ROADMAP](ROADMAP.md) |

Complementos: [protótipo conceitual desktop/mobile e jornadas](USER_GUIDE.md), [contrato REST](API.md), [segurança](SECURITY.md), [instalação Windows/macOS planejada](DEPLOYMENT.md), [presets](PRESETS.md) e [oito ADRs](adr/README.md).

## Inventário criado

- Uma mudança OpenSpec: proposal.md, design.md, tasks.md e 14 arquivos specs/*/spec.md, além do manifesto gerado pela CLI.
- README e todos os 15 guias docs obrigatórios do pedido.
- Diagnóstico, estratégia remota, este relatório, índice ADR e oito registros de decisões propostos.
- Nenhuma especificação principal foi consolidada/arquivada como recurso implementado; deltas futuros permanecem propostas.

## Verificações executadas

- OpenSpec 2.3.0: --help, list --json, list --specs --json, instructions create/proposal/specs/design/tasks e status consultados.
- Raiz local existente confirmada; init não foi necessário.
- openspec validate plan-photoai-studio --strict: **aprovado**, exit code 0.
- 14 capacidades, 75 requisitos, 80 cenários, zero IDs duplicados.
- 69 tarefas de implementação pendentes e zero marcadas como concluídas.
- Links locais Markdown verificados, sem destinos inexistentes.
- Status OpenSpec: quatro artefatos de planejamento concluídos; isso não significa implementação funcional concluída.

## Dependências e decisões ainda condicionadas

Java 21 e Maven presentes; instalar/configurar Flutter/Dart, toolchains desktop/mobile e Supabase CLI na fase 1. Docker CLI existe, daemon não foi validado. Spring Boot/BOM, springdoc, bibliotecas de imagem, SQLite e plugins devem ter versões/licenças fixadas e compatibilidade testada. Nenhum modelo foi aprovado comercialmente só por esta avaliação documental.

Fontes oficiais estão nos guias: Supabase docs/changelog, Spring, Flutter, ONNX e repositórios dos modelos. Custos e recursos são estimativas; nenhum benchmark ou teste JUnit/Flutter foi executado. RAM/CPU/GPU físicas não foram verificadas porque as consultas CIM foram negadas. Prototipação nesta fase é conceitual, não aplicativo interativo.

## Aprovação necessária

Revisar arquitetura, recorte desktop do MVP, estratégia mobile e roadmap; depois autorizar expressamente o início da **Fase 1**. Retenção e metas operacionais são propostas a confirmar antes da produção/validação correspondente. Nome definitivo, câmeras prioritárias, dataset/hardware e orçamento serão definidos antes dos respectivos gates.

Aprovação da fase 1 não autoriza fases seguintes, upload de fotos a terceiros, download de pesos grandes, gasto com APIs, migração destrutiva, serviço em outra linguagem ou alteração de produção.

