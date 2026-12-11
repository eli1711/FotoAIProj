# Roadmap, MVP e mudanças propostas

Fase 0 concluída e Fase 1 autorizada expressamente em 10/12/2026. As duas mudanças de fundação/identidade estão implementadas em validação; a Fase 2 continua sem autorização. “Dependência” abaixo é técnica; concluir uma fase não autoriza a próxima.

## Mudanças incrementais candidatas

| Fase | Mudança proposta | Depende de | Entrega e aceitação principal |
|---|---|---|---|
| 0 | plan-photoai-studio (atual) | — | diagnóstico, specs, design, diagramas, ER, riscos, ADRs, protótipo conceitual e plano validados |
| 1a | establish-java-flutter-foundation | aprovação F0 | monorepo modular, builds Java 21/Flutter, CI e documentação de execução reais |
| 1b | secure-supabase-identity | 1a | migrações únicas, Auth/JWKS, perfis, papel JDBC mínimo, testes A/B |
| 2a | manage-photographer-projects | F1 aprovada | CRUD/arquivo/duplicação, dashboard próprio e configurações |
| 2b | import-local-photo-catalog | 2a | roots/catalog local, JPEG/PNG/TIFF, EXIF, hash e thumbnails assíncronos |
| 2c | browse-organize-photo-library | 2b | grade paginada, seleção global, estrelas/tags/filtros e disco desconectado |
| 3a | establish-versioned-image-pipeline | F2 aprovada | ICC/precisão/receitas, hash original e golden images |
| 3b | edit-compare-photo-adjustments | 3a | luz/cor/detalhes básicos, crop/rotação, histórico e comparação |
| 4 | manage-versioned-presets | F3 aprovada | JSON, composição/intensidade, catálogo próprio e confirmação |
| 5a | execute-recoverable-local-batches | F4 aprovada | worker autenticado completo, checkpoints, cancel/retry/restart e progresso |
| 5b | export-local-project-deliveries | 5a | pasta, nomes, marca, perfis, manifestos, sem sobrescrita |
| 5c | validate-desktop-mvp | 5b | fluxo integral Windows/macOS e 500 fotos em 8 GB com evidência |
| 6a | govern-ai-providers-and-consent | F5 aprovada | capacidades, orçamento, egress consentido e manifestos/licenças |
| 6b | enhance-photos-with-local-onnx | 6a | análise, denoise aprovado, iluminação, WB e presets adaptativos |
| 7a | refine-masks-and-generative-edits | F6 aprovada | máscaras, inpainting, nitidez inteligente e 2x/4x com aprovação |
| 7b | interpret-safe-editing-commands | 7a | LLM → plano permitido e validado, sem shell e com confirmação |
| 8a | support-validated-raw-and-optics | F7 aprovada | câmeras/variantes testadas, perfis ópticos, controles avançados e interoperabilidade |
| 8b | optimize-and-assist-photo-selection | 8a | GPU validada, sequências/similares/olhos fechados sem exclusão automática |
| 8c | package-desktop-and-mobile-clients | 8b | assinatura, instaladores, permissões mobile, pareamento protegido e remoto opt-in |
| 9 | audit-and-release-photoai-studio | F8 aprovada | regressão, auditoria, restore, benchmarks completos e aceite final |

As linhas são propostas revisáveis, não mudanças executadas nem arquivos de implementação gerados. Antes de cada incremento, criar proposal/design/specs/tasks próprios pelo OpenSpec, derivando desta baseline apenas o comportamento do incremento. Não arquivar todos os requisitos futuros como se entregues.

O worker tem fundações locais já na fase 2 para importação segura; na fase 5 recebe execução de lotes/exportação completos. Isso resolve a dependência prática de ler arquivos antes do marco “worker local” do roadmap original, preservando o objetivo das fases.

## MVP ao fim da fase 5

Desktop Windows/macOS com login e isolamento, projetos/dashboard, importação assíncrona JPEG/PNG/TIFF, EXIF/deduplicação/miniaturas, biblioteca paginada, edição convencional não destrutiva, controles básicos de luz/cor/nitidez/ruído, crop/rotação, histórico e comparação; presets JSON e autorais; worker pareado, lote recuperável, pasta de saída, nomes seguros, JPEG/PNG/TIFF, perfis, EXIF/GPS, marca-d'água e relatório.

MVP deve passar o fluxo importar → editar → preset → lote de 500 → exportar → retomar falha, com hashes originais iguais e consumo medido no alvo de 8 GB. Sem GPU ou API paga obrigatória. IA ONNX não é pré-requisito do MVP e não será simulada. WEBP, RAW, máscaras avançadas, inpainting, super-resolução, LLM e distribuição mobile ficam nas fases posteriores descritas. A base Flutter já considera layouts mobile desde fase 1; validação final mobile depende da fase 8.

## Riscos e gatilhos

| Risco | Impacto | Mitigação / gate |
|---|---|---|
| Memória nativa / 24 MP | crash e OOM | medir RSS e limitar buffers/threads, testar 500 em 8 GB |
| Cor/ICC/16-bit | entrega visual inconsistente | corpus/golden, perfis explícitos, revisar 1:1 |
| CPU sem GPU | latência em IA | medir antes de selecionar modelo; não prometer tempo |
| ONNX incompatível | operação inviável em Java | prova por modelo; pedir aprovação se outro runtime for necessário |
| Licenças de pesos/dados | uso comercial bloqueado | manifesto e revisão antes de distribuição |
| RAW por câmera | falsa compatibilidade | matriz de câmeras reais, sem suporte por extensão |
| Filesystem/TOCTOU | acesso indevido ou perda de arquivo | handles, roots, validação real e escrita exclusiva |
| Sincronização offline | conflito/perda de versão | revisão, outbox e versões irmãs |
| JDBC ignorando RLS | vazamento entre usuários | filtros, papel mínimo, constraints e teste real A/B |
| Mobile sem JVM | expectativa de paridade | executor explícito desktop/remoto, sem upload implícito |
| Serviços externos | custo/privacidade | consentimento, orçamento e retenção por provedor |
| Distribuição nativa | pacotes falham por ABI/assinatura | CI por OS/arch e empacotamento validado |
| Spring/Flutter evolução | dependências incompatíveis | versões fixas, matriz e suporte revisto na fase 1 |

## Pontos para aprovação do plano

- Arquitetura proposta e MVP prioritariamente desktop até a fase 5.
- Mobile com execução integral por desktop pareado ou remoto autorizado; processamento nativo offline mobile exige mudança adicional.
- Baseline Java 21/Spring Boot compatível com JUnit 5, Flutter e Supabase, com patch/suporte/licenças revalidados na fase 1.
- Retenção proposta e critérios de recursos/UX a confirmar antes de produção/benchmarks.
- Autorização expressa para iniciar somente a fase 1 após revisão.

Não é necessário aprovar agora provedor pago, upload, produção, modelo grande ou serviço não Java: nenhum foi selecionado para execução. Nome definitivo, hardware/corpus de benchmark e teto operacional serão preenchidos antes das respectivas validações. Estimativas de prazo/calendário requerem equipe e disponibilidade; não há prazo fictício nesta proposta.

