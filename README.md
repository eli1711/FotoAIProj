# PhotoAI Studio

Plataforma planejada de edição fotográfica não destrutiva, processamento em lotes e exportação local, com IA opcional e controle do fotógrafo. Nome provisório configurável.

**Estado atual: Fase 0 — planejamento. Não há backend, aplicativo, worker, migrações ou modelos executáveis. Fase 1 depende de autorização expressa.**

## Revisão do planejamento

- [Relatório executivo da Fase 0 — os 20 itens solicitados](docs/PHASE_0_REPORT.md)
- [Proposta OpenSpec](openspec/changes/plan-photoai-studio/proposal.md)
- [Design e decisões](openspec/changes/plan-photoai-studio/design.md)
- [Especificações funcionais e de qualidade](openspec/changes/plan-photoai-studio/specs)
- [Tarefas pendentes](openspec/changes/plan-photoai-studio/tasks.md)
- [Diagnóstico e viabilidade](docs/ENVIRONMENT.md)
- [Arquitetura e componentes](docs/ARCHITECTURE.md)
- [Requisitos e rastreabilidade](docs/REQUIREMENTS.md)
- [Roadmap, MVP e aprovações](docs/ROADMAP.md)

## Guias técnicos planejados

[Banco e ER](docs/DATABASE.md) · [API](docs/API.md) · [Pipeline](docs/IMAGE_PROCESSING.md) · [IA](docs/AI_MODELS.md) · [Presets](docs/PRESETS.md) · [Lotes](docs/BATCH_PROCESSING.md) · [Worker](docs/LOCAL_WORKER.md) · [Segurança](docs/SECURITY.md) · [Instalação e distribuição](docs/DEPLOYMENT.md) · [Testes](docs/TESTING.md) · [Recursos e custos](docs/PERFORMANCE.md) · [Fluxos e protótipo de UX](docs/USER_GUIDE.md) · [ADRs](docs/adr/README.md).

## Consultar OpenSpec

CLI verificada: 2.3.0, schema spec-driven. Quando não houver comando global, a forma utilizada foi:

```powershell
npm.cmd exec --yes --package=@fission-ai/openspec@2.3.0 -- openspec status --change plan-photoai-studio
npm.cmd exec --yes --package=@fission-ai/openspec@2.3.0 -- openspec validate plan-photoai-studio --strict
```

O primeiro uso pode baixar a CLI. Esses comandos validam o planejamento; não testam o produto. Não há comando de aplicação/build do sistema disponível nesta fase. As especificações futuras permanecem propostas e não foram arquivadas como funcionalidades entregues.

