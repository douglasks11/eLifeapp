# elifee

Agenda online para salões de beleza e barbearias: 1 master e até 2 profissionais por salão, serviços com duração, agenda configurável e link público de agendamento.

Acompanhamento do MVP: `docs/acompanhamento-mvp.html`

## Estrutura

- `api/`: Quarkus 3.35 (Java 21), Postgres, Flyway e JDBC puro (sem JPA)
- `web/`: React + Vite + TypeScript
- `infra/`: docker-compose do ambiente local e definição do elifee no Casdoor
- `/admin` na web: administração do sistema (permissão SYSTEM_ADMIN, dada por `deploy/admin.sh`); em dev, entre como "Sofia"
- `deploy/`: publicação no home lab; passo a passo em [DEPLOY.md](DEPLOY.md)

## Rodando local

Pré-requisitos: Docker, JDK 21 e Node 22.

### Jeito rápido (Windows)

```powershell
.\dev.cmd            # sobe Postgres + S3 local + API + web e abre o navegador (duplo clique também funciona)
.\dev.cmd status     # o que está rodando
.\dev.cmd down       # para tudo (os dados do banco ficam)
.\dev.cmd reset-db   # para a API e APAGA o banco local; o salão demo volta no próximo up
.\dev.cmd test       # testes da API
```

A API e a web abrem cada uma em sua janela, com os logs. O script acha sozinho um JDK 21+ (`JAVA_HOME`, `~/.jdks` ou `Program Files`) e roda `npm install` na primeira vez.

### Passo a passo

```bash
# 1. Banco (porta 5434) e S3 local das fotos (LocalStack, porta 4567)
cd infra && docker compose up -d

# 2. API (porta 8085, Swagger em http://localhost:8085/q/swagger-ui)
cd api
export JAVA_HOME="$HOME/.jdks/graalvm-jdk-21.0.2"   # qualquer JDK 21
./gradlew quarkusDev

# 3. Web (porta 5175)
cd web
npm install
npm run dev
```

Abra http://localhost:5175 e crie uma conta ou use uma de demonstração.

## Contas e login (Casdoor)

As contas ficam no Casdoor compartilhado (https://login.doliveira.site), numa organização própria, `elifee`. O banco do app guarda só o `sub` do usuário, ligado ao salão e ao papel.

- **Criar no Casdoor (uma vez por ambiente):** `infra/casdoor/elifee.json` declara a organização, o certificado e as aplicações `elifee-dev` e `elifee-prod`. O script cria o que faltar e precisa do clientId/clientSecret da `app-built-in`:

  ```powershell
  $env:CASDOOR_ADMIN_CLIENT_ID = '...'; $env:CASDOOR_ADMIN_CLIENT_SECRET = '...'
  .\infra\casdoor\provisionar.ps1 -SoConferir      # só mostra o que faria
  .\infra\casdoor\provisionar.ps1                  # dev
  .\infra\casdoor\provisionar.ps1 -Ambiente prod   # produção
  ```

  Com `-Atualizar`, os campos do JSON substituem os do painel; o certificado e os provedores ligados (Google, e-mail) são mantidos. `-GoogleJson` liga o login com Google a partir do JSON baixado do Google Cloud.
- **Web:** Authorization Code + PKCE, sem segredo no navegador (`web/src/auth/oidcAuth.ts`). A sessão dura 1 h e se renova sozinha por até 30 dias.
- **API:** `quarkus-oidc` aceita só token de acesso emitido para a aplicação do ambiente.
- **Ainda não tem:** login com Google, verificação de e-mail e recuperação de senha (faltam os provedores na aplicação).

O client id padrão é `elifee-dev` em desenvolvimento e `elifee-prod` em produção. Para trocar: `CASDOOR_URL` e `CASDOOR_CLIENT_ID` na API, `VITE_CASDOOR_URL` e `VITE_CASDOOR_CLIENT_ID` no build da web.

## Modo demonstração (login fake)

Para testar sem criar conta, a tela de entrada tem "Testar com uma conta de demonstração". O modo só fica ligado nos perfis `dev` e `test` (`elife.demo.enabled`); fora deles a API recusa o token demo.

- **Master (Carla):** vê tudo, edita o salão, convida e remove profissionais.
- **Profissional (Rafael e Juliana):** vê a própria agenda e a equipe.
- **Cliente (Ana):** vê "Meus agendamentos" e agenda pelo link público do salão demo (`/s/studio-demo`).
- **Nova conta:** conta zerada, para testar o cadastro de um salão do zero ou aceitar um convite.

A faixa laranja no topo troca de usuário e reseta os dados demo. O salão demo é criado sozinho quando a API sobe.

Por trás, `POST /v1/demo/login` emite um JWT local (chaves em `api/src/main/resources/demo-keys/`, **só para dev**) com as mesmas claims do Casdoor. `auth/TenantPorEmissor` escolhe quem valida cada token, e o resto da API lê o usuário pela classe `UsuarioAtual`.

## O que já funciona

- **Equipe:** 1 master e até 2 profissionais. Os convites ocupam vaga, e não dá para remover um profissional que tem agenda futura.
- **Serviços por profissional:** duração, intervalo de limpeza, preço e categoria.
- **Jornada semanal:** faixas por dia, em que a pausa é o vão entre duas faixas. Folgas e bloqueios por data e hora.
- **Agenda:** visão de dia (uma coluna por profissional) e de semana, com a data na URL (`/agenda?data=2026-12-22&modo=semana`). Clique num horário vazio para agendar e arraste para remarcar. Encaixe passa por cima da jornada e de conflitos.
- **Conflitos:** dois agendamentos ativos sobrepostos para o mesmo profissional são barrados no próprio Postgres (`EXCLUDE USING gist`), mesmo com duas pessoas agendando ao mesmo tempo.
- **Link público `/s/{slug}`:** o cliente agenda em 4 passos, respeitando a antecedência mínima e máxima do salão, e recebe um link `/a/{token}` para ver ou cancelar sem login.

- **CRM (`/clientes`):**
  - Cada cliente tem visitas, gasto, ticket médio, frequência, última visita, profissional preferido e faltas.
  - Na ficha ficam etiquetas, aniversário, origem e anotações. Alergias só são guardadas com consentimento registrado (LGPD).
  - Segmentos prontos com mensagem de WhatsApp: hora do retorno, sumidos, aniversariantes, quem mais gasta e quem falta. Quem não autorizou mensagens fica de fora.
- **Uso fácil, pensado no celular:**
  - Menu em dois grupos ("Dia a dia" e "Configurar"), com ícone e nome. No celular vira uma barra embaixo: Início, Agenda, + Agendar, Clientes e Mais.
  - Primeiro acesso: convite para o guia rápido (balões que passam pelas telas, um roteiro para o master e outro para o profissional; fica em "Guia rápido") e a lista "Deixe seu salão pronto" no Início, que só mostra o que falta.
  - Início curto: números numa faixa, abas Hoje, Confirmar e Chamar. Agenda com controles numa linha, troca de dia arrastando e semana em lista no celular.
  - Página do cliente: pula "Com quem?" se só há um profissional, desce sozinha para o próximo passo, tem barra fixa com resumo e botão Confirmar, lembra nome e WhatsApp, e o link do agendamento tem "Agendar de novo".
- **Promoções (`/promocoes`, só o master):**
  - Cupons personalizados: desconto em % ou R$, cor, descrição, validade, limite de usos (total e por cliente), valor mínimo, dias da semana, tipo de serviço e "só primeira visita". Dá para pausar, e um cupom já usado não se apaga (fica no histórico). "Divulgar" manda o link `/s/{slug}?cupom=CODIGO`, que já aplica o cupom.
  - O cliente digita o cupom no link e a equipe no "Novo agendamento". O desconto aparece antes de confirmar, e todas as regras são conferidas de novo na API ao gravar. O agendamento guarda o valor cobrado (com desconto) e o desconto à parte.
  - Cartão fidelidade: a cada N visitas concluídas (com valor mínimo e data de início configuráveis), o cliente ganha um cupom pessoal `FIEL-…` de uso único, com validade. Os carimbos aparecem no link do cliente e na ficha. A lista "Quase lá" chama pelo WhatsApp quem está perto do prêmio.
- **Fotos:** profissional (com apresentação curta, mostrada na página pública) e cliente.
  - O navegador recorta em quadrado, reduz para 512 px em JPEG (sem os metadados da câmera) e envia direto ao S3 por URL pré-assinada. A API só assina, confere o arquivo e guarda a chave.
  - Bucket privado `elife-fotos`; a leitura também é por URL assinada (2 h). Em dev e nos testes o bucket roda no LocalStack e é criado pela API ao subir.
  - Quem pode: o master edita todos; o profissional, só o próprio perfil; a foto do cliente é da conta (`clientes/{id da conta}/`, fora da pasta dos salões): só a própria pessoa envia, e os salões onde ela agenda com a conta veem.

Horários são guardados no horário local do salão (`salao.fuso`, padrão `America/Sao_Paulo`).

## Fotos em produção (S3)

O bucket de produção é criado fora do app (`elife.fotos.criar-bucket` fica `false` fora de dev e teste):

1. Bucket privado `elife-fotos` (bloqueio de acesso público ligado).
2. Usuário IAM só com `s3:PutObject`, `s3:GetObject`, `s3:DeleteObject`, `s3:ListBucket` nesse bucket.

Variáveis da API: `AWS_REGION`, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `ELIFE_FOTOS_BUCKET`, `ELIFE_FOTOS_PASTA` (se o bucket for dividido com outro sistema) e, se o endpoint for outro (MinIO, R2), `QUARKUS_S3_ENDPOINT_OVERRIDE` e `AWS_S3_PRESIGN_ENDPOINT`.

## Segurança

- **Swagger:** só em dev e test. Em produção `/q/openapi` e `/q/swagger-ui` não existem.
- **CORS:** só a origem de `ELIFE_WEB_URL`.
- **Limite de chamadas** nas rotas sem login, por IP (`@Limite`): 10 agendamentos e 60 conferências de cupom a cada 10 min; 180 leituras por minuto. O IP vem do cabeçalho `CF-Connecting-IP`; fora da Cloudflare, ajuste `ELIFE_CABECALHO_IP`. A contagem fica na memória de cada instância.
- **Telefone não é prova de identidade:** cartão fidelidade e prêmio só aparecem para a conta ligada à ficha, e "Meus agendamentos" mostra só o que a conta marcou.
- **CSP** em `web/nginx.conf`: um novo serviço externo (script, fonte, imagem) precisa entrar lá, senão o navegador bloqueia.

## Testes

```bash
cd api && ./gradlew test   # sobe um Postgres descartável via Docker
```
