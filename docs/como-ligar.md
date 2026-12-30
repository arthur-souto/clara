# Como ligar a Clara

Passo a passo para rodar o bot no Telegram e no WhatsApp a partir desta máquina. A referência completa das variáveis e das regras está no [README](../README.md).

## O que fica rodando

| Processo | Porta | Para quê |
|---|---|---|
| PostgreSQL (Docker) | 5432 | banco |
| Aplicação Java | 8080 | API e bot |
| Filtro de webhooks (`scripts/webhook-tunnel.mjs`) | 4300 | deixa passar só os dois webhooks |
| ngrok | | endereço HTTPS público |
| Painel (opcional) | 4200 | uso local |

Telegram e Meta chegam assim: `ngrok` → filtro (4300) → aplicação (8080).

## 1. Preparar uma vez

Você precisa de Java 25, Docker, Node.js e ngrok (com a conta configurada: `ngrok config add-authtoken ...`).

Copie o `.env.example` para `.env` e preencha, sem aspas e sem `export`. O `.env` tem segredos e não vai para o Git.

| Variável | De onde vem |
|---|---|
| `TELEGRAM_BOT_TOKEN`, `TELEGRAM_BOT_USERNAME` | @BotFather, no Telegram |
| `TELEGRAM_WEBHOOK_SECRET` | você inventa: `openssl rand -hex 32` |
| `CLARA_ADMIN_EMAIL`, `CLARA_ADMIN_PASSWORD` | primeiro usuário do painel; só valem enquanto não existir usuário |
| `CLARA_JWT_PRIVATE_KEY` | chave RSA ([autenticação](../README.md#autenticação)) |
| `WHATSAPP_ACCESS_TOKEN` | token permanente ([abaixo](#2-configurar-o-whatsapp-na-meta-uma-vez)) |
| `WHATSAPP_PHONE_NUMBER_ID`, `WHATSAPP_BUSINESS_ACCOUNT_ID` | painel do app, em *WhatsApp > Configuração da API* |
| `WHATSAPP_APP_SECRET` | painel do app, em *Configurações do app > Básico* |
| `WHATSAPP_VERIFY_TOKEN` | você inventa: `openssl rand -hex 32` |

Sem as variáveis do WhatsApp, só o Telegram funciona.

## 2. Configurar o WhatsApp na Meta (uma vez)

1. Tenha um número só para a API, capaz de receber SMS ou ligação. Não abra o WhatsApp comum com ele.
2. Em [developers.facebook.com](https://developers.facebook.com), crie o app com o produto WhatsApp, ligado ao portfólio da empresa.
3. Em *WhatsApp > Configuração da API*, adicione e verifique o número.
4. Publique o app.
5. No Gerenciador de Negócios, em *Usuários do sistema*, crie um usuário, dê a ele o app e a conta do WhatsApp, e gere um token sem expiração com `whatsapp_business_messaging` e `whatsapp_business_management`. É o `WHATSAPP_ACCESS_TOKEN`.

O webhook é configurado depois, no passo 4, porque a Meta chama o endereço na hora de salvar.

## 3. Ligar (toda vez)

Na raiz do projeto, um terminal para cada comando que fica rodando:

```shell
docker compose up -d                                   # banco
./mvnw spring-boot:run                                 # aplicação (ou pelo IntelliJ)
node scripts/webhook-tunnel.mjs                        # filtro
ngrok http 127.0.0.1:4300                              # túnel
cd web && npm install && npm start                     # painel em http://localhost:4200
```

As migrações do banco rodam sozinhas quando a aplicação sobe. O ngrok mostra o endereço `https://...` usado no próximo passo.

Não aponte o ngrok direto para a 8080: isso expõe o login e a API.

## 4. Registrar os webhooks

Só é preciso quando o endereço do ngrok muda. Sem domínio fixo, ele muda toda vez que o ngrok reinicia; o ngrok oferece um domínio fixo, usado com `ngrok http --url=SEU-DOMINIO 127.0.0.1:4300`.

**Telegram**

```shell
set -a; source .env; set +a
URL=https://SEU-DOMINIO

curl "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/setWebhook" \
  --data-urlencode "url=${URL}/telegram/webhook" \
  --data-urlencode "secret_token=${TELEGRAM_WEBHOOK_SECRET}"
```

**WhatsApp**, no painel do app, em *WhatsApp > Configuração*:

- URL de callback: `https://SEU-DOMINIO/whatsapp/webhook`
- Token de verificação: o valor de `WHATSAPP_VERIFY_TOKEN`
- Campos do webhook: assine `messages`

Na primeira vez, inscreva também a conta do WhatsApp Business no app, se as mensagens não chegarem:

```shell
curl -X POST "https://graph.facebook.com/v23.0/${WHATSAPP_BUSINESS_ACCOUNT_ID}/subscribed_apps" \
  -H "Authorization: Bearer ${WHATSAPP_ACCESS_TOKEN}"
```

## 5. Testar

1. No painel, cadastre ou [importe](../README.md#importação-de-instalações) uma instalação de hoje em diante.
2. **WhatsApp:** com o telefone cadastrado, mande "oi" para o número da empresa. O bot reconhece o telefone e pergunta sobre a visita.
3. **Telegram:** abra o link de convite da instalação e toque em **Iniciar**.

No Telegram, responda `1` para confirmar, `2` para remarcar ou `3` para cancelar; no WhatsApp, toque no botão correspondente (digitar o número também vale). Depois de confirmar, valem `remarcar`, `cancelar` e `voltar`.

No WhatsApp o bot só responde: ele não escreve primeiro, e a resposta em texto livre só é aceita até 24 horas depois da mensagem do cliente. A confirmação automática vale apenas para o Telegram; mantenha `CLARA_CONFIRMATIONS_ENABLED=false` se não quiser que o bot escreva sozinho.

## 6. Desligar

`Ctrl+C` no ngrok, no filtro e na aplicação, e `docker compose stop` para o banco. Com o túnel desligado o bot não recebe mensagens; Telegram e Meta tentam entregar de novo por um tempo limitado.

## Quando o bot não responde

| Sintoma | O que conferir |
|---|---|
| Nada chega, nos dois canais | aplicação, filtro e ngrok rodando; o endereço registrado é o atual |
| Só o Telegram falha | `curl "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/getWebhookInfo"` mostra o último erro |
| A Meta não aceita a URL | `WHATSAPP_VERIFY_TOKEN` igual nos dois lados e aplicação reiniciada depois de mudar o `.env` |
| Log `Webhook request rejected` | secret do Telegram ou `WHATSAPP_APP_SECRET` errado |
| Log `WhatsApp responded with status 401` | token inválido ou vencido |
| O bot diz que não encontrou instalação | telefone do cadastro diferente do que escreveu, ou repetido em dois clientes |
| Log `WhatsApp did not deliver a message` | o número do erro, na documentação da Meta; a conversa fica marcada como não entregue |
| Log `Message ignored` | tipo não tratado, como áudio |

## Custos

Texto livre dentro das 24 horas tem uma franquia mensal e depois é cobrado por mensagem; templates são cobrados. Confira a tabela atual da Meta antes de contar com um valor. O projeto não envia templates.
