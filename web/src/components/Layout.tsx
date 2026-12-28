import { useEffect, useState } from "react";
import { Link, NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthProvider";
import { Avatar } from "./Foto";
import Icone from "./Icone";
import { BoasVindas, Guia, guiaJaVisto } from "./Guia";
import { nomePapel } from "./ui";

type Item = { to: string; nome: string; icone: string; tour?: string };

/**
 * Navegação em dois grupos: o que se usa todo dia e o que se configura de vez em quando.
 * No celular os três do dia a dia ficam na barra de baixo (ao alcance do polegar), com o "+" no meio,
 * e o resto vai para "Mais".
 */
function itens(master: boolean) {
  const diaADia: Item[] = [
    { to: "/", nome: "Início", icone: "inicio", tour: "nav-inicio" },
    { to: "/agenda", nome: "Agenda", icone: "agenda", tour: "nav-agenda" },
    { to: "/clientes", nome: "Clientes", icone: "clientes", tour: "nav-clientes" },
  ];
  const configurar: Item[] = [
    { to: "/servicos", nome: master ? "Serviços" : "Meus serviços", icone: "servicos", tour: "nav-servicos" },
    { to: "/horarios", nome: master ? "Horários" : "Meus horários", icone: "horarios", tour: "nav-horarios" },
    { to: "/equipe", nome: master ? "Equipe" : "Equipe e perfil", icone: "equipe", tour: "nav-equipe" },
    ...(master ? [{ to: "/promocoes", nome: "Promoções", icone: "promo", tour: "nav-promocoes" },
                  { to: "/salao", nome: "Salão", icone: "salao", tour: "nav-salao" }] : []),
  ];
  return { diaADia, configurar };
}

export default function Layout() {
  const { me, modoDemo, sair } = useAuth();
  const master = me!.papel === "MASTER";
  const { diaADia, configurar } = itens(master);
  const [maisAberto, setMaisAberto] = useState(false);
  const [guia, setGuia] = useState(false);
  const [boasVindas, setBoasVindas] = useState(() => !guiaJaVisto(me!.usuario.sub));
  const loc = useLocation();
  const nav = useNavigate();
  useEffect(() => setMaisAberto(false), [loc.pathname, loc.search]);
  const emConfig = configurar.some((i) => loc.pathname.startsWith(i.to));
  const abrirGuia = () => { setMaisAberto(false); setBoasVindas(false); setGuia(true); };
  const novo = () => nav(`/agenda?${new URLSearchParams({ ...Object.fromEntries(new URLSearchParams(loc.pathname === "/agenda" ? loc.search : "")), novo: "1" })}`);

  return (
    <div className="shell">
      <aside className="side">
        <Link to="/" className="marca">elifee</Link>
        <div className="salao-nome">{me?.salao?.nome}</div>
        <nav aria-label="Principal">
          <span className="grupo">Dia a dia</span>
          {diaADia.map((i) => (
            <NavLink key={i.to} to={i.to} end={i.to === "/"} data-tour={i.tour}><Icone nome={i.icone} />{i.nome}</NavLink>
          ))}
          <span className="grupo">Configurar</span>
          {configurar.map((i) => (
            <NavLink key={i.to} to={i.to} data-tour={i.tour}><Icone nome={i.icone} />{i.nome}</NavLink>
          ))}
          <button className="nav-guia" onClick={abrirGuia}><Icone nome="guia" />Guia rápido</button>
          {me!.sistemaAdmin && <NavLink to="/admin"><Icone nome="admin" />Administração</NavLink>}
          {!modoDemo && <button className="nav-guia nav-sair" onClick={sair}><Icone nome="sair" />Sair</button>}
        </nav>
        <Link to="/equipe?perfil=eu" className="eu" title="Seu perfil">
          <Avatar nome={me!.usuario.nome} foto={me!.fotoUrl} />
          <span>
            <b>{me!.usuario.nome}</b>
            <small>{nomePapel(me!.papel)}</small>
          </span>
        </Link>
      </aside>

      <main className="conteudo">
        <Outlet />
      </main>

      {/* Celular: barra de baixo */}
      <nav className="barra-baixo" aria-label="Principal">
        {diaADia.slice(0, 2).map((i) => (
          <NavLink key={i.to} to={i.to} end={i.to === "/"} data-tour={`${i.tour}-cel`}><Icone nome={i.icone} /><span>{i.nome}</span></NavLink>
        ))}
        <button className="bb-novo" onClick={novo} data-tour="nav-novo-cel" aria-label="Novo agendamento">
          <span className="bb-mais"><Icone nome="mais_" tamanho={26} /></span><span>Agendar</span>
        </button>
        <NavLink to="/clientes" data-tour="nav-clientes-cel"><Icone nome="clientes" /><span>Clientes</span></NavLink>
        <button className={emConfig || maisAberto ? "active" : ""} onClick={() => setMaisAberto((v) => !v)} aria-expanded={maisAberto}
                data-tour="nav-mais-cel">
          <Icone nome="mais2" /><span>Mais</span>
        </button>
      </nav>

      {maisAberto && (
        <div className="folha-fundo" onClick={() => setMaisAberto(false)}>
          <div className="folha" role="dialog" aria-label="Mais opções" onClick={(e) => e.stopPropagation()}>
            <Link to="/equipe?perfil=eu" className="folha-eu">
              <Avatar nome={me!.usuario.nome} foto={me!.fotoUrl} />
              <span><b>{me!.usuario.nome}</b><small>{nomePapel(me!.papel)} · {me!.salao?.nome}</small></span>
              <Icone nome="seta" />
            </Link>
            <div className="folha-grade">
              {configurar.map((i) => (
                <NavLink key={i.to} to={i.to}><Icone nome={i.icone} tamanho={26} />{i.nome}</NavLink>
              ))}
              <button onClick={abrirGuia}><Icone nome="guia" tamanho={26} />Guia rápido</button>
              {me!.sistemaAdmin && <Link to="/admin"><Icone nome="admin" tamanho={26} />Administração</Link>}
              {!modoDemo && <button onClick={sair}><Icone nome="sair" tamanho={26} />Sair</button>}
            </div>
          </div>
        </div>
      )}

      {boasVindas && !guia && <BoasVindas nome={me!.usuario.nome.split(" ")[0]} sub={me!.usuario.sub} onComecar={abrirGuia} onFechar={() => setBoasVindas(false)} />}
      {guia && <Guia master={master} sub={me!.usuario.sub} onFim={() => setGuia(false)} />}
    </div>
  );
}
