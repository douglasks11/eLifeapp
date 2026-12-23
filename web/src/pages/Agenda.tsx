import { Avatar } from "../components/Foto";
import { useCallback, useEffect, useMemo, useRef, useState, type DragEvent, type MouseEvent, type TouchEvent } from "react";
import { useLargo } from "../components/useLargo";
import { nomeStatus } from "../components/DetalheAgendamento";
import { useSearchParams } from "react-router-dom";
import { api, ApiError } from "../api/client";
import type { AgendaDados, Agendamento, Membro, StatusAgendamento } from "../api/types";
import { useAuth } from "../auth/AuthProvider";
import {
  diaCurto, diaPorExtenso, diaSemanaIso, hhmm, hoje, horaDe, minutosDe, minutosHora, segundaDe, somaDias,
} from "../components/datas";
import DetalheAgendamento from "../components/DetalheAgendamento";
import NovoAgendamento from "../components/NovoAgendamento";

const PX = 1.2; // pixels por minuto
const PASSO = 15;
const CONFLITOS = ["horario_ocupado", "fora_da_jornada", "horario_bloqueado"];

interface Coluna { chave: string; titulo: string; membro: Membro; dia: string }
interface Pendente { texto: string; executar(encaixe: boolean): Promise<void> }

export default function Agenda() {
  const { me } = useAuth();
  // Data e modo ficam na URL (?data=2026-12-22&modo=semana) para dar para favoritar e voltar.
  const [params, setParams] = useSearchParams();
  const modo: "dia" | "semana" = params.get("modo") === "semana" ? "semana" : "dia";
  const dataUrl = params.get("data");
  const dia = dataUrl && /^\d{4}-\d{2}-\d{2}$/.test(dataUrl) ? dataUrl : hoje();
  const navegar = (d: string, m: "dia" | "semana" = modo) =>
    setParams((p) => { p.set("data", d); if (m === "semana") p.set("modo", "semana"); else p.delete("modo"); return p; }, { replace: true });
  const setDia = (d: string) => navegar(d);
  const setModo = (m: "dia" | "semana") => navegar(dia, m);
  const [membroSemana, setMembroSemana] = useState<string>(me!.membroId!);
  const [dados, setDados] = useState<AgendaDados | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [aberto, setAberto] = useState<Agendamento | null>(null);
  const [novo, setNovo] = useState<{ membroId: string; inicio: string } | null>(null);
  // ?novo=1 (do Início ou do "+" da barra de baixo) abre o formulário de novo agendamento.
  useEffect(() => {
    if (!params.get("novo")) return;
    setNovo({ membroId: me!.membroId!, inicio: `${dia}T09:00` });
    setParams((p) => { p.delete("novo"); return p; }, { replace: true });
  }, [params]); // eslint-disable-line react-hooks/exhaustive-deps
  const largo = useLargo();
  const lista = modo === "semana" && !largo;
  const toque = useRef<{ x: number; y: number } | null>(null);
  const passo = modo === "dia" ? 1 : 7;
  function soltarToque(e: TouchEvent<HTMLDivElement>) {
    const t0 = toque.current; toque.current = null;
    if (!t0) return;
    const t = e.changedTouches[0];
    const dx = t.clientX - t0.x, dy = t.clientY - t0.y;
    const el = e.currentTarget;
    // Só troca de dia se a grade não tiver rolagem lateral própria (várias colunas).
    if (Math.abs(dx) > 70 && Math.abs(dy) < 45 && el.scrollWidth <= el.clientWidth + 2) setDia(somaDias(dia, dx < 0 ? passo : -passo));
  }
  const [pendente, setPendente] = useState<Pendente | null>(null);

  const de = modo === "dia" ? dia : segundaDe(dia);
  const carregar = useCallback(async () => {
    try {
      setDados(await api<AgendaDados>(`/v1/salao/agenda?de=${de}&dias=${modo === "dia" ? 1 : 7}`));
      setErro(null);
    } catch (e) {
      setErro((e as Error).message);
    }
  }, [de, modo]);
  useEffect(() => { carregar(); }, [carregar]);

  // Na semana, mostra um profissional por vez; garante que o escolhido existe.
  useEffect(() => {
    if (dados && !dados.membros.some((m) => m.id === membroSemana) && dados.membros[0]) setMembroSemana(dados.membros[0].id);
  }, [dados, membroSemana]);

  const colunas: Coluna[] = useMemo(() => {
    if (!dados) return [];
    if (modo === "dia") return dados.membros.map((m) => ({ chave: m.id, titulo: m.nome, membro: m, dia }));
    const m = dados.membros.find((x) => x.id === membroSemana) ?? dados.membros[0];
    if (!m) return [];
    return Array.from({ length: 7 }, (_, i) => {
      const d = somaDias(de, i);
      return { chave: d, titulo: diaCurto(d), membro: m, dia: d };
    });
  }, [dados, modo, dia, de, membroSemana]);

  // Faixa de horas exibida: da primeira entrada à última saída (mínimo 08h–20h).
  const [ini, fim] = useMemo(() => {
    let a = 8 * 60, b = 20 * 60;
    for (const j of dados?.jornadas ?? []) { a = Math.min(a, minutosHora(j.inicio)); b = Math.max(b, minutosHora(j.fim)); }
    for (const ag of dados?.agendamentos ?? []) { a = Math.min(a, minutosDe(ag.inicio)); b = Math.max(b, minutosDe(ag.fimOcupado)); }
    return [Math.floor(a / 60) * 60, Math.min(24 * 60, Math.ceil(b / 60) * 60)];
  }, [dados]);

  const minutoNoClique = (e: { clientY: number; currentTarget: HTMLElement }) => {
    const y = e.clientY - e.currentTarget.getBoundingClientRect().top;
    const m = ini + Math.floor(y / PX / PASSO) * PASSO;
    return Math.max(ini, Math.min(fim - PASSO, m));
  };

  async function comEncaixe(acao: (encaixe: boolean) => Promise<void>) {
    try {
      await acao(false);
    } catch (e) {
      if (e instanceof ApiError && CONFLITOS.includes(e.codigo)) setPendente({ texto: e.message, executar: acao });
      else setErro((e as Error).message);
    }
  }

  function soltar(e: DragEvent<HTMLDivElement>, col: Coluna) {
    e.preventDefault();
    const id = e.dataTransfer.getData("text/plain");
    const ag = dados?.agendamentos.find((a) => a.id === id);
    if (!ag) return;
    const inicio = `${col.dia}T${hhmm(minutoNoClique(e))}`;
    if (inicio === ag.inicio.slice(0, 16) && col.membro.id === ag.membroId) return;
    comEncaixe(async (encaixe) => {
      await api(`/v1/salao/agendamentos/${id}/horario`, { method: "PATCH", body: { inicio, membroId: col.membro.id, encaixe } });
      await carregar();
    });
  }

  function clicarColuna(e: MouseEvent<HTMLDivElement>, col: Coluna) {
    if ((e.target as HTMLElement).closest(".ag-card")) return;
    const podeCriar = me!.papel === "MASTER" || col.membro.euMesmo;
    if (!podeCriar) return;
    setNovo({ membroId: col.membro.id, inicio: `${col.dia}T${hhmm(minutoNoClique(e))}` });
  }

  async function mudarStatus(id: string, status: StatusAgendamento) {
    try {
      const a = await api<Agendamento>(`/v1/salao/agendamentos/${id}/status`, { method: "PATCH", body: { status } });
      setAberto(a);
      await carregar();
    } catch (e) {
      setErro((e as Error).message);
    }
  }

  const horas = Array.from({ length: (fim - ini) / 60 }, (_, i) => ini + i * 60);
  const altura = (fim - ini) * PX;
  const agora = new Date();
  const agoraMin = agora.getHours() * 60 + agora.getMinutes();
  const visiveis = (dados?.agendamentos ?? []).filter((a) => a.status !== "CANCELADO");
  const totalDia = visiveis.filter((a) => modo === "semana" || a.inicio.startsWith(dia));

  return (
    <div className="pagina larga">
      <div className="ag-topo">
        <div className="ag-titulo">
          <h1>Agenda</h1>
          <p className="mut">
            {modo === "dia" ? diaPorExtenso(dia) : `Semana de ${diaCurto(de)} a ${diaCurto(somaDias(de, 6))}`}
            {" · "}{totalDia.length} atendimento{totalDia.length === 1 ? "" : "s"}
          </p>
        </div>
        <div className="ag-controles">
          <div className="seg-mini" role="group" aria-label="Visualização">
            <button id="modo-dia" className={modo === "dia" ? "on" : ""} onClick={() => setModo("dia")}>Dia</button>
            <button id="modo-semana" className={modo === "semana" ? "on" : ""} onClick={() => setModo("semana")}>Semana</button>
          </div>
          <div className="ag-nav">
            <button className="btn sec" aria-label={modo === "dia" ? "Dia anterior" : "Semana anterior"} onClick={() => setDia(somaDias(dia, -passo))}>‹</button>
            <label className="ag-data" title="Escolher data">
              <span>{modo === "dia" ? diaCurto(dia) : `${diaCurto(de).split(" ").pop()} – ${diaCurto(somaDias(de, 6)).split(" ").pop()}`}</span>
              <input id="ag-data" type="date" aria-label="Ir para a data" value={dia} onChange={(e) => e.target.value && setDia(e.target.value)} />
            </label>
            <button className="btn sec" aria-label={modo === "dia" ? "Próximo dia" : "Próxima semana"} onClick={() => setDia(somaDias(dia, passo))}>›</button>
          </div>
          {(modo === "dia" ? dia !== hoje() : de !== segundaDe(hoje())) && <button className="btn sec" onClick={() => setDia(hoje())}>Hoje</button>}
          <button className="btn so-largo-flex" onClick={() => setNovo({ membroId: modo === "semana" ? membroSemana : (dados?.membros.find((m) => m.euMesmo) ?? dados?.membros[0])?.id ?? me!.membroId!, inicio: `${dia}T09:00` })}>
            Novo agendamento
          </button>
        </div>
      </div>

      {modo === "semana" && !lista && dados && dados.membros.length > 1 && (
        <div className="chips-membros" role="tablist" aria-label="Profissional">
          {dados.membros.map((m) => (
            <button key={m.id} id={`sem-${m.id}`} role="tab" aria-selected={m.id === membroSemana}
                    className={m.id === membroSemana ? "on" : ""} onClick={() => setMembroSemana(m.id)}>
              <Avatar nome={m.nome} foto={m.fotoUrl} classe="pequeno" />{m.nome.split(" ")[0]}
            </button>
          ))}
        </div>
      )}

      {erro && <p className="erro" role="alert">{erro} <button className="link" onClick={() => setErro(null)}>Fechar</button></p>}

      {pendente && (
        <div className="aviso destaque" role="alert">
          <b>{pendente.texto}</b>
          <div className="botoes">
            <button className="btn" onClick={async () => {
              const p = pendente; setPendente(null);
              try { await p.executar(true); } catch (e) { setErro((e as Error).message); }
            }}>Encaixar mesmo assim</button>
            <button className="btn sec" onClick={() => setPendente(null)}>Deixar como estava</button>
          </div>
        </div>
      )}

      {!dados ? <p className="mut">Carregando…</p> : colunas.length === 0 ? (
        <p className="aviso">Nenhum profissional com agenda. Em Equipe, marque quem atende.</p>
      ) : lista ? (
        <SemanaLista de={de} dados={dados} master={me!.papel === "MASTER"} onAbrir={setAberto} onDia={(d) => navegar(d, "dia")} />
      ) : (
        <div className="scroll ag-scroll" data-tour="agenda-grade"
             onTouchStart={(e) => { toque.current = { x: e.touches[0].clientX, y: e.touches[0].clientY }; }}
             onTouchEnd={soltarToque}>
          <div className="ag-grade" style={{ gridTemplateColumns: `56px repeat(${colunas.length}, minmax(${modo === "dia" ? (largo ? 180 : 100) : 120}px, 1fr))` }}>
            <div className="ag-canto" />
            {colunas.map((c) => (
              <div key={c.chave} className={`ag-cab${c.dia === hoje() && modo === "semana" ? " hoje" : ""}`}>{modo === "dia" ? <><Avatar nome={c.membro.nome} foto={c.membro.fotoUrl} classe="pequeno" /><span>{largo ? c.membro.nome : c.membro.nome.split(" ")[0]}</span></> : c.titulo}</div>
            ))}

            <div className="ag-horas" style={{ height: altura }}>
              {horas.map((h) => <span key={h} style={{ top: (h - ini) * PX }}>{hhmm(h)}</span>)}
            </div>

            {colunas.map((c) => {
              const dow = diaSemanaIso(c.dia);
              const faixas = dados.jornadas.filter((j) => j.membroId === c.membro.id && j.diaSemana === dow);
              const bloqueios = dados.bloqueios.filter((b) => b.membroId === c.membro.id && b.inicio.slice(0, 10) <= c.dia && b.fim.slice(0, 10) >= c.dia);
              const ags = visiveis.filter((a) => a.membroId === c.membro.id && a.inicio.startsWith(c.dia));
              return (
                <div key={c.chave} className="ag-col" style={{ height: altura }}
                     onClick={(e) => clicarColuna(e, c)}
                     onDragOver={(e) => e.preventDefault()}
                     onDrop={(e) => soltar(e, c)}>
                  {horas.map((h) => <i key={h} className="ag-linha-h" style={{ top: (h - ini) * PX }} />)}
                  {faixas.map((f, i) => {
                    const a = minutosHora(f.inicio), b = minutosHora(f.fim);
                    return <div key={i} className="ag-aberto" style={{ top: (a - ini) * PX, height: (b - a) * PX }} />;
                  })}
                  {bloqueios.map((b) => {
                    const a = b.inicio.slice(0, 10) < c.dia ? ini : Math.max(ini, minutosDe(b.inicio));
                    const z = b.fim.slice(0, 10) > c.dia ? fim : Math.min(fim, minutosDe(b.fim));
                    if (z <= a) return null;
                    return <div key={b.id} className="ag-bloqueio" style={{ top: (a - ini) * PX, height: (z - a) * PX }}>{b.motivo ?? b.tipo}</div>;
                  })}
                  {c.dia === hoje() && agoraMin >= ini && agoraMin <= fim && <i className="ag-agora" style={{ top: (agoraMin - ini) * PX }} />}
                  {ags.map((a) => {
                    const top = (minutosDe(a.inicio) - ini) * PX;
                    const h = Math.max(22, (minutosDe(a.fim) - minutosDe(a.inicio)) * PX - 2);
                    const limpeza = (minutosDe(a.fimOcupado) - minutosDe(a.fim)) * PX;
                    const editavel = a.status === "AGENDADO" || a.status === "CONFIRMADO";
                    return (
                      <div key={a.id}>
                        <button className={`ag-card st-${a.status.toLowerCase()}${a.encaixe ? " encaixe" : ""}`}
                                style={{ top, height: h }} draggable={editavel}
                                onDragStart={(e) => e.dataTransfer.setData("text/plain", a.id)}
                                onClick={() => setAberto(a)}
                                title={`${horaDe(a.inicio)} ${a.clienteNome} · ${a.servicoNome}`}>
                          <b>{horaDe(a.inicio)} {a.clienteNome}</b>
                          <span>{a.servicoNome}</span>
                        </button>
                        {limpeza > 0 && <i className="ag-limpeza" style={{ top: top + h + 2, height: limpeza - 2 }} />}
                      </div>
                    );
                  })}
                </div>
              );
            })}
          </div>
        </div>
      )}

      <ul className="ag-legenda" aria-label="Legenda">
        <li><i className="st-agendado" />Agendado</li>
        <li><i className="st-confirmado" />Confirmado</li>
        <li><i className="st-concluido" />Concluído</li>
        <li><i className="st-faltou" />Faltou</li>
        <li><i className="ag-bloqueio-leg" />Bloqueio</li>
        <li className="mut">Clique num horário vazio para agendar. Arraste para remarcar.</li>
      </ul>

      {aberto && (
        <DetalheAgendamento agendamento={aberto} onFechar={() => setAberto(null)} onStatus={mudarStatus}
                            onRemarcar={async (inicio) => {
                              const id = aberto.id;
                              await comEncaixe(async (encaixe) => {
                                const a = await api<Agendamento>(`/v1/salao/agendamentos/${id}/horario`, { method: "PATCH", body: { inicio, encaixe } });
                                setAberto(a);
                                await carregar();
                              });
                            }} />
      )}
      {novo && dados && (
        <NovoAgendamento membros={dados.membros.filter((m) => me!.papel === "MASTER" || m.euMesmo)} inicial={novo}
                         onFechar={() => setNovo(null)}
                         onCriado={async (a) => { setNovo(null); setDia(a.inicio.slice(0, 10)); await carregar(); }} />
      )}
    </div>
  );
}


/** Semana no celular: uma lista por dia em vez de 7 colunas espremidas. */
function SemanaLista({ de, dados, master, onAbrir, onDia }: {
  de: string; dados: AgendaDados; master: boolean; onAbrir(a: Agendamento): void; onDia(d: string): void;
}) {
  return (
    <ol className="semana-lista" data-tour="agenda-grade">
      {Array.from({ length: 7 }, (_, i) => {
        const d = somaDias(de, i);
        const ags = dados.agendamentos.filter((a) => a.status !== "CANCELADO" && a.inicio.startsWith(d));
        const trabalha = dados.jornadas.some((j) => j.diaSemana === diaSemanaIso(d));
        return (
          <li key={d} className={d === hoje() ? "hoje" : ""}>
            <button className="sl-dia" onClick={() => onDia(d)}>
              <b>{diaCurto(d)}</b>
              <span className="mut">{ags.length ? `${ags.length} atendimento${ags.length === 1 ? "" : "s"}` : trabalha ? "livre" : "folga"}</span>
            </button>
            {ags.length > 0 && (
              <ul>
                {ags.map((a) => (
                  <li key={a.id}>
                    <button className="sl-item" data-st={a.status.toLowerCase()} onClick={() => onAbrir(a)}>
                      <span className="hora">{horaDe(a.inicio)}</span>
                      <span><b>{a.clienteNome}</b><small>{a.servicoNome}{master ? ` · ${a.membroNome.split(" ")[0]}` : ""}</small></span>
                      <span className="tag">{nomeStatus[a.status]}</span>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </li>
        );
      })}
    </ol>
  );
}
