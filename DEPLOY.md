# Deploy do elifee no home lab

Publica o elifee em **https://elifee.app** (site) e **https://api.elifee.app** (API), no servidor que já roda o quebradanews e o centraldevendas. O login usa o Casdoor que já existe, https://login.doliveira.site.

Os comandos rodam **no servidor**, por SSH, salvo quando o passo disser outra coisa. Para um ambiente de dev, veja o fim do arquivo.

```
navegador -> Cloudflare -> túnel de prod -> Traefik -> elifee-prod-web  (nginx)
                                                    -> elifee-prod-api  (Quarkus) -> elifee-prod-postgres
```

## Regras para quem for executar (pessoa ou Claude)

- O Casdoor, o Traefik e os túneis são **compartilhados**. Só crie coisas novas com nome `elifee`; não edite nem reinicie o que é dos outros projetos.
- Rode o passo 3 primeiro com `-SoConferir` e mostre o resultado ao dono antes de criar.
- Não escreva segredo em conversa, commit ou log. Eles ficam no `.env` da stack (chmod 600) e nas variáveis do terminal.
- Nunca use `docker compose down -v`: apaga o banco.

## 0. Conferir o servidor

```bash
docker network inspect web-prod >/dev/null && echo "rede ok"
docker ps --format '{{.Names}}' | grep -E '^traefik$|cloudflared'   # traefik e qbnews-prod-cloudflared
curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:8081/     # 404 = Traefik no ar
free -h                                                             # precisa de uns 900 MB livres
```

## 1. Código

O código precisa estar no GitHub (`douglasks11/eLifeapp`) antes.

```bash
git clone git@github.com:douglasks11/eLifeapp.git /opt/repos/elifee   # primeira vez
cd /opt/repos/elifee && git pull --ff-only                            # atualizações
```

## 2. `.env` da stack

```bash
install -d -m 700 /opt/stacks/elifee-prod
cp deploy/.env.example /opt/stacks/elifee-prod/.env
chmod 600 /opt/stacks/elifee-prod/.env
sed -i "s/^POSTGRES_PASSWORD=.*/POSTGRES_PASSWORD=$(openssl rand -hex 24)/" /opt/stacks/elifee-prod/.env
```

Os outros valores já vêm certos para `elifee.app`. As fotos (S3) podem ficar para depois: veja o passo 7.

A senha do banco só vale na primeira subida. Não rode o `sed` de novo depois dela.

## 3. Organization e application no Casdoor

O script cria a organization `elifee`, o certificado `elifee-cert` e a application `elifee-prod`, a partir de `infra/casdoor/elifee.json`. O que já existe fica como está, então pode repetir.

Pegue o **Client ID** e o **Client secret** da `app-built-in` em https://login.doliveira.site (Applications > app-built-in). Digite no terminal, sem deixar no histórico:

```bash
cd /opt/repos/elifee
read -rp  "Client ID: " CASDOOR_ADMIN_CLIENT_ID
read -rsp "Client secret: " CASDOOR_ADMIN_CLIENT_SECRET; echo
export CASDOOR_ADMIN_CLIENT_ID CASDOOR_ADMIN_CLIENT_SECRET

casdoor() {
  docker run --rm -e CASDOOR_ADMIN_CLIENT_ID -e CASDOOR_ADMIN_CLIENT_SECRET \
    -v "$PWD/infra/casdoor:/casdoor:ro" ${GOOGLE_JSON:+-v "$GOOGLE_JSON:/google.json:ro"} \
    mcr.microsoft.com/powershell:latest pwsh -NoProfile -File /casdoor/provisionar.ps1 "$@"
}

casdoor -Ambiente prod -SoConferir   # só mostra o que faria
casdoor -Ambiente prod               # cria
```

Confira se `https://login.doliveira.site/login/elifee` abre com a marca do elifee.

No Windows, sem Docker, é o mesmo script: `.\infra\casdoor\provisionar.ps1 -Ambiente prod`.

| O que é criado | Valor |
|---|---|
| Organization | `elifee` |
| Application / Client ID | `elifee-prod` |
| Redirect URIs | `https://elifee.app/auth/retorno` e `https://elifee.app/` |
| Token | JWT-Standard, 1 h, renovação por 30 dias |

A web usa PKCE, então **o client secret da `elifee-prod` não vai em lugar nenhum**.

## 4. Subir

```bash
./deploy/deploy.sh prod
```

A primeira vez demora, porque baixa Gradle e npm. O script builda, sobe, espera ficar saudável e testa pelo Traefik. O final esperado:

```
  ok elifee.app/ (200)
  ok api.elifee.app/v1/me (401)
  ok api.elifee.app/q/health (403)
```

## 5. Publicar na Cloudflare

No painel, Zero Trust > Networks > Tunnels > **túnel de prod** (o do `qbnews-prod-cloudflared`, não o da infra) > Public Hostnames, adicione:

| Hostname | Serviço |
|---|---|
| `elifee.app` | `http://traefik:80` |
| `api.elifee.app` | `http://traefik:80` |

A Cloudflare cria os registros de DNS sozinha. Na zona `elifee.app`, deixe SSL/TLS em **Full**. Domínios `.app` só abrem com HTTPS.

## 6. Conferir no ar

```bash
curl -s -o /dev/null -w 'site %{http_code}\n' https://elifee.app/                 # 200
curl -s -o /dev/null -w 'api  %{http_code}\n' https://api.elifee.app/v1/me        # 401
curl -s https://api.elifee.app/v1/demo/status                                     # {"habilitado":false}
```

Depois, no celular, em https://elifee.app:

1. **Criar conta** e voltar logado.
2. Cadastrar o salão, um serviço e um horário.
3. **Sair** e entrar de novo com a mesma conta.
4. Abrir o link público do salão numa aba anônima e agendar.
5. Convidar um profissional e aceitar o convite com outra conta.

## 7. Depois do primeiro deploy

### Administração do sistema (SYSTEM_ADMIN)

O painel https://elifee.app/admin mostra os números de todos os salões e permite renomear e excluir salões e excluir contas. Entre uma vez no site com a sua conta e depois, no servidor:

```bash
./deploy/admin.sh prod seu@email.com            # mostra a conta e pede confirmação
./deploy/admin.sh prod seu@email.com --remover  # tira a permissão
```

A permissão fica presa à conta, não ao e-mail. Confira nome e data de criação antes de confirmar: o Casdoor ainda não verifica se o e-mail é mesmo da pessoa.

### Entrar com Google

1. No Google Cloud, crie um OAuth client do tipo **Aplicativo da Web** com o URI de redirecionamento `https://login.doliveira.site/callback`. É o endereço do Casdoor, não o do elifee.
2. Baixe o JSON, copie para o servidor **fora do repositório** e rode, no terminal do passo 3:

```bash
GOOGLE_JSON=/caminho/client_secret.json casdoor -Ambiente prod -GoogleJson /google.json
rm /caminho/client_secret.json
```

O botão do Google aparece na tela de login na hora, sem novo deploy. Publique também a tela de consentimento no Google; em modo de teste, só entram os e-mails cadastrados lá.

### Fotos (S3)

Sem isso, o app funciona, mas enviar foto falha.

1. Crie um bucket **privado**, com o bloqueio de acesso público ligado. O nome precisa ser único na AWS inteira.
2. Crie um usuário IAM só com `s3:PutObject`, `s3:GetObject`, `s3:DeleteObject` e `s3:ListBucket` nesse bucket.
3. Preencha `AWS_REGION`, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` e `ELIFE_FOTOS_BUCKET` no `.env` e rode o passo 4 de novo.
4. Confira em https://elifee.app/admin: se algo estiver errado (bucket, chave ou região), o aviso no topo diz o quê. O detalhe fica em `docker logs elifee-prod-api | grep FOTOS`.

O bucket não precisa de CORS: a foto passa pela API.

Para dividir um bucket que já existe, defina também `ELIFE_FOTOS_PASTA` (ex.: `elifee`): tudo fica dentro dessa pasta. Ela não pode estar liberada para leitura pública na política do bucket. O banco guarda o caminho sem a pasta, então dá para mudar de bucket depois só copiando os arquivos.

### Backup diário

O `deploy.sh` faz um backup antes de cada atualização, em `/opt/stacks/elifee-prod/backups`. Para o diário, com 14 dias guardados, adicione no `crontab -e`:

```cron
30 3 * * * umask 077; d=/opt/stacks/elifee-prod/backups; mkdir -p $d && docker exec elifee-prod-postgres pg_dump -U elifee -Fc elifee > $d/diario-$(date +\%F).dump && find $d -name 'diario-*.dump' -mtime +14 -delete
```

Isso fica no mesmo disco do banco: copie também para outro lugar. As contas ficam no banco do Casdoor, que tem o backup dele.

### E-mail

Sem provedor de e-mail ligado na application, o cadastro não confere se o e-mail é da pessoa e não há recuperação de senha. Resolva antes de abrir para salões reais.

## Atualizar e voltar atrás

```bash
cd /opt/repos/elifee && git pull --ff-only && ./deploy/deploy.sh prod   # atualizar

git checkout <commit-anterior> && ./deploy/deploy.sh prod               # voltar o código
git checkout master                                                     # antes da próxima atualização
```

Voltar o código não desfaz mudanças no banco. Para restaurar um backup (**apaga o que entrou depois dele**):

```bash
docker stop elifee-prod-api
docker exec -i elifee-prod-postgres pg_restore -U elifee -d elifee --clean --if-exists < /opt/stacks/elifee-prod/backups/<arquivo>.dump
docker start elifee-prod-api
```

## Se der errado

| Sintoma | Causa provável |
|---|---|
| `Invalid client_id` no login | O passo 3 não foi feito para este ambiente |
| Erro de redirect URI | O domínio não está nos Redirect URIs da application |
| Entra e volta para a página inicial | A API recusou o token: `docker logs elifee-prod-api`. `CASDOOR_CLIENT_ID` tem de ser igual ao da application, e o servidor precisa alcançar login.doliveira.site |
| "Não foi possível falar com a API" | `api.elifee.app` não está no túnel, ou `WEB_HOST` está errado (CORS) |
| 404 em texto puro | O Traefik não achou a rota: confira o hostname no túnel e `docker ps` |
| "O envio de fotos está fora do ar" | S3 sem bucket, chave ou região certos: veja o aviso em `/admin` e o item Fotos (S3) |
| Erro 1033 ou 502 da Cloudflare | Túnel parado ou serviço diferente de `http://traefik:80` |
| `password authentication failed` | O `POSTGRES_PASSWORD` mudou depois da primeira subida: volte o antigo |
| Mudei domínio ou client id e nada mudou | Esses valores ficam gravados no site no build: rode o `deploy.sh` de novo |

## Ambiente de dev (opcional)

Mesmos passos, com estas trocas:

- `/opt/stacks/elifee-dev/.env` com os valores dos comentários do modelo, sem a linha `WEB_MIDDLEWARES`.
- Casdoor: `casdoor -Ambiente dev`, que cria a `elifee-dev`. É a mesma que o desenvolvimento em `localhost:5175` usa.
- `./deploy/deploy.sh dev`.
- Hostnames `elifee-dev.doliveira.site` e `elifee-api-dev.doliveira.site`, no túnel da **infra**.
