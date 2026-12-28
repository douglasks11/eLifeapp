import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import type { Agendamento, AgendaDados, Segmento, StatusAgendamento } from "../api/types";
import { useAuth } from "../auth/AuthProvider";
import { nomeStatus, whatsapp } from "../components/DetalheAgendamento";
import { deIso, diaPorExtenso, diaSemanaIso, hoje, horaDe, minutosDe, minutosHora, somaDias } from "../components/datas";
import { iniciais, reais } from "../components/ui";
import Icone from "../components/Icone";
import PrimeirosPassos from "../components/PrimeirosPassos";
import { compartilharLink, linkAgendaAberta, marcarCompartilhado } from "../components/compartilhar";
import { useLargo } from "../components/useLargo";

const ATIVOS: StatusAgendamento[] = ["AGENDADO", "CONFIRMADO"];
const CONTA: StatusAgendamento[] = ["AGENDADO", "CONFIRMADO", "CONCLUIDO"];
const fmtSemana = new Intl.DateTimeFormat("pt-BR", { weekday: "short" });

function saudacao() {
  const h = new Date().getHours();
  return h < 12 ? "Bom dia" : h < 18 ? "Boa tarde" : "Boa noite";
}

function lembrete(a: Agendamento, salao: string) {
  const quando = a.inicio.slice(0, 10) === hoje() ? "hoje" : a.inicio.slice(0, 10) === somaDias(hoje(), 1) ? "amanhã" : diaPorExtenso(a.inicio);
  const texto = `Olá, ${a.clienteNome.split(" ")[0]}! Passando para lembrar do seu horário ${quando} às ${horaDe(a.inicio)} no ${salao} (${a.servicoNome} com ${a.membroNome.split(" ")[0]}). Pode confirmar?`;
  const base = whatsapp(a.clienteTelefone);
  return base ? `${base}?text=${encodeURIComponent(texto)}` : null;
}

/** Painel do dia: o que está acontecendo agora, o que falta confirmar e como está a semana. */
export default function Inicio() {
  const { me } = useAuth();
  const s = me!.salao!;
  const master = me!.papel === "MASTER";
  const [agenda, setAgenda] = useState<AgendaDados | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);
  const [aba, setAba] = useState<"hoje" | "confirmar" | "chamar" | null>(null);
  const largo = useLargo();
  const [agora, setAgora] = useState(() => new Date());
  const [segs, setSegs] = useState<Segmento[] | null>(null);
  useEffect(() => { api<Segmento[]>("/v1/salao/crm/segmentos").then(setSegs).catch(() => setSegs([])); }, []);

  const carregar = useCallback(() => {
    api<AgendaDados>(`/v1/salao/agenda?de=${hoje()}&dias=7`).then(setAgenda).catch((e) => setErro(e.message));
  }, []);
  useEffect(() => { carregar(); const t = setInterval(() => setAgora(new Date()), 60_000); return () => clearInterval(t); }, [carregar]);

  async function mudar(a: Agendamento, status: StatusAgendamento) {
    try {
      await api(`/v1/salao/agendamentos/${a.id}/status`, { method: "PATCH", body: { status } });
      carregar();
    } catch (e) {
      setErro((e as Error).message);
    }
  }

  const link = `${location.origin}/s/${s.slug}`;
  async function compartilhar() {
    const r = await compartilharLink(s.id, s.nome, link);
    if (r === "copiado") { setAviso("Link copiado!"); setTimeout(() => setAviso(null), 2000); }
  }

  const d0 = hoje();
  const amanha = somaDias(d0, 1);
  const todos = agenda?.agendamentos ?? [];
  const doDia = (d: string) => todos.filter((a) => a.inicio.startsWith(d));
  const deHoje = doDia(d0).filter((a) => a.status !== "CANCELADO");
  const agoraTxt = `${d0}T${String(agora.getHours()).padStart(2, "0")}:${String(agora.getMinutes()).padStart(2, "0")}`;
  const emAtendimento = deHoje.filter((a) => ATIVOS.includes(a.status) && a.inicio <= agoraTxt && a.fim > agoraTxt);
  const restantes = deHoje.filter((a) => ATIVOS.includes(a.status) && a.inicio > agoraTxt);
  const concluidos = deHoje.filter((a) => a.status === "CONCLUIDO").length;
  const previstoHoje = deHoje.filter((a) => CONTA.includes(a.status)).reduce((t, a) => t + a.precoCentavos, 0);
  const confirmar = [...doDia(d0).filter((a) => a.inicio > agoraTxt), ...doDia(amanha)].filter((a) => a.status === "AGENDADO");
  const semana = Array.from({ length: 7 }, (_, i) => {
    const d = somaDias(d0, i);
    const l = doDia(d).filter((a) => CONTA.includes(a.status));
    return { d, n: l.length, valor: l.reduce((t, a) => t + a.precoCentavos, 0) };
  });
  const maxSemana = Math.max(1, ...semana.map((x) => x.n));
  const totalSemana = semana.reduce((t, x) => t + x.valor, 0);
  const qtdSemana = semana.reduce((t, x) => t + x.n, 0);
  const peloLink = todos.filter((a) => a.origem === "LINK" && a.status !== "CANCELADO").length;
  const ocupacao = (agenda?.membros ?? []).map((m) => {
    const jornada = agenda!.jornadas.filter((j) => j.membroId === m.id && j.diaSemana === diaSemanaIso(d0))
      .reduce((t, j) => t + minutosHora(j.fim) - minutosHora(j.inicio), 0);
    const ocupado = deHoje.filter((a) => a.membroId === m.id && CONTA.includes(a.status))
      .reduce((t, a) => t + minutosDe(a.fimOcupado) - minutosDe(a.inicio), 0);
    return { m, jornada, ocupado, pct: jornada ? Math.min(100, Math.round((ocupado / jornada) * 100)) : 0 };
  });

  type Aba = "hoje" | "confirmar" | "chamar";
  const chamar = (segs ?? []).filter((g) => g.clientes.length > 0);
  const abaPadrao: Aba = deHoje.length === 0 && confirmar.length > 0 ? "confirmar" : "hoje";
  const abaAtual: Aba = aba ?? abaPadrao;
  const abas: [Aba, string, number | null][] = [
    ["hoje", "Hoje", agenda ? deHoje.length : null],
    ["confirmar", "Confirmar", agenda ? confirmar.length : null],
    ["chamar", "Chamar", segs ? chamar.reduce((t, g) => t + g.clientes.length, 0) : null],
  ];

  return (
    <div className="pagina home">
      <header className="home-topo">
        <div>
          <p className="mut">{diaPorExtenso(d0)}</p>
          <h1>{saudacao()}, {me!.usuario.nome.split(" ")[0]}</h1>
        </div>
        <div className="home-acoes">
          <Link className="btn so-largo-flex" data-tour="agendar" to={`/agenda?data=${d0}&novo=1`}>Novo agendamento</Link>
          <button className="btn sec" data-tour="compartilhar" onClick={compartilhar}>
            <Icone nome="compartilhar" tamanho={18} /><span>{aviso ?? <>Compartilhar<span className="so-largo"> link</span></>}</span>
          </button>
        </div>
      </header>

      <a className="btn zap" data-tour="agenda-aberta" href={linkAgendaAberta(s.nome, link)} target="_blank" rel="noreferrer"
         onClick={() => marcarCompartilhado(s.id)}>
        <Icone nome="whatsapp" tamanho={20} />Postar "agenda aberta" no WhatsApp
      </a>

      {erro && <p className="erro" role="alert">{erro}</p>}

      <PrimeirosPassos me={me!} temJornada={agenda ? agenda.jornadas.some((j) => j.membroId === me!.membroId) : null} />

      <div className="home-kpis" data-tour="inicio-resumo">
        <div className="kpi destaque">
          <span>{master ? "Hoje no salão" : "Seus atendimentos hoje"}</span>
          <b>{agenda ? deHoje.filter((a) => a.status !== "FALTOU").length : "–"}</b>
          <small>{restantes.length} pela frente</small>
        </div>
        <div className="kpi">
          <span>Previsto hoje</span>
          <b>{agenda ? reais(previstoHoje) : "–"}</b>
          <small>{concluidos} concluído{concluidos === 1 ? "" : "s"}</small>
        </div>
        <div className="kpi">
          <span>Próximos 7 dias</span>
          <b>{agenda ? qtdSemana : "–"}</b>
          <small>{reais(totalSemana)}{peloLink ? ` · ${peloLink} pelo link` : ""}</small>
        </div>
      </div>

      <div className="home-grade">
        <section className="cartao home-painel" data-tour="inicio-abas">
          <div className="seg-abas" role="tablist" aria-label="O que fazer agora">
            {abas.map(([k, nome, n]) => (
              <button key={k} id={`aba-${k}`} role="tab" aria-selected={abaAtual === k} className={abaAtual === k ? "on" : ""} onClick={() => setAba(k)}>
                {nome}{n !== null && n > 0 && <span className="cont">{n}</span>}
              </button>
            ))}
          </div>

          {abaAtual === "hoje" && (
            <>
              {agenda && deHoje.length === 0 && (
                <div className="vazio">
                  <p>Nenhum atendimento hoje.</p>
                  <p className="mut">Divulgue o link para os clientes marcarem sozinhos.</p>
                </div>
              )}
              <ol className="linha-dia">
                {deHoje.map((a) => {
                  const agoraEle = emAtendimento.includes(a);
                  const passou = a.fim <= agoraTxt || !ATIVOS.includes(a.status);
                  return (
                    <li key={a.id} className={agoraEle ? "agora" : passou ? "passou" : ""}>
                      <span className="hora">{horaDe(a.inicio)}</span>
                      <div>
                        <b>{a.clienteNome}</b>
                        <span className="mut">{a.servicoNome}{master ? ` · ${a.membroNome.split(" ")[0]}` : ""}</span>
                      </div>
                      {agoraEle ? <span className="tag ao-vivo">Agora</span> : <span className={`tag st-${a.status.toLowerCase()}`}>{nomeStatus[a.status]}</span>}
                      {agoraEle && <button className="link" onClick={() => mudar(a, "CONCLUIDO")}>Concluir</button>}
                    </li>
                  );
                })}
              </ol>
            </>
          )}

          {abaAtual === "confirmar" && (
            <>
              {agenda && confirmar.length === 0 && <p className="ok-msg">Tudo confirmado para hoje e amanhã.</p>}
              <ul className="confirmar">
                {confirmar.slice(0, 6).map((a) => {
                  const wa = lembrete(a, s.nome);
                  return (
                    <li key={a.id}>
                      <span className="avatar">{iniciais(a.clienteNome)}</span>
                      <div>
                        <b>{a.clienteNome}</b>
                        <span className="mut">{a.inicio.startsWith(d0) ? "Hoje" : "Amanhã"} {horaDe(a.inicio)} · {a.servicoNome}</span>
                      </div>
                      <div className="confirmar-acoes">
                        {wa && <a className="btn sec mini" href={wa} target="_blank" rel="noreferrer">Lembrar</a>}
                        <button className="btn mini" onClick={() => mudar(a, "CONFIRMADO")}>Confirmar</button>
                      </div>
                    </li>
                  );
                })}
              </ul>
              {confirmar.length > 6 && <Link to={`/agenda?data=${amanha}`}>Ver os outros {confirmar.length - 6}</Link>}
            </>
          )}

          {abaAtual === "chamar" && (
            chamar.length === 0 ? <p className="ok-msg">Ninguém para chamar agora.</p> : (
              <ul className="seg-resumo">
                {chamar.map((g) => (
                  <li key={g.chave}><Link to={`/clientes?aba=segmentos#seg-${g.chave}`}><span>{g.titulo}</span><b>{g.clientes.length}</b></Link></li>
                ))}
              </ul>
            )
          )}
        </section>

        <details className="cartao home-semana" open={largo}>
          <summary><h2>{master ? "Semana e equipe" : "Sua semana"}</h2></summary>
          <div className="barras-semana" role="list">
            {semana.map((x) => (
              <Link key={x.d} role="listitem" to={`/agenda?data=${x.d}`} className={x.d === d0 ? "hoje" : ""} title={`${x.n} atendimentos · ${reais(x.valor)}`}>
                <span className="barra"><i style={{ height: `${(x.n / maxSemana) * 100}%` }} /></span>
                <b>{x.n}</b>
                <small>{x.d === d0 ? "hoje" : fmtSemana.format(deIso(x.d)).replace(".", "")}</small>
              </Link>
            ))}
          </div>
          <h3>{master ? "Ocupação hoje" : "Sua ocupação hoje"}</h3>
          <ul className="ocupacao">
            {ocupacao.map(({ m, jornada, ocupado, pct }) => (
              <li key={m.id}>
                <span>{m.nome.split(" ")[0]}{m.euMesmo ? " (você)" : ""}</span>
                {jornada === 0 ? <span className="mut">folga hoje</span> : (
                  <>
                    <span className="trilho"><i style={{ width: `${pct}%` }} /></span>
                    <b>{pct}%</b>
                    <small className="mut">{Math.round(ocupado / 60 * 10) / 10}h de {Math.round(jornada / 60 * 10) / 10}h</small>
                  </>
                )}
              </li>
            ))}
          </ul>
          <a className="link" href={`/s/${s.slug}`} target="_blank" rel="noreferrer">Ver a página como o cliente vê</a>
        </details>
      </div>
    </div>
  );
}
