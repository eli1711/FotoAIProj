# Spec Delta

## Purpose

Disponibilizar uma fundação executável, configurável e verificável para os clientes e serviços do PhotoAI Studio, sem simular recursos fotográficos futuros.

## ADDED Requirements

### Requirement: F1-BASE-001 Inicialização segura
O backend SHALL expor saúde sem dados privados e proteger todos os recursos de domínio por padrão. Configuração de autenticação e banco MUST vir do ambiente e não poderá cair em modo permissivo por ausência de configuração.

#### Scenario: Chamada não autenticada
- **WHEN** um cliente chamar um recurso de domínio sem token
- **THEN** receberá 401 sem consultar dados privados

### Requirement: F1-BASE-002 Cliente configurável
O cliente SHALL apresentar nome configurável, temas Material 3, navegação e estados explícitos para configuração ausente, carregamento e falha. MUST NOT apresentar funções futuras como implementadas.

#### Scenario: Configuração ausente
- **WHEN** o aplicativo iniciar sem URL e chave pública do Supabase
- **THEN** mostrará instruções de configuração sem criar sessão fictícia ou falhar sem mensagem

### Requirement: F1-BASE-003 Verificação reproduzível
A fundação SHALL incluir builds Java 21 e Flutter versionados, verificações de fronteiras arquiteturais e CI por plataforma; resultados indisponíveis MUST ser reportados como pendentes.

#### Scenario: Ambiente sem macOS
- **WHEN** os testes forem executados em Windows
- **THEN** resultados Windows serão registrados e o build macOS permanecerá pendente até execução em host compatível

