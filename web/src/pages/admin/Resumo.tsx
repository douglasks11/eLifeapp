import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../../api/client";
import type { AdminResumo } from "../../api/types";
import { reais } from "../../components/ui";
import { num, plural } from "./lista";

type Serie = "agendamentos" | "saloes" | "contas";
const SERIES: [Serie, string][] = [["agendamentos", "Agendamentos"], ["saloes", "Salões"], ["contas", "Contas"]];
const mesCurto = (m: string) => new Intl.DateTimeFormat("pt-BR", { month: "short" }).format(new Date(`${m}-15T12:00`)).replace(".", "");
const mesLongo = (m: string) => new Intl.DateTimeFormat("pt-BR", { month: "long", year: "numeric" }).format(new Date(`${m}-15T12:00`));

export default function Resumo() {
  const [r, setR] = useState<AdminResumo | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [serie, setSerie] = useState<Serie>("agendamentos");
  useEffect(() => { api<AdminResumo>("/v1/admin/resumo").then(setR).catch((e) => setErro(e.message)); }, []);
  if (erro) return <p className="erro" role="alert">{erro}</p>;
  if (!r) return <p className="mut">Carregando…</p>;

  const n = r.numeros;
  const pct = (parte: number, todo: number) => (todo ? `${Math.round((parte / todo) * 100)}%` : "0%");
  const regioes = Object.values(r.estados.reduce<Record<string, { regiao: string; saloes: number; clientes: number; ufs: string[] }>>((acc, e) => {
    const x = (acc[e.regiao] ??= { regiao: e.regiao, saloes: 0, clientes: 0, ufs: [] });
    x.saloes += e.saloes;
    x.clientes += e.clientes;
    if (e.uf) x.ufs.push(`${e.uf} ${num(e.saloes)}`);
    return acc;
  }, {})).sort((a, b) => b.saloes - a.saloes);
  const maxRegiao = Math.max(1, ...regioes.map((x) => x.saloes));
  const maxMes = Math.max(1, ...r.meses.map((m) => m[serie]));
  const nomeSerie = SERIES.find(([k]) => k === serie)![1].toLowerCase();

  return (
    <>
      <h1 className="sr">Resumo do sistema</h1>
      {r.problemaFotos && <p className="aviso destaque" role="alert"><b>Envio de fotos com problema.</b> {r.problemaFotos}</p>}

      <div className="home-kpis admin-kpis">
        <div className="kpi destaque"><span>Salões</span><b>{num(n.saloes)}</b><small>{num(n.saloesAtivos)} com agenda em 30 dias · +{num(n.saloes30d)} novos</small></div>
        <div className="kpi"><span>Clientes</span><b>{num(n.clientes)}</b><small>{num(n.clientesMaisDeUmSalao)} em mais de um salão</small></div>
        <div className="kpi"><span>Agendamentos em 30 dias</span><b>{num(n.agendamentos30d)}</b><small>{pct(n.peloLink30d, n.agendamentos30d)} pelo link · {num(n.agendamentos)} no total</small></div>
        <div className="kpi"><span>Valor atendido em 30 dias</span><b className="menor">{reais(n.valorConcluido30dCentavos)}</b><small>{plural(n.faltas30d, "falta", "faltas")}</small></div>
        <div className="kpi"><span>Contas</span><b>{num(n.contas)}</b><small>+{num(n.contas30d)} em 30 dias</small></div>
        <div className="kpi"><span>Profissionais atendendo</span><b>{num(n.profissionais)}</b><small>{(n.saloes ? n.profissionais / n.saloes : 0).toLocaleString("pt-BR", { maximumFractionDigits: 1 })} por salão</small></div>
      </div>

      <div className="home-grade dois">
        <section className="cartao">
          <h2>Salões por região</h2>
          <ul className="regioes">
            {regioes.map((x) => (
              <li key={x.regiao}>
                <Link to={`/admin/saloes?regiao=${encodeURIComponent(x.regiao)}`} title={plural(x.clientes, "cliente", "clientes")}>
                  <span><b>{x.regiao}</b><small>{x.ufs.join(" · ") || "Sem UF no cadastro"}</small></span>
                  <span className="regiao-barra"><i style={{ width: `${(x.saloes / maxRegiao) * 100}%` }} /></span>
                  <b>{num(x.saloes)}</b>
                </Link>
              </li>
            ))}
          </ul>
        </section>

        <section className="cartao">
          <h2>Novos por mês</h2>
          <div className="seg-mini" role="group" aria-label="O que mostrar">
            {SERIES.map(([k, nome]) => <button key={k} className={serie === k ? "on" : ""} aria-pressed={serie === k} onClick={() => setSerie(k)}>{nome}</button>)}
          </div>
          <div className="meses" role="group" aria-label={`Novos ${nomeSerie} por mês`}>
            {r.meses.map((m) => (
              <div key={m.mes} tabIndex={0} aria-label={`${mesLongo(m.mes)}: ${num(m[serie])}`}>
                <span className="meses-dica" aria-hidden="true">{mesLongo(m.mes)}<b>{num(m[serie])}</b></span>
                <span className="meses-area"><i style={{ height: `${(m[serie] / maxMes) * 100}%` }} /></span>
                <small>{mesCurto(m.mes)}</small>
              </div>
            ))}
          </div>
          <details className="modelo">
            <summary>Ver em tabela</summary>
            <table>
              <thead><tr><th>Mês</th>{SERIES.map(([k, nome]) => <th key={k}>{nome}</th>)}</tr></thead>
              <tbody>{[...r.meses].reverse().map((m) => <tr key={m.mes}><td>{mesLongo(m.mes)}</td>{SERIES.map(([k]) => <td key={k}>{num(m[k])}</td>)}</tr>)}</tbody>
            </table>
          </details>
        </section>
      </div>
    </>
  );
}
