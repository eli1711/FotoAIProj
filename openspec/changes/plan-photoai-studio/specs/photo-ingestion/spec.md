# Spec Delta

## Purpose

Importar fotografias de forma assíncrona e segura, preservando os arquivos fonte e identificando explicitamente os limites de compatibilidade.

## ADDED Requirements

### Requirement: RF-IMP-001 Origens de importação
O sistema SHALL importar arquivo individual, seleção múltipla e pastas; desktop SHALL aceitar arrastar e soltar e mídias montadas pelo sistema operacional; mobile SHALL usar galeria e seletores autorizados pela plataforma. A interface MUST permanecer utilizável. Fase 2.

#### Scenario: Pasta grande e permissão
- **WHEN** o fotógrafo selecionar uma pasta com subpastas ou negar uma permissão
- **THEN** a importação autorizada terá progresso e cancelamento, arquivos inacessíveis serão reportados e a interface continuará navegável

### Requirement: RF-IMP-002 Compatibilidade explícita
A importação inicial SHALL suportar JPEG/JPG, PNG e TIFF com matriz de variantes, profundidade e compressão testadas. WEBP, DNG, CR2, CR3, NEF, ARW e RAF SHALL ser habilitados progressivamente por decoder e câmera comprovados. Fases 2 e 8.

#### Scenario: Formato ou variante não suportada
- **WHEN** um arquivo não corresponder a uma variante habilitada
- **THEN** o sistema informará a limitação individualmente sem apresentar suporte fictício ou interromper os demais arquivos

### Requirement: RF-IMP-003 Integridade e limites
O sistema MUST verificar assinatura de formato, dimensões, limites de decodificação e integridade, sem confiar apenas na extensão; arquivos corrompidos SHALL ser identificados e isolados logicamente. Fase 2.

#### Scenario: Arquivo malicioso ou truncado
- **WHEN** um arquivo apresentar extensão enganosa, dimensões excessivas ou decodificação incompleta
- **THEN** será rejeitado com motivo seguro e os demais itens continuarão

### Requirement: RF-IMP-004 Duplicatas e originais
O sistema SHALL detectar duplicatas exatas por conteúdo, exibir a ocorrência e oferecer ignorar ou vincular sem sobrescrever ou apagar originais. Importações repetidas MUST ser idempotentes por projeto e conteúdo. Fase 2.

#### Scenario: Mesmo conteúdo com outro nome
- **GIVEN** uma foto já importada
- **WHEN** o mesmo conteúdo reaparecer com nome diferente
- **THEN** a duplicidade será informada e o padrão será ignorar a nova entrada sem alterar o arquivo

### Requirement: RF-IMP-005 Metadados e miniaturas
O sistema SHALL gerar miniaturas orientadas e extrair fabricante, câmera, lente, ISO, abertura, obturador, distância focal, dimensões, orientação, data e EXIF disponível. Campos ausentes ou inválidos MUST ser identificados sem valores inventados. Fase 2.

#### Scenario: EXIF parcial
- **WHEN** uma foto sem lente e com orientação EXIF for importada
- **THEN** sua miniatura será orientada corretamente, a lente constará como desconhecida e o original não será regravado

