# Presets

Formato próprio JSON versionado (design, ainda sem parser). Campos: schemaVersion, id, name, category, engineCompatibility, operations ordenadas, intensityPolicy, adaptive e provenance. Operação contém op permitido, parâmetros limitados e referência opcional de máscara/modelo. Não permitir código, caminhos livres, URLs de download ou nomes de classes executáveis.

Composição resolve operações em receita independente do preset fonte. Intensidade só interpola parâmetros com regra definida, em relação à identidade de cada operador; operações discretas como crop/flip não têm mistura numérica genérica. Ordem exibida e conflitos explicados; não aplicar média cega de balanço/curvas. Adaptativo acrescenta parâmetros calculados por foto e registra modelo/análise.

Importação valida JSON schema, tamanho, profundidade, versão e catálogo. Versões antigas com migração determinística; versões futuras rejeitadas com aviso. Exportação exclui identidade privada/caminhos e anexa licença dos presets fornecidos. Prévia e confirmação antes de aplicar em uma foto ou lote.

## Interoperabilidade progressiva

| Formato | Plano | Limite |
|---|---|---|
| JSON próprio | fase 4, contrato completo | parâmetros fora de catálogo rejeitados |
| XMP | fase 8, mapeamento explícito por namespace/versão | exposição de outro motor não implica pixels iguais; máscaras e funções proprietárias avisadas |
| CUBE LUT | fase 8, validar tamanho/domínio e interpolação | LUT não contém exposição adaptativa, máscaras ou correção óptica |
| DCP | avaliação fase 8 | perfil de câmera, não preset genérico; exige pipeline RAW/cor validado |

Presets iniciais autorais: esportiva, corrida diurna, corrida noturna, alto ISO, flash, retrato, casamento, evento interno, evento externo, natural, preto e branco, contraste suave, contraste intenso, cinema. Preset de redução inteligente só habilitado com modelo aprovado na fase 6; não publicar botão sem efeito. Cada preset terá receita, amostras licenciadas e avaliação visual.

Testes: round-trip JSON, versões, intensidades 0/1/intermediária, composição determinística, cópia de receita, importação inválida, parâmetros fora de limite e relatório de incompatibilidade. Prévia deve corresponder à receita aplicada e ser reversível.

