import { Link, Navigate, NavLink, Route, Routes } from "react-router-dom";
import { useAuth } from "../../auth/AuthProvider";
import Clientes from "./Clientes";
import Contas from "./Contas";
import Resumo from "./Resumo";
import Saloes from "./Saloes";

const ABAS = [["", "Resumo"], ["saloes", "Salões"], ["clientes", "Clientes"], ["contas", "Contas"]] as const;

/** Backoffice do sistema: só aparece para quem tem a permissão SYSTEM_ADMIN (a API confere de novo). */
export default function Admin() {
  const { me, modoDemo, sair } = useAuth();
  return (
    <div className="admin">
      <header className="admin-topo">
        <div className="admin-in">
          <span className="marca">elifee</span><span className="tag">Administração</span>
          <span className="admin-sair">
            <Link to="/">{me!.papel ? "Meu salão" : "Minha conta"}</Link>
            {!modoDemo && <button className="link" onClick={sair}>Sair</button>}
          </span>
        </div>
      </header>
      <main className="admin-in">
        <nav className="seg-abas" aria-label="Administração">
          {ABAS.map(([rota, nome]) => <NavLink key={rota} to={rota ? `/admin/${rota}` : "/admin"} end={rota === ""}>{nome}</NavLink>)}
        </nav>
        <Routes>
          <Route path="/admin" element={<Resumo />} />
          <Route path="/admin/saloes" element={<Saloes />} />
          <Route path="/admin/clientes" element={<Clientes />} />
          <Route path="/admin/contas" element={<Contas />} />
          <Route path="*" element={<Navigate to="/admin" replace />} />
        </Routes>
      </main>
    </div>
  );
}
