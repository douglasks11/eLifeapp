import { api } from "../api/client";
import type { DemoPersona, Usuario } from "../api/types";
import type { AuthAdapter } from "./adapter";

const CHAVE = "elife.demo.token";

export const demoAuth: AuthAdapter & {
  login(persona: string, nome?: string): Promise<Usuario>;
  personas(): Promise<DemoPersona[]>;
  habilitado(): Promise<boolean>;
  resetar(): Promise<void>;
} = {
  tipo: "demo",
  getToken: async () => localStorage.getItem(CHAVE),
  logout: async () => localStorage.removeItem(CHAVE),
  async login(persona, nome) {
    const r = await api<{ token: string; usuario: Usuario }>("/v1/demo/login", {
      method: "POST",
      body: { persona, nome },
    });
    localStorage.setItem(CHAVE, r.token);
    return r.usuario;
  },
  personas: () => api<DemoPersona[]>("/v1/demo/personas"),
  habilitado: () =>
    api<{ habilitado: boolean }>("/v1/demo/status").then((r) => r.habilitado).catch(() => false),
  resetar: () => api<void>("/v1/demo/reset", { method: "POST" }),
};
