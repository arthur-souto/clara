# clara-api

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


Um pacote só existe quando há uma classe real nele.

## Como rodar

```shell
./mvnw spring-boot:run
```

Para compilar e testar:

```shell
./mvnw verify
```

## Bot do Telegram

`POST /telegram/webhook` responde a cada texto recebido com `Você disse: <texto>`.

Defina `TELEGRAM_BOT_TOKEN` e `TELEGRAM_WEBHOOK_SECRET` no ambiente (ou na configuração de execução do IDE) ou em um arquivo `.env` na raiz, seguindo o `.env.example`, sem aspas e sem `export`. A aplicação não sobe sem as duas.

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

## Banner

O banner exibido na inicialização vem de `src/main/resources/banner.txt`: para trocá-lo, basta editar esse arquivo (ou apagá-lo, para voltar ao banner padrão do Spring). `${spring-boot.version}` é trocado pela versão do Spring Boot na hora de exibir.

Com `logs-json` o banner **não aparece** (`spring.main.banner-mode: "off"` no `application.yaml`), para que toda a saída do console seja JSON. Para exibi-lo mesmo assim, troque o valor `"off"` por `console`: o banner passa a sair no console, mas com linhas que **não são JSON** no início do log.

## Logs JSON e tracing

Os logs saem no console em JSON, um objeto por linha, com `traceId` e `spanId` quando há um span ativo.

- O formato vem do `src/main/resources/logback-spring.xml`, com o `LogstashEncoder` (`logstash-logback-encoder`), em todas as linhas do Spring Boot. Todo log tem o campo `service`, com o valor de `spring.application.name`.
- O banner do Spring está desligado (`spring.main.banner-mode: "off"`), para toda a saída do console ser JSON.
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
