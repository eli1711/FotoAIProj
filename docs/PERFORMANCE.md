# Recursos, desempenho e custos

Todos os números de recursos e orçamento abaixo são estimativas de planejamento ou metas propostas, não medições desta máquina. CPU/RAM/GPU físicas não foram consultadas com sucesso. Nenhuma garantia de tempo por foto.

## Estimativa de memória e disco

Uma foto de 24 MP em RGB float32 consome 24.000.000 × 3 × 4 = 288 MB por buffer (aprox. 275 MiB). Quatro buffers usam cerca de 1,15 GB antes de tensores, decoder, JVM e nativos. Uma saída 4x em cada dimensão tem 16 vezes os pixels: cerca de 4,61 GB por buffer float32 RGB. Portanto super-resolução integral 4x não cabe de forma segura em 8 GB com múltiplos buffers.

| Perfil | Configuração inicial candidata | Gate |
|---|---|---|
| Econômico | CPU, um item integral, previews reduzidas, tiles quando equivalentes, heap worker até 768 MiB, cache limitado | alvo worker RSS <= 3 GiB e consumo total <= 6,5 GiB em máquina de 8 GiB; medir antes de confirmar suporte |
| Equilibrado | concorrência calculada por pixels e memória livre | só aumentar após testar pico e estabilidade |
| Alta qualidade | precisão/operadores completos, GPU se validada; não reduzir resolução silenciosamente | estimar memória, recusar se não couber; maior RAM pode ser necessária |

Esses limites de heap são ponto de partida, não garantia: OpenCV/ONNX alocam fora da JVM. O app precisa contabilizar RSS e buffers nativos, limitar threads internas além das tarefas e manter reserva do SO. Máquina de desenvolvimento com Docker/Supabase local e Flutter terá necessidade maior que o computador de execução; 16–32 GB é recomendação de capacidade a validar, não mínimo do produto.

Cenário ilustrativo: 1.000 originais de 25 MB = 25 GB; 1.000 JPEG finais de 8 MB = 8 GB; duas versões com/sem marca = 16 GB. Planejar mais temporários e cache, com verificação real de espaço antes de começar. TIFF pode ser muito maior. Modelos têm tamanho ainda desconhecido: exibir bytes do manifesto antes de baixar.

## Benchmark obrigatório

| Lote | Receita convencional | IA denoise | Memória / tempo / falhas |
|---|---|---|---|
| 10 | pendente | pendente | não medido |
| 100 | pendente | pendente | não medido |
| 500 | pendente | pendente | não medido |
| 1.000 | pendente | pendente | não medido |

Procedimento: corpus licenciado de resolução/formatos conhecidos, máquina de 8 GB sem GPU e outra de referência, versões fixas, execuções frias/quentes separadas, três repetições, tempo total e por item p50/p95, throughput, CPU, RSS máximo, memória nativa, IO, temperatura quando disponível, espaço temporário e falhas. Registrar dataset hash, configuração, número de threads, engine/modelo e ambiente. Medir navegação durante o lote e restart/crash.

Metas propostas para UX no hardware de referência a fixar antes da fase 3: feedback visual de comando <= 100 ms, atualização de controles sem esperar processamento e preview reduzida p95 <= 1 s para receita convencional em imagem de referência de 24 MP. Operadores pesados mostram progresso/cancelamento. Não exigir exportação integral nesses tempos; se a meta falhar, registrar e revisar com aprovação em vez de inventar resultado.

## Estimativa de custo operacional mensal

Moeda USD, referência em 10/12/2026. Não inclui desenvolvimento, tributos, câmbio, aquisição de hardware ou contas Apple/Windows. Nenhum recurso foi contratado.

| Cenário | Estimativa / fórmula | Condições |
|---|---|---|
| Desenvolvimento local | software sem tarifa de chamada; energia, disco e internet próprios | Supabase local depende de Docker e RAM suficiente |
| Piloto com Supabase Free | US$ 0 de plano Supabase dentro dos limites | não assumir SLA; política de pausa/limites pode inviabilizar produção |
| Produção inicial de metadados | Supabase Pro a partir de US$ 25/mês + orçamento de planejamento US$ 10–40/mês para backend, logs/domínio conforme fornecedor | faixa de backend não é cotação; total indicativo US$ 35–65 antes de excessos e serviços adicionais |
| Fotos locais | sem tarifa de armazenamento remoto de imagem | custo de disco, backup e energia do fotógrafo |
| Processamento remoto | horas CPU/GPU × tarifa + GB armazenado × tarifa + GB transferido × tarifa | cotar provedor e região antes de ativar |
| APIs externas | soma de unidades/tokens/imagens por modelo × preço vigente | não selecionadas; custo desconhecido bloqueia execução sem decisão |
| Denoise local | potência adicional kW × horas × tarifa local | medir consumo/tempo; não presumir custo zero |

Sensibilidade: 1.000 fotos × 25 MB = 25 GB de upload, antes de resultados e retries. Não migrar fotos para nuvem por conveniência: metadados têm custo muito menor. Reservar orçamento de IA por lote, reconciliar uso, limites por projeto/mês e hard stop antes de exceder. O teto financeiro exato depende do proprietário.

Preço Supabase consultado na [página oficial](https://supabase.com/pricing): Free US$ 0, Pro a partir de US$ 25/mês. Revalidar limites, excedentes, crédito de compute e condições no momento de contratar; não tratar plano inicial como custo total.

