import { useState } from "react";
import { api } from "../../api/client";
import type { AdminConta } from "../../api/types";
import { useAuth } from "../../auth/AuthProvider";
import Modal from "../../components/Modal";
import { nomePapel } from "../../components/ui";
import { data, plural, Rodape, useLista } from "./lista";

export default function Contas() {
  const { me } = useAuth();
  const [busca, setBusca] = useState("");
  const [excluidas, setExcluidas] = useState(false);
  const lista = useLista<AdminConta>("contas", { busca: excluidas ? "" : busca, excluidas: String(excluidas) });
  const [alvo, setAlvo] = useState<AdminConta | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState(false);

  async function fazer(acao: () => Promise<unknown>) {
    setOcupado(true);
    setErro(null);
    try {
      await acao();
      setAlvo(null);
      lista.recarregar();
    } catch (e) {
      setErro((e as Error).message);
    } finally {
      setOcupado(false);
    }
  }

  return (
    <>
      <h1 className="sr">Contas</h1>
      <div className="crm-filtros">
        <input className="busca" type="search" aria-label="Buscar conta" placeholder="Nome, e-mail ou salão" disabled={excluidas} value={busca} onChange={(e) => setBusca(e.target.value)} />
        <select aria-label="Situação" value={String(excluidas)} onChange={(e) => { setErro(null); setExcluidas(e.target.value === "true"); }}>
          <option value="false">Ativas</option>
          <option value="true">Excluídas</option>
        </select>
      </div>
      {erro && !alvo && <p className="erro" role="alert">{erro}</p>}
      {lista.itens && lista.itens.length > 0 && (
        <ul className="admin-lista">
          {lista.itens.map((c) => (
            <li key={c.id}>
              <div className="admin-linha">
                {c.excluidoEm ? (
                  <span><b>Conta excluída</b><small>em {data(c.excluidoEm)} · criada em {data(c.criadoEm)}</small></span>
                ) : (
                  <span>
                    <b>{c.nome ?? c.email ?? "Sem nome"}</b>
                    <small>{c.email ?? "Sem e-mail"} · {c.papel ? `${nomePapel(c.papel)} em ${c.salaoNome}` : c.cadastrosDeCliente ? `Cliente em ${plural(c.cadastrosDeCliente, "salão", "salões")}` : "Sem salão"} · último acesso {data(c.ultimoAcesso)}</small>
                  </span>
                )}
                {c.excluidoEm
                  ? <button className="link" disabled={ocupado} onClick={() => fazer(() => api(`/v1/admin/contas/${c.id}/liberar`, { method: "POST" }))}>Liberar acesso</button>
                  : c.sistemaAdmin ? <span className="tag">{c.email === me!.usuario.email ? "Você" : "SYSTEM_ADMIN"}</span>
                  : <button className="link perigo" onClick={() => { setErro(null); setAlvo(c); }}>Excluir</button>}
              </div>
            </li>
          ))}
        </ul>
      )}
      <Rodape lista={lista} />

      {alvo && (
        <Modal titulo="Excluir conta" onFechar={() => setAlvo(null)}>
          <p><b>{alvo.nome}</b>{alvo.email && ` (${alvo.email})`}</p>
          <ul className="admin-avisos">
            <li>A pessoa não entra mais no elifee com este login.</li>
            {alvo.papel === "PROFISSIONAL" && <li><b>Sai da equipe de {alvo.salaoNome}</b>, com os serviços e o histórico de atendimentos dela.</li>}
            {alvo.cadastrosDeCliente > 0 && <li>As fichas de cliente continuam com os salões, sem ligação com a conta.</li>}
            <li>O login no Casdoor não é apagado; isso é feito no painel dele.</li>
          </ul>
          {erro && <p className="erro" role="alert">{erro}</p>}
          <div className="botoes">
            <button className="btn perigo" disabled={ocupado} onClick={() => fazer(() => api(`/v1/admin/contas/${alvo.id}`, { method: "DELETE" }))}>Excluir conta</button>
            <button className="link" onClick={() => setAlvo(null)}>Cancelar</button>
          </div>
        </Modal>
      )}
    </>
  );
}
