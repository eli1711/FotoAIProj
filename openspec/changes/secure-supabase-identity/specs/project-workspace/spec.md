# Spec Delta

## Purpose

Persistir preferências básicas da conta para que nome, tema e perfil de desempenho sejam configuráveis sem compartilhar caminhos locais entre dispositivos.

## ADDED Requirements

### Requirement: F1-SET-001 Preferências próprias
O fotógrafo SHALL consultar e alterar tema escuro/claro/sistema e perfil econômico/equilibrado/alta qualidade da própria conta. Campos desconhecidos ou caminhos locais MUST ser rejeitados.

#### Scenario: Conta isolada
- **WHEN** A alterar seu tema e B consultar suas próprias configurações
- **THEN** B manterá suas preferências e a alteração de A será auditada

