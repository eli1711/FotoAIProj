# Worker e arquivos locais

## Abertura segura no incremento 2b

`SourceGrants` mantém concessões apenas na instância: arquivo autoriza exatamente o arquivo, pasta autoriza descendentes. IDs não são recuperados como concessões após reinício. Recusa traversal, UNC, device paths, ADS e nomes reservados Windows. O adaptador Windows usa `CreateFileW` sem seguir reparse points, abre/pina os componentes do caminho, confere o caminho final por handle e a identidade de volume/arquivo; compartilhamento apenas para leitura impede escrita/rename concorrente enquanto o handle está aberto. Não há fallback para mera comparação de prefixos ou `normalize()`.

O adaptador Darwin 64-bit usa `openat` por componente com `O_NOFOLLOW`, descritores de diretório e identidade de `fstat`. A ABI foi conferida com [os headers Darwin](https://github.com/apple-oss-distributions/xnu/blob/main/bsd/sys/stat.h); execução macOS permanece pendente de host real. Plataformas sem adaptador são recusadas. JNA 5.19.1 fornece os bindings; flags nativas não são parâmetros do protocolo.

Em Windows, `SourceGrantsTest` verificou seleção de arquivo sem vizinho, revogação, traversal, raiz substituída e junction real apontando para fora, sem falhas ou skips. Esses testes não representam smoke do aplicativo ou acesso a um volume removível físico.

`SourceSnapshot` copia por handle para temporário privado, calcula SHA-256 durante a cópia e mantém o handle de origem até a confirmação. Confere tamanho e identidade antes/depois, respeita revogação e descarta temporários ao encerrar. `AssetLinks` só adiciona localização alternativa após igualdade de hash integral, sem substituir o asset em caso de divergência. Testes Windows verificaram cópia idêntica, conteúdo diferente, limite de tamanho, revogação e impossibilidade de escrever no original enquanto o snapshot está ativo. Em Darwin a identidade é revalidada pelo descritor; execução nativa macOS segue pendente.

`IngestionRecords` confirma asset, localização autorizada, item e outbox na mesma transação SQLite, após validar hash/identidade e preparar miniatura. Duplicatas ficam visíveis e pendentes de confirmação canônica, mas outra localização só é adicionada pela ação explícita de vincular. O cache `ThumbnailCache` tem quota padrão de 1 GiB, remove miniaturas regeneráveis por uso e limpa temporários/órfãos; nomes são gerados internamente, sem caminhos livres. Falha de preparação/commit não cria resultado válido parcial. Miniaturas substituídas são removidas, e falha/eviction não remove assets ou outbox.

Verificação Windows em 11/12/2026: `.\mvnw.cmd -B -ntp -pl local-worker -am test`, 12 testes do motor e 13 do worker aprovados, sem skips. Inclui rollback, limite de cache que simula indisponibilidade de espaço, temporários órfãos, duplicatas sem vínculo automático e pendência persistente após reinício. Disco físico cheio e execução macOS ainda exigem smoke correspondente.

## Fluxo desktop proposto

### Protocolo IPC implementado em 2b

`java -jar local-worker/target/local-worker-0.1.0-SNAPSHOT.jar --ipc` usa stdin/stdout privados, sem porta de rede. O processo inicia sem credenciais; `--version` continua disponível. Cada mensagem é JSON em uma linha UTF-8, limitada a 1 MiB antes do parse, profundidade máxima 16, campos fechados e IDs UUID canônicos. Duplicação de chaves e tokens JSON extras são recusados. stderr contém apenas códigos seguros.

Primeiro frame: `protocolVersion: 1`, `requestId`, `type: "handshake"`, `ownerId`, `nonce` UUID e `secret` aleatório de 256 bits em 64 caracteres hexadecimais. A resposta devolve nonce, ownerId e `instanceId`, sem devolver o segredo. Nos frames seguintes são obrigatórios `protocolVersion`, `requestId`, `type`, `ownerId`, `instanceId`, `secret` e `payload` objeto. A instância expira após oito horas; reinício exige novo segredo, instância e concessões. O segredo e os caminhos selecionados passam somente pelo pipe, nunca por argumentos ou ambiente.

Operações básicas: `capabilities` com payload vazio; `registerSelection` com `path` selecionado localmente retorna apenas grantId/kind; `revokeSelection` com grantId; `close` com payload vazio revoga a sessão e fecha catálogo. Comandos arbitrários são recusados. A seleção é a única operação que recebe caminho de origem; os demais contratos usam identificadores. Exemplos concretos de handshake, operação, segredo incorreto e instância anterior são executados por `WorkerProtocolTest` com subprocessos reais; expiração usa clock controlado, sem espera de oito horas.

Respostas têm `protocolVersion`, `requestId`, `instanceId`, `ok` e `result` ou `error`. Código e payload nunca incorporam a mensagem interna de erro do decoder/SQLite ou caminho privado. Fim do pipe fecha a sessão. Esses testes verificam protocolo e isolamento de credencial; a orquestração de importação é validada separadamente.

`Discovery` persiste a fila de diretórios em SQLite e percorre entradas uma a uma, com diretório aberto por handle/descritor validado, sem seguir links. O total durante descoberta é parcial. Limites: 100 mil entradas por importação, seleção inicial de até 256 concessões e profundidade de 64 níveis; alcançar quota registra `IMPORT_LIMIT`, sem fingir descoberta completa do disco. Não há uma lista de milhares de caminhos em memória. `ImportQueries` usa cursor de sequência e páginas de 1–100 resultados (padrão do cliente 30), sem devolver caminhos.

Testes Windows: mil arquivos enumerados e paginados, quota reduzida para testar o limite, estado parcial durante enumeração e pasta negada por ACL real. Junto aos testes anteriores, 12 testes de motor e 20 de worker passaram. Esses testes verificam a fila e os limites de alocação por estrutura; medições de RSS e responsividade do aplicativo ficam no smoke integrado.

1. Flutter inicia worker assinado/empacotado com JRE 21 e verifica protocolo/versão.
2. Bootstrap por canal privado herdado do processo ou arquivo de handshake com ACL somente do usuário entrega nonce e token efêmero; não usar token fixo no bundle nem expor em argumentos/logs.
3. Worker escuta somente loopback em porta alocada, verifica Host/Origin quando aplicável e autenticação em toda chamada, inclusive health com detalhes, SSE e miniaturas. Segredo rotaciona no reinício; aplicativo identifica instância e encerra pareamento ao logout local.
4. Seletor nativo concede raiz read-only para originais e raiz write-only conforme operações para destino. API recebe handles opacos, não caminhos arbitrários.
5. Catálogo resolve asset_id, confere hash/volume, lê por handle e grava saídas em destino concedido.
6. Fila persistente processa itens com quotas; outbox sincroniza apenas metadados via backend quando houver rede.

Loopback autenticado limita acesso casual, mas não protege contra malware rodando sob a mesma conta comprometida. Usar cofre/ACL do SO e IPC com identidade quando suportado. Não expor a porta à LAN por padrão. Pareamento mobile é função distinta da fase 8: ativação explícita, mTLS/identidade de dispositivo, aprovação visível e certificados revogáveis, sem desabilitar TLS para facilitar conexão.

## Contrato local de operações

- Registrar/revogar roots e handles selecionados por UI.
- Importar arquivos autorizados e consultar estado.
- Obter miniatura/preview por asset_id e recipe_version.
- Submeter, pausar, cancelar, retomar e consultar job.
- Validar destino e exportar receita selecionada.
- Consultar capacidades/hardware sem revelar segredos.

Não há endpoints para shell, listar disco inteiro, escrever caminho livre, instalar executável remoto ou buscar URL arbitrária. Lista de operações e parâmetros fechada; limites de payload, pixels, tempo, quantidade e concorrência.

Normalizar caminho, resolver links/junctions, validar volume, impedir device paths/ADS e nomes reservados Windows, UNC não autorizado e destinos dentro de originais. Reduzir TOCTOU por handles e abertura segura; revalidar arquivo/destino ao gravar. Reservar destino com criação exclusiva; renomeio não substitutivo. Resultado só é confirmado após verificação e checkpoint. Disco removido fica WAITING_FOR_DEVICE no job, preservando estado de itens até retomada.

## Offline e catálogo

SQLite privado contém vínculos, receitas, filas e outbox. Acesso local desbloqueado pelo usuário do SO e sessão do perfil do app; remover tokens no logout remoto e oferecer bloqueio/remoção explícita de catálogo. Revogar sessão de nuvem não apaga uma fotografia já no disco. Catálogo de outro fotógrafo não deve ser aberto na troca de conta.

Snapshot de receita e hash são autoridade do job. Sincronizar operações com UUID, revisão esperada e cursor; conflitos geram versões paralelas. Servidor nunca confia em status local para conceder autorização a outro usuário.

## Android/iOS

Usar seletores, sandbox, Photo Library e diretórios concedidos; persistência de URI/bookmark só onde suportada. O worker Java desktop não roda como daemon iOS. Nesta proposta, processamento integral mobile é via desktop pareado ou remoto com consentimento; exportação é gravada pelo aplicativo no destino permitido. Sem executor, salvar ajustes pendentes e informar dependência. Execução nativa offline mobile seria mudança arquitetural adicional sujeita a nova aprovação.

## Testes críticos

Processo não pareado, token expirado, DNS rebinding/Host, link/junction de fuga, troca de volume, path traversal, destino original, cancelamento no commit, reinício entre rename e checkpoint, conta trocada, permissão revogada e arquivo movido. Nenhum desses testes foi executado na fase 0.

