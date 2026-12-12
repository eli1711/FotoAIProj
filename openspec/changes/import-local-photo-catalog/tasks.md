# Tasks

Escopo: incremento 2b conforme `proposal.md`, `design.md` e as duas specs desta mudança. Todas as tarefas começam pendentes; a criação deste plano não registra implementação ou validação do produto. Cada grupo inclui os testes e guias do próprio comportamento.

## 1. Motor de importação e corpus

- [x] 1.1 Fixar dependências de codecs e EXIF no `image-engine` sem dependências de Spring/JDBC; verificar resolução Maven, licenças e transitivas e registrar versões em `docs/DEPENDENCIES.md`.
- [x] 1.2 Adicionar corpus reproduzível com origem/licença documentada para JPEG baseline/progressive, PNG 8/16-bit e TIFF 8/16-bit sem compressão/LZW/Deflate, incluindo RGB/grayscale e alpha aplicável; verificar cobertura da matriz RF-IMP-002 e registrar aceitação/rejeição em `docs/IMAGE_PROCESSING.md`.
- [x] 1.3 Implementar identificação por assinatura, validação de dimensões/tamanho/pixels e decodificação completa com erros por arquivo; verificar no corpus truncamento, extensão enganosa, limites e rejeição de CMYK/YCCK, TIFF multipágina/float, RAW e WEBP sem interromper outros itens.
- [x] 1.4 Implementar extração tipada de EXIF e miniatura PNG orientada de até 512 pixels com tratamento ICC descrito no design; verificar orientações 1–8, alpha, ICC válido/ausente/inválido, EXIF parcial, data sem fuso e hashes originais inalterados e documentar a política em `docs/IMAGE_PROCESSING.md`.

## 2. Catálogo e acesso local

- [x] 2.1 Fixar SQLite JDBC e criar schema local versionado por conta/dispositivo para roots, assets/localizações, importações/itens, miniaturas, vínculos e outbox; verificar transações, bloqueio de schema incompatível, isolamento A/B e dependência nativa Windows/macOS e documentar modelo/ACL em `docs/DATABASE.md` e `docs/DEPENDENCIES.md`.
- [x] 2.2 Implementar concessões efêmeras de arquivo/pasta e abertura segura por plataforma; verificar com arquivos reais a negação de vizinhos não selecionados, traversal, symlink/junction/reparse, ADS/device/UNC, revogação e substituição de volume, registrando limites e comportamento em `docs/LOCAL_WORKER.md`.
- [x] 2.3 Implementar snapshot privado com SHA-256, validação de identidade antes/depois e vínculo alternativo por hash; verificar alteração durante leitura, cópia idêntica, hash diferente e preservação de originais, sem confirmar conteúdo inconsistente.
- [x] 2.4 Implementar commit local de resultado/outbox e cache limitado a 1 GiB com temporários e limpeza confinada; verificar falhas entre gravação e commit, falta de espaço, eviction sem perda de pendências e reinício com itens interrompidos, documentando recuperação em `docs/LOCAL_WORKER.md`.

## 3. Worker e orquestração assíncrona

- [x] 3.1 Implementar protocolo JSON privado stdin/stdout com handshake, segredo efêmero, versão, instância e perfil, preservando `--version`; verificar subprocesso real com handshake inválido/expirado, comando desconhecido, mensagem acima de 1 MiB e ausência de segredos/caminhos em argumentos, ambiente e logs, documentando frames em `docs/LOCAL_WORKER.md`.
- [x] 3.2 Implementar enumeração incremental com até 256 itens residentes, quota de 100 mil itens por importação e paginação de resultados; verificar pasta com mil arquivos, acesso negado, duplicatas, total parcial durante descoberta e consumo de memória limitado, registrando os limites no contrato de capacidades.
- [ ] 3.3 Integrar execução isolada do decoder com uma tarefa ativa, heap de 768 MiB e deadline de 60 segundos; verificar timeout, OOM e cancelamento encerrando subprocessos e permitindo o próximo item, sem miniatura parcial ou corrupção do catálogo.
- [ ] 3.4 Implementar estados e comandos de início/progresso/cancelamento, concessão/revogação, miniaturas, vínculos e pendências; verificar cancelamento antes/depois do commit local, pipe fechado e kill/restart com interrupção explícita e nova seleção antes de reler arquivos.
- [ ] 3.5 Atualizar `docs/LOCAL_WORKER.md` e `docs/SECURITY.md` para distinguir IPC de 2b do loopback futuro e explicar bloqueio local/logout; verificar exemplos de protocolo e executar testes de encerramento da árvore e descarte de respostas de perfil anterior.

## 4. Persistência e API de metadados

- [ ] 4.1 Consultar histórico da migração vazia de catálogo e implementar SQL aditivo no arquivo não aplicado ou em nova migração conforme o design; criar photos/metadata/imports/items com FK composta, unicidade, índices, RLS forçada e grants mínimos; verificar replay isolado, papel runtime sem contexto e acessos A/B e documentar em `docs/DATABASE.md`.
- [ ] 4.2 Implementar módulo de catálogo com criação de importação e confirmação de item por operação idempotente, DTO fechado e validação de propriedade/projeto ativo; verificar na API real JWT alheio, campos extras/caminhos/GPS/binários, hashes/dimensões inválidos, projeto arquivado/excluído e ausência de gravação parcial, preservando ArchUnit.
- [ ] 4.3 Implementar resolução concorrente de duplicata e mapeamento para photoId canônico; verificar PostgreSQL real com dois dispositivos confirmando o mesmo hash, reenvio após resposta perdida, mesma chave com payload diferente e conteúdo igual em outro projeto, sem aumentar indevidamente contagens.
- [ ] 4.4 Implementar consulta paginada e finalização idempotente com auditoria/notificação única, contagem real no dashboard e bloqueio de novos itens após finalização; verificar cursor/limites, repetição de finalização, falhas parciais e duplicação de projeto sem copiar fotos e atualizar `docs/API.md` com status e exemplos abaixo de 16 KiB.

## 5. Cliente Flutter e confirmação remota

- [ ] 5.1 Implementar adaptador desktop de processo/IPC e ciclo de vida por conta com caminho de worker configurado, sem shell; verificar testes de versão incompatível, reinício, troca A/B e logout remoto falho com catálogo local bloqueado, e documentar execução de desenvolvimento em `docs/PHASE_2.md`.
- [ ] 5.2 Integrar seleção nativa de arquivos/pastas e drag/drop para projeto ativo, fixando plugins e licenças; verificar cancelamento de seletor, leitura limitada à seleção e uso real Windows/macOS, e documentar permissões e indisponibilidade mobile/web em `docs/DEPENDENCIES.md` e `docs/USER_GUIDE.md`.
- [ ] 5.3 Criar rota e estado Riverpod de acompanhamento com resultados paginados, miniaturas, progresso parcial, cancelamento e ignorar/vincular duplicata; verificar testes de widgets com navegação durante importação, falhas por item, volume removido e estados local/confirmado distinguíveis, atualizando `docs/USER_GUIDE.md`.
- [ ] 5.4 Implementar envio de outbox pela conta original via Dio, mapeamento de IDs canônicos e finalização após resolver pendências; verificar perda de resposta, reconexão, 401, 429/Retry-After, 400/409 bloqueados e resultado tardio de outra conta sem envio indevido, documentando reenvio em `docs/API.md` e `docs/USER_GUIDE.md`.

## 6. Integração e evidências do incremento

- [ ] 6.1 Executar Maven verify e Flutter analyze/test, seguidos de smoke real selecionar/importar/duplicar/cancelar/reiniciar/reenviar com Supabase local e worker; verificar contagens, evento único, isolamento A/B e hashes antes/depois, registrando corpus, comandos e resultados em `docs/PHASE_2.md` e `docs/TESTING.md`.
- [ ] 6.2 Executar fluxo desktop em Windows e macOS com mil entradas, volume removível, permissão negada e decodificação interrompida; medir responsividade, tempo e pico RSS da árvore de processos com hardware identificado em `docs/PERFORMANCE.md`, mantendo macOS como pendência se não houver host real.
- [ ] 6.3 Conciliar README, `docs/ROADMAP.md`, `docs/PHASE_2.md` e a matriz de testes com o que foi entregue e suas limitações; verificar links/reprodução dos comandos e rodar `openspec validate import-local-photo-catalog --strict`, sem declarar 2c ou Fase 3 implementados.

## Workflow follow-up

- Apresentar este planejamento para revisão; iniciar implementação somente após nova solicitação de apply.
- Arquivar/sincronizar somente após implementação e revisão das evidências; não consolidar a baseline futura como comportamento entregue.
- O incremento 2c continua separado; a conclusão de 2b não autoriza Fase 3 nem elimina pendências de validação macOS.
