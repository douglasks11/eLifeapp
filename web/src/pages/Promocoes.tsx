import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useSearchParams } from "react-router-dom";
import { api } from "../api/client";
import type { Categoria, CorCupom, Cupom, CupomDados, Fidelidade, FidelidadeDados, TipoDesconto } from "../api/types";
import { useAuth } from "../auth/AuthProvider";
import CartaoFiel from "../components/CartaoFiel";
import { whatsapp } from "../components/DetalheAgendamento";
import Modal from "../components/Modal";
import { CORES, codigoAleatorio, desconto } from "../components/promo";
import { centavos, nomeCategoria, reais } from "../components/ui";

const DIAS_CURTOS = ["", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"];
const fmtData = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "2-digit" });
const dataBr = (iso: string) => fmtData.format(new Date(iso + "T12:00"));
const nomeSituacao = { ATIVO: "Ativo", PAUSADO: "Pausado", PROGRAMADO: "Programado", VENCIDO: "Vencido", ESGOTADO: "Esgotado" };

/** Promoções do salão (master): cupons de desconto personalizados e cartão fidelidade. */
export default function Promocoes() {
  const [params, setParams] = useSearchParams();
  const aba = params.get("aba") === "fidelidade" ? "fidelidade" : "cupons";
  return (
    <div className="pagina">
      <h1>Promoções</h1>
      <p className="mut so-largo">Crie cupons para divulgar e um cartão fidelidade que premia quem volta. O desconto aparece na hora de agendar, pelo link ou pela equipe.</p>
      <div className="seg-abas" role="tablist" data-tour="promo-abas">
        <button role="tab" aria-selected={aba === "cupons"} className={aba === "cupons" ? "on" : ""} onClick={() => setParams({}, { replace: true })}>Cupons</button>
        <button role="tab" aria-selected={aba === "fidelidade"} className={aba === "fidelidade" ? "on" : ""} onClick={() => setParams({ aba: "fidelidade" }, { replace: true })}>Fidelidade</button>
      </div>
      {aba === "cupons" ? <Cupons /> : <ProgramaFidelidade />}
    </div>
  );
}

// ======================================================================= cupons

function regras(c: CupomDados & { usos?: number }) {
  const r: string[] = [];
  if (c.soPrimeiraVisita) r.push("1ª visita");
  if (c.diasSemana.length) r.push(c.diasSemana.map((d) => DIAS_CURTOS[d]).join(", "));
  if (c.categorias.length) r.push(c.categorias.map((k) => nomeCategoria[k]).join(", "));
  if (c.minimoCentavos) r.push(`a partir de ${reais(c.minimoCentavos)}`);
  if (c.validoDe && c.validoAte) r.push(`${dataBr(c.validoDe)} a ${dataBr(c.validoAte)}`);
  else if (c.validoAte) r.push(`até ${dataBr(c.validoAte)}`);
  else if (c.validoDe) r.push(`a partir de ${dataBr(c.validoDe)}`);
  if (c.limitePorCliente) r.push(`${c.limitePorCliente}x por cliente`);
  return r.length ? r.join(" · ") : "Vale para todos os serviços";
}

function Ticket({ c, usos }: { c: CupomDados; usos?: { usos: number; limite: number | null } }) {
  return (
    <div className="ticket" data-cor={c.cor}>
      <div className="ticket-valor">
        <b>{c.tipo === "PERCENTUAL" ? `${c.valor || 0}%` : reais(c.valor || 0).replace(",00", "")}</b>
        <small>OFF</small>
      </div>
      <div className="ticket-corpo">
        <span className="ticket-codigo">{c.codigo || "CODIGO"}</span>
        <span className="ticket-desc">{c.descricao || "Sem descrição"}</span>
        <small className="ticket-regras">{regras(c)}</small>
        {usos && <small className="ticket-usos">{usos.usos}{usos.limite ? ` de ${usos.limite}` : ""} uso{usos.usos === 1 && !usos.limite ? "" : "s"}</small>}
      </div>
    </div>
  );
}

function Cupons() {
  const { me } = useAuth();
  const salao = me!.salao!;
  const [cupons, setCupons] = useState<Cupom[] | null>(null);
  const [editando, setEditando] = useState<Cupom | "novo" | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);
  const [erro, setErro] = useState<string | null>(null);

  const carregar = useCallback(() => { api<Cupom[]>("/v1/salao/cupons").then(setCupons).catch((e) => setErro(e.message)); }, []);
  useEffect(carregar, [carregar]);

  async function compartilhar(c: Cupom) {
    const link = `${location.origin}/s/${salao.slug}?cupom=${c.codigo}`;
    const texto = `${c.descricao ?? `${desconto(c.tipo, c.valor)} de desconto`} no ${salao.nome}! Use o cupom ${c.codigo}:`;
    try {
      if (navigator.share && matchMedia("(max-width: 800px)").matches) await navigator.share({ title: salao.nome, text: texto, url: link });
      else { await navigator.clipboard.writeText(`${texto} ${link}`); setAviso(`Mensagem do ${c.codigo} copiada. É só colar no WhatsApp ou no Instagram.`); }
    } catch { /* cancelado */ }
  }

  async function alternar(c: Cupom) {
    try {
      await api<Cupom>(`/v1/salao/cupons/${c.id}`, { method: "PUT", body: { ...c, ativo: !c.ativo } });
      carregar();
    } catch (e) { setErro((e as Error).message); }
  }

  return (
    <>
      <div className="promo-acoes">
        <button className="btn" onClick={() => setEditando("novo")} data-tour="novo-cupom">Novo cupom</button>
      </div>
      {aviso && <p className="aviso ok" role="status">{aviso}</p>}
      {erro && <p className="erro" role="alert">{erro}</p>}
      {cupons === null ? <p className="mut">Carregando…</p> : cupons.length === 0 ? (
        <div className="vazio"><p><b>Nenhum cupom ainda.</b></p><p className="mut">Que tal um de boas-vindas para a primeira visita?</p></div>
      ) : (
        <ul className="tickets">
          {cupons.map((c) => (
            <li key={c.id} className={c.situacao !== "ATIVO" ? "apagado" : ""}>
              <Ticket c={c} usos={{ usos: c.usos, limite: c.limiteUsos }} />
              <div className="ticket-pe">
                <span className={`tag sit-${c.situacao.toLowerCase()}`}>{nomeSituacao[c.situacao]}</span>
                {c.descontoTotalCentavos > 0 && <small className="mut">{reais(c.descontoTotalCentavos)} em descontos</small>}
                <span className="ticket-botoes">
                  {c.situacao === "ATIVO" && <button className="link" onClick={() => compartilhar(c)}>Divulgar</button>}
                  <button className="link" onClick={() => alternar(c)}>{c.ativo ? "Pausar" : "Ativar"}</button>
                  <button className="link" onClick={() => setEditando(c)}>Editar</button>
                </span>
              </div>
            </li>
          ))}
        </ul>
      )}
      {editando && (
        <CupomForm cupom={editando === "novo" ? null : editando} onFechar={() => setEditando(null)}
                   onSalvo={(msg) => { setEditando(null); setAviso(msg); carregar(); }} />
      )}
    </>
  );
}

type FormCupom = Omit<CupomDados, "valor" | "minimoCentavos" | "limiteUsos" | "limitePorCliente"> & {
  valor: string; minimo: string; limiteUsos: string; limitePorCliente: string;
};

const NOVO: FormCupom = {
  codigo: "", descricao: "", tipo: "PERCENTUAL", valor: "10", validoDe: null, validoAte: null, limiteUsos: "", limitePorCliente: "",
  minimo: "", categorias: [], diasSemana: [], soPrimeiraVisita: false, cor: "VINHO", ativo: true,
};

function paraForm(c: Cupom): FormCupom {
  return {
    ...c, descricao: c.descricao ?? "",
    valor: c.tipo === "PERCENTUAL" ? String(c.valor) : (c.valor / 100).toFixed(2).replace(".", ","),
    minimo: c.minimoCentavos ? (c.minimoCentavos / 100).toFixed(2).replace(".", ",") : "",
    limiteUsos: c.limiteUsos ? String(c.limiteUsos) : "", limitePorCliente: c.limitePorCliente ? String(c.limitePorCliente) : "",
  };
}

function CupomForm({ cupom, onFechar, onSalvo }: { cupom: Cupom | null; onFechar(): void; onSalvo(msg: string): void }) {
  const [f, setF] = useState<FormCupom>(cupom ? paraForm(cupom) : NOVO);
  const [erro, setErro] = useState<string | null>(null);
  const [salvando, setSalvando] = useState(false);
  const temRegras = !!cupom && regras(cupom) !== "Vale para todos os serviços";
  const set = <K extends keyof FormCupom>(k: K, v: FormCupom[K]) => setF((x) => ({ ...x, [k]: v }));
  const alterna = <T,>(lista: T[], v: T) => (lista.includes(v) ? lista.filter((x) => x !== v) : [...lista, v]);

  const valorNum = f.tipo === "PERCENTUAL" ? Number(f.valor.replace(/\D/g, "")) || 0 : centavos(f.valor) ?? 0;
  const dados: CupomDados = {
    codigo: f.codigo.trim().toUpperCase(), descricao: f.descricao?.trim() || null, tipo: f.tipo, valor: valorNum,
    validoDe: f.validoDe || null, validoAte: f.validoAte || null,
    limiteUsos: Number(f.limiteUsos) || null, limitePorCliente: Number(f.limitePorCliente) || null,
    minimoCentavos: f.minimo ? centavos(f.minimo) : null, categorias: f.categorias, diasSemana: f.diasSemana,
    soPrimeiraVisita: f.soPrimeiraVisita, cor: f.cor, ativo: f.ativo,
  };

  async function salvar(e: FormEvent) {
    e.preventDefault();
    setSalvando(true);
    setErro(null);
    try {
      await api<Cupom>(cupom ? `/v1/salao/cupons/${cupom.id}` : "/v1/salao/cupons", { method: cupom ? "PUT" : "POST", body: dados });
      onSalvo(cupom ? `Cupom ${dados.codigo} atualizado.` : `Cupom ${dados.codigo} criado. Toque em "Divulgar" para mandar aos clientes.`);
    } catch (err) { setErro((err as Error).message); } finally { setSalvando(false); }
  }

  async function apagar() {
    if (!cupom || !confirm(`Apagar o cupom ${cupom.codigo}?`)) return;
    try { await api(`/v1/salao/cupons/${cupom.id}`, { method: "DELETE" }); onSalvo(`Cupom ${cupom.codigo} apagado.`); }
    catch (err) { setErro((err as Error).message); }
  }

  return (
    <Modal titulo={cupom ? "Editar cupom" : "Novo cupom"} onFechar={onFechar}>
      <form onSubmit={salvar} className="form-painel cupom-form">
        <Ticket c={dados} />

        <div className="grade2">
          <div>
            <label htmlFor="cp-codigo">Código</label>
            <div className="cupom-linha">
              <input id="cp-codigo" required maxLength={20} pattern="[A-Za-z0-9\-]{3,20}" title="De 3 a 20 letras, números ou hífen"
                     autoCapitalize="characters" value={f.codigo} onChange={(e) => set("codigo", e.target.value.toUpperCase().replace(/[^A-Z0-9-]/g, ""))} />
              <button type="button" className="btn sec" onClick={() => set("codigo", codigoAleatorio(f.descricao?.split(" ")[0] ?? ""))}>Gerar</button>
            </div>
          </div>
          <div>
            <label htmlFor="cp-valor">Desconto</label>
            <div className="cupom-linha">
              <div className="seg-mini" role="radiogroup" aria-label="Tipo de desconto">
                {(["PERCENTUAL", "VALOR"] as TipoDesconto[]).map((t) => (
                  <button type="button" key={t} role="radio" aria-checked={f.tipo === t} className={f.tipo === t ? "on" : ""}
                          onClick={() => setF((x) => ({ ...x, tipo: t, valor: t === "PERCENTUAL" ? "10" : "20,00" }))}>{t === "PERCENTUAL" ? "%" : "R$"}</button>
                ))}
              </div>
              <input id="cp-valor" required inputMode={f.tipo === "PERCENTUAL" ? "numeric" : "decimal"} value={f.valor}
                     onChange={(e) => set("valor", e.target.value)} />
            </div>
          </div>
        </div>

        <label htmlFor="cp-desc">Descrição (o cliente vê)</label>
        <input id="cp-desc" maxLength={120} placeholder="Ex.: 15% na primeira visita" value={f.descricao ?? ""} onChange={(e) => set("descricao", e.target.value)} />

        <span className="rotulo">Cor do cupom</span>
        <div className="cores" role="radiogroup" aria-label="Cor do cupom">
          {CORES.map((c) => (
            <button type="button" key={c.chave} role="radio" aria-checked={f.cor === c.chave} aria-label={c.nome} title={c.nome}
                    data-cor={c.chave} className={f.cor === c.chave ? "on" : ""} onClick={() => set("cor", c.chave as CorCupom)} />
          ))}
        </div>

        <details className="regras" open={temRegras}>
          <summary>Regras <span className="mut">(opcional)</span></summary>
          <div className="grade2">
            <div><label htmlFor="cp-de">Vale a partir de</label><input id="cp-de" type="date" value={f.validoDe ?? ""} onChange={(e) => set("validoDe", e.target.value || null)} /></div>
            <div><label htmlFor="cp-ate">Vale até</label><input id="cp-ate" type="date" value={f.validoAte ?? ""} onChange={(e) => set("validoAte", e.target.value || null)} /></div>
            <div><label htmlFor="cp-lim">Limite de usos no total</label><input id="cp-lim" inputMode="numeric" placeholder="Sem limite" value={f.limiteUsos} onChange={(e) => set("limiteUsos", e.target.value.replace(/\D/g, ""))} /></div>
            <div><label htmlFor="cp-limc">Usos por cliente</label><input id="cp-limc" inputMode="numeric" placeholder="Sem limite" value={f.limitePorCliente} onChange={(e) => set("limitePorCliente", e.target.value.replace(/\D/g, ""))} /></div>
          </div>
          <label htmlFor="cp-min">Serviço a partir de (R$)</label>
          <input id="cp-min" inputMode="decimal" placeholder="Qualquer valor" value={f.minimo} onChange={(e) => set("minimo", e.target.value)} />
          <span className="rotulo">Só nestes dias</span>
          <div className="chips mini">
            {[1, 2, 3, 4, 5, 6, 7].map((d) => (
              <button type="button" key={d} className={f.diasSemana.includes(d) ? "on" : ""} aria-pressed={f.diasSemana.includes(d)}
                      onClick={() => setF((x) => ({ ...x, diasSemana: alterna(x.diasSemana, d).sort() }))}>{DIAS_CURTOS[d]}</button>
            ))}
          </div>
          <span className="rotulo">Só nestes tipos de serviço</span>
          <div className="chips mini">
            {(Object.keys(nomeCategoria) as Categoria[]).map((k) => (
              <button type="button" key={k} className={f.categorias.includes(k) ? "on" : ""} aria-pressed={f.categorias.includes(k)}
                      onClick={() => setF((x) => ({ ...x, categorias: alterna(x.categorias, k) }))}>{nomeCategoria[k]}</button>
            ))}
          </div>
          <label className="check"><input type="checkbox" checked={f.soPrimeiraVisita} onChange={(e) => set("soPrimeiraVisita", e.target.checked)} /> Só para quem vem pela primeira vez</label>
        </details>

        {cupom && <label className="check"><input type="checkbox" checked={f.ativo} onChange={(e) => set("ativo", e.target.checked)} /> Cupom ativo</label>}
        {erro && <p className="erro" role="alert">{erro}</p>}
        <div className="botoes">
          <button className="btn" disabled={salvando}>{salvando ? "Salvando…" : cupom ? "Salvar" : "Criar cupom"}</button>
          {cupom && cupom.usos === 0 && <button type="button" className="link perigo" onClick={apagar}>Apagar cupom</button>}
        </div>
      </form>
    </Modal>
  );
}

// =================================================================== fidelidade

function ProgramaFidelidade() {
  const { me } = useAuth();
  const [prog, setProg] = useState<Fidelidade | null>(null);
  const [f, setF] = useState<(FidelidadeDados & { valorTxt: string; minimoTxt: string }) | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);
  const [salvando, setSalvando] = useState(false);

  const aplicar = (p: Fidelidade) => {
    setProg(p);
    setF({ ...p, valorTxt: p.tipo === "PERCENTUAL" ? String(p.valor) : (p.valor / 100).toFixed(2).replace(".", ","),
      minimoTxt: p.minimoCentavos ? (p.minimoCentavos / 100).toFixed(2).replace(".", ",") : "" });
  };
  useEffect(() => { api<Fidelidade>("/v1/salao/fidelidade").then(aplicar).catch((e) => setErro(e.message)); }, []);
  if (!f || !prog) return erro ? <p className="erro">{erro}</p> : <p className="mut">Carregando…</p>;

  const valor = f.tipo === "PERCENTUAL" ? Number(f.valorTxt.replace(/\D/g, "")) || 0 : centavos(f.valorTxt) ?? 0;
  const set = <K extends keyof typeof f>(k: K, v: (typeof f)[K]) => setF((x) => (x ? { ...x, [k]: v } : x));

  async function salvar(e: FormEvent) {
    e.preventDefault();
    setSalvando(true);
    setErro(null);
    try {
      const p = await api<Fidelidade>("/v1/salao/fidelidade", {
        method: "PUT",
        body: { ativo: f!.ativo, nome: f!.nome, visitas: f!.visitas, tipo: f!.tipo, valor, validadeDias: f!.validadeDias,
          minimoCentavos: f!.minimoTxt ? centavos(f!.minimoTxt) : 0, contaDesde: f!.contaDesde },
      });
      aplicar(p);
      setAviso(p.ativo ? "Programa salvo e ligado. Os clientes já veem o cartão no link de agendamento." : "Programa salvo (desligado).");
    } catch (err) { setErro((err as Error).message); } finally { setSalvando(false); }
  }

  const exemplo = { ativo: true, nome: f.nome || "Cartão fidelidade", visitas: f.visitas, carimbos: Math.min(3, f.visitas - 1), tipo: f.tipo, valor, premios: [] };

  return (
    <div className="home-grade fiel-grade">
      <form className="cartao fiel-form" onSubmit={salvar}>
        <label className="interruptor">
          <input type="checkbox" checked={f.ativo} onChange={(e) => set("ativo", e.target.checked)} />
          <span className="int-trilho" aria-hidden="true" />
          <span><b>{f.ativo ? "Programa ligado" : "Programa desligado"}</b><small className="mut">A cada atendimento concluído, o cliente ganha um carimbo.</small></span>
        </label>

        <CartaoFiel cartao={exemplo} />

        <label htmlFor="fd-nome">Nome do programa</label>
        <input id="fd-nome" required maxLength={60} value={f.nome} onChange={(e) => set("nome", e.target.value)} />

        <div className="grade2">
          <div>
            <span className="rotulo" id="fd-vis-r">Visitas para ganhar</span>
            <div className="stepper" role="group" aria-labelledby="fd-vis-r">
              <button type="button" aria-label="Menos" onClick={() => set("visitas", Math.max(2, f.visitas - 1))}>−</button>
              <b>{f.visitas}</b>
              <button type="button" aria-label="Mais" onClick={() => set("visitas", Math.min(50, f.visitas + 1))}>+</button>
            </div>
          </div>
          <div>
            <label htmlFor="fd-valor">Prêmio</label>
            <div className="cupom-linha">
              <div className="seg-mini" role="radiogroup" aria-label="Tipo do prêmio">
                {(["PERCENTUAL", "VALOR"] as TipoDesconto[]).map((t) => (
                  <button type="button" key={t} role="radio" aria-checked={f.tipo === t} className={f.tipo === t ? "on" : ""}
                          onClick={() => setF((x) => (x ? { ...x, tipo: t, valorTxt: t === "PERCENTUAL" ? "50" : "30,00" } : x))}>{t === "PERCENTUAL" ? "%" : "R$"}</button>
                ))}
              </div>
              <input id="fd-valor" required inputMode="decimal" value={f.valorTxt} onChange={(e) => set("valorTxt", e.target.value)} />
            </div>
          </div>
          <div>
            <label htmlFor="fd-val">Prêmio vale por</label>
            <select id="fd-val" value={f.validadeDias} onChange={(e) => set("validadeDias", Number(e.target.value))}>
              {[15, 30, 60, 90, 180, 365].map((d) => <option key={d} value={d}>{d} dias</option>)}
            </select>
          </div>
          <div>
            <label htmlFor="fd-min">Visita conta a partir de (R$)</label>
            <input id="fd-min" inputMode="decimal" placeholder="Qualquer valor" value={f.minimoTxt} onChange={(e) => set("minimoTxt", e.target.value)} />
          </div>
        </div>
        <label htmlFor="fd-desde">Contar visitas desde</label>
        <input id="fd-desde" type="date" required value={f.contaDesde} onChange={(e) => set("contaDesde", e.target.value)} />
        <p className="mut pequeno">Ao salvar, quem já completou o cartão ganha o prêmio na hora, como um cupom pessoal de uso único.</p>

        {erro && <p className="erro" role="alert">{erro}</p>}
        {aviso && <p className="aviso ok" role="status">{aviso}</p>}
        <button className="btn" disabled={salvando}>{salvando ? "Salvando…" : "Salvar programa"}</button>
      </form>

      <div className="home-col">
        <div className="home-kpis duas">
          <div className="kpi"><span>Prêmios entregues</span><b>{prog.premiosEmitidos}</b></div>
          <div className="kpi"><span>Prêmios usados</span><b>{prog.premiosUsados}</b></div>
        </div>
        {prog.ativo && (
          <section className="cartao">
            <h2>Quase lá</h2>
            {prog.pertos.length === 0 ? <p className="mut">Ninguém com carimbos ainda.</p> : (
              <ul className="pertos">
                {prog.pertos.map((p) => {
                  const faltam = prog.visitas - p.carimbos;
                  const msg = `Oi, ${p.nome.split(" ")[0]}! Faltam só ${faltam} visita${faltam === 1 ? "" : "s"} para você ganhar ${desconto(prog.tipo, prog.valor)} no ${me!.salao!.nome}. Bora agendar? ${location.origin}/s/${me!.salao!.slug}`;
                  const wa = whatsapp(p.telefone);
                  return (
                    <li key={p.clienteId}>
                      <span className="perto-nome"><b>{p.nome}</b><small className="mut">faltam {faltam}</small></span>
                      <span className="perto-barra" aria-label={`${p.carimbos} de ${prog.visitas}`}><i style={{ width: `${(p.carimbos / prog.visitas) * 100}%` }} /></span>
                      {wa ? <a className="btn mini sec" href={`${wa}?text=${encodeURIComponent(msg)}`} target="_blank" rel="noreferrer">Chamar</a> : <span />}
                    </li>
                  );
                })}
              </ul>
            )}
          </section>
        )}
      </div>
    </div>
  );
}
