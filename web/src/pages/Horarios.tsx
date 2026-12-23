import { useCallback, useEffect, useState, type FormEvent } from "react";
import { api } from "../api/client";
import type { Bloqueio, Faixa, Jornada, Salao, TipoBloqueio } from "../api/types";
import { useAuth } from "../auth/AuthProvider";
import MembroSelect, { useMembros } from "../components/MembroSelect";
import { DIAS, nomeTipoBloqueio } from "../components/ui";

const DIAS_SEMANA = [1, 2, 3, 4, 5, 6, 7];
const fmt = new Intl.DateTimeFormat("pt-BR", { weekday: "short", day: "2-digit", month: "2-digit", hour: "2-digit", minute: "2-digit" });

export default function Horarios() {
  const { me } = useAuth();
  const { membros, selecionado, setSelecionado, podeEditar } = useMembros();
  return (
    <div className="pagina">
      <h1>Horários</h1>
      <p className="mut so-largo">Jornada de trabalho, folgas e bloqueios. Só os horários dentro da jornada e fora dos bloqueios aparecem para agendar.</p>
      <MembroSelect membros={membros.filter((m) => m.atende)} valor={selecionado} onChange={setSelecionado} />
      <JornadaEditor key={`j-${selecionado}`} membroId={selecionado} podeEditar={podeEditar} />
      <Bloqueios key={`b-${selecionado}`} membroId={selecionado} podeEditar={podeEditar} />
      {me!.papel === "MASTER" && <Regras />}
    </div>
  );
}

function JornadaEditor({ membroId, podeEditar }: { membroId: string; podeEditar: boolean }) {
  const [faixas, setFaixas] = useState<Faixa[] | null>(null);
  const [msg, setMsg] = useState<{ ok: boolean; t: string } | null>(null);
  const [sujo, setSujo] = useState(false);

  useEffect(() => {
    api<Jornada>(`/v1/salao/membros/${membroId}/jornada`).then((j) => setFaixas(j.faixas)).catch((e) => setMsg({ ok: false, t: e.message }));
  }, [membroId]);

  function mudar(nova: Faixa[]) { setFaixas(nova); setSujo(true); setMsg(null); }
  const doDia = (d: number) => (faixas ?? []).map((f, i) => ({ f, i })).filter((x) => x.f.diaSemana === d);

  function adicionar(d: number) {
    const ult = doDia(d).at(-1)?.f;
    const inicio = ult ? ult.fim : "09:00";
    const h = Math.min(Number(inicio.slice(0, 2)) + 4, 23);
    mudar([...(faixas ?? []), { diaSemana: d, inicio, fim: `${String(h).padStart(2, "0")}:00` }]);
  }

  function copiarParaTodos(d: number) {
    const base = doDia(d).map((x) => x.f);
    const outros = DIAS_SEMANA.filter((x) => x !== d && doDia(x).length > 0);
    const alvo = outros.length ? outros : DIAS_SEMANA.filter((x) => x !== d && x !== 7);
    mudar([...(faixas ?? []).filter((f) => !alvo.includes(f.diaSemana)), ...alvo.flatMap((x) => base.map((f) => ({ ...f, diaSemana: x })))]);
  }

  async function salvar() {
    try {
      const j = await api<Jornada>(`/v1/salao/membros/${membroId}/jornada`, { method: "PUT", body: { faixas } });
      setFaixas(j.faixas);
      setSujo(false);
      setMsg({ ok: true, t: "Jornada salva." });
    } catch (e) {
      setMsg({ ok: false, t: (e as Error).message });
    }
  }

  if (!faixas) return <section className="cartao"><h2>Jornada semanal</h2><p className="mut">{msg?.t ?? "Carregando…"}</p></section>;

  return (
    <section className="cartao">
      <h2>Jornada semanal</h2>
      <p className="mut">Use duas faixas no mesmo dia para marcar a pausa do almoço. Dia sem faixa = folga fixa.</p>
      <div className="semana">
        {DIAS_SEMANA.map((d) => {
          const lista = doDia(d);
          return (
            <div key={d} className="dia">
              <b>{DIAS[d]}</b>
              <div className="faixas">
                {lista.length === 0 && <span className="mut">Folga</span>}
                {lista.map(({ f, i }) => (
                  <span key={i} className="faixa">
                    <label className="sr" htmlFor={`f-${d}-${i}-i`}>Início</label>
                    <input id={`f-${d}-${i}-i`} type="time" step={900} disabled={!podeEditar} value={f.inicio}
                           onChange={(e) => mudar(faixas.map((x, k) => (k === i ? { ...x, inicio: e.target.value } : x)))} />
                    <span aria-hidden>–</span>
                    <label className="sr" htmlFor={`f-${d}-${i}-f`}>Fim</label>
                    <input id={`f-${d}-${i}-f`} type="time" step={900} disabled={!podeEditar} value={f.fim}
                           onChange={(e) => mudar(faixas.map((x, k) => (k === i ? { ...x, fim: e.target.value } : x)))} />
                    {podeEditar && <button className="link perigo" aria-label="Remover faixa" onClick={() => mudar(faixas.filter((_, k) => k !== i))}>Remover</button>}
                  </span>
                ))}
              </div>
              {podeEditar && (
                <span className="dia-acoes">
                  <button className="link" onClick={() => adicionar(d)}>+ Faixa</button>
                  {lista.length > 0 && <button className="link" onClick={() => copiarParaTodos(d)}>Copiar para os outros dias</button>}
                </span>
              )}
            </div>
          );
        })}
      </div>
      {msg && <p className={msg.ok ? "ok" : "erro"}>{msg.t}</p>}
      {podeEditar && <button className="btn" disabled={!sujo} onClick={salvar}>Salvar jornada</button>}
    </section>
  );
}

function Bloqueios({ membroId, podeEditar }: { membroId: string; podeEditar: boolean }) {
  const [lista, setLista] = useState<Bloqueio[] | null>(null);
  const [form, setForm] = useState({ tipo: "FOLGA" as TipoBloqueio, inicio: "", fim: "", motivo: "" });
  const [erro, setErro] = useState<string | null>(null);

  const carregar = useCallback(() => api<Bloqueio[]>(`/v1/salao/membros/${membroId}/bloqueios`).then(setLista).catch((e) => setErro(e.message)), [membroId]);
  useEffect(() => { carregar(); }, [carregar]);

  async function criar(e: FormEvent) {
    e.preventDefault();
    setErro(null);
    try {
      await api(`/v1/salao/membros/${membroId}/bloqueios`, { method: "POST", body: { ...form, motivo: form.motivo || null } });
      setForm({ tipo: "FOLGA", inicio: "", fim: "", motivo: "" });
      await carregar();
    } catch (e) {
      setErro((e as Error).message);
    }
  }

  async function apagar(id: string) {
    try {
      await api(`/v1/salao/bloqueios/${id}`, { method: "DELETE" });
      await carregar();
    } catch (e) {
      setErro((e as Error).message);
    }
  }

  return (
    <section className="cartao">
      <h2>Folgas e bloqueios</h2>
      {lista === null ? <p className="mut">Carregando…</p> : lista.length === 0 ? (
        <p className="mut">Nenhum bloqueio nos próximos 90 dias.</p>
      ) : (
        <ul className="lista">
          {lista.map((b) => (
            <li key={b.id}>
              <span className="tag">{nomeTipoBloqueio[b.tipo]}</span>
              <div>
                <b>{fmt.format(new Date(b.inicio))} até {fmt.format(new Date(b.fim))}</b>
                {b.motivo && <span className="mut">{b.motivo}</span>}
              </div>
              {podeEditar && <button className="link perigo" onClick={() => apagar(b.id)}>Remover</button>}
            </li>
          ))}
        </ul>
      )}
      {podeEditar && (
        <form onSubmit={criar}>
          <div className="grade3">
            <div>
              <label htmlFor="b-tipo">Tipo</label>
              <select id="b-tipo" value={form.tipo} onChange={(e) => setForm({ ...form, tipo: e.target.value as TipoBloqueio })}>
                {(Object.keys(nomeTipoBloqueio) as TipoBloqueio[]).map((t) => <option key={t} value={t}>{nomeTipoBloqueio[t]}</option>)}
              </select>
            </div>
            <div>
              <label htmlFor="b-ini">Início</label>
              <input id="b-ini" type="datetime-local" required value={form.inicio} onChange={(e) => setForm({ ...form, inicio: e.target.value })} />
            </div>
            <div>
              <label htmlFor="b-fim">Fim</label>
              <input id="b-fim" type="datetime-local" required value={form.fim} onChange={(e) => setForm({ ...form, fim: e.target.value })} />
            </div>
          </div>
          <label htmlFor="b-motivo">Motivo (opcional)</label>
          <input id="b-motivo" maxLength={160} value={form.motivo} onChange={(e) => setForm({ ...form, motivo: e.target.value })} />
          {erro && <p className="erro">{erro}</p>}
          <button className="btn">Adicionar bloqueio</button>
        </form>
      )}
    </section>
  );
}

function Regras() {
  const { me, recarregar } = useAuth();
  const s = me!.salao!;
  const [min, setMin] = useState(String(s.antecedenciaMinHoras));
  const [max, setMax] = useState(String(s.antecedenciaMaxDias));
  const [msg, setMsg] = useState<{ ok: boolean; t: string } | null>(null);

  async function salvar(e: FormEvent) {
    e.preventDefault();
    try {
      await api<Salao>("/v1/salao/regras", { method: "PUT", body: { antecedenciaMinHoras: Number(min), antecedenciaMaxDias: Number(max) } });
      await recarregar();
      setMsg({ ok: true, t: "Regras salvas." });
    } catch (e) {
      setMsg({ ok: false, t: (e as Error).message });
    }
  }

  return (
    <form className="cartao" onSubmit={salvar}>
      <h2>Regras de agendamento</h2>
      <p className="mut">Valem para o cliente que agenda pelo link público. A equipe pode agendar fora dessas regras pelo painel.</p>
      <div className="grade2">
        <div>
          <label htmlFor="r-min">Antecedência mínima (horas)</label>
          <input id="r-min" type="number" min={0} max={168} required value={min} onChange={(e) => setMin(e.target.value)} />
        </div>
        <div>
          <label htmlFor="r-max">Agendar até quantos dias à frente</label>
          <input id="r-max" type="number" min={1} max={365} required value={max} onChange={(e) => setMax(e.target.value)} />
        </div>
      </div>
      {msg && <p className={msg.ok ? "ok" : "erro"}>{msg.t}</p>}
      <button className="btn">Salvar regras</button>
    </form>
  );
}
