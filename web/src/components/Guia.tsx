import { useCallback, useEffect, useLayoutEffect, useRef, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import Icone from "./Icone";

/** Um passo do guia: a tela, o que destacar (o primeiro seletor visível vale) e o texto. */
interface Passo { rota: string; alvo: string[]; titulo: string; texto: string }

const chave = (sub: string) => `elife.guia.${sub}`;
export const guiaJaVisto = (sub: string) => localStorage.getItem(chave(sub)) !== null;
const marcarVisto = (sub: string) => localStorage.setItem(chave(sub), new Date().toISOString());

function roteiro(master: boolean): Passo[] {
  const passos: (Passo | false)[] = [
    { rota: "/", alvo: ["[data-tour=inicio-resumo]"], titulo: "Seu dia num olhar",
      texto: master ? "Quantos atendimentos o salão tem hoje, quanto deve entrar e como está a semana." : "Quantos atendimentos você tem hoje, quanto deve entrar e como está a sua semana." },
    { rota: "/", alvo: ["[data-tour=inicio-abas]"], titulo: "O que fazer agora",
      texto: "Quem vem hoje, quem ainda não confirmou (o lembrete no WhatsApp sai em 1 toque) e quais clientes estão na hora de voltar." },
    { rota: "/", alvo: ["[data-tour=nav-novo-cel]", "[data-tour=agendar]"], titulo: "Agendar em segundos",
      texto: "Cliente ligou ou mandou mensagem? Este botão abre o agendamento de qualquer tela." },
    { rota: "/agenda", alvo: ["[data-tour=agenda-grade]"], titulo: "Agenda",
      texto: "Toque num horário vazio para agendar e no atendimento para confirmar, concluir ou remarcar. No computador, dá para arrastar." },
    { rota: "/clientes", alvo: ["[data-tour=clientes-abas]"], titulo: "Clientes",
      texto: "Histórico, gasto e anotações de cada cliente. Em \"Para chamar\" ficam as listas prontas: retorno, sumidos e aniversariantes." },
    { rota: "/servicos", alvo: [".pagina h1"], titulo: master ? "Serviços" : "Seus serviços",
      texto: "Cada profissional cadastra os próprios serviços com duração, preço e em quantos dias o cliente costuma voltar." },
    { rota: "/horarios", alvo: [".pagina h1"], titulo: master ? "Horários" : "Seus horários",
      texto: "Dias e horas de trabalho, folgas e férias. O link de agendamento só oferece horários livres dentro disso." },
    { rota: "/equipe", alvo: [".pagina h1"], titulo: master ? "Equipe" : "Equipe e seu perfil",
      texto: master ? "Convide até 2 profissionais. Cada um coloca foto e uma apresentação curta, que aparecem para o cliente." : "Coloque sua foto e uma apresentação curta: é o que o cliente vê na hora de escolher com quem agendar." },
    master && { rota: "/promocoes", alvo: ["[data-tour=promo-abas]"], titulo: "Promoções",
      texto: "Crie cupons de desconto do seu jeito (primeira visita, dias calmos, datas especiais) e ligue o cartão fidelidade: a cada N visitas o cliente ganha um prêmio sozinho." },
    master && { rota: "/salao", alvo: [".pagina h1"], titulo: "Salão",
      texto: "Nome e endereço. Em \"Aparência\", coloque uma capa e escolha o plano de fundo da página em que o cliente agenda." },
    { rota: "/", alvo: ["[data-tour=compartilhar]"], titulo: "Seu link de agendamento",
      texto: "Coloque na bio do Instagram e mande no WhatsApp. O cliente marca sozinho, 24 horas por dia." },
    { rota: "/", alvo: ["[data-tour=agenda-aberta]"], titulo: "Agenda aberta no status",
      texto: "Um toque abre o WhatsApp com a mensagem e o link prontos. Escolha \"Meu status\" ou uma conversa." },
    { rota: "/", alvo: ["[data-tour=nav-mais-cel]", ".nav-guia"], titulo: "Pronto!",
      texto: "Quando quiser rever, o guia fica aqui. Bom trabalho!" },
  ];
  return passos.filter(Boolean) as Passo[];
}

/** Altura do que fica preso no topo (faixa do modo demo), para não cobrir o destaque. */
function topoFixo() {
  const f = document.querySelector<HTMLElement>(".demo-banner");
  return f && getComputedStyle(f).position === "sticky" ? f.getBoundingClientRect().bottom : 0;
}

/** Elemento visível (no celular e no computador o mesmo item pode estar em lugares diferentes). */
function achar(seletores: string[]): HTMLElement | null {
  for (const s of seletores) {
    for (const el of document.querySelectorAll<HTMLElement>(s)) {
      const r = el.getBoundingClientRect();
      if (r.width > 0 && r.height > 0 && getComputedStyle(el).visibility !== "hidden") return el;
    }
  }
  return null;
}

export function Guia({ master, sub, onFim }: { master: boolean; sub: string; onFim(): void }) {
  const passos = roteiro(master);
  const [i, setI] = useState(0);
  const [caixa, setCaixa] = useState<DOMRect | null>(null);
  const [pronto, setPronto] = useState(false);
  const balao = useRef<HTMLDivElement>(null);
  const loc = useLocation();
  const nav = useNavigate();
  const p = passos[i];

  const fechar = useCallback(() => {
    marcarVisto(sub);
    onFim();
  }, [sub, onFim]);

  // Vai para a tela do passo e espera o elemento aparecer (a tela pode estar carregando dados).
  useEffect(() => {
    setPronto(false);
    if (loc.pathname !== p.rota) { nav(p.rota); return; }
    let vivo = true;
    const inicio = Date.now();
    const procurar = () => {
      if (!vivo) return;
      const el = achar(p.alvo);
      if (el || Date.now() - inicio > 2500) {
        // Elemento alto (a grade da agenda) fica com o começo à vista; os outros, no meio da tela.
        const alto = !!el && el.getBoundingClientRect().height > innerHeight * 0.55;
        el?.scrollIntoView({ block: alto ? "start" : "center", behavior: "instant" as ScrollBehavior });
        if (alto) scrollBy({ top: -(topoFixo() + 8), behavior: "instant" as ScrollBehavior });
        setCaixa(el ? el.getBoundingClientRect() : null);
        setPronto(true);
        return;
      }
      setTimeout(procurar, 80);
    };
    procurar();
    return () => { vivo = false; };
  }, [i, loc.pathname]); // eslint-disable-line react-hooks/exhaustive-deps

  // Acompanha rolagem e mudança de tamanho.
  useEffect(() => {
    if (!pronto) return;
    const medir = () => { const el = achar(p.alvo); setCaixa(el ? el.getBoundingClientRect() : null); };
    addEventListener("resize", medir);
    addEventListener("scroll", medir, true);
    return () => { removeEventListener("resize", medir); removeEventListener("scroll", medir, true); };
  }, [pronto, p]);

  useLayoutEffect(() => { if (pronto) balao.current?.focus(); }, [pronto, i]);

  useEffect(() => {
    const tecla = (e: KeyboardEvent) => {
      if (e.key === "Escape") fechar();
      if (e.key === "ArrowRight") setI((x) => Math.min(passos.length - 1, x + 1));
      if (e.key === "ArrowLeft") setI((x) => Math.max(0, x - 1));
    };
    addEventListener("keydown", tecla);
    return () => removeEventListener("keydown", tecla);
  }, [fechar, passos.length]);

  const ultimo = i === passos.length - 1;
  const folga = 6;
  // Balão abaixo do alvo se couber; senão acima. Sem alvo, no meio da tela.
  const vh = innerHeight;
  const estilo: React.CSSProperties = {};
  let lado = "";
  // Só a parte visível do alvo conta (pode ser maior que a tela).
  const vis = caixa && { top: Math.max(caixa.top, topoFixo() + 6), bottom: Math.min(caixa.bottom, vh - 4), left: caixa.left, width: caixa.width };
  if (vis) {
    const largura = Math.min(360, innerWidth - 24);
    const precisa = 250;
    estilo.width = largura;
    estilo.left = Math.max(12, Math.min(innerWidth - largura - 12, vis.left + vis.width / 2 - largura / 2));
    if (vh - vis.bottom >= precisa) { estilo.top = vis.bottom + folga + 16; lado = "abaixo"; }
    else if (vis.top >= precisa) { estilo.bottom = vh - vis.top + folga + 16; lado = "acima"; }
    else estilo.bottom = innerWidth <= 800 ? 88 : 24; // sem espaço: por cima do alvo, perto do polegar
    // Seta do balão aponta para o meio do alvo.
    const seta = Math.max(24, Math.min(largura - 24, vis.left + vis.width / 2 - (estilo.left as number)));
    (estilo as Record<string, unknown>)["--seta-x"] = `${seta}px`;
  }

  return (
    <div className={`guia${pronto ? " pronto" : ""}`}>
      {caixa ? (
        <div className="guia-foco" style={{ top: vis!.top - folga, left: caixa.left - folga, width: caixa.width + folga * 2, height: vis!.bottom - vis!.top + folga * 2 }} />
      ) : <div className="guia-escuro" />}
      <div key={i} ref={balao} className={`guia-balao${caixa ? "" : " meio"} ${lado}`} style={estilo} role="dialog" aria-modal="true"
           aria-labelledby="guia-titulo" aria-describedby="guia-texto" tabIndex={-1}>
        <div className="guia-cab">
          <small>{i + 1} de {passos.length}</small>
          <button className="link" onClick={fechar}>Pular guia</button>
        </div>
        <h2 id="guia-titulo">{p.titulo}</h2>
        <p id="guia-texto">{p.texto}</p>
        <div className="guia-pontos" aria-hidden="true">{passos.map((_, k) => <i key={k} className={k === i ? "on" : ""} />)}</div>
        <div className="guia-acoes">
          {i > 0 && <button className="btn sec mini" onClick={() => setI(i - 1)}>Voltar</button>}
          <button className="btn mini" id="guia-proximo" onClick={() => (ultimo ? fechar() : setI(i + 1))}>{ultimo ? "Concluir" : "Próximo"}</button>
        </div>
      </div>
    </div>
  );
}

/** Convite no primeiro acesso. "Agora não" também conta como visto (o guia segue no menu). */
export function BoasVindas({ nome, sub, onComecar, onFechar }: { nome: string; sub: string; onComecar(): void; onFechar(): void }) {
  return (
    <div className="modal-fundo centro">
      <section className="modal boas-vindas" role="dialog" aria-modal="true" aria-labelledby="bv-titulo">
        <div className="bv-icone"><Icone nome="guia" tamanho={34} /></div>
        <h2 id="bv-titulo">Olá, {nome}!</h2>
        <p>Quer conhecer o elifee em 1 minuto? O guia passa pelas telas principais e mostra onde fica cada coisa.</p>
        <div className="botoes">
          <button className="btn" id="bv-comecar" autoFocus onClick={onComecar}>Mostrar o guia</button>
          <button className="btn sec" onClick={() => { marcarVisto(sub); onFechar(); }}>Agora não</button>
        </div>
        <p className="mut pequeno">Ele fica sempre em {innerWidth < 800 ? "Mais › Guia rápido" : "Guia rápido, no menu"}.</p>
      </section>
    </div>
  );
}
