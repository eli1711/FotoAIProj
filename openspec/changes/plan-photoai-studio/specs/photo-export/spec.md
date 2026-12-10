# Spec Delta

## Purpose

Entregar arquivos editados na pasta escolhida pelo fotógrafo com nomes previsíveis, metadados controlados e proteção absoluta dos originais.

## ADDED Requirements

### Requirement: RF-EXP-001 Entrega local organizada
O sistema MUST exportar fotos concluídas no destino escolhido, criando Editadas, Relatorios e Presets por projeto; Originais SHALL existir somente se o usuário solicitar cópia. Relatório SHALL identificar êxitos e falhas e a receita/preset utilizado. Fase 5.

#### Scenario: Exportar projeto
- **GIVEN** fotos editadas e um destino autorizado
- **WHEN** o fotógrafo confirmar a exportação
- **THEN** todas as fotos bem-sucedidas serão salvas na estrutura configurada, com relatório de resultados e sem duplicar originais por padrão

### Requirement: RF-EXP-002 Nomeação e colisão
O sistema SHALL compor nomes com fotógrafo, evento, data, prefixo, sufixo, original, sequência e projeto; SHALL sanitizar caminhos e reservar nomes deterministicamente. Originais e arquivos existentes MUST NOT ser sobrescritos. Fase 5.

#### Scenario: Concorrência e nomes inválidos
- **WHEN** dois itens gerarem o mesmo nome ou incluírem separadores, nome reservado ou travessia de diretório
- **THEN** os nomes serão normalizados, diferenciados sem sobrescrita e registrados no relatório

### Requirement: RF-EXP-003 Formatos e qualidade
A exportação SHALL oferecer JPEG, PNG e TIFF nas variantes validadas; WEBP SHALL ser habilitado após validação do encoder. O fotógrafo SHALL escolher compressão, resolução, dimensões máximas, cor, ICC, EXIF, GPS, redimensionamento, nitidez e limite de tamanho. Fases 5 e 8.

#### Scenario: Limite incompatível
- **WHEN** o tamanho máximo exigir qualidade inferior ao limite escolhido ou formato incompatível com ICC/profundidade
- **THEN** o sistema explicará o conflito e solicitará ajuste, sem reduzir qualidade silenciosamente

### Requirement: RF-EXP-004 Perfis
O sistema SHALL fornecer perfis editáveis para Instagram, redes sociais, venda esportiva, impressão, cliente e arquivo de alta resolução. Cada perfil MUST mostrar seus parâmetros reais, sem garantir compatibilidade eterna com plataformas externas. Fase 5.

#### Scenario: Revisar perfil
- **WHEN** o fotógrafo escolher um perfil de impressão
- **THEN** dimensões, compressão, resolução física e perfil de cor serão apresentados antes da confirmação

### Requirement: RF-EXP-005 Marca-d'água
O sistema SHALL aceitar PNG transparente ou texto com posição, tamanho, opacidade e margens, salvar perfil e gerar versões com e sem marca-d'água em lote. Fase 5.

#### Scenario: Duas versões
- **WHEN** o fotógrafo selecionar saída com e sem marca-d'água
- **THEN** cada foto terá dois arquivos distintos identificados e o original permanecerá intacto

### Requirement: RF-EXP-006 Escrita recuperável
O sistema MUST confirmar exportação somente após gravação íntegra; falta de espaço, remoção do volume e interrupções SHALL manter itens retomáveis, sem apresentar arquivos parciais como completos. Fase 5.

#### Scenario: Disco cheio
- **WHEN** o espaço acabar durante gravação
- **THEN** o item será marcado com falha, o temporário será identificado para limpeza segura e a retomada não sobrescreverá arquivos completos

### Requirement: RF-EXP-007 Resultados remotos
Quando houver processamento remoto autorizado, o aplicativo SHALL baixar resultados privados com autorização temporária, verificar integridade e efetivar a entrega local. Expiração do link MUST permitir renovação autenticada. Fase 8.

#### Scenario: Download interrompido
- **WHEN** o download cair ou seu link expirar
- **THEN** o item continuará pendente para retomada autorizada e não será marcado EXPORTED antes da gravação local validada

