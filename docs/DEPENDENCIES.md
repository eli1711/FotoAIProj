# Dependências da Fase 1

## Incremento 2b — motor de importação

Versões fixadas e resolvidas em 11/12/2026: TwelveMonkeys `imageio-jpeg` e `imageio-tiff` 3.14.0, com `imageio-core`, `imageio-metadata`, `common-lang`, `common-io` e `common-image` 3.14.0; metadata-extractor 2.22.0, com Adobe XMP Core 6.1.11. TwelveMonkeys e XMP Core usam BSD-3-Clause; metadata-extractor usa Apache-2.0, conforme POMs resolvidos e [TwelveMonkeys](https://github.com/haraldk/TwelveMonkeys) / [metadata-extractor](https://github.com/drewnoakes/metadata-extractor). Manter avisos e licenças nos pacotes distribuídos.

`image-engine` não possui Spring, JDBC ou APIs de conta em sua árvore. JUnit Jupiter 5.12.2 é dependência exclusiva de teste herdada do BOM. Reproduzir a resolução com `.\mvnw.cmd -B -ntp -pl image-engine dependency:tree '-DoutputFile=target/dependency-tree.txt'`. A resolução de dependências não comprova suporte aos formatos: a matriz depende do corpus e dos testes de ingestão.

Catálogo local: [SQLite JDBC](https://github.com/xerial/sqlite-jdbc/releases/tag/3.55.0.0) 3.55.0.0 fixado, licença Apache-2.0 e aviso legado `LICENSE.zentus` preservado no JAR. O artefato resolvido inclui DLLs Windows (x86_64/aarch64, além de outras arquiteturas) e dylibs macOS (x86_64/aarch64), conferidas por `jar tf`. O carregamento nativo e os testes de banco foram executados em Windows; a presença do dylib não comprova execução em macOS. Jackson Databind e SLF4J NOP seguem versões do BOM, sem Spring no worker; conferir a árvore final antes da distribuição.

Abertura de origens: [JNA](https://github.com/java-native-access/jna) 5.19.1 fixado para bindings Win32/Darwin; licença à escolha Apache-2.0 ou LGPL-2.1, adotada Apache-2.0 para distribuição, preservando NOTICE e avisos de terceiros. O adaptador não fornece operação de execução arbitrária ou escrita em originais.

Árvore Maven resolvida e verificada: Spring Security 6.5.11, PostgreSQL JDBC 42.7.11, JUnit Jupiter 5.12.2, Mockito 5.17.0 e Testcontainers 1.21.4. Relatório reproduzível com mvnw -pl backend dependency:tree; resultado local em backend/target/dependency-tree.txt.

Java 21, Spring Boot BOM 3.5.16 (Spring Web/Security/JPA/Hibernate/Batch/Validation, JUnit 5/Mockito/Testcontainers conforme BOM), springdoc 2.8.17, ArchUnit 1.4.1. Versões consultadas no Maven Central em 10/12/2026. Maven Wrapper fixa Maven 3.9.14. Licenças dos componentes Spring/Mockito/Testcontainers/springdoc/ArchUnit: Apache-2.0 ou MIT conforme artefato; driver PostgreSQL BSD-2-Clause, Hibernate LGPL-2.1. Conferir avisos transitivos antes de distribuição; nenhuma biblioteca de imagem/modelo adotada nesta fase.

Flutter 3.50.2 / Dart 3.14.2; Material UI 1.13.0 (Material 3 separado do SDK nesta versão), flutter_riverpod 3.5.0, Dio 5.11.1, GoRouter 18.2.0, supabase_flutter 2.18.4 e flutter_secure_storage 11.2.0. Versões diretas exatas em pubspec.yaml e transitivas em pubspec.lock; SDK fixado em .fvmrc e CI. Material/Flutter/Dart BSD-3-Clause, Riverpod/Dio/GoRouter MIT, supabase_flutter MIT, flutter_secure_storage BSD-3-Clause. O plugin Windows exige ATL como dependência de build. Licenças transitivas e do runtime Java devem acompanhar os instaladores da fase 8.

