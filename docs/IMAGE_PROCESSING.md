# Pipeline fotográfico

## Corpus de importação do incremento 2b

O corpus reproduzível em `image-engine/src/test/java/studio/photoai/engine/IngestionCorpus.java` usa padrões originais CC0, gerados por escritores do JDK. `mvnw.cmd -B -ntp -pl image-engine test` gera 22 entradas e manifesto em `image-engine/target/ingestion-corpus`. A matriz cobre JPEG RGB/grayscale baseline/progressive de 8 bits, PNG RGB/RGBA/grayscale de 8/16 bits e TIFF RGB/grayscale de 8/16 bits sem compressão/LZW/Deflate. O teste de corpus confere dimensões, bandas, profundidade e número de páginas.

O corpus não anuncia aceitação do importador antes dos testes do motor. Variantes CMYK/YCCK, TIFF multipágina/float, compressões fora da matriz, RAW e WEBP permanecem recusadas pelo contrato do incremento; suporte não decorre da descoberta automática de plugins.

`RasterInspector` agora valida assinatura/extensão, tamanho (256 MiB), dimensões (32.768 por eixo), pixels (64 milhões), CRC dos chunks PNG, marcadores de quadro JPEG e matriz TIFF antes de completar a decodificação. Emite códigos seguros por arquivo, sem caminho ou mensagem interna do decoder. O corpus é aceito pelo motor; os testes incluem truncamento, CRC, extensão enganosa, limites, JPEG de quatro componentes (CMYK/YCCK), TIFF multipágina/float e compressão PackBits recusada. O limite de tempo e isolamento por processo pertencem à orquestração do worker, ainda não comprovada por esses testes.

`PhotoIngestor` retorna SHA-256, dimensões/profundidade originais, EXIF tipado e miniatura PNG de até 512 pixels. Orientações 1–8 incluem espelhamentos. Campos ausentes permanecem nulos; data EXIF sem fuso fica como data/hora local, com offset separado quando fornecido. GPS, MakerNotes e EXIF bruto não fazem parte do resultado. Metadados ilegíveis produzem aviso; pixels inválidos não são confirmados.

Perfis ICC embutidos são extraídos e validados com limite de 1 MiB antes da decodificação; perfil malformado é erro `INVALID_PROFILE`. Ausência de ICC usa sRGB explícito e aviso `ASSUMED_SRGB` (grayscale replicado em RGB). A miniatura interpola amostras no espaço de origem e converte explicitamente para sRGB; preserva alpha e não regrava o original. Os testes usam perfis RGB lineares em JPEG/PNG/TIFF e conferem a transformação de cinza 128 para aproximadamente 188 em sRGB, incluindo PNG com alpha.

Validação local em 11/12/2026: `.\mvnw.cmd -B -ntp -pl image-engine test` aprovado, 12 testes, sem falhas ou skips. Inclui corpus gerado, oito orientações, EXIF parcial/data sem fuso, perfis válidos/ausentes/malformados, preservação dos originais e limites. Não representa smoke do aplicativo nem validação macOS.

Status: design; operadores não implementados. Entradas iniciais JPEG/PNG/TIFF. RAW só após validar decoder/câmera, demosaicing, black/white levels e perfil de cor.

## Grafo lógico versionado

```mermaid
flowchart LR
 A["Arquivo autorizado + hash"] --> B["Decodificar e validar limites"]
 B --> C["Orientação / EXIF"]
 C --> D["Interpretar ICC e cor de trabalho"]
 D --> E["Óptica / geometria"]
 E --> F["Redução de ruído"]
 F --> G["Balanço de branco / exposição"]
 G --> H["Tons / cores / curvas"]
 H --> I["Máscaras e ajustes locais"]
 I --> J["Operação generativa confirmada"]
 J --> K["Redimensionamento"]
 K --> L["Nitidez de saída"]
 L --> M["Marca-d'água"]
 M --> N["Conversão ICC / codec final"]
 N --> O["Temporário validado"]
 O --> P["Commit sem sobrescrever + manifesto"]
 H -.-> Q["Preview do mesmo grafo"]
 J -.-> Q
```

A ordem é baseline proposta e será identificada por pipeline_version; trocar ordem é nova versão, nunca reinterpretar receita antiga silenciosamente. Cada operador declara domínio de cor, profundidade, halo/margem, determinismo, memória e regiões afetadas. Máscaras têm coordenadas no espaço orientado original e transformações explícitas; testes cobrem corte/rotação e geometria. IA pode exigir RGB normalizado sRGB: adaptador converte e retorna ao espaço de trabalho sem propagar normalização errada.

Decodificação preserva 16-bit quando presente; trabalho float32 linear em operações de luz e espaços apropriados para operadores tonais. Precisão, clipping, tratamento de alpha e rendering intent ICC documentados por versão. Imagem sem ICC exige regra visível (sRGB para raster comum), sem falsa garantia de cor RAW. Perfil embutido válido é respeitado; perfil malformado rejeitado ou fallback solicitado, nunca substituído silenciosamente em entrega profissional.

Preview usa receita e engine iguais em resolução menor, cache por hash(original, receita, motor, modelo, dimensão, ICC). Operadores não invariantes à escala precisam prévia 1:1 de recorte; o usuário verá que uma prévia reduzida não prova resultado integral. Resposta obsoleta não substitui versão nova. Evitar JPEG entre estágios: buffers ou intermediários lossless identificados e limitados em disco.

Tiles incluem overlap/halo e composição testada para evitar seams. Modelos globais que não tolerem tiling terão limite de resolução ou execução recusada por memória; nunca reduzir qualidade automaticamente para caber. Inpainting recompõe apenas máscara efetiva e borda exibida: teste de igualdade fora da região no buffer de composição; comparação de JPEG final é por tolerância de codec, não igualdade de bytes.

Exportação tem tamanho/qualidade mínima definidos pelo fotógrafo. Busca de compressão é limitada; se o objetivo não couber, retornar conflito. Preservar EXIF por allowlist, atualizar dimensões/orientação e remover GPS quando escolhido. Não copiar thumbnails EXIF desatualizadas ou MakerNotes inseguros sem validação.

## Matriz inicial de codecs a validar

| Formato | Alvo inicial | Casos de rejeição explícita |
|---|---|---|
| JPEG/JPG | 8-bit RGB/grayscale; EXIF/ICC | variantes CMYK/YCCK exigem corpus e conversão antes de habilitar |
| PNG | RGB/RGBA e grayscale 8/16-bit | perfil inválido, dimensões excessivas, dados truncados |
| TIFF | RGB/grayscale 8/16-bit; compressões comprovadas no corpus | multipágina precisa seleção explícita; CMYK, float e compressões desconhecidas não habilitadas implicitamente |
| WEBP | fase 8, decoder/encoder validado por SO | não anunciar só porque leitor existe |
| DNG/RAW e variantes | fase 8 por câmera | extensão não comprova suporte ao sensor ou compressão |

TwelveMonkeys, bindings OpenCV, CMM e extrator EXIF são candidatos sujeitos ao corpus. A biblioteca de RAW fornece decodificação, não automaticamente uma revelação fotográfica de qualidade profissional: [LibRaw](https://www.libraw.org/about). [ONNX Runtime Java](https://onnxruntime.ai/docs/get-started/with-java.html) fornece execução Java, não garante que qualquer modelo possa ser convertido.

