# Worker e arquivos locais

## Fluxo desktop proposto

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

