# Arquitetura proposta

Status: baseline arquitetural aprovada para iniciar a Fase 1. Fundação Maven/Flutter e identidade implementadas nas mudanças establish-java-flutter-foundation e secure-supabase-identity; operação atual em PHASE_1.md. Requisitos das fases futuras continuam nos deltas de plan-photoai-studio.

## Componentes e limites de confiança

```mermaid
flowchart TB
  subgraph D["Dispositivo do fotógrafo"]
    UI["Flutter • Riverpod • Dio • GoRouter"]
    W["Worker Java • API local pareada"]
    E["Image Engine Java • CPU / ONNX opcional"]
    L[("Catálogo e checkpoints SQLite")]
    F[("Originais somente leitura / saídas locais")]
    UI -->|"credencial efêmera + handles"| W
    W --> E
    W --> L
    E -->|"escopo concedido"| F
  end
  UI -->|"HTTPS + JWT • metadados"| B
  subgraph C["Serviços centrais"]
    B["Spring Boot • monólito modular"]
    A["Supabase Auth"]
    P[("Supabase PostgreSQL")]
    S[("Storage privado opcional")]
    B -->|"JDBC restrito por proprietário"| P
    B -->|"JWKS / sessão"| A
    B -.-> S
  end
  UI -->|"login e renovação"| A
  W -.->|"outbox de metadados via API"| B
  UI -.->|"upload explicitamente autorizado"| S
  B -.->|"consentimento + orçamento"| R["Executor remoto Java / provedor opcional"]
```

Os módulos são Authentication, Photographer, Projects, Photo Library, Image Processing, Artificial Intelligence, Presets, Batch Processing, Export, Local Storage, Metadata, Settings, Audit e Notifications. Cada módulo possui domínio, aplicação/casos de uso e adaptadores: controllers/DTOs/mappers, persistência/repositories, gateways e tratamento de exceções. Não expor entidades JPA como DTO. Dependências entre módulos passam por portas e identificadores; impedir ciclos com testes de arquitetura.

O motor é biblioteca Java compartilhada, não microsserviço obrigatório. Worker e backend são dois executáveis por necessidade de acesso ao disco, não domínios distribuídos independentes. Eventos internos e outbox permitem extrair processamento futuramente sem mudar receitas.

## Estrutura alvo

```text
FotoAIProj/
  backend/          Maven: módulos de domínio/aplicação/adaptadores
  frontend/         Flutter: features, presentation, application, platform adapters
  image-engine/     Java: pipeline, codecs, color, operations, AI ports
  local-worker/     Java: launcher, pairing, local catalog, queue, export
  supabase/
    migrations/     única história SQL do banco remoto
    seed/           dados sintéticos sem credenciais
  openspec/
    specs/          contratos consolidados após workflow apropriado
    changes/        planejamento e mudanças incrementais
  models/           manifestos; pesos só por instalação consentida
  docs/
    adr/
  scripts/          build, testes, benchmark e empacotamento futuros
  tests/            corpus licenciado, contratos e validação entre componentes
  .env.example      somente valores fictícios, criado na fase 1
  .gitignore        regras para credenciais, imagens, modelos e builds na fase 1
  README.md
```

A estrutura física de código será criada na fase 1. Maven agregador permitirá compartilhar image-engine sem publicar serviço. Migrações de catálogo SQLite são separadas porque controlam banco diferente, nunca as tabelas Supabase.

## Dependências candidatas

| Área | Seleção / decisão | Licença e validação |
|---|---|---|
| Backend | Java 21, Spring Boot estável da linha 3.5 (baseline documental 3.5.16), Web, Security Resource Server, JPA/Hibernate, Batch, Validation | Fixar patch suportado na fase 1; BOM compatível com JUnit 5; monitorar janela de suporte |
| API | springdoc compatível com Boot 3.5 (linha 2.x), OpenAPI/Swagger | Fixar patch após conferir matriz oficial e teste de geração |
| Testes | JUnit 5, Mockito, Testcontainers | Fixar versões via BOM e testar Docker |
| UI | Flutter/Dart stable, Material 3, Riverpod, Dio, GoRouter | Fixar SDK e pubspec.lock por app; auditar plugins nativos |
| Auth | supabase_flutter para sessão, Spring JWT/JWKS no backend | Sem SDK Java não oficial obrigatório |
| Codec | ImageIO + TwelveMonkeys | BSD; validar JPEG, PNG e TIFF 8/16-bit, ICC e compressão |
| Convencional | OpenCV via bindings Java/JavaCPP seletivos | Apache-2.0 para versões modernas; auditar nativos transitivos, evitar pacote completo FFmpeg |
| IA | ONNX Runtime Java CPU inicialmente | MIT; conferir matriz OS/arquitetura por artefato |
| RAW | LibRaw em fase 8 | LGPL-2.1 ou CDDL-1.0; integração e redistribuição sob revisão |
| Cor e EXIF | avaliação de CMM Java versus LittleCMS e extrator de metadados | Escolher após corpus ICC/EXIF; não assumir ImageIO preserva todos os campos |
| Local | SQLite JDBC + mecanismo Batch Java persistente | Auditar driver, portabilidade e política de criptografia/ACL |

Boot 4.x foi considerado, mas a migração de ecossistema e alinhamento com a exigência JUnit 5 favorecem a baseline 3.5 para o planejamento. Revalidar suporte antes de iniciar implementação; não adotar release descontinuada sem atualizar decisão. Nenhuma dependência de runtime foi instalada.

Fontes consultadas em 10/12/2026: [Spring Boot 3.5](https://docs.spring.io/spring-boot/3.5/system-requirements.html), [springdoc](https://springdoc.org/), [Flutter plataformas](https://docs.flutter.dev/reference/supported-platforms), [ONNX Java](https://onnxruntime.ai/docs/get-started/with-java.html), [TwelveMonkeys](https://github.com/haraldk/TwelveMonkeys), [JavaCV](https://github.com/bytedeco/javacv), [LibRaw](https://www.libraw.org/about).

