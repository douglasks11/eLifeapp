import { useRef, useState } from "react";
import { api } from "../api/client";
import type { Fundo, Salao } from "../api/types";
import { useAuth } from "../auth/AuthProvider";
import { prepararFoto } from "./Foto";
import { iniciais } from "./ui";

const CORES: [Fundo, string][] = [
  ["PADRAO", "Padrão"], ["ROSE", "Rosé"], ["AREIA", "Areia"], ["MENTA", "Menta"], ["CEU", "Céu"], ["LAVANDA", "Lavanda"], ["GRAFITE", "Grafite"],
];
const BASE = "/v1/salao/aparencia";

/** Capa e plano de fundo da página em que o cliente agenda. Cada escolha já vale na hora. */
export default function Aparencia() {
  const { me, recarregar } = useAuth();
  const s = me!.salao!;
  const capa = useRef<HTMLInputElement>(null);
  const fundo = useRef<HTMLInputElement>(null);
  const [ocupado, setOcupado] = useState<"capa" | "fundo" | null>(null);
  const [erro, setErro] = useState<{ onde: "capa" | "fundo"; t: string } | null>(null);

  async function fazer(onde: "capa" | "fundo", acao: () => Promise<Salao>) {
    setOcupado(onde);
    setErro(null);
    try {
      await acao();
      await recarregar();
    } catch (e) {
      setErro({ onde, t: (e as Error).message });
    } finally {
      setOcupado(null);
    }
  }

  const enviar = (onde: "capa" | "fundo", caminho: string, campo: HTMLInputElement) => {
    const arquivo = campo.files?.[0];
    campo.value = "";
    if (arquivo) fazer(onde, async () => api<Salao>(caminho, { method: "PUT", body: await prepararFoto(arquivo, 1600, false) }));
  };

  return (
    <section className="cartao aparencia">
      <h2>Capa</h2>
      <div className="previa" data-fundo={s.fundo} aria-hidden="true">
        {s.fundo === "FOTO" && s.fundoUrl && <div className="pub-fundo" style={{ backgroundImage: `url("${s.fundoUrl}")` }} />}
        <div className={`pub-topo${s.capaUrl ? " com-capa" : ""}`}>
          {s.capaUrl && <img className="pub-capa" src={s.capaUrl} alt="" />}
          <div className="pub-in"><span className="avatar">{iniciais(s.nome)}</span><b>{s.nome}</b></div>
        </div>
        <div className="previa-corpo"><span>Corte</span><span>Escova</span></div>
      </div>
      <div className="botoes">
        <button className="btn" disabled={ocupado !== null} onClick={() => capa.current?.click()}>
          {ocupado === "capa" ? "Enviando…" : s.capaUrl ? "Trocar capa" : "Colocar capa"}
        </button>
        {s.capaUrl && <button className="link perigo" disabled={ocupado !== null} onClick={() => fazer("capa", () => api<Salao>(`${BASE}/capa`, { method: "DELETE" }))}>Remover</button>}
        <a className="link" href={`/s/${s.slug}`} target="_blank" rel="noreferrer">Ver a página</a>
      </div>
      {erro?.onde === "capa" && <p className="erro" role="alert">{erro.t}</p>}

      <h2 className="aparencia-sub">Plano de fundo</h2>
      <p className="mut">Aparece atrás dos serviços e horários.</p>
      <div className="fundos" role="group" aria-label="Plano de fundo">
        {CORES.map(([f, nome]) => (
          <button key={f} aria-pressed={s.fundo === f} disabled={ocupado !== null}
                  onClick={() => fazer("fundo", () => api<Salao>(`${BASE}/fundo`, { method: "PUT", body: { fundo: f } }))}>
            <i data-fundo={f} /><span>{nome}</span>
          </button>
        ))}
        <button aria-pressed={s.fundo === "FOTO"} disabled={ocupado !== null}
                onClick={() => s.fundoUrl && s.fundo !== "FOTO"
                  ? fazer("fundo", () => api<Salao>(`${BASE}/fundo`, { method: "PUT", body: { fundo: "FOTO" } }))
                  : fundo.current?.click()}>
          <i style={s.fundoUrl ? { backgroundImage: `url("${s.fundoUrl}")` } : undefined}>{s.fundoUrl ? "" : "+"}</i>
          <span>{ocupado === "fundo" ? "Salvando…" : "Sua foto"}</span>
        </button>
      </div>
      {s.fundo === "FOTO" && (
        <div className="botoes">
          <button className="link" disabled={ocupado !== null} onClick={() => fundo.current?.click()}>Trocar foto de fundo</button>
          <button className="link perigo" disabled={ocupado !== null} onClick={() => fazer("fundo", () => api<Salao>(`${BASE}/fundo/foto`, { method: "DELETE" }))}>Remover</button>
        </div>
      )}
      {erro?.onde === "fundo" && <p className="erro" role="alert">{erro.t}</p>}

      <input ref={capa} id="ap-capa" type="file" accept="image/jpeg,image/png,image/webp" hidden onChange={(e) => enviar("capa", `${BASE}/capa`, e.currentTarget)} />
      <input ref={fundo} id="ap-fundo" type="file" accept="image/jpeg,image/png,image/webp" hidden onChange={(e) => enviar("fundo", `${BASE}/fundo/foto`, e.currentTarget)} />
    </section>
  );
}
