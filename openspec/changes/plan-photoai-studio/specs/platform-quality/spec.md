# Spec Delta

## Purpose

Definir limites verificáveis de qualidade, segurança, desempenho e usabilidade para que o produto evolua com evidências e sem promessas artificiais.

## ADDED Requirements

### Requirement: RNF-001 Recursos e desempenho
O sistema SHALL operar em CPU em máquinas de 8 GB com perfil econômico, filas e caches limitados e sem carregar o lote integral; SHALL oferecer equilibrado e alta qualidade e GPU apenas quando compatível. Tempos e memória MUST ser medidos em lotes de 10, 100, 500 e 1.000 fotos. Fases 5–9.

#### Scenario: Benchmark reproduzível
- **WHEN** cada perfil for validado
- **THEN** o relatório incluirá hardware, SO, dataset licenciado, resolução, receita, versões, concorrência, tempo, memória total e nativa, falhas e limitações sem resultados inventados

### Requirement: RNF-002 Segurança operacional
O sistema MUST validar arquivos, entradas, limites e autorizações, usar HTTPS em produção, restringir requisições e auditar ações sem tokens, fotos ou caminhos privados em logs. Frontend MUST NOT conter chaves administrativas e fotografias privadas MUST NOT usar buckets públicos. Fases 1–9.

#### Scenario: Abuso de API
- **WHEN** um cliente exceder limites ou enviar payload inválido
- **THEN** receberá 429 ou 400/422 com erro seguro, sem execução parcial indevida nem divulgação de segredos

### Requirement: RNF-003 Qualidade visual
Tratamentos SHALL ser avaliados por comparação visual de detalhes, cores e artefatos; PSNR e SSIM SHALL ser usados somente quando existir referência apropriada, sem substituir revisão fotográfica. Fases 3–9.

#### Scenario: Métrica alta com artefato
- **WHEN** um modelo obtiver boa métrica mas falhar na revisão de pele ou halos
- **THEN** a falha será registrada e o modelo não passará automaticamente pelo critério de qualidade

### Requirement: RNF-004 Experiência multiplataforma
O produto SHALL oferecer desktop Windows/macOS e mobile Android/iOS, layouts próprios, tema escuro e claro, controles numéricos acessíveis, zoom e comparação. Todas as telas previstas SHALL indicar capacidades reais e estados de carregamento, erro e vazio. Fases 1–9.

#### Scenario: Mobile
- **WHEN** o editor abrir em tela pequena
- **THEN** a imagem ficará central com ferramentas inferiores, painéis expansíveis e gestos sem simplesmente reduzir o layout desktop

### Requirement: RNF-005 Contrato de API
A API SHALL usar /api/v1, documentar métodos, DTOs, status, erros e autorização, paginar coleções e fornecer progresso recuperável. Operações assíncronas SHALL devolver identificador consultável. Fases 1–9.

#### Scenario: Trabalho assíncrono
- **WHEN** um lote válido for aceito
- **THEN** a resposta 202 identificará o trabalho, a consulta de status e o canal de progresso autorizado

### Requirement: RNF-006 Validação em camadas
Cada fase SHALL validar requisitos com testes unitários, integração, API, segurança, acesso cruzado, imagens e interface aplicáveis; falhas e testes não executados MUST ser relatados. Testes de recursos externos SHALL usar ambiente isolado autorizado. Fases 1–9.

#### Scenario: Gate de fase
- **WHEN** uma fase for apresentada como concluída
- **THEN** haverá vínculo requisito-cenário-teste-evidência e qualquer limitação impedirá declarar o requisito validado sem prova

