# Avaliação de IA e provedores

Status: comparação documental em 10/12/2026. Nenhum peso baixado, convertido ou executado. Qualidade, tempo, memória, resolução máxima e ONNX abaixo são hipóteses a validar, não benchmarks.

## Modelos candidatos

| Modelo | Uso | Adequação e limitações | Java/ONNX | Licenciamento observado / gate |
|---|---|---|---|---|
| DnCNN | baseline de redução de ruído | arquitetura de referência para ruído; generalização para alto ISO real precisa corpus | conversão e paridade não verificadas | licença de código/peso exatos pendente; não liberar comercialmente sem comprovação |
| FFDNet | denoise condicionado pelo nível de ruído | controle de nível interessa à UI; mapa de ruído e cor precisam validação | pré/pós-processamento e export não verificados | licença do artefato pendente; repositório consultado não bastou para concluir |
| DRUNet / DPIR | denoise e restauração | candidato para qualidade; comparar pele, cabelos, textura e tiling | validar tensores, padding, operadores e CPU | repositório DPIR MIT; confirmar termos dos pesos/dados separadamente |
| Restormer | denoise e desfoque | candidato de maior complexidade; risco de memória em 8 GB | não pressupor export/paridade automática | código MIT; pesos e datasets específicos sob revisão |
| Segment Anything | máscara por pontos/caixas | segmenta, não remove objetos nem classifica toda cena por si só | repositório descreve exportação ONNX do decoder; encoder e fluxo completo precisam validação Java | código Apache-2.0; manifesto deve confirmar licença do checkpoint |
| LaMa | inpainting | reconstrói fundo estimado; risco de artefatos e operadores Fourier | conversão ONNX e suporte dos operadores não comprovados | código Apache-2.0; validar pesos, dependências e dataset |
| Real-ESRGAN | super-resolução | detalhe estimado; checar 2x/4x por checkpoint, rosto e textura | candidato após conversão e teste de tiles | código BSD-3-Clause; pesos específicos e dados exigem registro próprio |

Escolha recomendada: começar por análise convencional e comparação de DnCNN/FFDNet/DRUNet; selecionar no máximo um modelo de denoise na fase 6 após revisão de licença e corpus real. Restormer é candidato de alta qualidade, não padrão presumido para 8 GB. Não treinar modelos nesta iniciativa inicial.

## Matriz de executores

| Executor | Capacidades | Custo | Tempo/resolução | GPU/offline | Política |
|---|---|---|---|---|---|
| Convencional OpenCV | ajustes e análise técnica implementados no catálogo | sem taxa por chamada; energia e manutenção | a medir; limite por pixels/buffers configurado | CPU/offline; GPU opcional futura | imagens locais |
| ONNX local | somente operações do modelo instalado | sem API; armazenamento/energia | a medir por modelo/hardware | CPU inicial; GPU só por provider validado; offline após instalar | imagens locais, manifesto auditado |
| Java remoto próprio | mesmo motor versionado, operações habilitadas | compute + storage + tráfego | a medir, fila e resolução limitadas | GPU opcional; precisa rede | upload autorizado, storage privado e retenção |
| OpenAI / Google Gemini | candidatos opcionais, nenhuma capacidade atribuída sem consulta ao modelo/endpoint vigente | preço e limites não cotados | desconhecidos até seleção | sem garantia offline | contrato, região, retenção e consentimento antes de usar |
| Hugging Face / Replicate | hospedar/consumir modelos específicos, não um catálogo uniforme | preço por endpoint/modelo a cotar | desconhecidos até seleção | depende do modelo e modalidade | termos de plataforma e de cada modelo separados |

Hugging Face como origem de artefatos não autoriza inferência remota ou licença comercial; Replicate como execução não torna o modelo adequado à fotografia. Não ativar provedores por mera presença de chave.

## Contrato de adaptação

ImageAIProvider recebe pedidos tipados de analyze/process e expõe capabilities. Resultados indicam sucesso, artefato privado, parâmetros resolvidos, modelo/hash, motor, limites, uso, erro e se a operação é generativa. Capacidade inclui formato/bit depth, pixels, escalas, máscaras, execução, requisitos e política. Cancelamento e deadline explícitos.

Manifesto de modelo: id, versão, SHA-256, URL de origem fixa, bytes, licença código/pesos/dados, input/output shapes e normalização, ONNX opset, operadores, runtime testado, OS/arquitetura, CPU/GPU, memória estimada/medida, resolução/tiling, testes e aprovação. Download só por ação explícita após mostrar tamanho e condições; pacote verificado antes de ativar.

Se o modelo só funcionar em runtime de outra linguagem, parar a adoção, documentar incompatibilidade, alternativa Java e custo e solicitar aprovação específica antes de introduzir serviço. Scripts de conversão também precisam definição aprovada, sem transformar Python em dependência oculta de produção.

## Gates de adoção

1. Origem e licenças de código, pesos e dados rastreáveis.
2. Compatibilidade comercial e redistribuição revisadas.
3. Inferência Java CPU validada, sem rede implícita.
4. Paridade com referência, limites de resolução, memória e tempo medidos.
5. Qualidade visual com fotografias noturnas, flash, alto ISO, esportes, pele e cabelo.
6. Ausência de alteração facial não solicitada, halos/seams ou suavização excessiva dentro dos limites de aprovação.
7. Instalação, remoção, fallback e cancelamento testados.
8. Operações generativas e externas exigem consentimentos distintos.

Fontes primárias: [DnCNN](https://github.com/cszn/DnCNN), [FFDNet](https://github.com/cszn/FFDNet), [DPIR/DRUNet](https://github.com/cszn/DPIR), [licença DPIR](https://raw.githubusercontent.com/cszn/DPIR/master/LICENSE), [Restormer](https://github.com/swz30/Restormer), [licença Restormer](https://raw.githubusercontent.com/swz30/Restormer/main/LICENSE.md), [SAM](https://github.com/facebookresearch/segment-anything), [LaMa](https://github.com/advimman/lama), [Real-ESRGAN](https://github.com/xinntao/Real-ESRGAN), [ONNX Java](https://onnxruntime.ai/docs/get-started/with-java.html).

