# clara-api

Bot do Telegram e do WhatsApp para confirmar instalações. Os requisitos estão em [docs/requisitos-confirmacao-instalacao.md](docs/requisitos-confirmacao-instalacao.md).

![Visão geral da arquitetura da Clara](docs/arquitetura-visao-geral.svg)

Os contextos, as camadas e o caminho de uma mensagem estão em [docs/arquitetura.md](docs/arquitetura.md).

O bot confirma a visita, pergunta o que pode fazer o técnico perder a viagem (endereço, localização e condições do local) e trata reagendamentos e cancelamentos. Ele pode [escrever sozinho](#confirmação-automática) na véspera e no dia. O cliente também consulta os próprios agendamentos.

A empresa acompanha tudo por um [painel web](#front-end) com login: indicadores, [despacho](#despacho), agendamentos, [conversas](#conversas), [economia](#economia), cadastro de teste, [relatório em Excel](#relatório-em-excel), [administração](#administração-de-usuários) e o [perfil do usuário](#perfil-e-foto).

Projeto gerado pelo [Archwright](https://github.com/arthur-souto/archwright), com a arquitetura montada desde o primeiro commit.

**Ainda não está pronto para produção.** O que falta está em [docs/producao.md](docs/producao.md).

## Resumo

| | |
|---|---|
| Arquitetura | Hexagonal, separada por contexto delimitado |
| Spring Boot | 4.2.1 |
| Java | 25 |
| Kit de dependências | Básico |
| Pacote base | `io.github.arthursouto.claraapi` |

## Estrutura de pacotes

O código é dividido primeiro por contexto delimitado e, dentro de cada um, pelas camadas hexagonais.

```text
io.github.arthursouto.claraapi
├── identity      usuários, login, sessão e perfil
├── customers     cadastro de clientes e revisão de endereço
├── scheduling    instalações, visitas, reagendamento e fotos
├── messaging     conversa do bot, WhatsApp, Telegram, atendimento e confirmações
├── reporting     relatórios em Excel e painel de atividades
├── shared        o que todos usam: erros, paginação, logs
└── config        montagem da aplicação
```

Dentro de cada contexto:

```text
├── domain            modelo e exceções, sem framework
├── application
│   ├── port.in       casos de uso oferecidos
│   ├── port.out      o que a aplicação precisa de fora
│   └── usecase       implementação dos casos de uso
└── infrastructure
    ├── adapter.in    webhook, API do painel, login e filtro de token
    ├── adapter.out   Telegram, WhatsApp, PostgreSQL (JPA e JDBC), Excel, imagem, senha e token, R2 (S3)
    ├── config        beans e propriedades
    └── logging       logs em JSON
```

A separação é só de pastas: continua sendo uma aplicação e um banco. Os contextos ainda dependem uns dos outros (o que cada um pode usar está em `HexagonalLayersTest`), e `scheduling` e `messaging` dependem um do outro. Isso precisa ser desfeito antes de virarem serviços separados.

Um pacote só existe quando há uma classe real nele. O painel Angular fica em `web/`.

## Como rodar

O passo a passo para ligar o bot nos dois canais, com os webhooks, está em [docs/como-ligar.md](docs/como-ligar.md).

Você precisa de Java 25, Docker, Node.js (para o painel) e, para receber mensagens do Telegram, do ngrok.

1. Copie o `.env.example` para `.env` e preencha. Para o primeiro acesso ao painel, defina `CLARA_ADMIN_EMAIL` e `CLARA_ADMIN_PASSWORD`.
2. Inicie o banco: `docker compose up -d`.
3. Suba a aplicação: `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`.
4. [Abra o túnel](#desenvolvimento-com-ngrok) e [registre o webhook](#registrar-o-webhook).
5. [Suba o painel](#front-end) e entre com o usuário do passo 1.
6. [Cadastre uma instalação de teste](#cadastro-de-teste) e abra o link devolvido.

No IntelliJ, informe `dev` em *Run > Edit Configurations > Active profiles* (ou a variável `SPRING_PROFILES_ACTIVE=dev`) e use a raiz do projeto como *Working directory*, para o `.env` ser lido.

Para compilar e testar, sem precisar do banco:

```shell
./mvnw verify
```

Os testes não sobem um PostgreSQL: a persistência (entidades, consultas e migration) não é coberta por eles.

## Configuração

As variáveis vêm do ambiente ou de um arquivo `.env` na raiz, sem aspas e sem `export`.

| Variável | Obrigatória | Padrão | Uso |
|---|---|---|---|
| `TELEGRAM_BOT_TOKEN` | sim | | token do bot |
| `TELEGRAM_WEBHOOK_SECRET` | sim | | confere se a chamada ao webhook veio do Telegram |
| `TELEGRAM_BOT_USERNAME` | só com `asUrl=true` | | nome do bot, sem `@`, usado no link de convite |
| `WHATSAPP_ACCESS_TOKEN`, `WHATSAPP_PHONE_NUMBER_ID`, `WHATSAPP_APP_SECRET`, `WHATSAPP_VERIFY_TOKEN` | não (as quatro ou nenhuma) | | ligam o [WhatsApp](#whatsapp) |
| `CLARA_COMPANY_NAME` | não | `Clara` | nome da empresa na mensagem; se definida, não pode ficar vazia |
| `CLARA_TIME_ZONE` | não | `America/Sao_Paulo` | fuso usado para saber o dia de hoje no reagendamento e mostrar os horários do relatório |
| `CLARA_CONFIRMATIONS_ENABLED` | não | `false` | [confirmação automática](#confirmação-automática) |
| `CLARA_REMINDER_AFTER` / `CLARA_NO_ANSWER_AFTER` | não | `30m` | prazos do lembrete e do sem resposta |
| `DB_URL` | não | `jdbc:postgresql://localhost:5432/clara` | endereço do banco |
| `DB_USERNAME` / `DB_PASSWORD` | não | `clara` / `clara` | acesso ao banco |
| `DB_PORT` | não | `5432` | porta publicada pelo Docker Compose |
| `SERVER_PORT` | não | `8080` | porta da aplicação |
| `CLARA_JWT_PRIVATE_KEY` | fora do perfil `dev` | chave temporária no `dev` | chave RSA que assina os tokens ([autenticação](#autenticação)) |
| `CLARA_ADMIN_EMAIL` / `CLARA_ADMIN_PASSWORD` | para o primeiro acesso | | criam o primeiro usuário |
| `CLARA_R2_ENDPOINT`, `CLARA_R2_BUCKET`, `CLARA_R2_ACCESS_KEY_ID`, `CLARA_R2_SECRET_ACCESS_KEY` | não (as quatro ou nenhuma) | | [fotos de perfil](#perfil-e-foto) no Cloudflare R2 |

## Confirmação automática

Com `CLARA_CONFIRMATIONS_ENABLED=true`, o bot escreve sozinho na véspera ou no dia da instalação, entre 08:00 e 20:00:

1. envia a confirmação;
2. sem resposta em 30 minutos (`CLARA_REMINDER_AFTER`), envia um lembrete;
3. sem resposta em mais 30 minutos (`CLARA_NO_ANSWER_AFTER`), marca como sem resposta. Uma resposta atrasada ainda vale.

Só recebe quem já vinculou o chat do Telegram pelo link de convite e não está marcado como "não contatar". No WhatsApp o bot não escreve primeiro: isso exigiria templates aprovados. Quem já foi perguntado sobre uma instalação só recebe a próxima depois de resolver a primeira. A aplicação começa a enviar assim que sobe, por isso vem desligada.

## WhatsApp

Funciona ao lado do Telegram, pela Cloud API oficial da Meta (v23.0), só com texto livre. A resposta sai pelo canal em que o cliente escreveu, e a conversa de uma instalação é a mesma nos dois.

- **Quem começa é o cliente.** Não há link de convite: ele escreve para o número, e o bot o reconhece pelo telefone cadastrado, com ou sem o nono dígito e o `55`. Se houver uma visita de hoje em diante ainda sem resposta, o bot pergunta sobre ela, sem tratar a primeira mensagem como resposta.
- **Número desconhecido,** ou usado por dois clientes, recebe só um aviso, sem dado nenhum.
- Trocar o telefone de um cliente desfaz o vínculo.
- Mensagens sem número de telefone (contas que só mostram o nome de usuário) são ignoradas.
- Localização e foto funcionam como no Telegram. O status `failed` marca a mensagem como não entregue na [conversa](#conversas).

### Webhook

No painel do app na Meta, em *WhatsApp > Configuração*, informe `https://SEU-DOMINIO/whatsapp/webhook`, o mesmo valor de `WHATSAPP_VERIFY_TOKEN` e assine o campo `messages`. A conta do WhatsApp Business também precisa estar inscrita no app.

`GET /whatsapp/webhook` confere o verify token. `POST /whatsapp/webhook` só é aceito com `X-Hub-Signature-256` válida, calculada com `WHATSAPP_APP_SECRET` sobre o corpo recebido. Avisos de outros números da conta são ignorados.

## Bot do Telegram

O Telegram não deixa o bot iniciar a conversa. O cliente precisa abrir o link de convite `https://t.me/USUARIO_DO_BOT?start=CODIGO` e tocar em **Iniciar**.

| Mensagem recebida em `POST /telegram/webhook` | O que o bot faz |
|---|---|
| `/start CODIGO` válido | vincula o chat ao cliente e envia a confirmação |
| `/start CODIGO` desconhecido | avisa que não encontrou o convite |
| `/start CODIGO` já usado por outro chat, ou de outro cliente num chat já vinculado | avisa que o convite não pode ser usado ali e registra `Invitation refused` |
| `1` ou `sim`, com a confirmação pendente | marca como confirmada e segue com as [perguntas sobre a visita](#depois-da-confirmação) |
| `não`, com a confirmação pendente | pergunta se quer reagendar (`2`) ou cancelar (`3`); conta como não entendido |
| `2`, com a confirmação pendente | pergunta o dia, o turno e o motivo, e registra o pedido de reagendamento |
| data ou turno não entendido no reagendamento | explica (data passada, além de 90 dias ou não entendida) e pergunta de novo uma vez; depois marca como em atendimento |
| `3`, com a confirmação pendente | pergunta o motivo e, na resposta, registra o pedido de cancelamento |
| outro texto, com a confirmação pendente | repete as opções uma vez; depois marca como em atendimento |
| `/agendamentos` (ou `/start`, `menu`) | lista os agendamentos do chat, com o status |
| `cancelar` ou `remarcar`, com visita confirmada de hoje em diante | diz qual é a visita e faz as mesmas perguntas do cancelamento ou do reagendamento; se houver mais de uma, pergunta qual |
| `voltar`, no meio dessas perguntas | desiste da mudança: a visita continua confirmada |
| `/pendentes` | lista só os que aguardam resposta |
| `/responder_N` | pergunta sobre o agendamento `N`; o próximo `1`, `2` ou `3` vale para ele |
| foto ou localização | guarda, se for o que o bot pediu; senão repete a pergunta em aberto |
| áudio, figurinha, documento e outras mensagens | nada |
| saudação (`oi`, `ois`, `olá`, `bom dia`, `/ajuda`) com a conversa aberta | repete a pergunta e mostra os comandos, sem contar como não entendido |
| qualquer outro texto sem conversa aberta | mostra os comandos |

No WhatsApp, as opções que no Telegram aparecem como links `/comando` (o menu, a escolha da visita e a resposta a uma pendente), assim como as respostas numeradas da confirmação, do turno e das perguntas de sim ou não vão como botões, ou como lista quando há mais de três.

No reagendamento, o dia pode ser `05/01`, `05/01/2027`, `hoje` ou `amanhã`, de hoje até 90 dias; o turno, `1`/`manhã` ou `2`/`tarde`. Se o dia escolhido passar antes de o cliente terminar, o bot pergunta de novo. A instalação original fica como reagendamento solicitado e é criada uma nova na data escolhida, pendente até o cliente confirmar.

- O código aceita até 64 letras, números, `_` ou `-`. Quem tem o código vincula a instalação ao próprio chat, por isso use valores aleatórios.
- Um chat pertence a um único cliente. O mesmo cliente pode ter várias instalações; a resposta vale só para a última em que houve interação. Depois de respondida, é preciso escolher outra em `/pendentes`.
- Abrir o link de novo não reabre uma conversa já respondida.
- Quem fica "em atendimento" aparece na tela [Atendimento](#atendimento); não há aviso fora do painel.
- O vínculo é gravado em uma transação, e a mensagem só é enviada depois do commit.

### Desenvolvimento com ngrok

O Telegram só entrega updates em uma URL HTTPS pública. Com a aplicação rodando, ligue o filtro e o túnel, cada um em um terminal:

```shell
node scripts/webhook-tunnel.mjs
ngrok http 127.0.0.1:4300
```

O filtro deixa passar só os webhooks do Telegram e do WhatsApp. Não aponte o ngrok direto para a `8080`: isso expõe o login e a API na internet. O webhook deve ser registrado com a URL HTTPS que o ngrok mostrar, seguida de `/telegram/webhook`, e com o mesmo valor de `TELEGRAM_WEBHOOK_SECRET` no parâmetro `secret_token`.

### Registrar o webhook

A aplicação não registra o webhook sozinha: `/telegram/webhook` é um endpoint `POST` comum até essa URL ser informada ao Telegram pelo método `setWebhook`. Com a aplicação e o ngrok rodando, execute na raiz do projeto, trocando a URL pela do ngrok:

```shell
set -a; source .env; set +a   # carrega o token e o secret do .env

curl "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/setWebhook" \
  --data-urlencode "url=https://SEU-SUBDOMINIO.ngrok-free.app/telegram/webhook" \
  --data-urlencode "secret_token=${TELEGRAM_WEBHOOK_SECRET}"
```

Se as variáveis já estiverem no ambiente, pule a primeira linha.

Para conferir a URL registrada e o último erro de entrega:

```shell
curl "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/getWebhookInfo"
```

O registro fica salvo no Telegram. Repita o `setWebhook` só quando a URL mudar (por exemplo, ao reiniciar o ngrok sem domínio fixo) ou o secret mudar.

## Banco de dados

A aplicação usa PostgreSQL, e o Flyway aplica as migrations de `src/main/resources/db/migration` na inicialização. O banco não sobe sozinho: inicie-o antes da aplicação.

```shell
docker compose up -d      # inicia
docker compose stop       # para, mantendo os dados
docker compose down -v    # remove o container e apaga os dados
```

Os valores padrão são banco, usuário e senha `clara` na porta `5432`, só para desenvolvimento local. Para mudar, defina `DB_USERNAME`, `DB_PASSWORD` e `DB_PORT` no `.env`. Usuário e senha só valem na criação do volume: para trocá-los depois, apague os dados.

Uma migration já aplicada não deve ser editada; crie uma nova, com o próximo número (`V26__...`).

Para desvincular todos os chats em um banco de testes:

```shell
docker compose exec -T postgres psql -U clara -d clara -c "UPDATE cliente SET chat_id = NULL;"
```

## Histórico e rastreio

Cada movimentação (cadastro, abertura do link, escolha do agendamento e resposta do cliente) é gravada na tabela `movimentacao`, na mesma transação da mudança, com o status e o passo resultantes. O texto digitado pelo cliente não é guardado ali.

```shell
docker compose exec -T postgres psql -U clara -d clara -c "SELECT * FROM movimentacao ORDER BY id;"
```

Depois do commit sai o log `Movement saved`, com o `installationId`. Os logs de uma mesma mensagem têm o mesmo `traceId`.

Se o envio da resposta falha, o Telegram ou a Meta entregam a mesma mensagem de novo. A tabela `mensagem_processada` guarda a resposta de cada mensagem (`update_id` ou `wamid`): no reenvio o bot manda o mesmo texto, sem mudar o estado. Uma mensagem já respondida e entregue de novo é ignorada. Esse texto pode conter o nome do cliente, e ainda não há limpeza automática.

## Depois da confirmação

Na ordem:

1. **Endereço:** o bot mostra o endereço cadastrado e pergunta se está certo. Com "não", pede o endereço certo e apaga a localização guardada. O cadastro não muda sozinho.
2. **Localização:** quando ainda não é conhecida, ou o endereço foi contestado, o bot pede a localização ou um ponto de referência. Fica no cadastro do cliente e não é pedida de novo. Mudar o endereço apaga o que foi informado sobre o anterior.
3. **Checklist:** adulto presente, ponto de energia, acesso liberado e uma foto do local.

`pular` encerra a etapa de localização ou o checklist. A pergunta do endereço precisa de "sim" ou "não".

A foto é copiada para o banco quando chega. Só um administrador aprova ou reprova a foto e decide, no Despacho, entre **Usar o novo endereço** e **Manter o atual**.

| Rota | O que faz |
|---|---|
| `GET /api/appointments/{numero}/photo` | a foto enviada pelo cliente |
| `PUT /api/appointments/{numero}/photo-review` | aprova ou reprova (`{"approved": true}`), só administrador |
| `PUT /api/appointments/{numero}/address-review` | usa o endereço informado ou mantém o cadastrado (`{"useNew": true}`), só administrador |

## Despacho

A tela **Despacho** separa as visitas do período:

| Grupo | Quem entra |
|---|---|
| Pode ir | confirmadas, sem nada em aberto |
| Ligar antes | sem resposta, pendentes e em atendimento; e confirmadas com pedido de mudança não concluído, algum "não" no checklist, foto sem aprovação, endereço contestado ou perguntas sobre o local sem resposta |
| Não vá | pediram reagendamento ou cancelamento |

## Conversas

As mensagens de cada sessão de agendamento (convite, confirmação, reagendamento, cancelamento, localização e checklist) são guardadas no banco, com as fotos. Menus, listas e saudações sem agendamento não são guardados. O botão **Conversa**, no Despacho e em Agendamentos, mostra a sessão com a aparência do canal (Telegram ou WhatsApp) e baixa em PNG.

| Rota | O que faz |
|---|---|
| `GET /api/appointments/{numero}/messages` | as mensagens da sessão, paginadas; a página 0 tem as mais recentes |
| `GET /api/appointments/{numero}/messages/{id}/photo` | uma foto da conversa |
| `GET /api/appointments/{numero}/conversation.png` | a conversa como imagem (até as 200 últimas mensagens) |

Apagar um cliente apaga as conversas e as fotos dele.

## Atendimento

Quando o bot não entende a resposta duas vezes (na confirmação, no novo dia ou no novo turno), o cliente vai para a tela **Atendimento**, com o telefone, o motivo, a última mensagem e a conversa. O menu mostra quantos esperam.

O painel se atualiza por WebSocket em `/ws/events`: o servidor só avisa que algo mudou, e o painel busca os dados pela API. A primeira mensagem da conexão é o token de acesso. Sem conexão, o painel volta a perguntar a cada minuto. As conexões ficam na memória, então com mais de uma instância da aplicação será preciso um canal compartilhado entre elas. Enquanto a visita não passa, ou depois que um atendente respondeu, o que o cliente escrever é guardado na conversa. Antes da primeira resposta do atendente, o bot avisa que alguém vai continuar. Visitas que já passaram ficam no fim da lista.

Em **Conversa**, o atendente responde pelo painel, pelo mesmo número e canal que o cliente usou; no WhatsApp, só até 24 horas depois da última mensagem do cliente. Depois da primeira resposta o bot para de responder esse cliente. Ao final, registra como terminou: vai estar em casa, quer outro dia (cria o novo agendamento) ou não quer mais. Concluir não envia mensagem. O despacho e o Excel passam a mostrar o resultado, e o Excel informa quando o atendimento foi concluído.

| Rota | O que faz |
|---|---|
| `GET /api/attendance` | quem está esperando, paginado |
| `POST /api/attendance/{numero}/messages` | responde o cliente (`{"text": "..."}`) |
| `PUT /api/attendance/{numero}` | conclui (`{"resolution": "CONFIRMED"}`; `CANCELLED` pede `note`; `RESCHEDULED` pede `note`, `newDate` e `newShift`) |

## Economia

Na tela **Despacho**, o operador registra como terminou cada visita do dia ou de dias anteriores: realizada, ou perdida por cliente ausente, local sem condições, endereço errado ou outro motivo. Um administrador informa o custo médio de uma visita na tela **Economia**, que mostra por período:

- **Economia estimada:** visitas canceladas ou reagendadas pelo cliente, sem resultado registrado, vezes o custo. É uma estimativa: nem toda visita avisada teria sido feita e perdida.
- **Gasto com visitas perdidas** e **taxa de perda**, sobre as visitas com resultado registrado, com os motivos.

| Rota | O que faz |
|---|---|
| `PUT /api/appointments/{numero}/visit` | registra o resultado (`{"result": "DONE"}`); `null` desfaz |
| `PUT /api/appointments/visits` | o mesmo resultado em até 500 visitas (`{"numbers": [1, 2], "result": "DONE"}`); grava todas ou nenhuma |
| `GET /api/savings?from&to` | os números do período, pela data da visita |
| `PUT /api/admin/visit-cost` | custo médio de uma visita (`{"cost": 120.5}`), só administrador |

## Relatório em Excel

`GET /reports/appointments.xlsx` baixa uma planilha com quatro abas:

- **Resumo:** taxas de resposta e de confirmação, totais por situação e quantos mudaram depois de confirmar, com filtro por turno e período.
- **Ações pendentes:** quem precisa de contato, por prioridade, com o que fazer. Inclui quem pediu para cancelar ou remarcar uma visita confirmada e não terminou.
- **Agenda:** situação de cada data e turno.
- **Agendamentos:** todos os registros, filtráveis, com o despacho (pode ir, ligar antes ou não vá), o reagendamento que liga um registro ao outro, quando o bot enviou a confirmação e o lembrete, se o cliente tem canal vinculado e se é de teste. Traz também o que o cliente informou sobre a visita (localização, checklist, foto e endereço) e o resultado registrado. A última coluna diz se o cliente mudou a visita depois de confirmar.

Um pedido de reagendamento que já virou um novo agendamento continua listado, mas não entra nas taxas, na agenda do dia nem nas ações pendentes, para a instalação não contar duas vezes.

```shell
curl -fOJ localhost:8080/reports/appointments.xlsx -H "Authorization: Bearer $TOKEN"   # veja Autenticação
```

| Parâmetro opcional | Uso |
|---|---|
| `from`, `to` | datas dos agendamentos (`AAAA-MM-DD`), inclusive |
| `outcome` | `CONFIRMED`, `RESCHEDULE_REQUESTED`, `CANCELLATION_REQUESTED`, `IN_SERVICE`, `NO_ANSWER` ou `PENDING`; pode repetir |
| `shift` | `MORNING` ou `AFTERNOON` |
| `q` | parte do nome, telefone ou endereço |
| `linked` | `true` ou `false`: cliente com ou sem canal no bot |
| `testCustomer` | `true` ou `false`: só ou sem clientes de teste |
| `hideReplaced` | `true` oculta o que já virou um novo agendamento |
| `dispatch` | `GO`, `CALL` ou `STAY`: um grupo do [despacho](#despacho) |

A planilha tem nome, telefone e endereço dos clientes e exige login. Os horários saem no fuso de `CLARA_TIME_ZONE` (padrão `America/Sao_Paulo`).

A planilha aceita até 20.000 agendamentos (acima disso, 422: restrinja os filtros) e é gerada uma por vez, para não faltar memória.

## Autenticação

`/api/**`, `/reports/**` e `/dev/**` exigem `Authorization: Bearer <token>`. Ficam abertos: o login, a renovação e o logout, os webhooks do Telegram (que tem o próprio secret) e do WhatsApp (verify token e assinatura), `/api/features`, `/actuator/health`, o WebSocket `/ws/events` (que só envia avisos depois de receber um token válido), a chave pública e, se ligado, o Swagger. Qualquer rota nova nasce protegida.

| Rota | O que faz |
|---|---|
| `POST /auth/login` | recebe `email` e `password` e devolve `accessToken` (15 minutos) e `refreshToken` |
| `POST /auth/refresh` | recebe `refreshToken` e devolve um par novo; o anterior deixa de valer |
| `POST /auth/logout` | recebe `refreshToken` e encerra a sessão |
| `GET /.well-known/jwks.json` | chave pública, para outros serviços validarem o token |

```shell
TOKEN=$(curl -s localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"voce@empresa.com","password":"sua-senha"}' | python3 -c 'import sys,json;print(json.load(sys.stdin)["accessToken"])')
```

O token é um JWT assinado com RSA (RS256). Quem validar precisa conferir a assinatura, a validade, o `iss` (`clara-api`) e o `aud` (`clara`). O nome e o e-mail dentro dele são os do momento da emissão: depois de uma alteração, só mudam no próximo token.

Para gerar a chave e usar em `CLARA_JWT_PRIVATE_KEY=file:keys/jwt-private.pem`:

```shell
mkdir -p keys && openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out keys/jwt-private.pem
chmod 600 keys/jwt-private.pem
```

Sem a chave, o perfil `dev` usa uma temporária, e os tokens deixam de valer a cada reinício. A pasta `keys/` não vai para o git.

**Primeiro usuário:** é criado a partir de `CLARA_ADMIN_EMAIL` e `CLARA_ADMIN_PASSWORD` (12 caracteres ou mais), só enquanto não houver nenhum. Depois disso, mudar essas variáveis não altera a conta. Os demais são cadastrados na [administração de usuários](#administração-de-usuários). Ainda não há recuperação de senha.

**Sessão:** dura 30 dias a partir do login, e renovar não estende o prazo. Reusar um `refreshToken` já trocado encerra a sessão, então o cliente deve fazer **uma renovação por vez**. O banco guarda só o hash do token. O logout não cancela o `accessToken` já emitido, que vale até expirar.

**Tentativas:** após 5 erros do mesmo endereço na mesma conta em 15 minutos (ou 20 do endereço, ou 50 na conta), o login responde `429`. A contagem fica em memória: vale por instância e zera ao reiniciar.

## Administração de usuários

Na aba **Administrador** do painel, só para quem tem o papel de administrador. O primeiro usuário é administrador, e o papel é conferido no banco a cada chamada (`403` para os demais).

| Marcador | Efeito |
|---|---|
| Administrador | acessa essa aba e as rotas `/api/admin/**` |
| Teste | só identifica contas de teste, e permite filtrá-las; não muda permissões |
| Ativo | desmarcado, a conta não entra nem renova a sessão. Um `accessToken` já emitido vale até expirar (até 15 minutos) |

| Rota | O que faz |
|---|---|
| `GET /api/admin/users` | usuários, paginados; filtros `q` e `onlyTest` |
| `POST /api/admin/users` | cadastra: `name`, `email`, `password` (12 a 72), `admin`, `testUser`, `active` |
| `PUT /api/admin/users/{id}` | altera; `password` vazia mantém a atual |
| `DELETE /api/admin/users/{id}` | exclui a conta, as sessões e a foto |
| `GET /api/admin/users.xlsx` | exporta, sem senhas |
| `POST /api/admin/users/import` | importa um `.xlsx` enviado no corpo (até 1 MB e 200 linhas) |

Ninguém altera ou exclui a própria conta por aqui (use **Usuário**), o que garante que sempre reste um administrador. Trocar a senha ou desativar encerra as sessões da pessoa.

**Importação:** as colunas são `Nome`, `E-mail`, `Administrador`, `Teste`, `Ativo` (Sim ou Não) e `Senha`; só as duas primeiras são obrigatórias, e o arquivo exportado serve de modelo. E-mail novo cadastra, e-mail existente atualiza, e nada é excluído. Marcador em branco vale Não (Ativo vale Sim), inclusive ao atualizar. Sem senha, uma conta nova recebe uma gerada, mostrada uma única vez. Se alguma linha estiver errada, nada é importado.

## Administração de clientes

Em **Administrador → Clientes**: cadastro, edição, exclusão, marcadores e Excel dos clientes que recebem as mensagens. A lista mostra quem já conversa com o bot (abriu o convite) e a última movimentação.

| Rota | O que faz |
|---|---|
| `GET /api/admin/customers` | clientes, paginados; filtros `q`, `onlyMessaged` e `onlyTest` |
| `POST /api/admin/customers` | cadastra: `name`, `phone`, `address`, `testCustomer`, `doNotContact` |
| `PUT /api/admin/customers/{id}` | altera os mesmos campos; o vínculo com o Telegram é mantido |
| `DELETE /api/admin/customers/{id}` | apaga o cliente, os agendamentos, as respostas, o histórico e as mensagens guardadas |
| `GET /api/admin/customers.xlsx` | exporta |
| `POST /api/admin/customers/import` | importa um `.xlsx` enviado no corpo (até 1 MB e 2000 linhas) |

O marcador **Teste** é só uma identificação. **Não contatar** tira o cliente da [confirmação automática](#confirmação-automática), inclusive do lembrete; o bot continua respondendo a quem escrever, e ele fica fora da [planilha de links de convite](#importação-de-instalações).

Na importação, as colunas `Nome`, `Telefone` e `Endereço` são obrigatórias; `Teste` e `Não contatar` são opcionais (em branco vale Não, inclusive ao atualizar). O telefone identifica o cliente e é comparado exatamente como está escrito. Se alguma linha estiver errada, nada é importado.

## Importação de instalações

Na tela **Agendamentos**, o administrador baixa o modelo, preenche uma instalação por linha (`Nome`, `Telefone`, `Endereço`, `Data` em dia/mês/ano e `Turno` Manhã ou Tarde) e envia a planilha.

- Se alguma linha estiver errada, nada é importado. O limite é de 500 linhas e 1 MB.
- O telefone identifica o cliente: se ele já existe, o nome e o endereço passam a ser os da planilha.
- O que já está cadastrado para o mesmo telefone, dia e turno é ignorado, então reenviar o arquivo não duplica.
- **Baixar links de convite** gera uma planilha com o link do Telegram de cada visita pendente, de hoje em diante, menos as de clientes marcados como "Não contatar". O link permite responder pelo cliente, então trate o arquivo como dado pessoal.

| Rota (só administrador) | O que faz |
|---|---|
| `GET /api/admin/installations/template.xlsx` | modelo vazio |
| `POST /api/admin/installations/import` | importa o `.xlsx` enviado no corpo |
| `GET /api/admin/installations/invitations.xlsx` | links de convite das visitas pendentes |

## Perfil e foto

| Rota | O que faz |
|---|---|
| `GET /api/me` | `id`, `name`, `email` e `hasPhoto` do usuário logado |
| `PUT /api/me` | recebe `name`, `email` e `currentPassword`; a senha só é necessária para trocar o e-mail (`422` se errada, `409` se o e-mail já existe) |
| `PUT /api/me/password` | recebe `currentPassword` e `newPassword` (12 a 72); encerra todas as sessões (`422` se a atual está errada ou a nova é igual ou curta demais) |
| `GET /api/me/photo` | a imagem, ou `404` |
| `PUT /api/me/photo` | a própria imagem no corpo: PNG, JPEG ou WebP, até 1 MB, conferida pelo conteúdo |
| `DELETE /api/me/photo` | remove a foto |

Cada usuário só acessa a própria conta: o id vem do token.

As imagens ficam no Cloudflare R2, em um bucket **privado**. O banco guarda só a chave do arquivo, e a API entrega a foto a quem está logado. Para ligar:

1. No painel da Cloudflare, em **R2 Object Storage**, crie um bucket, sem acesso público.
2. Em **Manage R2 API Tokens**, crie um token **Object Read & Write** limitado a esse bucket. A chave secreta só aparece uma vez.
3. Preencha no `.env`, com o endpoint **sem** o nome do bucket:

```
CLARA_R2_ENDPOINT=https://<account-id>.r2.cloudflarestorage.com
CLARA_R2_BUCKET=<bucket>
CLARA_R2_ACCESS_KEY_ID=
CLARA_R2_SECRET_ACCESS_KEY=
```

4. Reinicie a aplicação.

Sem essas variáveis a aplicação funciona (o log mostra `No image storage configured`), e o envio de foto responde `503`. Com só algumas delas, a aplicação não sobe.

## Front end

Painel em Angular, com componentes Fluent, ícones Lucide e todo o design em [web/src/token.css](web/src/token.css). Com a API rodando:

```shell
cd web
npm install
npm start          # http://localhost:4200
```

Detalhes em [web/README.md](web/README.md). Além das rotas acima, o painel usa:

| Rota | Devolve |
|---|---|
| `GET /api/features` | `devEndpoints`: se o cadastro de teste está disponível |
| `GET /api/appointments` | agendamentos, paginados; os mesmos [filtros da planilha](#relatório-em-excel) |
| `GET /api/appointments/summary` | quantos agendamentos há em cada situação |
| `GET /api/activities` | as movimentações, da mais recente para a mais antiga, paginadas |

| `GET /api/customers?name=` | clientes (8 por página) cujo nome contém o texto (2 letras ou mais), sem diferenciar acentos, paginados |

Toda listagem é paginada: `page` (a primeira é `0`) e `size` (até 100). A resposta é `{items, total, page, size}`. As planilhas continuam trazendo tudo.

## Cadastro de teste

`GET /dev/installations/{numero}/invite` devolve de novo o link de um agendamento, também só no perfil `dev`.

`POST /dev/installations` cadastra um cliente e uma instalação e devolve o convite. Ele não envia mensagem: isso acontece quando o cliente abre o link. O endpoint só existe com o perfil `dev` (`clara.dev-endpoints.enabled`); sem o perfil, responde 404.

```shell
curl -X POST 'localhost:8080/dev/installations?asUrl=true' -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"customerName":"Ana","phone":"+5500000000000","address":"Rua de Teste, 1","date":"2026-12-29","shift":"MORNING"}'
```

| Chamada | Resposta `201` |
|---|---|
| sem `asUrl` | `{"code":"..."}` |
| com `asUrl=true` | `{"url":"https://t.me/USUARIO_DO_BOT?start=..."}` |

| Campo | Regra |
|---|---|
| `customerName` | obrigatório, até 120 caracteres |
| `phone` | obrigatório, até 20 caracteres |
| `address` | obrigatório, até 255 caracteres |
| `date` | obrigatória, no formato `AAAA-MM-DD` |
| `shift` | `MORNING` ou `AFTERNOON` |

Campos inválidos retornam `400`. `asUrl=true` sem `TELEGRAM_BOT_USERNAME` retorna `422` e não cadastra nada. Uma data anterior a hoje retorna `422`. Se o telefone já existir, o cliente é reaproveitado e o nome e o endereço passam a ser os do cadastro mais recente, inclusive nas instalações anteriores dele.

Os endpoints exigem login. Não use o perfil `dev` em um servidor público.

## Banner

O banner exibido na inicialização vem de `src/main/resources/banner.txt`: para trocá-lo, basta editar esse arquivo (ou apagá-lo, para voltar ao banner padrão do Spring). `${spring-boot.version}` é trocado pela versão do Spring Boot na hora de exibir.

O banner sai no console (`spring.main.banner-mode: "console"` no `application.yaml`), com linhas que **não são JSON** no início do log. Para que toda a saída seja JSON, troque o valor por `"off"`.

## Logs JSON e tracing

Os logs saem no console em JSON, um objeto por linha, com `traceId` e `spanId` quando há um span ativo.

- O formato vem do `src/main/resources/logback-spring.xml`, com o `LogstashEncoder` (`logstash-logback-encoder`), em todas as linhas do Spring Boot. Todo log tem o campo `service`, com o valor de `spring.application.name`.
- O tracing usa o Micrometer Tracing com a ponte OpenTelemetry.
- A exportação OTLP de métricas está desligada em `management.otlp.metrics.export.enabled`, para a aplicação não tentar conectar a um collector que não existe. Para enviar métricas, remova essa propriedade e configure o endpoint do collector.
- Os IDs aparecem nos logs emitidos durante uma requisição HTTP.

### Logar objetos com `JsonLog`

```java
private static final Logger log = LoggerFactory.getLogger(MinhaClasse.class);

log.info("pedido recebido");                        // log normal, uma linha
JsonLog.info(log, "teste", "t", t);                 // o objeto sai como JSON: "t":{"name":"arthur"}
JsonLog.error(log, "falha", "t", t, excecao);       // com o stack trace
```

A classe `JsonLog` está em `shared.infrastructure.logging`, fora do `domain`, que não pode usá-la.

### Perfil `dev`

- Com o perfil `dev`, só os logs do `JsonLog` saem **indentados**; os demais continuam em uma linha. Sem o perfil `dev`, todos saem em uma linha.
- No IntelliJ: em *Run > Edit Configurations*, no campo *Active profiles*, informe `dev`.
- No terminal: `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev` ou `SPRING_PROFILES_ACTIVE=dev java -jar target/clara-api-0.0.1-SNAPSHOT.jar`.
- Não use `dev` em produção: a saída indentada ocupa várias linhas por log, e coletores de log costumam esperar um JSON por linha.

### Cuidado com dados sensíveis

Não registre senha, token, CPF nem dados de cartão. `JsonLog` serializa o objeto inteiro: todos os campos do objeto vão para o log.

## Fitness functions

Os testes de arquitetura ficam em `src/test/java/io/github/arthursouto/claraapi/architecture` e rodam no `./mvnw verify`.
O build quebrar quando alguém viola a arquitetura é intencional: é isso que mantém a estrutura certa ao longo do tempo.

Regras ativas neste projeto:

- `FF-LAY-01` (HexagonalLayersTest): Dependências só no sentido adapter/infrastructure → application → domain.
- `FF-LAY-02` (HexagonalLayersTest): Cada contexto só usa os contextos listados para ele.
- `FF-DOM-01` (DomainPurityTest): O domínio não depende de Spring, JPA, Hibernate, Lombok nem Jackson.
- `FF-PRT-01` (PortsTest): Tipos diretamente em port.in e port.out são interfaces.
- `FF-PRT-02` (PortsTest): Só casos de uso implementam portas de entrada.
- `FF-ADP-01` (AdaptersTest): Adapters de entrada não dependem de adapters de saída.
- `FF-ADP-02` (AdaptersTest): Controllers só em adapter.in.
- `FF-ADP-03` (AdaptersTest): Controllers falam com port.in, não com casos de uso nem repositórios.
- `FF-COD-01` (CodingRulesTest): Sem @Autowired em campo; injeção por construtor.
- `FF-COD-02` (CodingRulesTest): Domínio e aplicação não têm @Service, @Component nem @Repository.
- `FF-COD-03` (CodingRulesTest): Sem uso de System.out nem System.err.

- Para aceitar as violações que já existem e barrar só as novas, envolva a regra com `FreezingArchRule.freeze(...)`.
- Para desligar um grupo de regras, remova a classe de teste correspondente.
