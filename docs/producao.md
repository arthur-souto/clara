# O que falta para ir para produção

Hoje o sistema serve para demonstração e desenvolvimento local. Os itens estão em ordem de prioridade.

## Bloqueia a publicação

### Segurança

- [x] **Autenticação** no relatório, na API do painel e no cadastro de teste.
- [ ] **Perfis de acesso aos clientes.** Há o papel de administrador para os usuários, mas todo logado vê os dados de todos os clientes.
- [x] **Gestão de usuários** pelo administrador.
- [ ] **Recuperação de senha** e troca obrigatória da senha inicial. A troca pela própria pessoa já existe.
- [ ] **Registro de ações administrativas:** quem cadastrou, alterou ou excluiu cada conta.
- [ ] **Chave JWT fixa** em um cofre de segredos, e um plano para trocá-la.
- [ ] **Limite de tentativas compartilhado.** Hoje fica em memória, por instância. Atrás de um proxy que não seja local, ele precisa informar o endereço real do cliente.
- [ ] **Perfil `dev` desligado.** Ele é só para teste: cadastra instalações e mostra links de convite.
- [ ] **Swagger desligado ou protegido.** `/swagger-ui.html` e `/v3/api-docs` estão habilitados por padrão (`springdoc.api-docs.enabled` e `springdoc.swagger-ui.enabled`).
- [ ] **Segredos fora do `.env`.** Token do bot, secret do webhook, chaves do R2 e senha do banco em um cofre de segredos. A senha padrão `clara` não pode ir para o servidor.

### Dados pessoais (LGPD)

- [ ] Definir quem acessa os dados dos clientes e por quanto tempo eles são guardados.
- [ ] Limpar `mensagem_processada`: guarda o texto enviado, que pode conter o nome do cliente, e hoje só sai quando o cliente é excluído.
- [ ] Definir o prazo para apagar conversas, fotos e localizações guardadas.
- [ ] **Valor de evidência:** a imagem da conversa não tem assinatura nem código de verificação que mostre se foi editada.
- [x] Excluir um cliente a pedido, pela área do administrador.

### Infraestrutura

- [ ] Hospedagem com HTTPS e domínio fixo no lugar do ngrok, e o webhook registrado nessa URL.
- [ ] PostgreSQL gerenciado, com backup e restauração testada. O `docker-compose.yml` é só para desenvolvimento.
- [ ] Empacotamento para o deploy (não há `Dockerfile`) e publicação pelo CI, que hoje só compila e testa o backend, não o `web/`.

## Necessário para a operação

- [x] **RF01, cadastro de instalações:** importação da planilha do operador.
- [x] **Respeitar "Não contatar":** a confirmação automática e a planilha de links de convite deixam esses clientes de fora.
- [x] **WhatsApp:** o bot responde pela API oficial quem escreve para o número, reconhecido pelo telefone.
- [ ] **WhatsApp, iniciar a conversa:** enviar a confirmação sem o cliente escrever exige templates aprovados, forma de pagamento e verificação da empresa.
- [ ] **Aviso ao operador (RF07):** o lembrete e o `SEM_RESPOSTA` existem, mas o operador só vê no painel.
- [ ] **Envio em lotes:** a confirmação automática não tem limite por rodada.
- [x] **Fila de atendimento:** a tela Atendimento lista quem o bot não entendeu, com contador no menu.
- [ ] **Aviso ao atendente:** não há notificação fora do painel.
- [ ] **Confirmação do reagendamento:** o bot registra o dia e o turno pedidos, mas não consulta a agenda nem há como a empresa aprovar ou recusar a nova data.

## Qualidade e acompanhamento

- [ ] Testes automatizados com um PostgreSQL real (por exemplo, Testcontainers). Hoje as consultas e migrations não são cobertas pelo `./mvnw verify`.
- [ ] Alertas para erros `500`, falhas de envio (`Message delivery failed`) e erros de entrega no `getWebhookInfo`.
- [ ] Destino para os logs, métricas e traces. A exportação de métricas está desligada.
- [ ] Teste de carga no ambiente final, considerando os limites de envio do Telegram. Os testes já feitos foram locais, com o Telegram e a Meta falsos.
- [ ] **Fila de envio:** o webhook só responde depois de enviar a resposta; a Meta pede mediana de até 250 ms.
- [ ] **Mais de uma instância:** os avisos do WebSocket ficam na memória de cada uma.

## Melhorias conhecidas

- [ ] Opção de voltar quando o cliente digita `2` ou `3` por engano.
- [x] Permitir cancelar ou remarcar um agendamento já confirmado.
- [ ] Responder a áudios, figurinhas e documentos; hoje o bot lê texto, fotos e localização.
