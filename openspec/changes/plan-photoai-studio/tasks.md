# Tasks

Baseline de implementação: a Fase 1 foi autorizada expressamente em 10/12/2026 e é executada nas mudanças establish-java-flutter-foundation e secure-supabase-identity. Marcar somente os itens com evidência registrada; fases 2–9 permanecem sem autorização. Antes de cada fase, obter aprovação e criar os incrementos indicados em docs/ROADMAP.md. Não aplicar esta lista inteira em uma única execução.

## 1. Fase 1 — fundação e identidade

- [x] 1.1 Criar mudança establish-java-flutter-foundation após aprovação F0; verificar proposal/design/specs/tasks e aceite do escopo.
- [x] 1.2 Fixar JDK 21, Spring Boot com suporte vigente/JUnit 5, Maven Wrapper e dependências; verificar build mínimo, árvore de dependências e licenças registradas.
- [x] 1.3 Criar módulos backend/image-engine/local-worker e fronteiras de camadas; verificar compilação e testes de arquitetura sem ciclos.
- [ ] 1.4 Criar base Flutter/Material 3 com Riverpod, Dio e GoRouter; verificar análise estática, teste de navegação e builds iniciais Windows/macOS em hosts próprios.
- [x] 1.5 Criar .gitignore, .env.example fictício e configuração por ambiente; verificar ausência de segredos e guia DEPLOYMENT reproduzível.
- [x] 1.6 Criar mudança secure-supabase-identity e migrações/seed locais via CLI única; verificar replay limpo em banco isolado e Hibernate validate, sem auto-DDL.
- [x] 1.7 Integrar fluxos Auth, armazenamento seguro e perfil RF-AUTH-001/004; verificar cadastro/login/refresh/logout/recuperação e documentar callbacks.
- [x] 1.8 Integrar JWT/JWKS e papel JDBC restrito RF-AUTH-002/003; verificar exp/iss/aud/assinatura, contexto transacional sem vazamento no pool e acessos A/B.
- [x] 1.9 Documentar API inicial, CI, testes e limitações F1; verificar comandos registrados e apresentar evidências para aprovação F2.

## 2. Fase 2 — projetos e catálogo

- [ ] 2.1 Implementar projetos/categorias/arquivo/duplicação/exclusão lógica RF-PROJ-001; verificar API/UI, concorrência de revisão e originais preservados, atualizando guias.
- [ ] 2.2 Implementar dashboard, atividades, avisos e preferências RF-PROJ-002..004; verificar dados próprios, métricas sem amostra e configurações por dispositivo.
- [ ] 2.3 Implementar catálogo SQLite, asset IDs, roots e permissões RF-LOC-001/003; verificar traversal/junction/links, troca de conta e relocalização por hash.
- [ ] 2.4 Implementar importação assíncrona, seleção nativa e drag/drop RF-IMP-001; verificar pasta grande, cancelamento, volumes removíveis e UI utilizável.
- [ ] 2.5 Integrar codecs JPEG/PNG/TIFF, limites e integridade RF-IMP-002/003; verificar corpus 8/16-bit, variantes aceitas/rejeitadas e arquivos corrompidos, documentando matriz.
- [ ] 2.6 Implementar hashes/deduplicação, EXIF e miniaturas RF-IMP-004/005; verificar import repetido, EXIF ausente e orientação sem alterar fonte.
- [ ] 2.7 Implementar biblioteca RF-LIB-001..003 com paginação, seleção de projeto, filtros/etiquetas e cache; verificar mil registros sem abrir todos os originais e disco desconectado.
- [ ] 2.8 Atualizar API/DATABASE/USER_GUIDE e evidências F2; verificar cenários vinculados e apresentar gate para aprovação F3.

## 3. Fase 3 — motor e editor convencional

- [ ] 3.1 Implementar recipe schema/versionamento e identidade RF-EDIT-001; verificar hash original invariável, versões imutáveis e rejeição de versões futuras.
- [ ] 3.2 Implementar decodificação/orientação/ICC/precisão RF-EDIT-008; verificar golden images por formato, perfil e profundidade, documentando decisões de cor.
- [ ] 3.3 Implementar exposição/brilho/contraste/realces/sombras/brancos/pretos RF-EDIT-002; verificar limites, valores neutros e pixels sem detalhe, com comparação visual.
- [ ] 3.4 Implementar temperatura/matiz/WB/saturação/BW RF-EDIT-003; verificar equivalência slider/campo, domínio de cor e prévia versionada.
- [ ] 3.5 Implementar nitidez e redução convencional luminância/cromática RF-EDIT-004; verificar reversibilidade, intensidade e artefatos em corpus licenciado.
- [ ] 3.6 Implementar crop/rotação/flip/endireitamento RF-EDIT-005; verificar coordenadas, orientação e exportação coerentes.
- [ ] 3.7 Implementar histórico, undo/redo, reset/cópia/cola, histograma, clipping, comparações e atalhos RF-EDIT-007; verificar versões e teste UI/teclado.
- [ ] 3.8 Implementar preview/cache do mesmo grafo RF-EDIT-008; verificar descarte de resposta obsoleta, recorte 1:1 e alvos UX medidos.
- [ ] 3.9 Atualizar IMAGE_PROCESSING/API/USER_GUIDE e evidências F3; verificar todos os controles habilitados e apresentar gate para aprovação F4.

## 4. Fase 4 — presets

- [ ] 4.1 Implementar CRUD/categorias/favoritos JSON RF-PRE-001; verificar round-trip, schema, limites, versão futura e autorização A/B.
- [ ] 4.2 Implementar intensidade/composição/prévia/confirmação RF-PRE-002; verificar ordem, operações discretas, rejeição e snapshots por foto.
- [ ] 4.3 Criar presets autorais convencionais RF-PRE-004; verificar licença/amostras e não habilitar preset IA sem executor.
- [ ] 4.4 Atualizar PRESETS/API e evidências F4; verificar cenários automatizados/visuais e apresentar gate para aprovação F5.

## 5. Fase 5 — execução local e MVP

- [ ] 5.1 Implementar bootstrap/pareamento/rotação e API local RF-LOC-002; verificar cliente indevido, Host/Origin, expiração e logout; documentar protocolo.
- [ ] 5.2 Provar portabilidade Spring Batch/JDBC SQLite ou mecanismo Java equivalente persistente; verificar concorrência, kill/restart e transações antes de integrar a fila.
- [ ] 5.3 Implementar jobs/snapshot/estados RF-BAT-001/002; verificar receita congelada, escopo completo e falha isolada em lote.
- [ ] 5.4 Implementar leases/fencing/idempotência/retry e pausa/cancelamento RF-BAT-003; verificar concorrência, execução antiga e interrupção em operador nativo.
- [ ] 5.5 Implementar orçamento de buffers, threads/concorrência, filas e liberação nativa RF-BAT-004; verificar RSS em stress e falhas sem leaks.
- [ ] 5.6 Implementar progresso SSE/poll RF-BAT-005; verificar reconexão, cursor, contagens e autorização de streams.
- [ ] 5.7 Implementar offline/outbox e conflitos RF-LOC-004/006; verificar duas edições offline, sessão expirada e reconexão sem perda de versões.
- [ ] 5.8 Implementar destinos/estrutura/relatório RF-EXP-001 e naming RF-EXP-002; verificar sanitização, colisão concorrente, original como destino e sequência estável.
- [ ] 5.9 Implementar JPEG/PNG/TIFF, qualidade/dimensões/ICC/EXIF/GPS/tamanho RF-EXP-003; verificar arquivos reais e conflitos sem redução silenciosa.
- [ ] 5.10 Implementar perfis e marca textual/PNG RF-EXP-004/005; verificar margens/alpha/posição e variantes com/sem marca.
- [ ] 5.11 Implementar temporários/commit exclusivo/reconciliação RF-EXP-006; verificar disco cheio, remoção de volume e kill entre rename e checkpoint.
- [ ] 5.12 Validar MVP desktop ponta a ponta em Windows/macOS e máquina de 8 GB com 500 fotos; verificar hashes, responsividade, pico de memória, falha individual e retomada, sem métricas fabricadas.
- [ ] 5.13 Atualizar BATCH_PROCESSING/LOCAL_WORKER/DEPLOYMENT/TESTING e matriz de aceitação F5; verificar passos reais de operação e apresentar MVP para aprovação F6.

## 6. Fase 6 — IA técnica

- [ ] 6.1 Implementar capacidades, manifestos/hash/licenças e instalação consentida RF-AIP-001/004; verificar artefatos incompatíveis e downloads não solicitados bloqueados.
- [ ] 6.2 Implementar consentimento externo, política local e orçamento RF-AIP-002/003; verificar ausência de egress sem consentimento e reservas concorrentes por projeto/mês.
- [ ] 6.3 Comparar modelos de denoise licenciados em ONNX Java CPU; verificar paridade, RAM, tempo, tiles e revisão de pele/cabelo antes de selecionar um.
- [ ] 6.4 Implementar análise e sugestões RF-IA-001; verificar incerteza/capacidade ausente e ausência de aplicação implícita.
- [ ] 6.5 Implementar denoise/iluminação/WB RF-IA-002..004 com intensidade; verificar prévia 1:1, aprovação, detalhes e falhas em CPU.
- [ ] 6.6 Implementar presets adaptativos e rastreio RF-PRE-005/RF-AIP-005; verificar receita diferente por foto e preservação de versões.
- [ ] 6.7 Atualizar AI_MODELS/PERFORMANCE/SECURITY/API com evidências reais e licenças; verificar gates F6 e apresentar resultados para aprovação F7.

## 7. Fase 7 — IA avançada

- [ ] 7.1 Validar modelo de segmentação e implementar máscaras/pincéis/gradientes RF-EDIT-006/RF-IA-006; verificar refinamento e coordenadas após geometria.
- [ ] 7.2 Validar inpainting Java e implementar fluxo RF-IA-005/RF-GEN-001; verificar confirmação, borda efetiva exibida e igualdade fora da região no estágio de composição.
- [ ] 7.3 Validar SR 2x/4x e nitidez inteligente RF-IA-007/008; verificar recursos, avisos de detalhes estimados, rostos e halos.
- [ ] 7.4 Implementar assistente plano tipado RF-IA-009; verificar catálogo/limites, prompt injection, plano alterado e bloqueio de shell/operação não autorizada.
- [ ] 7.5 Atualizar API/AI_MODELS/USER_GUIDE e evidências F7; verificar consentimento generativo separado de upload e apresentar gate para aprovação F8.

## 8. Fase 8 — recursos profissionais e distribuição

- [ ] 8.1 Validar LibRaw/licença/bindings e habilitar câmeras DNG/CR2/CR3/NEF/ARW/RAF progressivamente RF-IMP-002; verificar corpus por câmera/compressão e documentação de compatibilidade.
- [ ] 8.2 Implementar curvas/vibração/HSL/graduação/RGB e claridade/textura/halos RF-EDIT-002..004; verificar controle individual, precisão e revisão visual.
- [ ] 8.3 Implementar perspectiva/perfis ópticos/CA/vinheta RF-EDIT-005; verificar perfis reais e aviso quando ausentes.
- [ ] 8.4 Validar XMP/DCP/CUBE e WEBP RF-PRE-003/RF-EXP-003; verificar mapeamentos, parâmetros ignorados e encoder por SO.
- [ ] 8.5 Implementar seleção assistida RF-IA-010; verificar sequências/similares/olhos fechados e zero exclusão automática.
- [ ] 8.6 Validar GPU/providers nativos RNF-001; verificar fallback CPU autorizado, tolerâncias numéricas, memória e versões ABI/driver.
- [ ] 8.7 Implementar pareamento mobile protegido e fluxo remoto opt-in RF-LOC-005/RF-EXP-007; verificar permissões Android/iOS, revogação, download expirado e hash local.
- [ ] 8.8 Gerar instaladores desktop/artefatos mobile assinados; verificar instalação/upgrade/rollback em hosts reais e atualizar guias por plataforma.
- [ ] 8.9 Apresentar matriz de câmeras, SOs, IA/GPU e limitações F8; verificar evidências e aguardar aprovação F9.

## 9. Fase 9 — validação integrada e entrega

- [ ] 9.1 Implementar/validar pedidos de exportação/exclusão de conta RF-AUTH-005 e retenção aprovada; verificar revogação, purga e preservação de originais locais.
- [ ] 9.2 Executar regressão ponta a ponta, auditoria de autorização/dependências/licenças, backup e restore; verificar evidências no ambiente isolado e corrigir falhas bloqueantes.
- [ ] 9.3 Executar benchmarks 10/100/500/1.000 em cada perfil RNF-001; verificar relatório completo de hardware, dataset, receitas, tempo e RSS/nativa.
- [ ] 9.4 Revisar requisitos/cenários contra testes reais de todas as fases; verificar matriz sem declarações fictícias de aprovação.
- [ ] 9.5 Atualizar todos os guias, relatório de limitações e resumo final; verificar procedimentos reproduzíveis e apresentar aceite final antes de produção.

## Workflow follow-up

- Aguardar revisão do planejamento; iniciar apply apenas mediante nova autorização e com escopo da fase aprovada.
- Criar mudanças incrementais com referência a esta baseline; não tratar sua lista completa como autorização de execução.
- Sincronizar/arquivar somente conforme o workflow aplicável e o comportamento efetivamente entregue, sem consolidar recursos futuros como implementados.

