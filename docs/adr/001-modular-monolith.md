# ADR-001 — Monólito modular Java

Status: Proposto. Data: 10/12/2026.

## Contexto

Projeto greenfield com transações, usuários e processamento relacionados; time e escala ainda não conhecidos.

## Decisão

Java 21, Spring Boot e Maven em módulos de domínio/aplicação/adaptadores, sem dependência de controllers no domínio. Image-engine compartilhado entre backend e worker.

## Alternativas consideradas

Microsserviços trazem operação e consistência distribuída cedo demais; backend único sem fronteiras dificulta evolução.

## Consequências e validação

Deploy central simples e contratos de módulos testáveis; disciplina e testes de arquitetura impedem acoplamento. Extrair execução só quando escala medida justificar.

Revisar com os requisitos relacionados em ../../openspec/changes/plan-photoai-studio/specs e gates em ../TESTING.md. Aceitação deste ADR depende da revisão do plano; mudanças posteriores exigem novo registro ou substituição explícita.

