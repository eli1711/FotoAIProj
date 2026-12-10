# Spec Delta

## Purpose

Oferecer análise e melhorias técnicas de fotografias com controles explícitos, preservação de características e limites de qualidade visíveis.

## ADDED Requirements

### Requirement: RF-IA-001 Análise automática
O sistema SHALL estimar exposição, ruído, desfoque, iluminação, dominância de cor, contraste, balanço de branco, presença de pessoas/objetos e qualidade técnica, mostrando sugestões antes de editar. Estimativas MUST indicar incerteza e capacidades indisponíveis. Fase 6.

#### Scenario: Sugestões sem aplicação
- **WHEN** o fotógrafo analisar uma imagem
- **THEN** receberá achados e sugestões rastreáveis à versão do analisador sem modificar a receita até confirmação

### Requirement: RF-IA-002 Redução inteligente de ruído
O sistema SHALL reduzir ruído de alto ISO, noite, interiores, esportes e flash com intensidade ajustável e comparação; SHALL avaliar textura de pele, cabelo, roupas, rostos, contornos e cenário, sem tratar detalhes estimados como recuperados. Fase 6.

#### Scenario: Comparação de textura
- **GIVEN** uma fotografia ruidosa de alto ISO
- **WHEN** o fotógrafo ajustar a intensidade de redução
- **THEN** a prévia permitirá inspecionar detalhes e confirmar ou rejeitar o resultado antes de persistir a receita

### Requirement: RF-IA-003 Iluminação automática
O sistema SHALL sugerir equilíbrio de luz, sombras, contraste, iluminação desigual, flash e rostos preservando aparência natural e detalhes disponíveis. Fase 6.

#### Scenario: Rosto sob flash
- **WHEN** o fotógrafo solicitar correção de flash excessivo
- **THEN** verá a prévia e os limites de recuperação sem alteração de identidade facial ou promessa de recuperar pixels saturados

### Requirement: RF-IA-004 Balanço inteligente
O sistema SHALL detectar e sugerir correção de dominâncias de luz artificial, fluorescente, flash, noite e luz mista; aplicação automática SHALL depender de confirmação individual ou de lote. Fase 6.

#### Scenario: Luz mista
- **WHEN** uma cena apresentar fontes de temperaturas diferentes
- **THEN** a sugestão informará a limitação da correção global e permitirá revisão de intensidade antes de aplicar

### Requirement: RF-IA-008 Nitidez inteligente
O sistema SHALL melhorar definição e atenuar desfoque leve com comparação e intensidade, avaliando halos e preservação facial; MUST NOT prometer recuperar detalhes não capturados. Fase 7.

#### Scenario: Desfoque forte
- **WHEN** a entrada exceder a capacidade validada de correção
- **THEN** o sistema informará a limitação e permitirá rejeitar o resultado sem substituir o original

### Requirement: RF-IA-010 Seleção assistida
O sistema SHALL sugerir desfoque, duplicidade, similaridade, olhos fechados, sequências e melhores fotos por qualidade técnica, mantendo a decisão humana. Exclusão automática MUST NOT ocorrer. Fase 8.

#### Scenario: Melhor foto sugerida
- **WHEN** uma sequência for classificada
- **THEN** o fotógrafo verá sugestões explicadas e todas as fotos continuarão disponíveis até ação explícita

