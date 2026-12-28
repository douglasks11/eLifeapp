import { Navigate, Route, Routes, useLocation } from "react-router-dom";
import { useAuth } from "./auth/AuthProvider";
import DemoBanner from "./components/DemoBanner";
import Layout from "./components/Layout";
import Admin from "./pages/admin/Admin";
import Agenda from "./pages/Agenda";
import BemVindo from "./pages/BemVindo";
import Clientes from "./pages/Clientes";
import ClienteFicha from "./pages/ClienteFicha";
import Convite from "./pages/Convite";
import EntrarComo from "./pages/EntrarComo";
import Equipe from "./pages/Equipe";
import Inicio from "./pages/Inicio";
import Landing from "./pages/Landing";
import MeuAgendamento from "./pages/MeuAgendamento";
import PaginaSalao from "./pages/PaginaSalao";
import Horarios from "./pages/Horarios";
import Salao from "./pages/Salao";
import RetornoLogin from "./pages/RetornoLogin";
import Promocoes from "./pages/Promocoes";
import Servicos from "./pages/Servicos";

export default function App() {
  const { carregando } = useAuth();
  if (carregando) return <div className="splash">elifee</div>;
  return (
    <>
      <DemoBanner />
      <Routes>
        <Route path="/entrar" element={<EntrarComo />} />
        <Route path="/auth/retorno" element={<RetornoLogin />} />
        <Route path="/convite/:token" element={<Convite />} />
        <Route path="/s/:slug" element={<PaginaSalao />} />
        <Route path="/a/:token" element={<MeuAgendamento />} />
        <Route path="/*" element={<Protegido />} />
      </Routes>
    </>
  );
}

function Protegido() {
  const { me, aviso } = useAuth();
  const loc = useLocation();
  if (!me && aviso) return <div className="pagina estreita"><h1>Não deu para entrar</h1><p>{aviso} Se foi engano, fale com o suporte.</p></div>;
  if (!me) return loc.pathname === "/" ? <Landing /> : <Navigate to="/entrar" replace state={{ de: loc.pathname }} />;
  if (me.sistemaAdmin && loc.pathname.startsWith("/admin")) return <Admin />;
  if (!me.papel) return <BemVindo />;
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Inicio />} />
        <Route path="agenda" element={<Agenda />} />
        <Route path="servicos" element={<Servicos />} />
        <Route path="horarios" element={<Horarios />} />
        <Route path="equipe" element={<Equipe />} />
        <Route path="clientes" element={<Clientes />} />
        <Route path="clientes/:id" element={<ClienteFicha />} />
        <Route path="salao" element={<Salao />} />
        <Route path="promocoes" element={<Promocoes />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}
