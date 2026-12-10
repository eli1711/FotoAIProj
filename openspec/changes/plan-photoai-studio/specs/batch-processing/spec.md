# Spec Delta

## Purpose

Processar grandes lotes com consumo limitado de recursos, progresso confiável e retomada segura após falhas individuais ou interrupções.

## ADDED Requirements

### Requirement: RF-BAT-001 Escopo e receita do lote
O sistema SHALL processar seleção múltipla ou projeto completo com preset, ajustes sincronizados, IA ou combinação; SHALL congelar a receita por item no início e permitir ignorar fotos já concluídas com a mesma receita. Fase 5; IA na fase 6.

#### Scenario: Receita alterada durante execução
- **WHEN** o fotógrafo editar o preset após iniciar um lote
- **THEN** os itens existentes manterão a receita congelada e novos parâmetros exigirão nova execução explícita

### Requirement: RF-BAT-002 Estados individuais
Cada execução de fotografia SHALL registrar PENDING, QUEUED, PROCESSING, COMPLETED, FAILED ou CANCELLED e a exportação bem-sucedida SHALL ser identificada como EXPORTED sem apagar o histórico de processamento. Fase 5.

#### Scenario: Falha isolada
- **GIVEN** um lote de 500 fotos com um arquivo corrompido
- **WHEN** o processamento alcançar esse item
- **THEN** ele será marcado FAILED com motivo e as demais fotos continuarão

### Requirement: RF-BAT-003 Controle e retomada
O fotógrafo SHALL cancelar, retomar pendências e repetir falhas; pausa SHALL ocorrer em limites seguros e indicar quando um operador não é interrompível. Retomada MUST evitar execução simultânea ou confirmação duplicada do mesmo item. Fase 5.

#### Scenario: Interrupção abrupta
- **WHEN** o worker encerrar com itens PROCESSING e reiniciar
- **THEN** itens sem resultado confirmado serão reconciliados e recolocados na fila, sem duplicar resultados concluídos

#### Scenario: Cancelar operação nativa
- **WHEN** o cancelamento chegar durante operador não interrompível
- **THEN** a interface indicará cancelamento solicitado, nenhum novo item começará e o item atual só encerrará no próximo limite seguro

### Requirement: RF-BAT-004 Recursos limitados
O sistema MUST limitar concorrência, fila e memória, processar sob demanda ou em blocos quando necessário e liberar recursos nativos; o usuário SHALL configurar simultaneidade dentro do limite seguro detectado. Fase 5.

#### Scenario: Máquina com 8 GB
- **WHEN** um lote de 500 imagens exceder a estimativa segura para a concorrência escolhida
- **THEN** a concorrência será reduzida ou a tarefa recusada com explicação, sem carregar todas as imagens integrais nem reduzir silenciosamente a qualidade

### Requirement: RF-BAT-005 Progresso verificável
O sistema SHALL mostrar total, processadas, restantes, falhas, canceladas, percentual, tempo decorrido, ETA quando estimável e logs resumidos. Reconexão MUST recuperar o estado persistido e não depender só de eventos em memória. Fase 5.

#### Scenario: Reconexão
- **WHEN** a conexão de acompanhamento cair e voltar
- **THEN** o painel recuperará contagens persistidas coerentes, indicará a atualização e permitirá repetir os itens falhos

