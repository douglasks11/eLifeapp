import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import type { Equipe, Me, Servico } from "../api/types";
import { compartilharLink, linkJaCompartilhado } from "./compartilhar";
import Icone from "./Icone";

interface Passo { chave: string; titulo: string; dica: string; feito: boolean; para?: string; acao?(): void }

/**
 * Lista do primeiro acesso: só mostra o que falta e some quando está tudo pronto (ou se a pessoa ocultar).
 * Cada item leva direto ao formulário certo.
 */
export default function PrimeirosPassos({ me, temJornada }: { me: Me; temJornada: boolean | null }) {
  const s = me.salao!;
  const master = me.papel === "MASTER";
  const ocultoChave = `elife.passos.${me.usuario.sub}`;
  const [oculto, setOculto] = useState(() => localStorage.getItem(ocultoChave) !== null);
  const [servicos, setServicos] = useState<number | null>(null);
  const [equipe, setEquipe] = useState<Equipe | null>(null);
  const [link, setLink] = useState(() => linkJaCompartilhado(s.id));

  useEffect(() => {
    if (oculto) return;
    api<Servico[]>(`/v1/salao/membros/${me.membroId}/servicos`).then((l) => setServicos(l.length)).catch(() => setServicos(0));
    if (master) api<Equipe>("/v1/salao/equipe").then(setEquipe).catch(() => undefined);
    const f = () => setLink(true);
    addEventListener("elife:link", f);
    return () => removeEventListener("elife:link", f);
  }, [oculto, me.membroId, master]);

  if (oculto || servicos === null || temJornada === null || (master && !equipe)) return null;
  const url = `${location.origin}/s/${s.slug}`;
  const passos: Passo[] = [
    ...(master ? [{ chave: "salao", titulo: "Dados do salão", dica: "Telefone e endereço aparecem para o cliente", feito: !!(s.telefone && s.endereco), para: "/salao" }] : []),
    { chave: "servicos", titulo: master ? "Cadastre seus serviços" : "Cadastre seus serviços", dica: "Duração e preço de cada um", feito: servicos > 0, para: "/servicos" },
    { chave: "horarios", titulo: "Defina seus horários", dica: "Dias e horas em que você atende", feito: temJornada, para: "/horarios" },
    { chave: "foto", titulo: "Coloque sua foto", dica: "O cliente escolhe com quem agendar vendo a foto", feito: !!me.fotoUrl, para: "/equipe?perfil=eu" },
    ...(master ? [{ chave: "equipe", titulo: "Convide sua equipe", dica: "Até 2 profissionais (opcional)", feito: !!equipe && (equipe.membros.length > 1 || equipe.convitesPendentes.length > 0), para: "/equipe" }] : []),
    ...(master ? [{ chave: "link", titulo: "Divulgue seu link", dica: "Na bio do Instagram e no WhatsApp", feito: link, acao: () => { compartilharLink(s.id, s.nome, url); } }] : []),
  ];
  const feitos = passos.filter((p) => p.feito).length;
  if (feitos === passos.length) return null;

  return (
    <section className="cartao passos-iniciais" aria-labelledby="pp-titulo">
      <div className="pp-cab">
        <div>
          <h2 id="pp-titulo">{master ? "Deixe seu salão pronto" : "Deixe sua agenda pronta"}</h2>
          <span className="mut">{feitos} de {passos.length} feitos</span>
        </div>
        <button className="link" onClick={() => { localStorage.setItem(ocultoChave, "1"); setOculto(true); }}>Ocultar</button>
      </div>
      <div className="trilho pp-trilho"><i style={{ width: `${(feitos / passos.length) * 100}%` }} /></div>
      <ul className="pp-lista">
        {passos.filter((p) => !p.feito).map((p) => {
          const corpo = <><span className="pp-bola" aria-hidden="true" /><span><b>{p.titulo}</b><small>{p.dica}</small></span><Icone nome="seta" tamanho={18} /></>;
          return <li key={p.chave}>{p.para ? <Link to={p.para}>{corpo}</Link> : <button onClick={p.acao}>{corpo}</button>}</li>;
        })}
      </ul>
    </section>
  );
}
