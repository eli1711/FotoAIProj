# Spec Delta

## Purpose

Importar fotografias no desktop de forma assíncrona, preservando os originais e produzindo metadados e miniaturas para o catálogo do fotógrafo.

## ADDED Requirements

### Requirement: RF-IMP-001 Seleção desktop e progresso
O sistema SHALL importar arquivos individuais, seleção múltipla e pastas com subpastas autorizadas em Windows e macOS, incluindo arrastar e soltar e volumes montados. A interface SHALL permitir navegação, mostrar progresso e cancelar a importação sem aguardar o fim de toda a seleção.

#### Scenario: Pasta grande com item inacessível
- **WHEN** o fotógrafo selecionar uma pasta com mil arquivos e uma subpasta sem permissão
- **THEN** o sistema processará os arquivos acessíveis, informará a falha de acesso e manterá a navegação utilizável
- **AND** durante a descoberta exibirá contagens parciais, sem apresentar um total definitivo antes de concluir a enumeração

#### Scenario: Cancelar durante o processamento
- **WHEN** o fotógrafo cancelar uma importação em andamento
- **THEN** o sistema deixará de admitir novos itens, interromperá o trabalho pendente e preservará somente resultados já confirmados
- **AND** exibirá um resumo com importados, duplicados, falhos e cancelados, distinguindo metadados pendentes de envio

### Requirement: RF-IMP-002 Matriz inicial de compatibilidade
O sistema SHALL aceitar JPEG de 8 bits RGB/grayscale, PNG RGB/RGBA/grayscale de 8/16 bits e TIFF de página única RGB/grayscale de 8/16 bits com compressão sem compressão, LZW ou Deflate. SHALL validar cada variante por corpus antes de anunciá-la. Demais variantes SHALL ser recusadas com motivo individual.

#### Scenario: Variantes iniciais e formatos posteriores
- **WHEN** forem selecionados exemplos válidos da matriz inicial junto com TIFF multipágina, JPEG CMYK/YCCK, RAW e WEBP
- **THEN** os exemplos da matriz serão importados e os demais receberão motivo de incompatibilidade sem interromper o lote
- **AND** TIFF multipágina não será reduzido silenciosamente à primeira página

### Requirement: RF-IMP-003 Integridade e limites por arquivo
O sistema MUST validar assinatura, dimensões, quantidade de pixels, tamanho e decodificação completa antes de confirmar uma fotografia. MUST aplicar limites finitos de memória e tempo e não confiar apenas na extensão. Falhas SHALL ser isoladas por arquivo, com motivo seguro e sem alteração da origem.

#### Scenario: Arquivo truncado ou excessivo
- **WHEN** a seleção contiver arquivo truncado, assinatura incompatível com sua extensão ou imagem acima de um limite informado
- **THEN** o item será rejeitado com código e motivo legível, sem miniatura ou metadados confirmados como válidos
- **AND** os demais itens continuarão sem encerrar o aplicativo

#### Scenario: Origem alterada durante a leitura
- **WHEN** o conteúdo de uma origem mudar entre a leitura de integridade e a confirmação
- **THEN** o item será marcado como alterado e exigirá nova leitura, sem associar o hash de uma versão aos pixels de outra

### Requirement: RF-IMP-004 Duplicatas e idempotência
O sistema SHALL identificar duplicatas exatas por SHA-256 do conteúdo e manter no máximo uma fotografia ativa por projeto e hash. O padrão SHALL ignorar a nova entrada, oferecendo vincular outra localização local ao registro existente. Reenvios de metadados MUST ser idempotentes e nenhum fluxo SHALL apagar ou sobrescrever originais.

#### Scenario: Mesmo conteúdo com nome diferente
- **GIVEN** uma fotografia já importada em um projeto
- **WHEN** o mesmo conteúdo for selecionado com outro nome
- **THEN** a duplicata será informada, a contagem de fotografias não aumentará e a ação padrão ignorará a nova entrada
- **AND** a ação de vincular registrará a localização autorizada sem criar outra fotografia

#### Scenario: Dois dispositivos confirmam o mesmo conteúdo
- **WHEN** dois dispositivos da mesma conta confirmarem simultaneamente o mesmo hash no mesmo projeto
- **THEN** ambos receberão a identidade canônica da única fotografia persistida e poderão manter seus vínculos locais
- **AND** o mesmo conteúdo em outro projeto poderá gerar uma fotografia daquele projeto

### Requirement: RF-IMP-005 EXIF e miniaturas orientadas
O sistema SHALL extrair dimensões, formato, profundidade, orientação, fabricante, câmera, lente, ISO, abertura, obturador, distância focal e data disponíveis. Campos ausentes ou inválidos SHALL permanecer desconhecidos. Miniaturas SHALL respeitar a orientação EXIF, incluindo espelhamento, sem regravar ou reduzir a precisão do original.

#### Scenario: EXIF parcial e orientação espelhada
- **WHEN** uma fotografia sem lente e com orientação EXIF espelhada for importada
- **THEN** a miniatura terá a orientação correta, a lente ficará desconhecida e o hash do original permanecerá igual

#### Scenario: Data sem fuso e dados privados
- **WHEN** o EXIF contiver data sem fuso, GPS e campos privados não previstos no contrato
- **THEN** o sistema preservará a ausência de fuso sem inventar UTC e sincronizará apenas os campos permitidos, excluindo GPS e campos privados neste incremento

### Requirement: RF-IMP-006 Confirmação remota e isolamento
O backend MUST derivar o proprietário da sessão validada, aceitar somente metadados tipados e limitados e confirmar fotografias apenas em projeto ativo e pertencente ao fotógrafo. MUST rejeitar bytes de imagens, caminhos, campos extras e referências cruzadas. Autorização SHALL abranger leitura, gravação, contagens e relatórios de importação.

#### Scenario: Tentativa de acesso de outra conta
- **WHEN** a conta B tentar registrar ou consultar uma importação no projeto da conta A
- **THEN** o backend negará a operação sem revelar os dados do projeto e nenhuma fotografia será gravada

#### Scenario: Metadados inválidos e projeto arquivado
- **WHEN** a confirmação apresentar dimensões inválidas, hash malformado, campo de caminho ou projeto arquivado ou excluído
- **THEN** a requisição será recusada sem gravação parcial e o cliente preservará o resultado local com o motivo da pendência

### Requirement: RF-IMP-007 Conclusão observável da importação
O sistema SHALL distinguir resultados locais válidos de metadados confirmados no backend. Uma importação finalizada remotamente SHALL produzir resumo e notificação únicos e atualizar a contagem real de fotografias ativas nos projetos não excluídos. Erros de rede SHALL permanecer visíveis e permitir reenvio após autenticação válida.

#### Scenario: Resposta de confirmação perdida
- **WHEN** o backend confirmar uma fotografia mas a conexão cair antes da resposta
- **THEN** o cliente manterá a pendência e o reenvio devolverá o mesmo resultado sem duplicar fotografia, resumo ou notificação

#### Scenario: Falha parcial e contagem real
- **WHEN** uma importação terminar com fotografias válidas, duplicatas e arquivos recusados
- **THEN** o resumo discriminará os resultados e o dashboard contará apenas fotografias ativas confirmadas, sem incluir duplicatas ou pendências locais

#### Scenario: Projeto deixa de aceitar importações
- **WHEN** o projeto for arquivado ou excluído antes da confirmação remota
- **THEN** o sistema mostrará a pendência bloqueada e oferecerá cancelar ou reenviar quando o projeto voltar a aceitar importações, sem reabrir o projeto automaticamente
