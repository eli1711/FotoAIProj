# Spec Delta

## Purpose

Garantir que cada fotógrafo controle sua conta e acesse exclusivamente os próprios dados, com sessões verificadas e ações auditáveis.

## ADDED Requirements

### Requirement: RF-AUTH-001 Ciclo de conta
O sistema SHALL oferecer cadastro, login, logout, recuperação de senha e renovação de sessão, sem expor credenciais em respostas ou logs. Fase 1.

#### Scenario: Sessão e recuperação
- **GIVEN** um cadastro válido e acesso ao e-mail informado
- **WHEN** o fotógrafo autenticar, renovar a sessão, recuperar a senha ou sair
- **THEN** cada fluxo terá resultado explícito, tokens serão armazenados com segurança e logout removerá credenciais do dispositivo e revogará a sessão renovável

### Requirement: RF-AUTH-002 Validação de identidade
Toda operação protegida SHALL validar assinatura, emissor, audiência esperada, expiração e identidade do token; claims editáveis pelo usuário MUST NOT definir privilégios. Fase 1.

#### Scenario: Token inválido
- **WHEN** uma chamada apresentar assinatura inválida, emissor incorreto, audiência indevida ou token expirado
- **THEN** o acesso será negado com 401, sem executar a operação

### Requirement: RF-AUTH-003 Isolamento por proprietário
O sistema MUST autorizar acesso por proprietário em todos os recursos, suas relações, arquivos, progresso, pesquisas e operações assíncronas. Restrições no banco não substituem autorização na aplicação. Fase 1.

#### Scenario: Acesso cruzado
- **GIVEN** fotógrafos A e B com projetos distintos
- **WHEN** A consultar, alterar, exportar ou acompanhar um recurso de B inclusive por identificador conhecido
- **THEN** o recurso não será divulgado nem modificado e a resposta será 404 para evitar enumeração

#### Scenario: Alterar proprietário
- **WHEN** A enviar seu token com proprietário B no corpo ou vincular uma foto própria ao projeto de B
- **THEN** a operação será rejeitada e nenhuma relação cruzada será persistida

### Requirement: RF-AUTH-004 Perfil profissional
O fotógrafo SHALL consultar e editar seu nome, identificação profissional e preferências sem alterar sua identidade autenticada ou privilégios. Fase 1.

#### Scenario: Perfil próprio
- **WHEN** o fotógrafo salvar nome e preferências válidos
- **THEN** seu perfil será atualizado e as configurações de outros fotógrafos permanecerão intactas

### Requirement: RF-AUTH-005 Exclusão e privacidade
O sistema SHALL oferecer consulta, exportação e solicitação de exclusão de dados pessoais, com escopo, retenção e efeitos sobre backups informados; arquivos originais locais MUST NOT ser excluídos automaticamente. Fase 9.

#### Scenario: Exclusão de conta
- **WHEN** o titular confirmar a exclusão após visualizar o escopo
- **THEN** sessões serão revogadas, dados sincronizados e cópias remotas seguirão a política de retenção informada e originais locais serão preservados

