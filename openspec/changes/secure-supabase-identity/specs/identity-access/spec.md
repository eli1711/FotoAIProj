# Spec Delta

## Purpose

Autenticar fotógrafos e disponibilizar seus perfis com sessões seguras e isolamento explícito no serviço e no banco desde a Fase 1.

## ADDED Requirements

### Requirement: F1-AUTH-001 Conta e sessão
O cliente SHALL oferecer cadastro, confirmação, login, refresh, logout e recuperação de senha por código de e-mail, armazenando sessão e verificador em cofre do sistema. Erros MUST ser explícitos sem registrar credenciais.

#### Scenario: Recuperar senha
- **WHEN** o usuário solicitar recuperação, validar o código do e-mail e escolher nova senha
- **THEN** o provedor atualizará a senha e o cliente permitirá nova autenticação sem executar comandos arbitrários

#### Scenario: Logout
- **WHEN** o fotógrafo sair
- **THEN** a sessão renovável será revogada no provedor, credenciais locais serão removidas e rotas privadas ficarão inacessíveis

### Requirement: F1-AUTH-002 Validação de tokens
O backend MUST rejeitar token sem assinatura válida, emissor/audiência esperados, expiração válida e subject UUID. Somente tokens de usuário autenticado poderão acessar recursos privados.

#### Scenario: Token adversarial
- **WHEN** uma chamada usar token adulterado, expirado, sem expiração, de outra audiência/emissor ou subject inválido
- **THEN** o backend responderá 401 sem persistir nem consultar dados privados

### Requirement: F1-AUTH-003 Perfil próprio
O backend SHALL consultar/criar e editar somente o perfil associado ao titular verificado; campos de identidade/propriedade MUST NOT ser alteráveis pelo corpo da requisição. Nome e identificação profissional SHALL ter validação.

#### Scenario: Tentativa cruzada
- **GIVEN** duas contas A e B
- **WHEN** A tentar alterar identificador ou enviar proprietário B no corpo
- **THEN** a alteração será recusada e o perfil de B permanecerá intacto

### Requirement: F1-AUTH-004 Isolamento persistente
O banco MUST restringir o runtime a registros do contexto transacional validado, sem privilégios administrativos ou DDL; conexão reutilizada MUST NOT herdar identidade anterior. Mutações SHALL gerar auditoria sem tokens.

#### Scenario: Reutilizar conexão
- **WHEN** transações de A, B e sem contexto usarem a mesma conexão do pool
- **THEN** cada usuário verá apenas seus registros e a transação sem contexto não verá registros privados
