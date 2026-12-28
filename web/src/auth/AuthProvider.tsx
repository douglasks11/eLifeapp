import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { api, ApiError, configurarAuth } from "../api/client";
import type { Me } from "../api/types";
import { demoAuth } from "./demoAuth";
import { oidcAuth } from "./oidcAuth";

interface AuthCtx {
  me: Me | null;
  carregando: boolean;
  /** A sessão atual é de uma conta demo. */
  modoDemo: boolean;
  /** A API aceita contas demo (dev). */
  demoDisponivel: boolean;
  entrar(de?: string): Promise<void>;
  criarConta(de?: string): Promise<void>;
  concluirLogin(): Promise<string>;
  entrarComo(persona: string, nome?: string): Promise<void>;
  sair(): Promise<void>;
  recarregar(): Promise<void>;
  /** Conta excluída pela administração: explica por que a pessoa saiu. */
  aviso: string | null;
}

const Ctx = createContext<AuthCtx | null>(null);

const obterToken = async () => (await demoAuth.getToken()) ?? (await oidcAuth.getToken());

export function AuthProvider({ children }: { children: ReactNode }) {
  const [me, setMe] = useState<Me | null>(null);
  const [carregando, setCarregando] = useState(true);
  const [modoDemo, setModoDemo] = useState(false);
  const [demoDisponivel, setDemoDisponivel] = useState(false);
  const [aviso, setAviso] = useState<string | null>(null);

  /** Token recusado pela API: limpa só este navegador. */
  const esquecer = useCallback(async () => {
    await Promise.all([demoAuth.logout(), oidcAuth.logout()]);
    setModoDemo(false);
    setMe(null);
  }, []);

  useEffect(() => configurarAuth(obterToken, esquecer), [esquecer]);
  useEffect(() => { demoAuth.habilitado().then(setDemoDisponivel); }, []);

  const recarregar = useCallback(async () => {
    try {
      if (!(await obterToken())) {
        setMe(null);
        return;
      }
      const novo = await api<Me>("/v1/me");
      setModoDemo((await demoAuth.getToken()) !== null);
      setMe(novo);
      setAviso(null);
    } catch (e) {
      if (e instanceof ApiError && e.codigo === "conta_excluida") {
        await esquecer();
        setAviso(e.message);
      }
      setMe(null);
    }
  }, [esquecer]);

  useEffect(() => {
    recarregar().finally(() => setCarregando(false));
  }, [recarregar]);

  const entrarComo = useCallback(async (persona: string, nome?: string) => {
    await demoAuth.login(persona, nome);
    await oidcAuth.logout();
    await recarregar();
  }, [recarregar]);

  const concluirLogin = useCallback(async () => {
    const de = await oidcAuth.concluir();
    await demoAuth.logout();
    await recarregar();
    return de;
  }, [recarregar]);

  const sair = useCallback(async () => {
    if (await demoAuth.getToken()) return esquecer();
    try {
      await oidcAuth.encerrarSessao(); // sai da página
    } catch {
      await esquecer(); // Casdoor fora do ar: ao menos sai daqui
    }
  }, [esquecer]);

  const valor = useMemo(
    () => ({
      me, carregando, modoDemo, demoDisponivel, entrar: oidcAuth.entrar, criarConta: oidcAuth.criarConta,
      concluirLogin, entrarComo, sair, recarregar, aviso,
    }),
    [me, carregando, modoDemo, demoDisponivel, concluirLogin, entrarComo, sair, recarregar, aviso],
  );
  return <Ctx.Provider value={valor}>{children}</Ctx.Provider>;
}

export function useAuth() {
  const c = useContext(Ctx);
  if (!c) throw new Error("useAuth fora do AuthProvider");
  return c;
}
