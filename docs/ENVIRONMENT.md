# Diagnóstico — 10/12/2026

Este arquivo registra o estado inicial da Fase 0. Ferramentas instaladas e resultados posteriores da Fase 1 estão no [relatório correspondente](PHASE_1_REPORT.md).

## Inventário completo do projeto no início

- .git/: metadados Git; branch main sem commits. Não há histórico de implementação.
- openspec/config.yaml: schema spec-driven e comentários de exemplo, sem contexto/regras/lifecycle/store customizados.
- openspec/specs/.gitkeep e openspec/changes/archive/.gitkeep: vazios.
- Não havia AGENTS.md, README, código, manifestos, dependências, CI, testes, migrações, modelos nem fotografias.

## Ferramentas verificadas

| Ferramenta | Resultado observado | Limite |
|---|---|---|
| Windows | Windows 11 x64, versão reportada 10.0 | Obtida pelo Maven |
| Java | Oracle JDK 21.0.10 LTS | Licença de redistribuição do runtime precisa avaliação; preferir distribuição OpenJDK adequada ao empacotar |
| Maven | 3.9.14 | Imprimiu também “Acesso negado”; build não testado porque não há pom |
| Node | 24.18.0 | Ferramenta auxiliar de planejamento |
| OpenSpec | 2.3.0 via npm exec | Comando global ausente; download/cache exigiu permissão fora do sandbox |
| Docker | CLI 29.1.3 | Configuração do usuário inacessível; daemon não verificado |
| Flutter/Dart | Não encontrados no PATH | Não comprova ausência em todo o disco |
| Supabase CLI | Não encontrada no PATH | Nenhum projeto remoto consultado ou modificado |
| CPU/RAM/GPU | Não verificados | Consultas CIM negadas pelo ambiente |

OpenSpec --help, list --json, list --specs --json e instructions create --json foram consultados. Raiz confirmada como este repositório; não foi necessário init. Não há store selecionado ou ações lifecycle retornadas.

## Viabilidade

Viável de forma incremental. O MVP convencional desktop dispensa GPU e serviços pagos de IA; a meta de 8 GB depende de limitação de buffers e concorrência. Qualidade comparável a suítes maduras exige esforço substancial em cor, codecs, UX e corpus real. Modelos citados são candidatos, não integrações comprovadas. Flutter compartilha UI; não elimina diferenças de filesystem, permissões e distribuição. Compilação e assinatura de iOS/macOS exigem macOS e ferramentas Apple. Não é possível validar essas plataformas nesta máquina Windows.

## Evidências e limites

Nenhum teste funcional, benchmark ou análise visual de fotografias ocorreu: não existe implementação ou dataset. Nenhum binário de modelo foi baixado, banco criado, segredo lido ou serviço de produção alterado. Os guias descrevem o estado alvo, não recursos disponíveis hoje.

