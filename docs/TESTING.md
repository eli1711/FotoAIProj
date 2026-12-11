# Estratégia de testes e aceitação

Status: estratégia geral das fases 0–9. A Fase 1 possui testes Java/ArchUnit/PostgreSQL, widgets Flutter e smoke local real de Auth/API; comandos e limites em [PHASE_1.md](PHASE_1.md). Testes de processamento de imagens e benchmarks continuam pendentes das fases correspondentes.

## Camadas

| Camada | Escopo / técnica | Evidência exigida |
|---|---|---|
| Unidade Java | domínio, limites, receitas, renomeação, orçamento, transições | JUnit 5/Mockito, resultados reais |
| Integração | JPA/PostgreSQL real, constraints, RLS e runtime limitado | Testcontainers; seeds A/B; sem confiar em testes só como admin |
| Auth/API | JWKS, rotação, exp/iss/aud, BOLA, DTOs, idempotência, SSE | chamadas válidas/adversariais; isolamento em cada recurso |
| Worker/filesystem | ACL, pareamento, traversal, symlink/junction, disco removido, colisão | Windows e macOS reais; Android/iOS em etapas móveis |
| Importação | corpus JPEG/PNG/TIFF e inválidos; hashes, EXIF, duplicatas | variantes habilitadas e rejeitadas identificadas |
| Motor | ordem, profundidade, ICC, orientação, máscaras, preview/final | golden images e tolerâncias justificadas por operador/codec |
| Presets | round-trip, schema, limites, composição, parcial XMP | parâmetros resolvidos e relatório |
| Batch | crash, kill, retries, cancelamento, leases, falha individual | checkpoints e arquivos reconciliados sem duplicação |
| Exportação | nomes, atomicidade, GPS/ICC/EXIF, tamanhos, marca-d'água | manifestos e hashes dos originais antes/depois |
| IA | paridade Java/referência, textura/pele/cabelo, seams, halos, inpainting | revisão visual + SSIM/PSNR apenas com referência adequada |
| Flutter | providers, widgets, rotas, acessibilidade, gestos, desktop/mobile | testes widget/integration e revisão de layouts |
| Desempenho | 10/100/500/1.000, CPU, RSS/nativa, IO e UX | relatório reproduzível em hardware identificado |
| Segurança final | dependências, SBOM/licenças, segredos, consentimento/egress, TLS | auditoria e falhas corrigidas ou bloqueios explícitos |

Mocks só isolam unidade ou provedores pagos no teste; não são implementação final e não provam inferência real. Teste de Supabase Auth real em ambiente isolado complementa mocks JWT. Não usar fotos reais de clientes como dataset sem autorização. Cada amostra terá origem, licença, hash e finalidade; conservar amostras licenciadas de ISO alto, flash, esportes, pele/cabelo, padrões de cor e bordas.

## Oito gates centrais do pedido

| Gate | Requisito / cenário | Como provar |
|---|---|---|
| Originais intactos | RF-EDIT-001 | hash antes/depois de importar, editar, falhar e exportar |
| Preset confirmado | RF-PRE-002 | prévia, rejeição e confirmação; receita correspondente |
| 500 fotos | RF-BAT-001/004 + RNF-001 | lote real com UI responsiva, memória medida e estados individuais |
| Exportação local | RF-EXP-001/002/006 | diretório escolhido, todos os êxitos, nomes e zero sobrescritas |
| Denoise | RF-IA-002 | intensidade, comparações 1:1 e decisão do fotógrafo |
| Remoção | RF-IA-005 | máscara/borda visível, confirmação, igualdade fora da região no estágio de composição |
| Isolamento | RF-AUTH-003 | A tenta GET/PATCH/DELETE/process/stream de B; nenhum acesso |
| Falha recuperável | RF-BAT-002/003 | foto falha, lote continua, retry e restart não duplicam saída |

## Rastreabilidade

Identificador do requisito + nome exato do cenário = caso de aceitação. Para cada mudança de implementação, anexar tabela com requisito, cenário, teste/arquivo, comando executado, ambiente, resultado e evidência/limitação. REQUIREMENTS contém índice por capacidade. Não marcar tarefa concluída só porque o arquivo existe ou um mock passou.

Métricas quantitativas não garantem qualidade: SSIM/PSNR apenas para pares adequados, análise visual por fotógrafo com pele, cores, contornos, textura e artefatos. Sem referência, registrar avaliação perceptual e critérios, sem SSIM enganoso entre cenas distintas.

## Gates por fase

1. Build Java/Flutter, Auth e isolamento.
2. Importação/biblioteca/catálogo e EXIF.
3. Não destrutividade, cor, controles e prévia.
4. Presets e compatibilidade.
5. MVP integral, exportação, 500 fotos e recuperação.
6. ONNX real, licença, consentimento e orçamento.
7. Máscaras/inpainting/assistente e confirmação.
8. Matriz câmeras/OS/GPU e instalação.
9. Regressão, auditoria, restore e benchmarks completos.

Ao fim de cada fase: executar verificações pertinentes, registrar problemas e tarefas, apresentar evidências e aguardar aprovação para a próxima. Nenhuma fase de implementação está concluída hoje.

