# Painel da Clara

Front end em Angular 22 (componentes standalone e signals), com [Fluent UI Web Components](https://github.com/microsoft/fluentui/tree/master/packages/web-components) e ícones [Lucide](https://lucide.dev).

## Rodar

Com a API em `localhost:8080`:

```shell
npm install
npm start        # http://localhost:4200
npm test
npm run build    # gera dist/clara-web
```

O [proxy.conf.json](proxy.conf.json) repassa `/api`, `/auth`, `/dev`, `/reports` e o WebSocket `/ws` para a API. Depois de mudá-lo, reinicie o `npm start`. Em produção, o servidor que entregar o `dist` precisa fazer o mesmo repasse e devolver o `index.html` para as demais rotas.

## Telas

| Rota | Tela |
|---|---|
| `/login` | entrada |
| `/` | Dashboard: indicadores, situação e atividade recente |
| `/despacho` | quem o técnico deve visitar, análise de foto e endereço, resultado das visitas |
| `/economia` | economia estimada, visitas perdidas e custo por visita |
| `/atendimento` | quem o bot não entendeu: conversa, resposta e conclusão |
| `/agendamentos` | lista com busca, filtros e o link de convite |
| `/instalacoes/nova` | cadastro de teste, só quando a API está no perfil `dev` |
| `/relatorios` | pré-visualização e download da planilha |
| `/usuario` | nome, e-mail e foto |
| `/administrador` | usuários, marcadores e Excel, só para administradores |
| `/administrador/clientes` | clientes, marcadores e Excel, só para administradores |

## Onde fica cada coisa

```text
src/app
├── core       sessão, interceptor do token, usuário atual e chamadas à API
├── layout     cabeçalho e menu lateral
├── pages      uma pasta por tela
└── shared     ícones, paginação, janela da conversa e redução de imagem
```

## Design

Cores, fontes, espaçamentos e medidas ficam em [src/token.css](src/token.css); os componentes usam só `var(--...)`. A interface é preto e branco, com cor apenas na logo (`public/brand/`) e nas situações.

Para pôr uma foto no login, coloque o arquivo em `public/` e troque `--claraLoginImage: none` por `url('/login.jpg')`.

## Sessão

O `accessToken` fica só na memória e o `refreshToken` no `localStorage`, para a sessão sobreviver a um F5. A renovação é uma por vez, mesmo com várias abas, porque reusar um token de renovação encerra a sessão. Como o `localStorage` é acessível por JavaScript, não adicione scripts de terceiros sem avaliar esse risco.
