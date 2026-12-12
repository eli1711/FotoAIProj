# Design

## Context

Ver motivação em `proposal.md` e contratos em `specs/photo-ingestion/spec.md` e `specs/local-file-access/spec.md`.

Inspeção realizada para este plano:

- `local-worker/.../WorkerLauncher.java` implementa somente `--version`; `image-engine/.../EngineIdentity.java` contém apenas identidade de protocolo. Não há decoder, catálogo ou testes nesses módulos.
- `WorkspaceController`, `WorkspaceService` e `JdbcWorkspaceStore` já atendem projetos, dashboard e notificações; `photos` no dashboard ainda é `null`. A duplicação de projeto copia configuração, sem fotografias.
- `OwnedTransactions` instala `app.owner_id` transacional. A migração de projetos usa schema privado, FK composta e RLS forçada para `photoai_runtime`; esse padrão deve continuar.
- `supabase/migrations/20261211001137_phase_two_photo_catalog.sql` existe, mas está vazio. Não comprova schema de catálogo nem aplicação ao banco.
- Flutter já usa Riverpod/Dio/GoRouter e tem testes de workspace. Ainda não há seletores, drag/drop ou integração de processo. O filtro HTTP atual limita pedidos a 16 KiB e possui rate limit; a importação precisa respeitar ambos.
- `docs/PHASE_2.md` registra autorização da fase e conclusão do incremento 2a; README e ROADMAP ainda dizem que a fase não começou. O relatório do incremento deve corrigir essa divergência com evidências, sem inferir autorização para Fase 3.

Não existem specs principais dessas capacidades. As duas specs deste incremento adicionam somente o recorte 2b da baseline `plan-photoai-studio`; a baseline não deve ser arquivada como se os recursos futuros estivessem entregues.

## Goals / Non-Goals

**Goals:**

- Separar processamento de arquivos, catálogo local e confirmação remota, com identidades estáveis e recuperação de confirmações pendentes.
- Manter o Flutter responsivo e restringir o acesso do worker às concessões da conta ativa.
- Estabelecer um contrato de importação testável em Windows/macOS sem depender de instalação global de Java no produto final.

**Non-Goals:**

- Grade completa, filtros, estrelas e fluxo amplo de relocalização pertencem a 2c; 2b fornece apenas lista de resultados e vínculo alternativo necessário para duplicatas.
- Edição, receitas, exportação, fila recuperável de processamento da Fase 5, servidor HTTP local e pareamento mobile não fazem parte desta entrega.
- O catálogo não promete proteção contra administrador ou malware executado sob a mesma conta do SO. Reautenticação offline completa e sincronização de edições continuam na Fase 5.

## Decisions

### 1. IPC privado e perfil por instância

Flutter inicia o worker com caminho de executável configurado pelo ambiente de desenvolvimento e, futuramente, pelo pacote desktop. Não invoca shell nem aceita executável indicado pelo backend. `--version` continua compatível.

O canal usa mensagens JSON enquadradas por linha, com limite de 1 MiB antes de parsear, `protocolVersion`, `requestId`, `instanceId` e tipo fechado. O primeiro frame transporta segredo aleatório de 256 bits gerado no cliente, nonce e identificador da conta; a confirmação do worker devolve nonce e versão. O segredo só passa pelo pipe privado. Cada chamada seguinte verifica instância, segredo e perfil. A UI valida a conta a partir de sua sessão; o worker não recebe JWT, refresh token ou senha. `stdout` é exclusivo para protocolo; `stderr` contém códigos e correlações sem caminhos ou EXIF bruto.

Comandos: handshake, registrar/revogar seleção, iniciar/consultar/cancelar importação, consultar resultados paginados, ler miniatura por asset, vincular cópia autorizada, listar/confirmar pendências e encerrar. Caminhos só aparecem no registro inicial de seleção, nunca como parâmetro livre de operações posteriores. Miniaturas reduzidas via IPC são fragmentadas se necessário; não precisam de porta HTTP.

Na troca de conta ou bloqueio local, o cliente incrementa sua geração de sessão, interrompe envios, cancela e encerra worker e subprocessos, fecha pipes e descarta respostas da geração anterior. Nova conta usa outro processo e diretório. Uma falha de logout remoto não deve impedir o bloqueio local do catálogo, embora a UI deva continuar informando que a revogação remota falhou.

Alternativa: loopback autenticado, previsto como alvo em `docs/LOCAL_WORKER.md`. Pipes atendem 2b com menor superfície de rede; o documento deve distinguir esse transporte inicial da evolução da Fase 5. Segredo no argumento ou token estático no bundle não atende o contrato.

### 2. Concessões e leitura estável

Seletores nativos e drag/drop geram concessões locais efêmeras. Seleção de arquivo autoriza exatamente aquele arquivo; pasta autoriza descendentes reais. Por padrão, não seguir links simbólicos/junctions durante a enumeração; negar também componentes reparse/link da seleção e caminhos Windows de dispositivo, ADS e UNC neste incremento. Volumes removíveis montados localmente são aceitos. Registrar caminho real, identidade de volume e identidade do arquivo quando disponível.

Resolver e verificar contenção em componentes, não por prefixo textual. Usar abertura sem seguir links e handle estável quando suportados; revalidar identidade e atributos antes/depois da leitura. Se a plataforma não oferecer proteção suficiente contra substituição de componentes, o adaptador nativo deve abrir o handle com validação apropriada ou recusar o caso. Não tratar apenas `normalize()`/`toRealPath()` como solução completa de TOCTOU.

Processar a partir de cópia temporária privada e limitada do arquivo aberto, calculando SHA-256 enquanto copia. Decoder e extrator usam esse mesmo snapshot; revalidar origem antes da confirmação e descartar snapshot se houver mudança. Nenhuma operação abre o original para escrita. Concessões expiram ao fechar o worker; retomar leitura após reinício exige seleção novamente. Alternativa: acesso livre ao caminho salvo é mais simples, mas viola revogação e troca de volume.

### 3. Motor Java, limites e matriz comprovada

`image-engine` recebe entrada local autorizada através do worker e retorna metadados tipados, hash e miniatura; não depende de Spring, JDBC ou sessão remota. TwelveMonkeys e metadata-extractor permanecem candidatos da proposta. Fixar versões e conferir licenças/transitivas e corpus na implementação antes de adotá-los; o nome da biblioteca não comprova compatibilidade.

Matriz inicial: JPEG baseline/progressive 8-bit RGB/grayscale; PNG estático RGB/RGBA/grayscale 8/16-bit; TIFF de página única RGB/grayscale 8/16-bit sem compressão, LZW ou Deflate. Recusar TIFF multipágina, CMYK/YCCK, TIFF float, variantes fora da matriz e formatos posteriores. Conferir assinatura e extensão declarada; discrepâncias são falhas explícitas. EXIF ilegível não inventa campos: registrar aviso se os pixels forem válidos. Falha estrutural ou decodificação incompleta rejeita o item.

Orçamento inicial configurado e exposto nas capacidades: 256 MiB por origem, 64 milhões de pixels, dimensão máxima de 32.768 pixels, 60 segundos de trabalho por arquivo e uma decodificação ativa. Executar a decodificação em subprocesso Java descartável, heap máximo de 768 MiB, para que timeout, cancelamento e OOM não derrubem o catálogo. Não basta cancelar uma Future enquanto o decoder continua alocando memória. Medir RSS de toda a árvore; limite de heap não comprova limite de memória nativa. A fila tem no máximo 256 itens em memória; enumeração incremental persiste o restante em SQLite, com quota inicial de 100 mil itens por importação e erro visível ao alcançá-la.

Miniaturas PNG com lado máximo de 512 pixels, orientação EXIF 1–8 aplicada, perfil sRGB e alpha preservado quando existir. Preservar o ICC de origem no snapshot; converter perfil válido para miniatura, assumir sRGB explicitamente quando ausente e rejeitar perfil malformado com motivo. A conversão reduzida para visualização não modifica profundidade, bytes ou identidade do original e não implementa o pipeline de edição profissional da Fase 3.

Alternativa: decodificar na thread do cliente ou em tarefa sem isolamento dificulta cancelamento e contenção de falha. Outros números de orçamento só devem ser adotados com atualização de capacidades, testes de limite e evidências de recursos.

### 4. SQLite privado e confirmação em duas etapas

Um diretório por conta e instalação no armazenamento privado do aplicativo contém SQLite e cache, com ACL/permissões do usuário do SO. Credenciais continuam no cofre existente. O worker é o único escritor do catálogo; usar transações curtas e schema versionado. SQLite JDBC é candidato, sujeito a versão fixa, distribuição nativa por SO e licenças registradas.

Entidades locais:

| Entidade | Conteúdo e invariantes |
|---|---|
| `roots` | ID opaco, tipo arquivo/pasta, caminho real e volume, concessão vigente; sem permissões implicitamente reativadas no reinício |
| `assets` / `asset_locations` | identidade local, hash integral, root e localização; múltiplas cópias autorizadas por conteúdo |
| `imports` / `import_items` | projeto, geração de sessão, estado, contagens, códigos seguros e resultados; enumeração persistente |
| `thumbnails` | chave por hash + versão do gerador, caminho privado e tamanho; arquivo temporário só se torna visível após commit |
| `metadata_outbox` | operationId estável, payload permitido, resultado pendente/confirmado/bloqueado e ID remoto canônico |
| `photo_bindings` | vínculo de asset/localização com projectId e photoId remotos, sem assumir que assetId enviado será o canônico após deduplicação |

Estados por item: `DISCOVERED → READING → LOCAL_READY → SYNC_PENDING → CONFIRMED`, com saídas `DUPLICATE`, `FAILED`, `CANCELLED` e `INTERRUPTED`. Duplicata pode estar pendente de resolução remota. O commit local confirma metadados e outbox atomicamente após miniatura válida; falha não cria sucesso parcial. No reinício, trabalho em leitura vira `INTERRUPTED`; resultados válidos podem ser reenviados pela mesma conta sem reler originais. Cancelar deixa resultados já confirmados localmente e suas pendências intactos e cancela somente itens sem commit local.

Cache inicial de 1 GiB, com eviction de miniaturas regeneráveis e remoção de temporários órfãos; não evictar metadados, vínculos ou pendências. Falta de espaço ao criar miniatura produz falha recuperável. Escritas e limpeza permanecem dentro do diretório privado. Alternativa: transação distribuída SQLite/PostgreSQL não é necessária; outbox restrita a metadados resolve a perda de resposta, sem antecipar sincronização de receitas.

### 5. Contrato remoto fechado e idempotente

Adicionar módulo de catálogo seguindo domain/application/infrastructure e os testes ArchUnit existentes. Reutilizar `OwnedWork`, proprietário derivado do JWT e `photoai_runtime`; a origem local não tem autoridade para escolher proprietário nem contornar status do projeto.

Contrato proposto sob `/api/v1/projects/{projectId}`:

| Operação | Comportamento |
|---|---|
| `POST /imports` | cria sessão por importId UUID gerado no cliente; repetição idêntica devolve a sessão; corpo conflitante para mesma chave retorna 409 |
| `PUT /imports/{importId}/items/{operationId}` | confirma um item com DTO fechado; mesmo payload devolve o resultado anterior e photoId canônico; hash já existente resolve para foto atual |
| `GET /imports/{importId}` | resumo e resultados paginados por cursor, limite 30 e máximo 100; sem caminhos ou bytes |
| `POST /imports/{importId}/complete` | finaliza resumo local e resultados confirmados, cria evento/notificação uma única vez; repetir retorna a mesma conclusão |

Cada pedido fica abaixo dos 16 KiB já permitidos, sem ampliar globalmente o filtro. Metadados EXIF usam allowlist de campos tipados, com limites por string, hash SHA-256 hexadecimal de 64 caracteres, formato enumerado, dimensões positivas e data local com offset opcional separado. Nome original aceita somente basename e até 255 caracteres; campos extras, caminhos, GPS, MakerNotes, EXIF bruto e binários são recusados. Operações de finalização levam somente contagens e códigos agregados de falha, nunca nomes/caminhos de itens recusados.

401 pausa envio até sessão válida da mesma conta; 404 para projeto/importação de outra conta ou excluído; 409 para projeto arquivado ou chave idempotente com outro payload; 400 para DTO inválido; 413 para excesso; 429 respeita `Retry-After`. Erro de rede/5xx mantém pendência e backoff limitado. Não repetir permanentemente 400/409. Checar estado do projeto também na finalização. Resultados tardios de conta anterior não são enviados com credencial nova.

Persistir `app.photos`, `app.photo_metadata`, `app.photo_imports` e `app.photo_import_items`, com propriedade em FK composta, RLS forçada, grants mínimos, checks e índices reais. Unicidade por projeto/hash para fotos ativas e por importação/operationId para reenvios. Inserção concorrente resolve conflito dentro da transação e devolve a fotografia canônica; digest de payload detecta reutilização indevida da operação. Finalização, auditoria e notificação são uma transação idempotente. Campos agregados informados pelo cliente servem apenas ao relatório, não a autorizações ou à contagem de fotografias.

O dashboard passa a contar fotos ativas confirmadas em projetos não excluídos do proprietário, incluindo arquivados conforme a listagem total de projetos existente. Duplicar projeto continua copiando apenas configuração neste incremento. Alternativa: enviar imagem ou EXIF arbitrário ao backend contraria a privacidade e os limites atuais; aumentar lote HTTP sem necessidade amplia superfície de ataque.

### 6. Fluxo Flutter e escopo de plataforma

Adicionar ação de importar em projeto ativo e rota de acompanhamento usando o shell existente. O usuário escolhe arquivos/pasta ou arrasta para a área do projeto; cancelar seletor não concede acesso. Riverpod mantém estado por conta e importId; IPC e enumeração não bloqueiam o isolate de UI. Mostrar descoberta, resultados locais, confirmações remotas e botão de cancelar, incluindo falhas por item e ações ignorar/vincular duplicata.

Adaptadores de seleção e drag/drop devem funcionar nos hosts Windows/macOS e conferir concessões persistentes exigidas pelo sandbox do host. Fixar os plugins escolhidos e registrar suas licenças; diferenças de plataforma não devem abrir acesso mais amplo como fallback. Em mobile/web a ação informa indisponibilidade neste incremento e não inicia JVM nem oferece upload automático. Não criar controles fictícios de edição/exportação.

Alternativa: implementar já toda a biblioteca mistura os critérios de aceitação de 2b e 2c. A lista paginada de resultados basta para conferir a importação.

## Risks / Trade-offs

- TOCTOU e diferenças de filesystem → testes reais de links/junctions e substituição; negar casos sem abertura segura comprovada.
- Decoder ignora interrupção ou excede recursos → subprocesso por item, deadline e encerramento da árvore; medir custo de inicialização e RSS sem prometer throughput.
- 16-bit/ICC/EXIF incompletos → corpus com profundidades, compressões, orientações 1–8 e perfis válidos/ausentes/inválidos; compatibilidade anunciada somente após aprovação desses casos.
- Dados locais confirmados sem rede → pendência durável explícita e reenvio idempotente; nenhuma promessa de edição offline neste incremento.
- Documentação divergente e build macOS ainda pendente → atualizar status com evidências, manter ausência de teste macOS como pendência bloqueadora da aceitação multiplataforma.
- Worker/codec com privilégios do usuário → IPC e concessões limitam a API, mas não equivalem a sandbox contra código comprometido; não carregar código ou decoder remoto.

## Migration Plan

1. Antes de implementar SQL, consultar o histórico de migrações sem reset. Se o arquivo vazio de catálogo nunca foi aplicado em ambiente compartilhado, preenchê-lo; se já aplicado, mantê-lo e criar migração aditiva nova via Supabase CLI. Não reescrever histórico aplicado nem ativar Hibernate auto-DDL.
2. Implementar schema e API aditivos com replay em banco isolado, testes como runtime sem contexto e contas A/B, concorrência e reenvio. Não alterar dados de produção para validar o incremento.
3. Introduzir catálogo local versionado e worker, depois Flutter; bloquear importação quando protocolo ou schema forem incompatíveis, sem apagar o catálogo.
4. Executar corpus Java, testes de worker, Maven verify, Flutter analyze/test e smoke desktop real Windows/macOS. Registrar hardware, corpus, comandos, resultados e limitações em `docs/PHASE_2.md` e guias afetados; não marcar testes não executados.
5. Rollback operacional: desabilitar entrada de novas importações no cliente e voltar aos binários compatíveis, mantendo tabelas aditivas e catálogo para reenvio posterior. Se o binário antigo não compreender o catálogo novo, bloquear sua abertura. Não desfazer por DROP nem remover originais.

O plano está pronto para revisão. A implementação deste incremento começa somente em uma nova solicitação de apply após a apresentação dos artefatos.
