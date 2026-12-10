# Spec Delta

## Purpose

Manter a evolução do PhotoAI Studio orientada a especificações revisáveis e entregas incrementais, com autorização expressa entre fases.

## ADDED Requirements

### Requirement: GOV-001 Especificação antes de código
Toda funcionalidade MUST possuir requisito e cenário correspondentes antes da implementação; decisões arquiteturais SHALL registrar contexto, alternativas, decisão e consequências. Mudanças incrementais SHALL declarar dependências e testes próprios. Fases 0–9.

#### Scenario: Nova funcionalidade
- **WHEN** uma implementação não corresponder a requisito aprovado
- **THEN** seu escopo será proposto em nova mudança ou revisão de planejamento antes de editar código

### Requirement: GOV-002 Gates de aprovação
A fase 0 SHALL entregar planejamento completo e aguardar aprovação expressa para a fase 1. Cada fase subsequente SHALL apresentar testes, requisitos validados, tarefas atualizadas, alterações, problemas e limitações e aguardar aprovação antes da próxima. Fases 0–9.

#### Scenario: Planejamento pronto
- **WHEN** os artefatos da fase 0 estiverem validados
- **THEN** o trabalho encerrará no planejamento e nenhuma implementação começará sem nova autorização

### Requirement: GOV-003 Integridade das tarefas
Tarefas de implementação MUST permanecer pendentes até existir implementação funcional e validação documentada. Status de arquivo de planejamento completo MUST NOT ser apresentado como produto implementado. Fases 0–9.

#### Scenario: Artefatos completos
- **WHEN** proposta, specs, design e tarefas existirem sem código
- **THEN** somente o planejamento será declarado concluído e tarefas de implementação continuarão desmarcadas

### Requirement: GOV-004 Documentação
O projeto SHALL manter README e guias de arquitetura, requisitos, banco, API, imagens, IA, presets, lotes, worker, segurança, implantação, testes, desempenho, usuário e roadmap. Instruções operacionais MUST distinguir comandos futuros de comandos efetivamente disponíveis. Fases 0–9.

#### Scenario: Projeto ainda sem executáveis
- **WHEN** o guia de instalação for publicado na fase 0
- **THEN** pré-requisitos e procedimentos planejados serão identificados e nenhuma instrução alegará backend ou app já executável

### Requirement: GOV-005 Dependências e produção
Adoção de dependências SHALL registrar compatibilidade, versão e licença; serviço complementar em outra linguagem, migrações destrutivas, alterações em produção e uso pago MUST exigir autorização prévia específica. Fases 1–9.

#### Scenario: Modelo exige outro runtime
- **WHEN** a avaliação concluir que a operação precisa de serviço não Java
- **THEN** justificativa, custo e alternativa serão apresentados e a integração aguardará aprovação antes de ser introduzida

