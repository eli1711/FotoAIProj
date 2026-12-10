# Fluxos e protótipo conceitual de interface

Status: wireframes de planejamento em texto, sem aplicativo interativo. Tema escuro neutro como padrão, claro opcional, contraste acessível, navegação por teclado, foco visível, rótulos em sliders e campos numéricos. Interface original inspirada em fluxos profissionais, sem copiar telas proprietárias.

## Mapa de telas

```mermaid
flowchart LR
 A["Login / Cadastro / Recuperação"] --> D["Dashboard"]
 D --> P["Projetos"]
 P --> I["Importação assíncrona"]
 I --> L["Biblioteca"]
 L --> E["Editor"]
 E --> R["Presets"]
 E --> AI["Assistente IA • fases 6/7"]
 L --> B["Lotes"]
 E --> B
 B --> X["Exportação"]
 X --> H["Histórico / Relatórios"]
 D --> C["Configurações / Perfil"]
```

## Editor desktop — wireframe

```text
+---------------------------------------------------------------------+
| PhotoAI Studio | Projeto | ferramentas | desfazer/refazer | Exportar |
+---------------+----------------------------------+------------------+
| Projetos      |                                  | Histograma RGB   |
| Coleções      |        FOTO / zoom / comparação   | Exposição EV     |
| Presets       |       antes | divisor | depois    | Luz / Cor        |
| Favoritos     |                                  | Detalhes / Corte |
|               | erro / preview pendente / 1:1     | Máscaras / IA*   |
+---------------+----------------------------------+------------------+
| Miniaturas progressivas | seleção | estrelas | status | progresso    |
+---------------------------------------------------------------------+
```

*Ferramentas futuras aparecem apenas quando disponíveis; não mostrar recurso como funcional antes da fase correspondente. Sliders e campos exibem mesma unidade/valor, suportam reset por operação e navegação por teclado. Histograma calculado da versão exibida. Alteração pendente de prévia não é confundida com versão final.

## Editor mobile — wireframe

```text
+---------------------------+
| Voltar | Foto n/N | Salvar |
+---------------------------+
|                           |
|        FOTO / gestos      |
|       antes/depois        |
|                           |
+---------------------------+
| Luz | Cor | Detalhe | ... |
| painel expansível         |
| valor numérico + slider   |
+---------------------------+
| miniaturas / lote / envio |
+---------------------------+
```

Não colocar painéis desktop reduzidos em três colunas no telefone. Gestos de zoom e navegação distinguíveis, controles com área de toque acessível e safe areas. A tela informa o executor ativo e se a operação exigirá desktop/remoto.

## Fluxos a validar com fotógrafo

1. **Conta**: cadastro/login/recuperação, estados de validação, sessão expirada e logout. Perfil e configurações acessíveis no dashboard.
2. **Projeto**: novo nome/categoria/data, pasta escolhida pelo SO, opções de exportação, duplicar/arquivar/excluir com escopo claro.
3. **Importação**: selecionar/soltar arquivos, consentir acesso, acompanhar sem bloquear; resumo de duplicatas, corrompidos e não suportados.
4. **Biblioteca**: filtros, estrelas, favoritos/tags, seleção visível versus projeto inteiro, arquivos desconectados e relocalização.
5. **Edição**: ajustar e comparar, copiar/colar, salvar versão e restaurar original sem tocar no arquivo.
6. **Preset**: experimentar, intensidade, ordem e confirmar; rejeitar prévia não altera receita persistida.
7. **Lote**: escopo e receita congelados, simultaneidade segura, iniciar/pausar/cancelar/repetir e relatório individual.
8. **Entrega**: escolher pasta, ver árvore e amostra de nomes, decidir cópia opcional, EXIF/GPS, qualidade, marca e espaço; confirmar e abrir relatório.
9. **IA futura**: escolher operação/modelo, comparar, explicar limites, confirmar generativo; envio externo tem consentimento próprio e custo.
10. **Histórico**: versões, tipo de alteração, engine/modelo/preset, resultados e falhas sem expor caminhos de outro dispositivo.

Dashboard inclui os indicadores especificados, mas sem amostra mostra “não disponível”, nunca tempo médio zero inventado. Todos os fluxos terão estados vazio, carregando, parcial, falha, sem rede, sem permissão e recuperação. Protótipo visual/interativo de alta fidelidade poderá ser refinado na implementação de UI após aprovação; estes wireframes definem hierarquia e jornadas da fase 0.

