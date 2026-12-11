# Requisitos e rastreabilidade

A fonte normativa completa são os 14 arquivos de deltas em [plan-photoai-studio/specs](../openspec/changes/plan-photoai-studio/specs). Cada requisito possui descrição SHALL/MUST e cenário GIVEN/WHEN/THEN verificável. Esta tabela é índice, não substitui os cenários.

| Capacidade | IDs | Fases | Testes principais |
|---|---|---|---|
| [Identidade](../openspec/changes/plan-photoai-studio/specs/identity-access/spec.md) | RF-AUTH-001..005 | 1,9 | conta, JWT, autorização A/B, perfil e exclusão |
| [Projetos](../openspec/changes/plan-photoai-studio/specs/project-workspace/spec.md) | RF-PROJ-001..004 | 1–6 | projetos, dashboard, avisos e configuração |
| [Importação](../openspec/changes/plan-photoai-studio/specs/photo-ingestion/spec.md) | RF-IMP-001..005 | 2,8 | origens, codecs, corrupção, hash e EXIF |
| [Biblioteca](../openspec/changes/plan-photoai-studio/specs/photo-library/spec.md) | RF-LIB-001..003 | 2 | paginação, filtros e relocalização |
| [Edição](../openspec/changes/plan-photoai-studio/specs/non-destructive-editing/spec.md) | RF-EDIT-001..008 | 3,7,8 | hashes, luz/cor, detalhes, geometria, máscaras, histórico, pipeline |
| [Presets](../openspec/changes/plan-photoai-studio/specs/preset-management/spec.md) | RF-PRE-001..005 | 4,6,8 | schema, composição, importação, adaptativos |
| [Lotes](../openspec/changes/plan-photoai-studio/specs/batch-processing/spec.md) | RF-BAT-001..005 | 5,6 | snapshot, estados, recuperação, recursos, progresso |
| [Arquivos locais](../openspec/changes/plan-photoai-studio/specs/local-file-access/spec.md) | RF-LOC-001..006 | 2,5,8,9 | permissões, pareamento, offline, sync e mobile |
| [Exportação](../openspec/changes/plan-photoai-studio/specs/photo-export/spec.md) | RF-EXP-001..007 | 5,8 | diretórios, nomes, formatos, marca, disco cheio e download |
| [Melhoria IA](../openspec/changes/plan-photoai-studio/specs/ai-enhancement/spec.md) | RF-IA-001..004,008,010 | 6–8 | sugestões, textura, iluminação, WB, nitidez e seleção |
| [Generativo](../openspec/changes/plan-photoai-studio/specs/generative-editing/spec.md) | RF-IA-005..007,009; RF-GEN-001 | 7 | máscara, remoção, SR, comandos e confirmação |
| [Provedores IA](../openspec/changes/plan-photoai-studio/specs/ai-provider-governance/spec.md) | RF-AIP-001..005 | 6–8 | capacidades, egress, orçamento, licenças, rastreio |
| [Qualidade](../openspec/changes/plan-photoai-studio/specs/platform-quality/spec.md) | RNF-001..006 | 1–9 | recursos, segurança, visual, UX, API, testes |
| [Entrega](../openspec/changes/plan-photoai-studio/specs/delivery-governance/spec.md) | GOV-001..005 | 0–9 | especificação, gates, tarefas, documentação e dependências |

## Restrições transversais

- Originais imutáveis; nenhum delete automático.
- Armazenamento de fotos na nuvem e APIs pagas opcionais.
- Nenhum upload de imagens/miniaturas/recortes sem consentimento.
- Java como motor/orquestrador; serviço em outra linguagem só por autorização.
- Desktop e mobile têm layouts e acesso ao filesystem próprios.
- RLS não substitui autorização do backend/JDBC.
- Métodos de migração não disputam as mesmas tabelas.
- Sem credenciais, tokens em logs, mocks definitivos ou métricas inventadas.
- Sem alteração de face não solicitada ou promessa de recuperar detalhe não capturado.
- Sem implementação antes de especificação e aprovação da respectiva fase.

## Mapeamento do pedido original

Seções 1–4 e 23: proposta, ARCHITECTURE, ADRs e ROADMAP. Seções 5–8: RF-PROJ/IMP/LIB/EDIT. Seções 9–10 e 24: RF-IA/GEN/AIP e AI_MODELS/PERFORMANCE. Seções 11–14: RF-PRE/BAT/EXP/LOC. Seções 15–16: DATABASE, SECURITY e RF-AUTH/RNF. Seções 17–19: USER_GUIDE, IMAGE_PROCESSING e RNF. Seções 20–22: API, TESTING e cenários dos deltas. Seções 25–27: documentos, GOV e checklist do planejamento.

Requisitos com listas de controles relacionados agrupam comportamento do mesmo painel, com limites e fases declarados; a implementação deverá testar cada controle habilitado. Nenhum recurso de fase posterior é considerado pronto pelo fato de estar especificado.

## Estado de validação

Planejamento estrutural será verificado pela CLI OpenSpec e por consistência de links/IDs/capacidades. Os requisitos da Fase 1 possuem implementação e evidências em PHASE_1_REPORT.md; build macOS permanece pendente. Requisitos de fases posteriores continuam propostos, sem validação funcional.

