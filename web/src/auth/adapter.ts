/**
 * Contrato de autenticação. oidcAuth: contas de verdade (Casdoor).
 * demoAuth: login sem senha, só quando a API está com o modo demonstração ligado.
 */
export interface AuthAdapter {
  readonly tipo: "demo" | "oidc";
  getToken(): Promise<string | null>;
  /** Esquece a sessão neste navegador. */
  logout(): Promise<void>;
}
