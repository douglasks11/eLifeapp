import { EnviarFoto } from "../components/Foto";
import { useEffect, useState, type FormEvent } from "react";
import { Link, useParams } from "react-router-dom";
import { api, ApiError } from "../api/client";
import type { CartaoFidelidade, ComoConheceu, FichaCliente } from "../api/types";
import CartaoFiel from "../components/CartaoFiel";
import { nomeStatus, whatsapp } from "../components/DetalheAgendamento";
import { haQuanto, nomeOrigem } from "../components/crm";
import { deIso, diaPorExtenso, horaDe } from "../components/datas";
import { reais } from "../components/ui";

const fmtData = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "2-digit", year: "numeric" });
const fmtNota = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit" });

interface Form {
  nome: string; telefone: string; email: string; observacoes: string; dataNascimento: string; etiquetas: string;
  comoConheceu: ComoConheceu | ""; aceitaMensagens: boolean; cuidados: string; consentimentoCuidados: boolean;
}

function paraForm(f: FichaCliente): Form {
  const r = f.resumo;
  return {
    nome: r.nome, telefone: r.telefone ?? "", email: r.email ?? "", observacoes: f.observacoes ?? "",
    dataNascimento: r.dataNascimento ?? "", etiquetas: r.etiquetas.join(", "), comoConheceu: f.comoConheceu ?? "",
    aceitaMensagens: r.aceitaMensagens, cuidados: f.cuidados ?? "", consentimentoCuidados: !!f.cuidadosConsentidoEm,
  };
}

/** Ficha do cliente (/clientes/:id): números, dados, cuidados, anotações e histórico. */
export default function ClienteFicha() {
  const { id } = useParams();
  const [ficha, setFicha] = useState<FichaCliente | null>(null);
  const [form, setForm] = useState<Form | null>(null);
  const [editando, setEditando] = useState(false);
  const [nota, setNota] = useState("");
  const [erro, setErro] = useState<string | null>(null);
  const [salvando, setSalvando] = useState(false);
  const [cartao, setCartao] = useState<CartaoFidelidade | null>(null);

  const aplicar = (f: FichaCliente) => { setFicha(f); setForm(paraForm(f)); };
  useEffect(() => { api<FichaCliente>(`/v1/salao/crm/clientes/${id}`).then(aplicar).catch((e) => setErro(e.message)); }, [id]);
  useEffect(() => { api<CartaoFidelidade>(`/v1/salao/crm/clientes/${id}/fidelidade`).then(setCartao).catch(() => setCartao(null)); }, [id]);

  if (erro && !ficha) return <div className="pagina"><p className="erro">{erro}</p><Link to="/clientes">Voltar para clientes</Link></div>;
  if (!ficha || !form) return <div className="pagina"><p className="mut">Carregando…</p></div>;
  const r = ficha.resumo;
  const wa = whatsapp(r.telefone);
  const set = <K extends keyof Form>(k: K, v: Form[K]) => setForm({ ...form, [k]: v });

  async function salvar(e: FormEvent) {
    e.preventDefault();
    setSalvando(true);
    setErro(null);
    try {
      aplicar(await api<FichaCliente>(`/v1/salao/crm/clientes/${id}`, {
        method: "PUT",
        body: {
          nome: form!.nome, telefone: form!.telefone || null, email: form!.email || null, observacoes: form!.observacoes || null,
          dataNascimento: form!.dataNascimento || null, comoConheceu: form!.comoConheceu || null,
          etiquetas: form!.etiquetas.split(",").map((x) => x.trim()).filter(Boolean),
          aceitaMensagens: form!.aceitaMensagens, cuidados: form!.cuidados || null, consentimentoCuidados: form!.consentimentoCuidados,
        },
      }));
      setEditando(false);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : (err as Error).message);
    } finally {
      setSalvando(false);
    }
  }

  async function anotar(e: FormEvent) {
    e.preventDefault();
    try {
      aplicar(await api<FichaCliente>(`/v1/salao/crm/clientes/${id}/notas`, { method: "POST", body: { texto: nota } }));
      setNota("");
    } catch (err) { setErro((err as Error).message); }
  }

  async function apagarNota(notaId: string) {
    try {
      await api(`/v1/salao/crm/notas/${notaId}`, { method: "DELETE" });
      aplicar(await api<FichaCliente>(`/v1/salao/crm/clientes/${id}`));
    } catch (err) { setErro((err as Error).message); }
  }

  const precisaConsentimento = form.cuidados.trim() !== "" && !ficha.cuidadosConsentidoEm;

  return (
    <div className="pagina ficha">
      <Link to="/clientes" className="voltar">‹ Clientes</Link>
      <header className="ficha-topo">
        <EnviarFoto alvo="CLIENTE" id={r.id} nome={r.nome} foto={r.fotoUrl} caminho={`/v1/salao/crm/clientes/${r.id}/foto`}
                    onMudou={(fotoUrl) => setFicha({ ...ficha, resumo: { ...r, fotoUrl } })} />
        <div>
          <h1>{r.nome}</h1>
          <p className="mut">
            {r.telefone ?? "sem WhatsApp"}{wa && <> · <a href={wa} target="_blank" rel="noreferrer">Abrir conversa</a></>}
            {ficha.comoConheceu && ` · origem: ${nomeOrigem[ficha.comoConheceu]}`}
          </p>
          <p className="ficha-tags">
            {r.etiquetas.map((e) => <span key={e} className="tag">{e}</span>)}
            {r.dataNascimento && <span className="tag">Aniversário {fmtData.format(deIso(r.dataNascimento)).slice(0, 5)}</span>}
            <span className={`tag${r.aceitaMensagens ? " ok" : ""}`}>{r.aceitaMensagens ? "Aceita mensagens" : "Não aceita mensagens"}</span>
          </p>
        </div>
      </header>

      {ficha.cuidados && (
        <div className="aviso destaque cuidados" role="note"><b>Cuidados:</b> {ficha.cuidados}</div>
      )}

      <div className="home-kpis">
        <div className="kpi destaque"><span>Gasto total</span><b>{reais(r.gastoCentavos)}</b><small>{r.visitas} visita{r.visitas === 1 ? "" : "s"} · ticket médio {reais(r.ticketMedioCentavos)}</small></div>
        <div className="kpi"><span>Última visita</span><b>{haQuanto(r.diasSemVir)}</b><small>{r.frequenciaDias ? `Costuma vir a cada ${r.frequenciaDias} dias` : "Ainda sem frequência"}</small></div>
        <div className="kpi"><span>Próximo horário</span><b className="menor">{r.proximo ? `${diaPorExtenso(r.proximo).split(",")[0]}, ${horaDe(r.proximo)}` : "Nada marcado"}</b>
          <small>{ficha.retorno ? `Retorno de ${ficha.retorno.servicoNome}: ${fmtData.format(deIso(ficha.retorno.previstoEm))}` : r.profissionalPreferido ? `Costuma ser atendido por ${r.profissionalPreferido.split(" ")[0]}` : ""}</small></div>
        <div className="kpi"><span>Faltas</span><b>{r.faltas}</b><small>{r.profissionalPreferido ? `Preferência: ${r.profissionalPreferido}` : "—"}</small></div>
      </div>

      {erro && <p className="erro" role="alert">{erro}</p>}

      <div className="home-grade">
        <div className="home-col">
          {cartao && (cartao.ativo || cartao.premios.length > 0) && (
            <section className="cartao"><CartaoFiel cartao={cartao} compacto /></section>
          )}
          <section className="cartao">
            <h2>Anotações</h2>
            <form onSubmit={anotar} className="nota-form">
              <label className="sr" htmlFor="nota">Nova anotação</label>
              <textarea id="nota" rows={2} maxLength={1000} required placeholder="Fórmula, preferência, o que conversaram…" value={nota} onChange={(e) => setNota(e.target.value)} />
              <button className="btn mini" disabled={!nota.trim()}>Anotar</button>
            </form>
            {ficha.notas.length === 0 && <p className="mut">Nenhuma anotação ainda.</p>}
            <ol className="notas">
              {ficha.notas.map((n) => (
                <li key={n.id}>
                  <p>{n.texto}</p>
                  <small className="mut">{n.autorNome} · {fmtNota.format(new Date(n.criadoEm))}
                    {n.podeApagar && <> · <button className="link" onClick={() => apagarNota(n.id)}>Apagar</button></>}</small>
                </li>
              ))}
            </ol>
          </section>

          <section className="cartao">
            <h2>Histórico</h2>
            {ficha.historico.length === 0 ? <p className="mut">Nenhum atendimento ainda.</p> : (
              <ul className="historico">
                {ficha.historico.map((h) => (
                  <li key={h.id}>
                    <span className="mut">{fmtData.format(deIso(h.inicio))}</span>
                    <span><b>{h.servicoNome}</b><small className="mut"> com {h.profissional.split(" ")[0]}{h.origem === "LINK" ? " · pelo link" : ""}</small></span>
                    <span>{reais(h.precoCentavos)}</span>
                    <span className={`tag st-${h.status.toLowerCase()}`}>{nomeStatus[h.status]}</span>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>

        <section className="cartao">
          <div className="titulo-acao">
            <h2>Dados</h2>
            {!editando && <button className="btn sec mini" onClick={() => setEditando(true)}>Editar</button>}
          </div>
          {!editando ? (
            <dl className="dados">
              <dt>E-mail</dt><dd>{r.email ?? "—"}</dd>
              <dt>Aniversário</dt><dd>{r.dataNascimento ? fmtData.format(deIso(r.dataNascimento)) : "—"}</dd>
              <dt>Como conheceu</dt><dd>{ficha.comoConheceu ? nomeOrigem[ficha.comoConheceu] : "—"}</dd>
              <dt>Observação</dt><dd>{ficha.observacoes ?? "—"}</dd>
              <dt>Cliente desde</dt><dd>{r.primeiraVisita ? fmtData.format(deIso(r.primeiraVisita)) : "—"}</dd>
            </dl>
          ) : (
            <form onSubmit={salvar}>
              <label htmlFor="f-nome">Nome</label>
              <input id="f-nome" required maxLength={120} value={form.nome} onChange={(e) => set("nome", e.target.value)} />
              <div className="grade2">
                <div><label htmlFor="f-tel">WhatsApp</label><input id="f-tel" inputMode="tel" maxLength={20} value={form.telefone} onChange={(e) => set("telefone", e.target.value)} /></div>
                <div><label htmlFor="f-nasc">Aniversário</label><input id="f-nasc" type="date" value={form.dataNascimento} onChange={(e) => set("dataNascimento", e.target.value)} /></div>
              </div>
              <label htmlFor="f-email">E-mail</label>
              <input id="f-email" type="email" maxLength={160} value={form.email} onChange={(e) => set("email", e.target.value)} />
              <label htmlFor="f-tags">Etiquetas (separe por vírgula)</label>
              <input id="f-tags" placeholder="VIP, Noiva, Fim de tarde" value={form.etiquetas} onChange={(e) => set("etiquetas", e.target.value)} />
              <label htmlFor="f-origem">Como conheceu o salão</label>
              <select id="f-origem" value={form.comoConheceu} onChange={(e) => set("comoConheceu", e.target.value as ComoConheceu | "")}>
                <option value="">Não informado</option>
                {(Object.keys(nomeOrigem) as ComoConheceu[]).map((k) => <option key={k} value={k}>{nomeOrigem[k]}</option>)}
              </select>
              <label htmlFor="f-obs">Observação</label>
              <input id="f-obs" maxLength={500} value={form.observacoes} onChange={(e) => set("observacoes", e.target.value)} />
              <label className="check"><input type="checkbox" checked={form.aceitaMensagens} onChange={(e) => set("aceitaMensagens", e.target.checked)} /> Autoriza receber lembretes e novidades pelo WhatsApp</label>
              <label htmlFor="f-cuid">Alergias e cuidados</label>
              <input id="f-cuid" maxLength={500} placeholder="Ex.: alergia a amônia" value={form.cuidados} onChange={(e) => set("cuidados", e.target.value)} />
              {precisaConsentimento && (
                <label className="check consentimento">
                  <input type="checkbox" checked={form.consentimentoCuidados} onChange={(e) => set("consentimentoCuidados", e.target.checked)} />
                  O cliente autorizou guardar essa informação de saúde (LGPD).
                </label>
              )}
              <div className="botoes">
                <button className="btn" disabled={salvando || (precisaConsentimento && !form.consentimentoCuidados)}>{salvando ? "Salvando…" : "Salvar"}</button>
                <button type="button" className="btn sec" onClick={() => { setForm(paraForm(ficha)); setEditando(false); setErro(null); }}>Cancelar</button>
              </div>
            </form>
          )}
        </section>
      </div>
    </div>
  );
}
