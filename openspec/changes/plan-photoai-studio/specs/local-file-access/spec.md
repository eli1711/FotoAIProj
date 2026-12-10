# Spec Delta

## Purpose

Manter fotografias e caminhos sob controle do dispositivo, permitindo processamento local seguro sem atribuir ao servidor acesso ao disco do fotógrafo.

## ADDED Requirements

### Requirement: RF-LOC-001 Permissões por diretório
O aplicativo SHALL obter seleção explícita de diretórios e conceder ao worker somente leitura das origens e escrita dos destinos autorizados; operações arbitrárias de leitura, escrita ou execução MUST NOT ser expostas. Fases 2 e 5.

#### Scenario: Tentativa de escapar da raiz
- **WHEN** uma requisição contiver travessia de diretório, link simbólico ou junction que leve para fora da raiz autorizada
- **THEN** a operação será rejeitada após resolução real do caminho e nenhum arquivo externo será acessado

### Requirement: RF-LOC-002 Worker autenticado
O worker local MUST aceitar apenas clientes pareados, validar sessão e escopo, restringir conexão local por padrão e permitir revogação do pareamento. Conhecer uma porta ou identificador MUST NOT conceder acesso. Fase 5.

#### Scenario: Aplicativo malicioso local
- **WHEN** outro processo chamar o worker sem credencial ou reutilizar autorização expirada
- **THEN** a operação será negada sem revelar caminhos ou conteúdo

### Requirement: RF-LOC-003 Catálogo por dispositivo
Caminhos absolutos, permissões persistentes e vínculos de volumes SHALL permanecer no dispositivo; dados sincronizados SHALL usar identificadores opacos. Relocalização MUST verificar identidade do arquivo antes de reutilizar ajustes. Fase 2.

#### Scenario: Outro computador
- **WHEN** o fotógrafo sincronizar o projeto em outro computador
- **THEN** verá metadados permitidos e arquivos não vinculados, sem receber caminhos privados do primeiro computador, e poderá relocalizar os originais

### Requirement: RF-LOC-004 Continuidade local
Projetos previamente autorizados SHALL permitir edição convencional e exportação local durante indisponibilidade de rede usando catálogo e receitas locais; operações de conta e sincronização SHALL aguardar reconexão e reautenticação quando necessária. Fase 5.

#### Scenario: Sessão de nuvem expirada offline
- **WHEN** a sessão remota expirar durante edição local previamente autorizada
- **THEN** dados locais permanecerão disponíveis ao perfil local desbloqueado e nenhuma chamada remota será autorizada até nova autenticação

### Requirement: RF-LOC-005 Mobile e pareamento
Mobile SHALL usar permissões e destinos próprios da plataforma e informar que processamento Java integral depende de desktop pareado ou serviço remoto autorizado. Pareamento de rede MUST exigir ação explícita, canal protegido e escopo revogável. Fases 8–9.

#### Scenario: Celular sem executor
- **WHEN** o usuário solicitar processamento sem desktop pareado e sem consentimento remoto
- **THEN** o app informará a dependência e preservará a receita pendente, sem enviar fotos automaticamente

### Requirement: RF-LOC-006 Sincronização de metadados
O sistema SHALL sincronizar metadados e receitas com identificadores estáveis, operações idempotentes e detecção de conflito; originais e miniaturas MUST NOT ser enviados implicitamente. Fase 5.

#### Scenario: Edições concorrentes
- **WHEN** dois dispositivos alterarem a mesma versão offline e sincronizarem
- **THEN** ambas as versões serão preservadas e o usuário resolverá o conflito antes de substituir a versão ativa

