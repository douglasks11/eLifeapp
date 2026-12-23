import { Avatar } from "../components/Foto";
import { useEffect, useMemo, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { api } from "../api/client";
import type { ClienteResumo, Segmento } from "../api/types";
import { useAuth } from "../auth/AuthProvider";
import { haQuanto, linkMensagem } from "../components/crm";
import { diaPorExtenso, horaDe } from "../components/datas";
import { reais } from "../components/ui";

type Ordem = "nome" | "ultima" | "gasto" | "visitas";

/** CRM: base de clientes com números de relacionamento e segmentos prontos para chamar. */
export default function Clientes() {
  const [params, setParams] = useSearchParams();
  const aba = params.get("aba") === "segmentos" ? "segmentos" : "todos";
  return (
    <div className="pagina">
      <h1>Clientes</h1>
      <p className="mut so-largo">Quem são, quanto voltam e quem está na hora de chamar.</p>
      <div className="seg-abas" role="tablist" data-tour="clientes-abas">
        <button role="tab" aria-selected={aba === "todos"} className={aba === "todos" ? "on" : ""} onClick={() => setParams({}, { replace: true })}>Todos</button>
        <button role="tab" aria-selected={aba === "segmentos"} className={aba === "segmentos" ? "on" : ""} onClick={() => setParams({ aba: "segmentos" }, { replace: true })}>Para chamar</button>
      </div>
      {aba === "todos" ? <Lista /> : <Segmentos />}
    </div>
  );
}

function Lista() {
  const [clientes, setClientes] = useState<ClienteResumo[] | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [busca, setBusca] = useState("");
  const [etiqueta, setEtiqueta] = useState<string | null>(null);
  const [ordem, setOrdem] = useState<Ordem>("ultima");
  useEffect(() => { api<ClienteResumo[]>("/v1/salao/crm/clientes").then(setClientes).catch((e) => setErro(e.message)); }, []);

  const etiquetas = useMemo(() => [...new Set((clientes ?? []).flatMap((c) => c.etiquetas))].sort(), [clientes]);
  const termo = busca.trim().toLowerCase();
  const digitos = termo.replace(/\D/g, "");
  const lista = (clientes ?? [])
    .filter((c) => !etiqueta || c.etiquetas.includes(etiqueta))
    .filter((c) => !termo || c.nome.toLowerCase().includes(termo) || (digitos && (c.telefone ?? "").replace(/\D/g, "").includes(digitos)))
    .sort((a, b) => ordem === "nome" ? a.nome.localeCompare(b.nome)
      : ordem === "gasto" ? b.gastoCentavos - a.gastoCentavos
      : ordem === "visitas" ? b.visitas - a.visitas
      : (b.ultimaVisita ?? "").localeCompare(a.ultimaVisita ?? ""));
  const comVisita = (clientes ?? []).filter((c) => c.visitas > 0);

  return (
    <>
      {clientes && (
        <div className="crm-numeros">
          <div><b>{clientes.length}</b><span>clientes</span></div>
          <div><b>{comVisita.length ? reais(Math.round(comVisita.reduce((t, c) => t + c.gastoCentavos, 0) / comVisita.length)) : "–"}</b><span>gasto médio por cliente</span></div>
          <div><b>{clientes.filter((c) => c.proximo).length}</b><span>com horário marcado</span></div>
          <div><b>{clientes.filter((c) => c.aceitaMensagens).length}</b><span>aceitam mensagens</span></div>
        </div>
      )}
      <div className="crm-filtros">
        <label className="sr" htmlFor="busca">Buscar cliente</label>
        <input id="busca" className="busca" placeholder="Buscar por nome ou WhatsApp" value={busca} onChange={(e) => setBusca(e.target.value)} />
        <label className="sr" htmlFor="ordem">Ordenar</label>
        <select id="ordem" value={ordem} onChange={(e) => setOrdem(e.target.value as Ordem)}>
          <option value="ultima">Visita mais recente</option>
          <option value="gasto">Quem mais gastou</option>
          <option value="visitas">Mais visitas</option>
          <option value="nome">Nome</option>
        </select>
      </div>
      {etiquetas.length > 0 && (
        <div className="chips">
          <button className={!etiqueta ? "on" : ""} onClick={() => setEtiqueta(null)}>Todas</button>
          {etiquetas.map((e) => <button key={e} className={e === etiqueta ? "on" : ""} onClick={() => setEtiqueta(e === etiqueta ? null : e)}>{e}</button>)}
        </div>
      )}
      {erro && <p className="erro">{erro}</p>}
      {clientes === null ? <p className="mut">Carregando…</p> : (
        <ul className="crm-lista">
          {lista.map((c) => (
            <li key={c.id}>
              <Link to={`/clientes/${c.id}`}>
                <Avatar nome={c.nome} foto={c.fotoUrl} />
                <span className="crm-nome">
                  <b>{c.nome}</b>
                  <small>{c.telefone ?? "sem WhatsApp"}{c.etiquetas.map((e) => <em key={e} className="tag">{e}</em>)}</small>
                </span>
                <span className="crm-dado"><small>Última visita</small>{haQuanto(c.diasSemVir)}</span>
                <span className="crm-dado"><small>Visitas</small>{c.visitas}</span>
                <span className="crm-dado"><small>Gasto</small>{reais(c.gastoCentavos)}</span>
                <span className="crm-dado"><small>Próximo</small>{c.proximo ? `${diaPorExtenso(c.proximo).split(",")[0]} ${horaDe(c.proximo)}` : "—"}</span>
              </Link>
            </li>
          ))}
          {lista.length === 0 && <li className="mut vazio">Nenhum cliente encontrado.</li>}
        </ul>
      )}
    </>
  );
}

function Segmentos() {
  const { me } = useAuth();
  const s = me!.salao!;
  const [segs, setSegs] = useState<Segmento[] | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [enviados, setEnviados] = useState<Set<string>>(new Set());
  useEffect(() => { api<Segmento[]>("/v1/salao/crm/segmentos").then(setSegs).catch((e) => setErro(e.message)); }, []);
  const link = `${location.origin}/s/${s.slug}`;

  if (erro) return <p className="erro">{erro}</p>;
  if (!segs) return <p className="mut">Carregando…</p>;
  return (
    <>
      <nav className="chips scroll" aria-label="Segmentos">
        {segs.map((g) => <a key={g.chave} href={`#seg-${g.chave}`}>{g.titulo} <b>{g.clientes.length}</b></a>)}
      </nav>
      {segs.map((g) => (
        <section key={g.chave} id={`seg-${g.chave}`} className="cartao segmento">
          <h2>{g.titulo} <span className="conta">{g.clientes.length}</span></h2>
          <p className="mut">{g.descricao}</p>
          {g.clientes.length === 0 ? <p className="ok-msg">Ninguém aqui agora.</p> : (
            <ul className="confirmar">
              {g.clientes.map((c) => {
                const wa = c.aceitaMensagens ? linkMensagem(c.telefone, g.mensagem, { nome: c.nome, salao: s.nome, link, servico: c.servico }) : null;
                const chave = `${g.chave}:${c.id}`;
                return (
                  <li key={c.id}>
                    <Avatar nome={c.nome} foto={c.fotoUrl} />
                    <div><Link to={`/clientes/${c.id}`}><b>{c.nome}</b></Link><span className="mut">{c.motivo}</span></div>
                    <div className="confirmar-acoes">
                      {!c.aceitaMensagens ? <span className="tag" title="O cliente não autorizou mensagens. Marque na ficha se ele autorizar.">Não aceita mensagens</span>
                        : !wa ? <span className="tag">Sem WhatsApp</span>
                        : <a className={`btn mini${enviados.has(chave) ? " sec" : ""}`} href={wa} target="_blank" rel="noreferrer"
                             onClick={() => setEnviados((x) => new Set(x).add(chave))}>{enviados.has(chave) ? "Chamado" : "Chamar no WhatsApp"}</a>}
                    </div>
                  </li>
                );
              })}
            </ul>
          )}
          <details className="modelo">
            <summary>Mensagem usada</summary>
            <p>{g.mensagem.replaceAll("{salao}", s.nome).replaceAll("{link}", link)}</p>
          </details>
        </section>
      ))}
    </>
  );
}
