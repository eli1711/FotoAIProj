# Proposal

## Why

Fotógrafos precisam tratar grandes lotes com consistência, preservar originais e entregar arquivos na própria máquina sem depender de uploads ou APIs pagas. PhotoAI Studio propõe um fluxo profissional não destrutivo, com controle humano sobre IA, custo e privacidade.

## What Changes

- Estabelecer a especificação completa do produto, arquitetura, modelo de dados, contratos, testes, riscos e roadmap das fases 0–9.
- Planejar monólito modular Java 21/Spring Boot, Flutter multiplataforma, Supabase Auth/PostgreSQL e worker Java local.
- Priorizar importação JPEG/PNG/TIFF, edição convencional, presets, lotes recuperáveis e exportação local como MVP até a fase 5.
- Especificar IA local, integrações externas opcionais, recursos generativos e RAW progressivos, sujeitos a avaliação de qualidade, licença e compatibilidade.
- Documentar mudanças incrementais com gates de aprovação entre fases. Esta mudança entrega somente planejamento: nenhuma implementação, migração ou serviço externo será executado.

## Capabilities

### New Capabilities

- `identity-access`: autenticação, perfil, isolamento e autorização.
- `project-workspace`: projetos, dashboard, histórico e notificações.
- `photo-ingestion`: importação, integridade, duplicatas e metadados.
- `photo-library`: navegação, busca, seleção e organização visual.
- `non-destructive-editing`: operações manuais, versões e pipeline de imagem.
- `preset-management`: presets próprios, interoperabilidade e adaptação.
- `batch-processing`: filas, estados, progresso e recuperação.
- `local-file-access`: permissões, worker, catálogos locais e sincronização.
- `photo-export`: arquivos, nomes, formatos, perfis e marca-d'água.
- `ai-enhancement`: análise, ruído, iluminação, balanço e nitidez.
- `generative-editing`: máscaras, remoção, super-resolução e assistente.
- `ai-provider-governance`: capacidades, consentimento, licenças e custos.
- `platform-quality`: desempenho, segurança, UX, API e testes.
- `delivery-governance`: fases, rastreabilidade, documentação e aprovação.

### Modified Capabilities

Nenhuma. Inventário confirmado vazio em 10/12/2026.

## Impact

Atualmente só existem `openspec/config.yaml` e marcadores vazios de specs/archive; não há código ou contratos anteriores. A presente entrega adiciona artefatos OpenSpec e documentação de planejamento. A futura implementação criará backend, frontend, image-engine, local-worker, migrações Supabase e testes. Não há alteração de produção, instalação de modelos, credenciais ou alegação de benchmark realizado. Nome comercial configurável; dependências pagas e serviço complementar em outra linguagem exigem decisão explícita antes de adoção.
