# Spec Delta

## Purpose

Editar imagens por receitas reversíveis e versionadas, mantendo os originais intactos e a coerência fotográfica entre prévia e entrega.

## ADDED Requirements

### Requirement: RF-EDIT-001 Original imutável e receita
O sistema MUST preservar os bytes dos originais e persistir ajustes separadamente, com identificação do original, versão do motor, modelos, parâmetros e preset. Alterações convencionais e generativas SHALL ser distinguidas. Fase 3.

#### Scenario: Ajustar e exportar
- **GIVEN** o hash de um original importado
- **WHEN** ajustes forem aplicados, desfeitos e exportados
- **THEN** o hash do original permanecerá igual e cada saída poderá ser associada à receita utilizada

### Requirement: RF-EDIT-002 Iluminação
O editor SHALL oferecer exposição EV, brilho, contraste, realces, sombras, brancos, pretos e correção de sub/superexposição; curvas tonais SHALL integrar a expansão profissional. Recuperação MUST limitar-se aos detalhes disponíveis. Fases 3 e 8.

#### Scenario: Altas luzes recortadas
- **WHEN** o fotógrafo reduzir realces de uma imagem com áreas sem informação
- **THEN** a prévia refletirá os ajustes sem alegar recuperação de detalhes inexistentes

### Requirement: RF-EDIT-003 Cor
O editor SHALL oferecer temperatura, matiz, balanço de branco, saturação e preto e branco; vibração, HSL, correção seletiva, graduação e curvas RGB SHALL integrar a expansão profissional. Fases 3 e 8.

#### Scenario: Cor controlada
- **WHEN** temperatura e saturação forem alteradas por slider ou campo numérico
- **THEN** ambos os controles refletirão os mesmos valores válidos e a prévia exibirá a receita correspondente

### Requirement: RF-EDIT-004 Detalhes
O editor SHALL oferecer nitidez e redução convencional de ruído de luminância e cromático com intensidade; claridade, textura, preservação de detalhes e controle de halos SHALL integrar a expansão profissional. Fases 3 e 8.

#### Scenario: Intensidade reversível
- **WHEN** o fotógrafo reduzir ruído e depois zerar sua intensidade
- **THEN** o efeito será removido da receita sem recompressão ou perda acumulativa no original

### Requirement: RF-EDIT-005 Geometria e óptica
O editor SHALL oferecer corte, rotação, espelhamento e endireitamento; perspectiva, distorção de lente, aberração cromática e vinheta SHALL ser habilitados com parâmetros ou perfis compatíveis identificados. Fases 3 e 8.

#### Scenario: Lente sem perfil
- **WHEN** o fotógrafo solicitar correção óptica sem perfil compatível
- **THEN** o sistema informará a indisponibilidade de correção automática e permitirá ajuste manual suportado sem inventar perfil

### Requirement: RF-EDIT-006 Ajustes localizados
O editor SHALL oferecer pincel, máscaras refináveis, gradientes linear e radial, seleção de área e ajustes locais de exposição, cor e nitidez. Máscaras MUST manter coordenadas coerentes após transformações geométricas. Fase 7.

#### Scenario: Máscara e corte
- **WHEN** uma receita com máscara for recortada ou rotacionada
- **THEN** a máscara acompanhará a transformação de forma consistente na prévia e na exportação

### Requirement: RF-EDIT-007 Comparação e histórico
O editor SHALL oferecer histograma RGB, indicadores de recorte, antes/depois, lado a lado, divisor interativo, desfazer/refazer, restauração, histórico e cópia/colagem de ajustes; desktop SHALL oferecer atalhos documentados. Fase 3.

#### Scenario: Desfazer e ramificar
- **WHEN** o fotógrafo desfizer uma alteração e criar outra
- **THEN** o histórico preservará versões persistidas e a sequência ativa de refazer será invalidada sem perder o original

### Requirement: RF-EDIT-008 Pipeline reprodutível
Prévia e exportação SHALL usar a mesma ordem lógica de transformações e versões; processamento MUST respeitar perfis de cor e precisão, evitando JPEG intermediário. Determinismo SHALL ser definido por motor e ambiente identificados. Fase 3.

#### Scenario: Prévia desatualizada
- **WHEN** uma prévia lenta de versão anterior chegar após um ajuste novo
- **THEN** será descartada da visualização ativa e a exportação utilizará a versão explicitamente selecionada

#### Scenario: Codec ou perfil incompatível
- **WHEN** a receita exigir profundidade ou perfil que o codec não suporte
- **THEN** o sistema informará a incompatibilidade antes da exportação e não converterá silenciosamente para qualidade inferior

