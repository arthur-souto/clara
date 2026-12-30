# Arquitetura atual

Uma aplicação Spring Boot, um banco PostgreSQL e um painel Angular.

## Visão geral

![Visão geral da arquitetura](arquitetura-visao-geral.svg)

| Nº | De → para | Comunicação | Tipo | Detalhes |
|---|---|---|---|---|
| 1 | Meta / Telegram → clara-api | webhook (HTTPS POST) | síncrona | assinatura HMAC na Meta, segredo no cabeçalho no Telegram; o `200` sai depois do envio |
| 2 | clara-api → Meta / Telegram | HTTPS REST | síncrona | conecta em até 3 s e espera até 10 s; threads virtuais |
| 3 | clara-api → Meta / Telegram | HTTPS GET | síncrona | fotos da instalação são buscadas no canal quando alguém abre |
| 4 | Painel → clara-api | HTTPS REST | síncrona | token JWT |
| 5 | clara-api → Painel | WebSocket `/ws/events` | assíncrona | a primeira mensagem do painel é o token; no máximo um aviso por segundo |
| 6 | clara-api → PostgreSQL | JDBC (JPA e SQL) | síncrona | migrations com Flyway |
| 7 | clara-api → R2 | API S3 | síncrona | fotos de perfil, opcional |

O agendador de confirmações roda dentro da aplicação e está desligado por padrão (`CLARA_CONFIRMATIONS_ENABLED=false`).

## Contextos delimitados

A seta significa "usa". Todos usam `shared`; `config` monta a aplicação.

```mermaid
flowchart TD
    identity[identity<br/>usuários e login]
    customers[customers<br/>clientes e endereço]
    scheduling[scheduling<br/>instalações e visitas]
    messaging[messaging<br/>bot, canais e atendimento]
    reporting[reporting<br/>Excel e atividades]

    customers --> identity
    scheduling --> identity
    scheduling --> customers
    scheduling <--> messaging
    messaging --> customers
    reporting --> scheduling
```

`scheduling` e `messaging` dependem um do outro. É o que precisa ser desfeito antes de separar em serviços.

## Camadas dentro de cada contexto

```mermaid
flowchart LR
    entrada[adapter.in<br/>webhook, REST, agendador] --> portaIn[port.in] --> caso[usecase] --> portaOut[port.out]
    saida[adapter.out<br/>banco, Meta, Telegram, Excel] -. implementa .-> portaOut
    caso --> dominio[domain]
```

## Caminho de uma mensagem

```mermaid
sequenceDiagram
    participant C as Cliente
    participant M as Meta ou Telegram
    participant A as clara-api
    participant B as PostgreSQL
    participant P as Painel

    C->>M: mensagem
    M->>A: webhook
    A->>B: registra e atualiza a instalação
    A-->>P: aviso por WebSocket
    A->>M: resposta
    M->>C: resposta
    A-->>M: 200
    Note over A,M: o 200 só sai depois do envio
```
