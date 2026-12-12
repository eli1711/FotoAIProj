# Corpus sintético de ingestão

`IngestionCorpus` gera padrões geométricos originais de 37 × 23 pixels, sem fotografias, EXIF pessoal ou dados externos. O autor dedica os padrões e seus arquivos gerados ao domínio público por CC0-1.0: https://creativecommons.org/publicdomain/zero/1.0/ . O código permanece sob a licença do projeto.

Reprodução na raiz: `.\mvnw.cmd -B -ntp -pl image-engine test`. O teste gera 22 imagens e `manifest.csv` em `image-engine/target/ingestion-corpus/`, sem arquivos binários versionados. Escritores ImageIO do JDK geram as entradas, separadamente dos leitores TwelveMonkeys usados pelo motor.

Matriz: JPEG 8-bit RGB/grayscale baseline/progressive; PNG RGB/RGBA/grayscale 8/16-bit; TIFF RGB/grayscale 8/16-bit sem compressão, LZW e Deflate. O teste confere dimensões, bandas, profundidade e página única após decodificação. Esse corpus comprova a matriz pequena sintética, não desempenho de fotografias grandes ou precisão fotográfica de cor; estes exigem evidências adicionais.
