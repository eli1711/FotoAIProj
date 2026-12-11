# Dependências da Fase 1

Árvore Maven resolvida e verificada: Spring Security 6.5.11, PostgreSQL JDBC 42.7.11, JUnit Jupiter 5.12.2, Mockito 5.17.0 e Testcontainers 1.21.4. Relatório reproduzível com mvnw -pl backend dependency:tree; resultado local em backend/target/dependency-tree.txt.

Java 21, Spring Boot BOM 3.5.16 (Spring Web/Security/JPA/Hibernate/Batch/Validation, JUnit 5/Mockito/Testcontainers conforme BOM), springdoc 2.8.17, ArchUnit 1.4.1. Versões consultadas no Maven Central em 10/12/2026. Maven Wrapper fixa Maven 3.9.14. Licenças dos componentes Spring/Mockito/Testcontainers/springdoc/ArchUnit: Apache-2.0 ou MIT conforme artefato; driver PostgreSQL BSD-2-Clause, Hibernate LGPL-2.1. Conferir avisos transitivos antes de distribuição; nenhuma biblioteca de imagem/modelo adotada nesta fase.

Flutter 3.50.2 / Dart 3.14.2; Material UI 1.13.0 (Material 3 separado do SDK nesta versão), flutter_riverpod 3.5.0, Dio 5.11.1, GoRouter 18.2.0, supabase_flutter 2.18.4 e flutter_secure_storage 11.2.0. Versões diretas exatas em pubspec.yaml e transitivas em pubspec.lock; SDK fixado em .fvmrc e CI. Material/Flutter/Dart BSD-3-Clause, Riverpod/Dio/GoRouter MIT, supabase_flutter MIT, flutter_secure_storage BSD-3-Clause. O plugin Windows exige ATL como dependência de build. Licenças transitivas e do runtime Java devem acompanhar os instaladores da fase 8.

