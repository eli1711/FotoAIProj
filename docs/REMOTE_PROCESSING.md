# Processamento remoto opcional

Status: estratégia proposta; nenhum serviço provisionado, provedor contratado ou fotografia enviada. Processamento local é o padrão, Storage Supabase é opcional e backend remoto não lê caminhos do dispositivo.

## Fluxo autorizado

```mermaid
sequenceDiagram
  actor F as Fotógrafo
  participant A as Flutter
  participant B as Backend Java
  participant S as Storage privado
  participant E as Executor Java / provedor
  F->>A: Escolher fotos, operação e alvo remoto
  A->>B: Solicitar capacidades, política e estimativa
  B-->>A: Plano imutável, limites, retenção e custo
  F->>A: Autorizar envio e confirmar generativo se aplicável
  A->>B: Consentimento vinculado ao hash do plano
  B->>B: Autorizar proprietário e reservar orçamento
  B-->>A: Autorização temporária de upload por objeto
  A->>S: Upload autorizado e verificável
  A->>B: Manifesto e confirmação de upload
  B->>E: Job com referências restritas e receita congelada
  E->>S: Ler entrada e gravar resultado privado
  E->>B: Estado, hashes, uso e manifesto
  B-->>A: Progresso e autorização temporária de download
  A->>S: Baixar/verificar resultados
  A->>A: Commit em destino local concedido
  A->>B: Confirmar entrega e reconciliar consumo
  B->>S: Remover temporários conforme retenção
```

Upload não concede a um provedor acesso a todo o bucket: cada autorização identifica proprietário, objetos e prazo. Executor recebe escopo mínimo, sem senha administrativa do banco ou caminhos locais. Endpoint de upload rejeita tipo/tamanho/pixels inválidos e objetos fora do job. Links não são públicos permanentes e não aparecem em logs.

A confirmação generativa refere-se à alteração de conteúdo; consentimento externo refere-se à transferência. Uma não substitui a outra. Alterar provedor/modelo/escopo/política ou custo além da tolerância aprovada invalida plano e reservas anteriores.

## Operação e custo

Executor Java próprio usa a mesma versão de image-engine e um adaptador de arquivos remotos; APIs externas usam adapter por capacidade, com modelo/endpoint comprovados. Nenhum serviço de outra linguagem será adicionado sem justificativa e aprovação específica. GPU remota só após medição/cotação.

Antes do upload: conferir tamanho total e rede, custo/limite por projeto e mês, região/retencão, possibilidade de conteúdo estimado e cancelamento. Reservar custo pessimista com margem aprovada e hard cap; evitar retries cobrados silenciosos, reconciliar custo real e devolver saldo não utilizado. API com cobrança imprevisível não habilitada sem decisão explícita.

Política proposta para temporários de processamento: remoção automática em até 24 horas após confirmação de download, ou até 7 dias se entrega pendente, com aviso antes da expiração; logs sem pixels seguem retenção de SECURITY/DATABASE. Estes prazos são proposta operacional, sujeitos à capacidade real do fornecedor e revisão antes de ativar. Armazenamento permanente em nuvem exige opção separada, sem conversão implícita de temporário para arquivo.

## Falhas e limites

- Interrupção de upload: retomar quando protocolo suportar ou reenviar só objetos incompletos; idempotência por job/objeto/hash.
- Link expirado: nova autorização após verificar sessão e propriedade, sem tornar bucket público.
- Falha no provedor: guardar erro por item, sem trocar de terceiro sem consentimento.
- Cancelamento: impedir novos envios/chamadas; explicar cobrança já incorrida e limites de interrupção.
- Download concluído não equivale a EXPORTED: apenas confirmação local após escrita íntegra.
- Consentimento revogado: bloquear novas transferências e iniciar remoção de temporários segundo contrato, informando limites de recuperação de dados já enviados.
- Rede indisponível: preservar receitas e processamento local; não bloquear biblioteca inteira.
- Perda do dispositivo: resultados privados podem ser recuperados por outro dispositivo autenticado dentro do prazo, com novo destino escolhido.

Testes antes de ativar: usuário A não assina objeto de B, link expirado/revogado, egress bloqueado em modo local, corpo do plano alterado, orçamento concorrente, upload truncado, hash divergente, timeout do provedor e retomada de download. Sem evidências, capacidade remota permanece desabilitada.

