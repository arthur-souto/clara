# Bot de confirmação de instalações

Itens marcados com **(+)** foram acrescentados ao pedido original e precisam de confirmação.

O que falta para ir para produção está em [producao.md](producao.md).

## Objetivo

Confirmar por mensagem as instalações do dia, reagendar ou registrar o cancelamento, e gerar uma base em Excel.

## Situação da implementação

| Requisito | Situação |
|---|---|
| RF01: Cadastrar instalações | feito, pela [importação de planilha](../README.md#importação-de-instalações) |
| RF02: Enviar a confirmação | feito quando o cliente abre o link no Telegram ou escreve no WhatsApp; o bot ainda não escreve primeiro no WhatsApp |
| RF03: Cliente confirma | feito, respondendo com `1` ou pelo botão no WhatsApp |
| RF04: Cliente quer reagendar | feito; além do dia e do turno, o bot pergunta o motivo. A data deve ser de hoje até 90 dias |
| RF05: Cliente desiste | feito, respondendo com `3` ou pelo botão no WhatsApp |
| RF06: Resposta não entendida | feito; o cliente entra na fila da tela [Atendimento](../README.md#atendimento), sem notificação fora do painel |
| RF07: Cliente não responde | feito, com a [confirmação automática](../README.md#confirmação-automática) ligada; o operador vê no painel, sem notificação |
| RF09: Consultar agendamentos | feito |
| RF08: Exportar para Excel | feito |
| RF10: Resultado da visita e economia | feito |
| RF11: Localização do cliente | feito |
| RF12: Verificar o local | feito; quem aprova a foto é o administrador |
| RF13: Guardar a conversa | feito no Telegram e no WhatsApp |
| RF14: Confirmar o endereço | feito |
| RF15: Mudar depois de confirmar | feito |

No RF02, a mensagem usa "Olá" e a data da instalação no lugar de "Bom dia" e "hoje", porque o cliente pode abrir o link em outro momento.

## Requisitos funcionais

### RF01: Cadastrar instalações (+)

O operador importa uma planilha com nome, telefone, endereço, data e turno.

### RF02: Enviar a confirmação

O bot envia ao cliente a mensagem com três opções:

```text
Bom dia, [nome]! Aqui é da [empresa]. Sua instalação está marcada para
hoje, no turno da manhã. Você estará em casa para receber o técnico?

1. Sim, estarei em casa
2. Não estarei, quero reagendar
3. Não quero mais a instalação
```

### RF03: Cliente confirma

- O bot responde "Perfeito, visita confirmada!"
- O status muda para `CONFIRMADA`.

### RF04: Cliente quer reagendar

- O bot pergunta o dia, depois o turno e depois o motivo. (+)
- O bot registra o novo dia, o novo turno e o motivo.
- O bot não aceita data passada nem além de 90 dias. (+)
- A data original não muda; é criado um novo agendamento na data escolhida, confirmado como os demais. (+)
- O status muda para `REAGENDAMENTO_SOLICITADO`.

### RF05: Cliente desiste

- O bot pergunta o motivo da desistência.
- O bot registra a resposta.
- O status muda para `CANCELAMENTO_SOLICITADO`.

### RF06: Resposta não entendida (+)

- O bot repete as opções uma vez.
- Se continuar sem entender, encaminha a conversa para um atendente.

### RF07: Cliente não responde (+)

- Após 30 minutos, o bot envia um lembrete.
- Sem resposta, o status muda para `SEM_RESPOSTA` e o operador é avisado.

### RF08: Exportar para Excel

O operador baixa um arquivo `.xlsx`, com filtro por data e status, e estas colunas:

- Nome
- Telefone
- Endereço
- Data e turno originais
- Status
- Novo dia
- Novo turno
- Motivo (do reagendamento ou do cancelamento)
- Horário da resposta

Além da lista completa, a planilha tem um resumo com taxas de resposta e de confirmação, as ações pendentes por prioridade e a agenda por data e turno. (+)

Prioridade das ações (+): **alta** para cancelamento, reagendamento, mensagem não entendida e visita de hoje ou passada sem confirmação; **média** para visita de amanhã sem resposta; **baixa** para as demais sem resposta.

### RF09: Consultar agendamentos (+)

- `/agendamentos` lista os agendamentos do chat com a situação de cada um.
- `/pendentes` lista os que aguardam resposta, e o cliente escolhe qual responder.

### RF10: Registrar o resultado da visita e medir a economia (+)

- O operador registra se a visita foi realizada ou perdida, e o motivo. Não há registro antes do dia da visita.
- O administrador informa o custo médio de uma visita.
- O painel mostra por período as visitas evitadas, as perdidas, a taxa de perda e os valores em reais. A economia é apresentada como estimativa.

### RF11: Saber onde o cliente está (+)

- Depois de confirmar, o bot pede a localização ou um ponto de referência; o cliente pode pular.
- O operador vê a referência e o mapa no despacho.
- A informação vale para as próximas visitas e é apagada quando o endereço muda.

### RF12: Verificar o local antes da visita (+)

- O bot pergunta sobre adulto presente, ponto de energia e acesso, e pede uma foto; o cliente pode pular.
- Um administrador aprova ou reprova a foto.
- Uma visita confirmada com problema, com foto sem aprovação ou com perguntas sem resposta aparece em "Ligar antes".

### RF13: Guardar a conversa como evidência (+)

- As mensagens de cada sessão de agendamento são guardadas e exibidas no formato do canal.
- A conversa pode ser baixada como imagem.

### RF14: Confirmar o endereço (+)

- Após a confirmação, o bot pergunta se o endereço cadastrado está certo.
- Um endereço contestado só muda o cadastro depois da conferência de um administrador.

### RF15: Cliente muda de ideia depois de confirmar (+)

- Com uma visita confirmada de hoje em diante e sem resultado registrado, o cliente escreve `cancelar` ou `remarcar`; havendo mais de uma, o bot pergunta qual.
- O bot faz as mesmas perguntas do RF04 e do RF05. `voltar` mantém a visita.
- Enquanto o cliente não termina, o despacho manda ligar antes e a planilha lista a visita nas ações pendentes, com prioridade alta.
- A planilha marca e conta quem mudou depois de confirmar, e a visita cancelada ou remarcada entra nas visitas evitadas.

## Casos de conversa

Os três casos começam com a mensagem do RF02. Os nomes, datas e motivos são exemplos. Na implementação atual, o cliente escolhe a opção pelo número (`1`, `2` ou `3`) ou, no WhatsApp, pelo botão, não por frases como as abaixo.

### Caso A: cliente estará em casa

```text
Bot:     Bom dia, Ana! Aqui é da [empresa]. Sua instalação está marcada
         para hoje, no turno da manhã. Você estará em casa para receber
         o técnico?
         1. Sim, estarei em casa
         2. Não estarei, quero reagendar
         3. Não quero mais a instalação
Cliente: Sim, estou em casa
Bot:     Perfeito, visita confirmada!
```

- **Status final:** `CONFIRMADA`
- **Dados registrados:** horário da resposta
- **Requisitos:** RF02 e RF03

### Caso B: cliente não estará em casa

```text
Bot:     [mensagem do RF02]
Cliente: Não estou em casa
Bot:     Sem problema! Em qual dia você estará em casa?
Cliente: 29/12
Bot:     E qual turno prefere: manhã ou tarde?
Cliente: Tarde
Bot:     Pode me contar o motivo do reagendamento?
Cliente: Vou estar viajando
Bot:     Anotado: 29/12, no turno da tarde. Vamos confirmar o novo horário com você.
```

- **Status final:** `REAGENDAMENTO_SOLICITADO`
- **Dados registrados:** novo dia, novo turno, motivo e horário da resposta
- **Requisitos:** RF02 e RF04

### Caso C: cliente não quer mais a instalação

```text
Bot:     [mensagem do RF02]
Cliente: Não quero mais
Bot:     Entendi. Pode me contar o motivo de não querer mais a instalação?
Cliente: Contratei outra empresa
Bot:     Obrigado por avisar. Registramos o seu pedido de cancelamento.
```

- **Status final:** `CANCELAMENTO_SOLICITADO`
- **Dados registrados:** motivo e horário da resposta
- **Requisitos:** RF02 e RF05

## Decisões pendentes

1. **Canal:** no Telegram, o bot não pode iniciar conversa com quem nunca falou com ele, então o RF02 não funciona só com o telefone do cliente. O WhatsApp, pela API oficial, já responde quem escreve; iniciar a conversa exige templates, com custo por mensagem.
2. **Mensagem do RF03:** se o técnico não sai na hora, usar "Perfeito, instalação confirmada para hoje de manhã".
3. **Reagendamento:** decidido para a primeira versão que o bot só anota a preferência. Falta definir como a empresa aprova ou recusa a nova data.
4. **Dados pessoais:** definir quem acessa nome, telefone e endereço, e o prazo para apagar esses dados, conforme a LGPD.
   - O relatório em Excel já exige login.
   - As conversas e as fotos ficam guardadas até o cliente ser excluído. Falta definir um prazo.
   - Pendente: a tabela `mensagem_processada` guarda o texto enviado, que pode conter o nome do cliente. Não há limpeza automática; as linhas saem quando o cliente é excluído.
