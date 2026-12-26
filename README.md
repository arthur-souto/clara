# clara-api

Bot do Telegram para confirmar instalações. Os requisitos estão em [docs/requisitos-confirmacao-instalacao.md](docs/requisitos-confirmacao-instalacao.md).

Hoje o bot atende o link de convite (`/start CODIGO`) e envia a confirmação com as três opções. Ele ainda **não trata as respostas**: qualquer outro texto é devolvido como `Você disse: <texto>`.

Projeto gerado pelo [Archwright](https://github.com/arthur-souto/archwright), com a arquitetura montada desde o primeiro commit.

## Resumo

| | |
|---|---|
| Arquitetura | Hexagonal em camadas |
| Spring Boot | 4.2.1 |
| Java | 25 |
| Kit de dependências | Básico |
| Pacote base | `io.github.arthursouto.claraapi` |

## Estrutura de pacotes

```text
io.github.arthursouto.claraapi
├── domain            modelo e exceções, sem framework
├── application
│   ├── port.in       casos de uso oferecidos
│   ├── port.out      o que a aplicação precisa de fora
│   └── usecase       implementação dos casos de uso
└── infrastructure
    ├── adapter.in    webhook e endpoint de teste
    ├── adapter.out   Telegram e PostgreSQL (JPA)
    ├── config        beans e propriedades
    └── logging       logs em JSON
```

Um pacote só existe quando há uma classe real nele.

## Como rodar

Você precisa de Java 25, Docker e, para receber mensagens do Telegram, do ngrok.

1. Copie o `.env.example` para `.env` e preencha.
2. Inicie o banco: `docker compose up -d`.
3. Suba a aplicação: `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`.
4. [Abra o túnel](#desenvolvimento-com-ngrok) e [registre o webhook](#registrar-o-webhook).
5. [Cadastre uma instalação de teste](#cadastro-de-teste) e abra o link devolvido.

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
| `CLARA_COMPANY_NAME` | não | `Clara` | nome da empresa na mensagem; se definida, não pode ficar vazia |
| `DB_URL` | não | `jdbc:postgresql://localhost:5432/clara` | endereço do banco |
| `DB_USERNAME` / `DB_PASSWORD` | não | `clara` / `clara` | acesso ao banco |
| `DB_PORT` | não | `5432` | porta publicada pelo Docker Compose |
| `SERVER_PORT` | não | `8080` | porta da aplicação |

## Bot do Telegram

O Telegram não deixa o bot iniciar a conversa. O cliente precisa abrir o link de convite `https://t.me/USUARIO_DO_BOT?start=CODIGO` e tocar em **Iniciar**.

| Mensagem recebida em `POST /telegram/webhook` | O que o bot faz |
|---|---|
| `/start CODIGO` válido | vincula o chat ao cliente e envia a confirmação |
| `/start CODIGO` desconhecido | avisa que não encontrou o convite |
| `/start CODIGO` já usado por outro chat | não responde e registra `Update discarded` |
| qualquer outro texto | responde `Você disse: <texto>` |

- O código aceita até 64 letras, números, `_` ou `-`. Quem tem o código vincula a instalação ao próprio chat, por isso use valores aleatórios.
- Um chat pertence a um único cliente. O mesmo cliente pode ter várias instalações.
- O vínculo é gravado em uma transação, e a mensagem só é enviada depois do commit.

### Desenvolvimento com ngrok

O Telegram só entrega updates em uma URL HTTPS pública. Com a aplicação rodando, abra um túnel em outro terminal:

```shell
ngrok http 8080
```

Se usar `SERVER_PORT`, troque `8080` pela mesma porta. O webhook deve ser registrado com a URL HTTPS que o ngrok mostrar, seguida de `/telegram/webhook`, e com o mesmo valor de `TELEGRAM_WEBHOOK_SECRET` no parâmetro `secret_token`.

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

Uma migration já aplicada não deve ser editada; crie uma nova (`V2__...`).

Para desvincular todos os chats em um banco de testes:

```shell
docker compose exec -T postgres psql -U clara -d clara -c "UPDATE cliente SET chat_id = NULL;"
```

## Cadastro de teste

`POST /dev/installations` cadastra um cliente e uma instalação e devolve o convite. Ele não envia mensagem: isso acontece quando o cliente abre o link. O endpoint só existe com o perfil `dev` (`clara.dev-endpoints.enabled`); sem o perfil, responde 404.

```shell
curl -X POST 'localhost:8080/dev/installations?asUrl=true' -H 'Content-Type: application/json' \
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

Campos inválidos retornam `400`. `asUrl=true` sem `TELEGRAM_BOT_USERNAME` retorna `422` e não cadastra nada. Se o telefone já existir, o cliente é reaproveitado e o nome e o endereço novos são ignorados.

O endpoint não tem autenticação: com um túnel aberto, quem souber a URL consegue cadastrar. Não use o perfil `dev` em um servidor público.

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

A classe `JsonLog` está em `infrastructure.logging`, fora do `domain`, que não pode usá-la.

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
- `FF-LAY-02` (HexagonalLayersTest): Sem ciclos entre pacotes de primeiro nível.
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
