import Modal from "../components/Modal";
import { useCallback, useEffect, useState, type FormEvent } from "react";
import { api } from "../api/client";
import type { Categoria, Servico } from "../api/types";
import MembroSelect, { useMembros } from "../components/MembroSelect";
import { centavos, duracao, nomeCategoria, reais } from "../components/ui";

interface Form { nome: string; categoria: Categoria; duracaoMin: string; intervaloMin: string; preco: string; ativo: boolean; retornoDias: string }
const VAZIO: Form = { nome: "", categoria: "CORTE", duracaoMin: "30", intervaloMin: "5", preco: "", ativo: true, retornoDias: "" };

export default function Servicos() {
  const { membros, selecionado, setSelecionado, podeEditar } = useMembros();
  const [servicos, setServicos] = useState<Servico[] | null>(null);
  const [editando, setEditando] = useState<string | "novo" | null>(null);
  const [form, setForm] = useState<Form>(VAZIO);
  const [erro, setErro] = useState<string | null>(null);

  const carregar = useCallback(
    () => api<Servico[]>(`/v1/salao/membros/${selecionado}/servicos`).then(setServicos).catch((e) => setErro(e.message)),
    [selecionado],
  );
  useEffect(() => { setServicos(null); setEditando(null); carregar(); }, [carregar]);

  function abrir(s?: Servico) {
    setErro(null);
    setEditando(s ? s.id : "novo");
    setForm(s ? {
      nome: s.nome, categoria: s.categoria, duracaoMin: String(s.duracaoMin), intervaloMin: String(s.intervaloMin),
      preco: (s.precoCentavos / 100).toFixed(2).replace(".", ","), ativo: s.ativo,
      retornoDias: s.retornoDias ? String(s.retornoDias) : "",
    } : VAZIO);
  }

  async function salvar(e: FormEvent) {
    e.preventDefault();
    const preco = centavos(form.preco);
    if (preco === null) { setErro("Preço inválido. Use, por exemplo, 45,00."); return; }
    const body = {
      nome: form.nome, categoria: form.categoria, duracaoMin: Number(form.duracaoMin),
      intervaloMin: Number(form.intervaloMin || 0), precoCentavos: preco, ativo: form.ativo,
      retornoDias: form.retornoDias ? Number(form.retornoDias) : null,
    };
    try {
      if (editando === "novo") await api(`/v1/salao/membros/${selecionado}/servicos`, { method: "POST", body });
      else await api(`/v1/salao/servicos/${editando}`, { method: "PUT", body });
      setEditando(null);
      await carregar();
    } catch (e) {
      setErro((e as Error).message);
    }
  }

  async function excluir(id: string) {
    setErro(null);
    try {
      await api(`/v1/salao/servicos/${id}`, { method: "DELETE" });
      setEditando(null);
      await carregar();
    } catch (e) {
      setErro((e as Error).message);
    }
  }

  const set = (k: keyof Form, v: string | boolean) => setForm((f) => ({ ...f, [k]: v }));
  const formulario = (
    <form className="form-painel" onSubmit={salvar}>
      <div className="grade2">
        <div>
          <label htmlFor="sv-nome">Nome</label>
          <input id="sv-nome" required maxLength={80} value={form.nome} onChange={(e) => set("nome", e.target.value)} />
        </div>
        <div>
          <label htmlFor="sv-cat">Categoria</label>
          <select id="sv-cat" value={form.categoria} onChange={(e) => set("categoria", e.target.value)}>
            {(Object.keys(nomeCategoria) as Categoria[]).map((c) => <option key={c} value={c}>{nomeCategoria[c]}</option>)}
          </select>
        </div>
      </div>
      <div className="grade3">
        <div>
          <label htmlFor="sv-dur">Duração (min)</label>
          <input id="sv-dur" type="number" min={5} max={600} step={5} required value={form.duracaoMin} onChange={(e) => set("duracaoMin", e.target.value)} />
        </div>
        <div>
          <label htmlFor="sv-int">Intervalo de limpeza (min)</label>
          <input id="sv-int" type="number" min={0} max={120} step={5} value={form.intervaloMin} onChange={(e) => set("intervaloMin", e.target.value)} />
        </div>
        <div>
          <label htmlFor="sv-ret">Retorno em (dias)</label>
          <input id="sv-ret" type="number" min={1} max={365} placeholder="Ex.: 30" value={form.retornoDias} onChange={(e) => set("retornoDias", e.target.value)} />
        </div>
        <div>
          <label htmlFor="sv-preco">Preço (R$)</label>
          <input id="sv-preco" inputMode="decimal" required placeholder="45,00" value={form.preco} onChange={(e) => set("preco", e.target.value)} />
        </div>
      </div>
      <label className="check">
        <input type="checkbox" id="sv-ativo" checked={form.ativo} onChange={(e) => set("ativo", e.target.checked)} />
        Ativo (aparece para agendar)
      </label>
      {erro && <p className="erro">{erro}</p>}
      <div className="botoes">
        <button className="btn">Salvar</button>
        <button type="button" className="btn sec" onClick={() => setEditando(null)}>Cancelar</button>
        {editando !== "novo" && <button type="button" className="link perigo" onClick={() => excluir(editando!)}>Excluir</button>}
      </div>
    </form>
  );

  return (
    <div className="pagina">
      <h1>Serviços</h1>
      <p className="mut so-largo">Cada profissional tem os seus serviços, com duração e intervalo de limpeza. A agenda usa esses tempos para calcular os horários livres.</p>
      <MembroSelect membros={membros.filter((m) => m.atende)} valor={selecionado} onChange={setSelecionado} />

      {podeEditar && <button className="btn" id="novo-servico" onClick={() => abrir()}>Novo serviço</button>}
      {editando !== null && (
        <Modal titulo={editando === "novo" ? "Novo serviço" : "Editar serviço"} onFechar={() => setEditando(null)}>{formulario}</Modal>
      )}
      {erro && editando === null && <p className="erro">{erro}</p>}

      {servicos === null ? <p className="mut">Carregando…</p> : servicos.length === 0 ? (
        <p className="aviso">Nenhum serviço cadastrado ainda.</p>
      ) : (
        <ul className="servicos">
          {servicos.map((s) => (
            <li key={s.id} className={s.ativo ? "" : "inativo"}>
              <div>
                <b>{s.nome}</b>
                <span className="mut">
                  {nomeCategoria[s.categoria]} · {duracao(s.duracaoMin)}
                  {s.intervaloMin > 0 && ` + ${s.intervaloMin} min de limpeza`}
                  {s.retornoDias ? ` · retorno em ${s.retornoDias} dias` : ""}
                  {!s.ativo && " · inativo"}
                </span>
              </div>
              <b className="preco">{reais(s.precoCentavos)}</b>
              {podeEditar && <button className="link" onClick={() => abrir(s)}>Editar</button>}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
