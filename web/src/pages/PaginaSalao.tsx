import { Avatar } from "../components/Foto";
import { useEffect, useState, type FormEvent } from "react";
import { Link, useParams, useSearchParams } from "react-router-dom";
import { api, ApiError } from "../api/client";
import type { AgendamentoPublico, CupomAplicado, DiaDisponivel, Disponibilidade, SalaoPublico } from "../api/types";
import CampoCupom from "../components/CampoCupom";
import CartaoFiel from "../components/CartaoFiel";
import { desconto } from "../components/promo";
import { useAuth } from "../auth/AuthProvider";
import { deIso, diaPorExtenso, horaDe } from "../components/datas";
import { duracao, iniciais, nomePublico, reais } from "../components/ui";

const fmtChip = new Intl.DateTimeFormat("pt-BR", { weekday: "short", day: "2-digit" });

/** Nome e WhatsApp de quem já agendou neste aparelho, para não digitar de novo. */
const MEUS_DADOS = "elife.cliente";
type MeusDados = { nome: string; telefone: string; aceitaMensagens: boolean };
function lerMeusDados(): MeusDados | null {
  try { return JSON.parse(localStorage.getItem(MEUS_DADOS) ?? "null"); } catch { return null; }
}

/** Desce até o passo (sem animação para quem pediu menos movimento). */
function rolarAte(id: string) {
  requestAnimationFrame(() => {
    const el = document.getElementById(id);
    if (!el) return;
    const calmo = matchMedia("(prefers-reduced-motion: reduce)").matches;
    el.scrollIntoView({ behavior: calmo ? "auto" : "smooth", block: "start" });
  });
}

/** Página pública do salão (/s/:slug): o cliente agenda sozinho em 4 passos. */
export default function PaginaSalao() {
  const { slug } = useParams();
  const [params] = useSearchParams();
  const [lembrado, setLembrado] = useState(() => lerMeusDados() !== null);
  const { me } = useAuth();
  const base = `/v1/publico/saloes/${slug}`;
  const [salao, setSalao] = useState<SalaoPublico | null>(null);
  const [erroSalao, setErroSalao] = useState<string | null>(null);
  const [profId, setProfId] = useState<string | null>(null);
  const [servicoId, setServicoId] = useState<string | null>(null);
  const [dias, setDias] = useState<DiaDisponivel[] | null>(null);
  const [dia, setDia] = useState<string | null>(null);
  const [horarios, setHorarios] = useState<string[] | null>(null);
  const [hora, setHora] = useState<string | null>(null);
  const [dados, setDados] = useState(() => ({ nome: "", telefone: "", aceitaMensagens: false, ...lerMeusDados(), observacoes: "" }));
  const [rolar, setRolar] = useState<string | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const [feito, setFeito] = useState<AgendamentoPublico | null>(null);
  const [cupom, setCupom] = useState<CupomAplicado | null>(null);
  const cupomLink = (params.get("cupom") ?? "").toUpperCase();

  useEffect(() => {
    api<SalaoPublico>(base).then((s) => {
      setSalao(s);
      // "Agendar de novo" chega com ?prof=&servico= e já deixa tudo escolhido.
      const p = s.profissionais.find((x) => x.id === params.get("prof")) ?? (s.profissionais.length === 1 ? s.profissionais[0] : undefined);
      if (p) {
        setProfId(p.id);
        const sv = p.servicos.find((x) => x.id === params.get("servico"));
        if (sv) { setServicoId(sv.id); setRolar("passo-quando"); }
      }
    }).catch((e) => setErroSalao(e.message));
  }, [base]);
  useEffect(() => { if (me && !dados.nome) setDados((d) => ({ ...d, nome: me.usuario.nome })); }, [me, dados.nome]);

  useEffect(() => {
    setDias(null); setDia(null); setHorarios(null); setHora(null);
    if (!servicoId) return;
    api<DiaDisponivel[]>(`${base}/dias?servicoId=${servicoId}`).then((l) => {
      setDias(l);
      const primeiro = l.find((d) => d.livres > 0);
      if (primeiro) setDia(primeiro.data);
    }).catch((e) => setErro(e.message));
  }, [base, servicoId]);

  const carregarHorarios = () => {
    if (!servicoId || !dia) return;
    setHorarios(null);
    api<Disponibilidade>(`${base}/horarios?servicoId=${servicoId}&data=${dia}`).then((d) => setHorarios(d.horarios)).catch((e) => setErro(e.message));
  };
  useEffect(() => { setHora(null); carregarHorarios(); }, [base, servicoId, dia]); // eslint-disable-line react-hooks/exhaustive-deps

  async function confirmar(e: FormEvent) {
    e.preventDefault();
    setEnviando(true);
    setErro(null);
    try {
      const novo = await api<AgendamentoPublico>(`${base}/agendamentos`, {
        method: "POST",
        body: { servicoId, inicio: `${dia}T${hora}`, nome: dados.nome, telefone: dados.telefone, observacoes: dados.observacoes || null, aceitaMensagens: dados.aceitaMensagens, cupom: cupom?.codigo ?? null },
      });
      setFeito(novo);
      setCupom(null);
      localStorage.setItem(MEUS_DADOS, JSON.stringify({ nome: dados.nome.trim(), telefone: dados.telefone.trim(), aceitaMensagens: dados.aceitaMensagens }));
      setLembrado(true);
      window.scrollTo({ top: 0 });
    } catch (err) {
      setErro((err as Error).message);
      if (err instanceof ApiError && err.codigo === "horario_indisponivel") { setHora(null); carregarHorarios(); }
    } finally {
      setEnviando(false);
    }
  }

  useEffect(() => {
    if (!rolar || !document.getElementById(rolar)) return;
    // Espera os horários chegarem: antes disso a página é curta e não dá para descer até o passo.
    if (rolar === "passo-quando" && (dias === null || (dia && horarios === null))) return;
    rolarAte(rolar);
    setRolar(null);
  }, [rolar, dias, dia, horarios, profId, servicoId, hora]);

  if (erroSalao) return <div className="pagina estreita"><h1>Salão não encontrado</h1><p className="mut">{erroSalao}</p></div>;
  if (!salao) return <div className="splash">elifee</div>;

  const prof = salao.profissionais.find((p) => p.id === profId);
  const servico = prof?.servicos.find((s) => s.id === servicoId);
  const umSo = salao.profissionais.length === 1;
  const n = (k: number) => (umSo ? k - 1 : k);

  return (
    <div className="publico" data-fundo={salao.fundo}>
      {salao.fundoUrl && <div className="pub-fundo" style={{ backgroundImage: `url("${salao.fundoUrl}")` }} aria-hidden="true" />}
      <header className={`pub-topo${salao.capaUrl ? " com-capa" : ""}`}>
        {salao.capaUrl && <img className="pub-capa" src={salao.capaUrl} alt="" onError={(e) => e.currentTarget.remove()} />}
        <div className="pub-in">
          <span className="avatar grande">{iniciais(salao.nome)}</span>
          <div>
            <h1>{salao.nome}</h1>
            <p>{nomePublico[salao.publico]}{salao.endereco ? ` · ${salao.endereco}` : ""}{salao.cidade ? ` · ${salao.cidade}${salao.uf ? "/" + salao.uf : ""}` : ""}</p>
          </div>
        </div>
        {(salao.fidelidade || cupomLink) && (
          <div className="pub-in pub-promos">
            {cupomLink && !feito && <span className="pub-promo cupom">Cupom <b>{cupomLink}</b> será aplicado no final</span>}
            {salao.fidelidade && (
              <span className="pub-promo">{salao.fidelidade.nome}: a cada {salao.fidelidade.visitas} visitas, ganhe {desconto(salao.fidelidade.tipo, salao.fidelidade.valor)}</span>
            )}
          </div>
        )}
      </header>

      <main className="pub-in pub-corpo">
        {feito ? (
          <section className="cartao confirmado">
            <h2>Agendado!</h2>
            <p><b>{feito.servicoNome}</b> com {feito.profissionalNome}</p>
            <p className="grande">{diaPorExtenso(feito.inicio)}, às {horaDe(feito.inicio)}</p>
            <p className="mut">
              Valor: {reais(feito.precoCentavos)}
              {feito.descontoCentavos > 0 && <> (cupom {feito.cupomCodigo}: você economizou {reais(feito.descontoCentavos)})</>}. Pagamento no salão.
            </p>
            {feito.cartao ? <CartaoFiel cartao={feito.cartao} />
              : salao.fidelidade && <p className="mut">Esta visita conta no {salao.fidelidade.nome}. Para saber quantas faltam ou usar um prêmio, fale com o salão.</p>}
            <div className="aviso">
              Guarde o link do seu agendamento para ver ou cancelar:
              <div className="link-convite"><Link to={`/a/${feito.token}`}>{location.origin}/a/{feito.token}</Link></div>
            </div>
            <button className="btn sec" onClick={() => { setFeito(null); setServicoId(null); }}>Agendar outro serviço</button>
          </section>
        ) : (
          <>
            {!umSo && <section className="passo" id="passo-quem">
              <h2><span className="num">1</span> Com quem?</h2>
              <div className="cartoes">
                {salao.profissionais.map((p) => (
                  <button key={p.id} id={`prof-${p.id}`} className={`escolha${p.id === profId ? " on" : ""}`}
                          onClick={() => { setProfId(p.id); setServicoId(null); setRolar("passo-servico"); }}>
                    <Avatar nome={p.nome} foto={p.fotoUrl} />
                    <span>
                      <b>{p.nome}</b>
                      {p.bio && <small className="bio">{p.bio}</small>}
                      <small>{p.servicos.length} serviço{p.servicos.length === 1 ? "" : "s"}</small>
                    </span>
                  </button>
                ))}
              </div>
            </section>}

            {prof && (
              <section className="passo" id="passo-servico">
                {umSo && <p className="com-quem"><Avatar nome={prof.nome} foto={prof.fotoUrl} /><span><b>{prof.nome}</b>{prof.bio && <small>{prof.bio}</small>}</span></p>}
                <h2><span className="num">{n(2)}</span> Qual serviço?</h2>
                <div className="lista-servicos">
                  {prof.servicos.map((s) => (
                    <button key={s.id} id={`sv-${s.id}`} className={`escolha linha${s.id === servicoId ? " on" : ""}`} onClick={() => { setServicoId(s.id); setRolar("passo-quando"); }}>
                      <span><b>{s.nome}</b><small>{duracao(s.duracaoMin)}</small></span>
                      <b className="preco">{reais(s.precoCentavos)}</b>
                    </button>
                  ))}
                </div>
              </section>
            )}

            {servico && (
              <section className="passo" id="passo-quando">
                <h2><span className="num">{n(3)}</span> Quando?</h2>
                {dias === null ? <p className="mut">Procurando horários…</p> : (
                  <>
                    <div className="scroll dias">
                      {dias.map((d) => (
                        <button key={d.data} id={`dia-${d.data}`} disabled={d.livres === 0}
                                className={`dia-chip${d.data === dia ? " on" : ""}`} onClick={() => setDia(d.data)}>
                          <b>{fmtChip.format(deIso(d.data)).replace(".", "")}</b>
                          <small>{d.livres === 0 ? "sem horário" : `${d.livres} horário${d.livres === 1 ? "" : "s"}`}</small>
                        </button>
                      ))}
                    </div>
                    {dias.every((d) => d.livres === 0) && <p className="aviso">Sem horários livres nos próximos dias. Fale com o salão{salao.telefone ? ` pelo ${salao.telefone}` : ""}.</p>}
                    {dia && (
                      <>
                        <p className="mut">{diaPorExtenso(dia)}</p>
                        {horarios === null ? <p className="mut">Carregando…</p> : (
                          <div className="slots grandes">
                            {horarios.map((h) => (
                              <button key={h} id={`h-${h}`} className={h === hora ? "on" : ""} onClick={() => { setHora(h); setRolar("passo-dados"); }}>{h}</button>
                            ))}
                          </div>
                        )}
                      </>
                    )}
                  </>
                )}
              </section>
            )}

            {servico && dia && hora && (
              <section className="passo" id="passo-dados">
                <h2><span className="num">{n(4)}</span> Seus dados</h2>
                <form className="cartao" id="form-agendar" onSubmit={confirmar}>
                  {lembrado && dados.nome && (
                    <p className="lembrado">
                      Agendando como <b>{dados.nome}</b>.{" "}
                      <button type="button" className="link" onClick={() => { localStorage.removeItem(MEUS_DADOS); setLembrado(false); setDados({ nome: "", telefone: "", observacoes: dados.observacoes, aceitaMensagens: false }); }}>Não é você?</button>
                    </p>
                  )}
                  <p className="resumo">
                    <b>{servico.nome}</b> com {prof!.nome} · {diaPorExtenso(dia)}, às {hora} · {cupom ? <><s>{reais(servico.precoCentavos)}</s> <b>{reais(cupom.precoFinalCentavos)}</b></> : reais(servico.precoCentavos)}
                  </p>
                  <div className="grade2">
                    <div>
                      <label htmlFor="p-nome">Seu nome</label>
                      <input id="p-nome" required maxLength={120} autoComplete="name" value={dados.nome} onChange={(e) => setDados({ ...dados, nome: e.target.value })} />
                    </div>
                    <div>
                      <label htmlFor="p-tel">WhatsApp</label>
                      <input id="p-tel" required inputMode="tel" autoComplete="tel" placeholder="(11) 90000-0000" value={dados.telefone}
                             onChange={(e) => setDados({ ...dados, telefone: e.target.value })} />
                    </div>
                  </div>
                  <CampoCupom aplicado={cupom} onAplicado={setCupom} inicial={cupomLink}
                              chave={`${servicoId}|${dia}|${hora}|${dados.telefone.replace(/\D/g, "").length >= 10 ? dados.telefone.replace(/\D/g, "") : ""}`}
                              validar={(codigo) => api<CupomAplicado>(`${base}/cupom`, {
                                method: "POST", body: { codigo, servicoId, inicio: `${dia}T${hora}`, telefone: dados.telefone || null },
                              })} />
                  <label htmlFor="p-obs">Alguma observação? (opcional)</label>
                  <input id="p-obs" maxLength={500} value={dados.observacoes} onChange={(e) => setDados({ ...dados, observacoes: e.target.value })} />
                  <label className="check">
                    <input id="p-aceita" type="checkbox" checked={dados.aceitaMensagens} onChange={(e) => setDados({ ...dados, aceitaMensagens: e.target.checked })} />
                    Quero receber lembretes e novidades do salão pelo WhatsApp
                  </label>
                  {erro && <p className="erro" role="alert">{erro}</p>}
                  <button className="btn so-largo-flex" disabled={enviando}>{enviando ? "Confirmando…" : "Confirmar agendamento"}</button>
                  <p className="mut pequeno">Cancelamento pelo link até {salao.antecedenciaMinHoras}h antes do horário.</p>
                </form>
              </section>
            )}
          </>
        )}
      </main>
      {!feito && servico && (
        <div className="pub-barra" role="region" aria-label="Resumo do agendamento">
          <span>
            <b>{servico.nome} · {reais(cupom ? cupom.precoFinalCentavos : servico.precoCentavos)}{cupom && <em className="pub-barra-cupom"> −{reais(cupom.descontoCentavos)}</em>}</b>
            <small>{dia && hora ? `${fmtChip.format(deIso(dia)).replace(".", "")} às ${hora}` : "Escolha o dia e o horário"}{umSo ? "" : ` · ${prof!.nome.split(" ")[0]}`}</small>
          </span>
          {dia && hora
            ? <button className="btn" type="submit" form="form-agendar" disabled={enviando}>{enviando ? "Confirmando…" : "Confirmar"}</button>
            : null}
        </div>
      )}
      <footer className="pub-rodape">Agenda online por elifee</footer>
    </div>
  );
}
