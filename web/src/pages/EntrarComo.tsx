import { useEffect, useState } from "react";
import { Navigate, useLocation, useNavigate } from "react-router-dom";
import type { DemoPersona } from "../api/types";
import { useAuth } from "../auth/AuthProvider";
import { demoAuth } from "../auth/demoAuth";
import BotoesConta from "../components/BotoesConta";
import { iniciais, nomePapel } from "../components/ui";

export default function EntrarComo() {
  const { me, entrarComo, demoDisponivel } = useAuth();
  const nav = useNavigate();
  const de = (useLocation().state as { de?: string } | null)?.de ?? "/";
  const [personas, setPersonas] = useState<DemoPersona[] | null>(null);
  const [nomeNovo, setNomeNovo] = useState("");
  const [erro, setErro] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState<string | null>(null);

  useEffect(() => {
    if (demoDisponivel) demoAuth.personas().then(setPersonas).catch((e) => setErro(e.message));
  }, [demoDisponivel]);

  if (me && !ocupado) return <Navigate to={de} replace />;

  async function entrar(chave: string) {
    setOcupado(chave);
    setErro(null);
    try {
      await entrarComo(chave, chave === "novo" ? nomeNovo : undefined);
      nav(chave === "admin" ? "/admin" : de, { replace: true });
    } catch (e) {
      setErro((e as Error).message);
    } finally {
      setOcupado(null);
    }
  }

  return (
    <div className="entrar">
      <section className="entrar-hero">
        <div className="marca grande">elifee</div>
        <h1>Agenda do salão, sem caderninho.</h1>
        <p>Seus clientes marcam pelo link e sua equipe vê tudo no celular.</p>
      </section>
      <section className="entrar-lista">
        <h2>Entrar no elifee</h2>
        <BotoesConta de={de} />
        {demoDisponivel && (
        <details className="entrar-demo">
        <summary>Testar com uma conta de demonstração</summary>
        {erro && <p className="erro">{erro}</p>}
        {personas === null && !erro && <p className="mut">Carregando…</p>}
        <ul>
          {personas?.map((p) => (
            <li key={p.chave} className="persona">
              <span className="avatar">{p.chave === "novo" ? "+" : iniciais(p.nome)}</span>
              <div>
                <b>{p.chave === "novo" ? "Nova conta" : p.nome}</b>
                <span className="tag">{p.chave === "novo" ? "Sem salão" : p.chave === "admin" ? "SYSTEM_ADMIN" : nomePapel(p.papel)}</span>
                <p className="mut">{p.descricao}</p>
                {p.chave === "novo" && (
                  <>
                    <label className="sr" htmlFor="nome-novo">Seu nome</label>
                    <input id="nome-novo" placeholder="Seu nome (opcional)" value={nomeNovo}
                           onChange={(e) => setNomeNovo(e.target.value)} />
                  </>
                )}
              </div>
              <button className="btn" disabled={ocupado !== null} onClick={() => entrar(p.chave)}>
                {ocupado === p.chave ? "Entrando…" : "Entrar"}
              </button>
            </li>
          ))}
        </ul>
        </details>
        )}
      </section>
    </div>
  );
}
