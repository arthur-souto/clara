// Filtro entre o túnel e a aplicação: repassa somente os webhooks do Telegram e do WhatsApp e recusa o resto,
// para o painel, o login e a API não ficarem expostos na internet.
//
//   node scripts/webhook-tunnel.mjs      e, em outro terminal,      ngrok http 127.0.0.1:4300
import { createServer, request } from 'node:http';

const port = Number(process.env.TUNNEL_PORT ?? 4300);
const application = Number(process.env.SERVER_PORT ?? 8080);

createServer((req, res) => {
  const allowed = (req.method === 'POST' && req.url === '/telegram/webhook')
    || (req.url.split('?')[0] === '/whatsapp/webhook' && (req.method === 'GET' || req.method === 'POST'));
  if (!allowed) {
    res.writeHead(404);
    res.end();
    return;
  }
  const upstream = request(
    { host: 'localhost', port: application, method: req.method, path: req.url, headers: req.headers },
    (reply) => {
      res.writeHead(reply.statusCode, reply.headers);
      reply.pipe(res);
    },
  );
  upstream.on('error', () => {
    res.writeHead(502);
    res.end();
  });
  req.pipe(upstream);
}).listen(port, '127.0.0.1', () => console.log(`Webhooks em 127.0.0.1:${port} -> localhost:${application}`));
