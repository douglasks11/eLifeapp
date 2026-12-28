import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthProvider";
import { demoAuth } from "../auth/demoAuth";
import { nomePapel } from "./ui";

const TROCA = [
  ["master", "Master (Carla)"],
  ["prof1", "Profissional (Rafael)"],
  ["prof2", "Profissional (Juliana)"],
  ["cliente", "Cliente (Ana)"],
  ["admin", "Administração (Sofia)"],
  ["novo", "Nova conta"],
];

/** Faixa fixa do modo demonstração: quem sou, troca rápida, reset e sair. */
export default function DemoBanner() {
  const { me, modoDemo, entrarComo, sair, recarregar } = useAuth();
  const nav = useNavigate();
  const [ocupado, setOcupado] = useState(false);
  if (!modoDemo || !me) return null;

  async function trocar(persona: string) {
    if (!persona) return;
    setOcupado(true);
    try {
      await entrarComo(persona);
      nav(persona === "admin" ? "/admin" : "/");
    } finally {
      setOcupado(false);
    }
  }

  async function resetar() {
    setOcupado(true);
    try {
      await demoAuth.resetar();
      await recarregar();
      nav("/");
    } finally {
      setOcupado(false);
    }
  }

  return (
    <div className="demo-banner" role="status">
      <strong><span className="so-largo">Modo demonstração</span><span className="so-curto">Demo</span></strong>
      <span>
        Você está como {me.usuario.nome} · {nomePapel(me.papel)}
      </span>
      <span className="demo-acoes">
        <label className="sr" htmlFor="troca">Trocar usuário</label>
        <select id="troca" value="" disabled={ocupado} onChange={(e) => trocar(e.target.value)}>
          <option value="">Trocar usuário…</option>
          {TROCA.map(([k, l]) => <option key={k} value={k}>{l}</option>)}
        </select>
        <button className="link" disabled={ocupado} onClick={resetar}>Resetar<span className="so-largo"> dados demo</span></button>
        <button className="link" onClick={async () => { await sair(); nav("/"); }}>Sair</button>
      </span>
    </div>
  );
}
