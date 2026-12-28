import { useState, type FormEvent } from "react";
import { useSearchParams } from "react-router-dom";
import { api } from "../api/client";
import type { Publico, Salao as SalaoT } from "../api/types";
import { useAuth } from "../auth/AuthProvider";
import Aparencia from "../components/Aparencia";
import { nomePublico } from "../components/ui";

export default function Salao() {
  const { me, recarregar } = useAuth();
  const s = me!.salao!;
  const master = me!.papel === "MASTER";
  const [form, setForm] = useState({
    nome: s.nome, publico: s.publico, telefone: s.telefone ?? "", endereco: s.endereco ?? "", cidade: s.cidade ?? "", uf: s.uf ?? "",
  });
  const [params, setParams] = useSearchParams();
  const aba = master && params.get("aba") === "aparencia" ? "aparencia" : "dados";
  const [msg, setMsg] = useState<{ ok: boolean; t: string } | null>(null);
  const set = (k: keyof typeof form, v: string) => setForm((f) => ({ ...f, [k]: v }));

  async function salvar(e: FormEvent) {
    e.preventDefault();
    setMsg(null);
    try {
      const vazio = (v: string) => v.trim() || null;
      await api<SalaoT>("/v1/salao", {
        method: "PUT",
        body: { nome: form.nome, publico: form.publico, telefone: vazio(form.telefone), endereco: vazio(form.endereco), cidade: vazio(form.cidade), uf: vazio(form.uf.toUpperCase()) },
      });
      await recarregar();
      setMsg({ ok: true, t: "Dados do salão salvos." });
    } catch (e) {
      setMsg({ ok: false, t: (e as Error).message });
    }
  }

  return (
    <div className="pagina estreita">
      <h1>Salão</h1>
      <p className="mut">
        Link para os clientes agendarem: <a href={`/s/${s.slug}`} target="_blank" rel="noreferrer">{location.origin}/s/{s.slug}</a>
        {!master && " · Só o master pode editar estes dados."}
      </p>
      {master && (
        <div className="seg-abas" role="tablist" aria-label="Salão">
          <button role="tab" aria-selected={aba === "dados"} className={aba === "dados" ? "on" : ""} onClick={() => setParams({}, { replace: true })}>Dados</button>
          <button role="tab" aria-selected={aba === "aparencia"} className={aba === "aparencia" ? "on" : ""} onClick={() => setParams({ aba: "aparencia" }, { replace: true })}>Aparência</button>
        </div>
      )}
      {aba === "aparencia" ? <Aparencia /> : <form className="cartao" onSubmit={salvar}>
        <fieldset disabled={!master}>
          <label htmlFor="e-nome">Nome</label>
          <input id="e-nome" required value={form.nome} onChange={(e) => set("nome", e.target.value)} />
          <fieldset>
            <legend>Público</legend>
            <div className="segmentos">
              {(Object.keys(nomePublico) as Publico[]).map((p) => (
                <label key={p} className={form.publico === p ? "on" : ""}>
                  <input type="radio" name="e-publico" id={`e-pub-${p}`} checked={form.publico === p} onChange={() => set("publico", p)} />
                  {nomePublico[p]}
                </label>
              ))}
            </div>
          </fieldset>
          <label htmlFor="e-end">Endereço</label>
          <input id="e-end" value={form.endereco} onChange={(e) => set("endereco", e.target.value)} />
          <div className="grade3">
            <div>
              <label htmlFor="e-tel">Telefone</label>
              <input id="e-tel" value={form.telefone} onChange={(e) => set("telefone", e.target.value)} />
            </div>
            <div>
              <label htmlFor="e-cid">Cidade</label>
              <input id="e-cid" value={form.cidade} onChange={(e) => set("cidade", e.target.value)} />
            </div>
            <div>
              <label htmlFor="e-uf">UF</label>
              <input id="e-uf" maxLength={2} value={form.uf} onChange={(e) => set("uf", e.target.value)} />
            </div>
          </div>
          {msg && <p className={msg.ok ? "ok" : "erro"}>{msg.t}</p>}
          {master && <button className="btn">Salvar</button>}
        </fieldset>
      </form>}
    </div>
  );
}
