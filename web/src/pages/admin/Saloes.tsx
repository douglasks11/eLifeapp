import { useState, type FormEvent } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { api } from "../../api/client";
import type { AdminSalao } from "../../api/types";
import Modal from "../../components/Modal";
import { data, num, plural, Rodape, useLista } from "./lista";

const REGIOES = ["Norte", "Nordeste", "Centro-Oeste", "Sudeste", "Sul", "Sem estado"];

export default function Saloes() {
  const [params, setParams] = useSearchParams();
  const regiao = params.get("regiao") ?? "";
  const [busca, setBusca] = useState(params.get("busca") ?? "");
  const lista = useLista<AdminSalao>("saloes", { busca, regiao });
  const [aberto, setAberto] = useState<AdminSalao | null>(null);

  return (
    <>
      <h1 className="sr">Salões</h1>
      <div className="crm-filtros">
        <input className="busca" type="search" aria-label="Buscar salão" placeholder="Nome, cidade ou dono" value={busca} onChange={(e) => setBusca(e.target.value)} />
        <select aria-label="Região" value={regiao} onChange={(e) => setParams(e.target.value ? { regiao: e.target.value } : {}, { replace: true })}>
          <option value="">Região</option>
          {REGIOES.map((r) => <option key={r}>{r}</option>)}
        </select>
      </div>
      {lista.itens && lista.itens.length > 0 && (
        <ul className="admin-lista">
          {lista.itens.map((s) => (
            <li key={s.id}>
              <button onClick={() => setAberto(s)}>
                <span><b>{s.nome}</b><small>{[s.cidade, s.uf].filter(Boolean).join("/") || "Sem cidade"} · {s.masterNome ?? "sem dono"}</small></span>
                <span className="admin-num"><b>{num(s.clientes)}</b><small>{s.clientes === 1 ? "cliente" : "clientes"}</small></span>
                <span className="admin-num"><b>{num(s.agendamentos30d)}</b><small>em 30 dias</small></span>
              </button>
            </li>
          ))}
        </ul>
      )}
      <Rodape lista={lista} />
      {aberto && <Editar salao={aberto} onFechar={() => setAberto(null)} onMudou={() => { setAberto(null); lista.recarregar(); }} />}
    </>
  );
}

function Editar({ salao: s, onFechar, onMudou }: { salao: AdminSalao; onFechar(): void; onMudou(): void }) {
  const [form, setForm] = useState({ nome: s.nome, telefone: s.telefone ?? "", cidade: s.cidade ?? "", uf: s.uf ?? "" });
  const [excluindo, setExcluindo] = useState(false);
  const [confirmacao, setConfirmacao] = useState("");
  const [erro, setErro] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState(false);
  const set = (k: keyof typeof form, v: string) => setForm((f) => ({ ...f, [k]: v }));

  async function fazer(e: FormEvent, acao: () => Promise<unknown>) {
    e.preventDefault();
    setOcupado(true);
    setErro(null);
    try {
      await acao();
      onMudou();
    } catch (err) {
      setErro((err as Error).message);
      setOcupado(false);
    }
  }
  const vazio = (v: string) => v.trim() || null;

  return (
    <Modal titulo={s.nome} onFechar={onFechar}>
      <p className="mut">
        {s.masterNome ?? "Sem dono"}{s.masterEmail && ` (${s.masterEmail})`} · criado em {data(s.criadoEm)} · {plural(s.profissionais, "profissional", "profissionais")} ·
        último horário marcado: {data(s.ultimoAgendamento)}
      </p>
      <div className="botoes">
        <Link className="btn sec" to={`/admin/clientes?salao=${s.id}&nome=${encodeURIComponent(s.nome)}`}>Ver {plural(s.clientes, "cliente", "clientes")}</Link>
        <a className="link" href={`/s/${s.slug}`} target="_blank" rel="noreferrer">Página do salão</a>
      </div>

      {!excluindo ? (
        <form onSubmit={(e) => fazer(e, () => api(`/v1/admin/saloes/${s.id}`, {
          method: "PUT", body: { nome: form.nome, telefone: vazio(form.telefone), cidade: vazio(form.cidade), uf: vazio(form.uf.toUpperCase()) },
        }))}>
          <label htmlFor="as-nome">Nome</label>
          <input id="as-nome" required maxLength={120} value={form.nome} onChange={(e) => set("nome", e.target.value)} />
          <p className="mut pequeno">O link /s/{s.slug} continua o mesmo.</p>
          <div className="grade3">
            <div><label htmlFor="as-tel">Telefone</label><input id="as-tel" maxLength={20} value={form.telefone} onChange={(e) => set("telefone", e.target.value)} /></div>
            <div><label htmlFor="as-cid">Cidade</label><input id="as-cid" maxLength={80} value={form.cidade} onChange={(e) => set("cidade", e.target.value)} /></div>
            <div><label htmlFor="as-uf">UF</label><input id="as-uf" maxLength={2} value={form.uf} onChange={(e) => set("uf", e.target.value)} /></div>
          </div>
          {erro && <p className="erro" role="alert">{erro}</p>}
          <div className="botoes">
            <button className="btn" disabled={ocupado}>Salvar</button>
            <button type="button" className="link perigo" onClick={() => { setErro(null); setExcluindo(true); }}>Excluir salão</button>
          </div>
        </form>
      ) : (
        <form onSubmit={(e) => fazer(e, () => api(`/v1/admin/saloes/${s.id}?confirmacao=${encodeURIComponent(confirmacao)}`, { method: "DELETE" }))}>
          <p className="aviso destaque">
            Apaga <b>para sempre</b> a agenda, os serviços, as promoções, as fotos e {plural(s.clientes, "ficha", "fichas")} de cliente deste salão.
            As contas das pessoas continuam existindo.
          </p>
          <label htmlFor="as-conf">Digite <b>{s.nome}</b> para confirmar</label>
          <input id="as-conf" autoComplete="off" value={confirmacao} onChange={(e) => setConfirmacao(e.target.value)} />
          {erro && <p className="erro" role="alert">{erro}</p>}
          <div className="botoes">
            <button className="btn perigo" disabled={ocupado || confirmacao.trim().toLowerCase() !== s.nome.trim().toLowerCase()}>Excluir salão</button>
            <button type="button" className="link" onClick={() => setExcluindo(false)}>Voltar</button>
          </div>
        </form>
      )}
    </Modal>
  );
}
