import { ErrorResponse, OidcClient, UserManager, WebStorageStateStore } from "oidc-client-ts";
import type { AuthAdapter } from "./adapter";

const CASDOOR = import.meta.env.VITE_CASDOOR_URL ?? "https://login.doliveira.site";

const config = {
  authority: CASDOOR,
  client_id: import.meta.env.VITE_CASDOOR_CLIENT_ID ?? (import.meta.env.PROD ? "elifee-prod" : "elifee-dev"),
  redirect_uri: `${location.origin}/auth/retorno`,
  post_logout_redirect_uri: `${location.origin}/`,
  scope: "openid profile email",
  userStore: new WebStorageStateStore({ store: localStorage }),
  // A renovação é feita sob demanda em getToken, com trava entre abas (o refresh token só vale uma vez).
  automaticSilentRenew: false,
};
const manager = new UserManager(config);

const FOLGA_SEGUNDOS = 60;

async function tokenVigente(): Promise<string | null | undefined> {
  const u = await manager.getUser();
  if (!u) return null;
  return (u.expires_in ?? 0) > FOLGA_SEGUNDOS ? u.access_token : undefined;
}

async function renovar(): Promise<string | null> {
  const outraAbaRenovou = await tokenVigente();
  if (outraAbaRenovou !== undefined) return outraAbaRenovou;
  try {
    return (await manager.signinSilent())?.access_token ?? null;
  } catch (e) {
    if (e instanceof ErrorResponse) await manager.removeUser(); // sessão acabou de vez
    return null;
  }
}

let retorno: Promise<string> | null = null;

/** Contas de verdade: Casdoor com Authorization Code + PKCE (sem segredo no navegador). */
export const oidcAuth: AuthAdapter & {
  entrar(de?: string): Promise<void>;
  criarConta(de?: string): Promise<void>;
  concluir(): Promise<string>;
  encerrarSessao(): Promise<void>;
} = {
  tipo: "oidc",
  async getToken() {
    const t = await tokenVigente();
    if (t !== undefined) return t;
    // navigator.locks só existe em HTTPS e localhost.
    return navigator.locks ? navigator.locks.request("elifee.renovar", renovar) : renovar();
  },
  logout: () => manager.removeUser(),
  entrar: (de = "/") => manager.signinRedirect({ state: { de } }),
  /** Mesmo pedido do login, aberto direto na tela de cadastro do Casdoor. */
  async criarConta(de = "/") {
    const pedido = await new OidcClient(config).createSigninRequest({ state: { de }, request_type: "si:r" });
    location.assign(pedido.url.replace("/login/oauth/authorize", "/signup/oauth/authorize"));
  },
  /** Troca o código por tokens, uma vez só (o StrictMode monta a tela duas vezes). Devolve para onde ir. */
  concluir() {
    retorno ??= manager.signinRedirectCallback()
      .then((u) => (u.state as { de?: string } | undefined)?.de ?? "/")
      .finally(() => { retorno = null; });
    return retorno;
  },
  /** Sai também do Casdoor, para o próximo a usar o aparelho não entrar na mesma conta. */
  async encerrarSessao() {
    const u = await manager.getUser();
    if (!u) return;
    await manager.signoutRedirect({ id_token_hint: u.id_token });
  },
};
