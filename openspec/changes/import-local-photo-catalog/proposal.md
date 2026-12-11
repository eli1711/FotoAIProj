# Proposal

## Why

Projetos precisam receber fotografias sem upload obrigatório ou acesso remoto ao disco. O incremento 2b cria o catálogo local e a importação assíncrona que sustentarão a biblioteca.

## What Changes

- Processar JPEG/PNG/TIFF em Java para validar pixels, extrair EXIF, calcular SHA-256 e gerar miniaturas orientadas sem alterar originais.
- Executar worker local por stdin/stdout privados, pareado por segredo efêmero e perfil de conta, com escopo de arquivos selecionados e SQLite privado.
- Persistir somente metadados validados no PostgreSQL, protegidos por propriedade/RLS, incluindo status de importação e notificações.
- Integrar seleção nativa, pastas e drag/drop no Flutter desktop; preservar o modelo de executor desktop para processamento integral e distribuição mobile posterior aprovado na baseline.

## Capabilities

### New Capabilities

- `photo-ingestion`: importação assíncrona, integridade, duplicatas, EXIF e metadados persistidos.
- `local-file-access`: permissões por seleção, canal privado, catálogo por conta/dispositivo e miniaturas locais.

### Modified Capabilities

Nenhuma principal consolidada. Reutilizar caminhos da baseline, sem iniciar edição Fase 3.

## Impact

image-engine, local-worker, backend e Flutter; migração aditiva de metadados. Dependências candidatas verificadas: TwelveMonkeys BSD-3-Clause, metadata-extractor Apache-2.0 e SQLite JDBC Apache/BSD; nenhum modelo IA ou serviço não Java.
