import { useEffect, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import type { AgendamentoPublico, Me, Publico } from "../api/types";
import { diaPorExtenso, horaDe } from "../components/datas";
import { useAuth } from "../auth/AuthProvider";
import { nomeStatus } from "../components/DetalheAgendamento";
import { EnviarFoto } from "../components/Foto";
import { nomePublico } from "../components/ui";

/** Usuário sem salão: cliente (área chega na Fase 4) ou dono criando o salão (onboarding). */
export default function BemVindo() {
  const { me, recarregar, modoDemo, sair } = useAuth();
  const [meus, setMeus] = useState<AgendamentoPublico[] | null>(null);
  useEffect(() => { api<AgendamentoPublico[]>("/v1/meus-agendamentos").then((l) => {
    // Próximos primeiro (mais perto no topo), depois o histórico do mais recente para o mais antigo.
    const agora = new Date().toISOString().slice(0, 16);
    const fut = l.filter((a) => a.inicio >= agora).sort((a, b) => a.inicio.localeCompare(b.inicio));
    const pas = l.filter((a) => a.inicio < agora).sort((a, b) => b.inicio.localeCompare(a.inicio));
    setMeus([...fut, ...pas]);
  }).catch(() => setMeus([])); }, []);
  const [form, setForm] = useState({ nome: "", publico: "UNISSEX" as Publico, telefone: "", cidade: "", uf: "", masterAtende: true });
  const [erro, setErro] = useState<string | null>(null);
  const [abrirSalao, setAbrirSalao] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const set = (k: keyof typeof form, v: string | boolean) => setForm((f) => ({ ...f, [k]: v }));

  async function criar(e: FormEvent) {
    e.preventDefault();
    setEnviando(true);
    setErro(null);
    try {
      await api<Me>("/v1/saloes", {
        method: "POST",
        body: { ...form, uf: form.uf.toUpperCase() || null, telefone: form.telefone || null, cidade: form.cidade || null },
      });
      await recarregar();
    } catch (e) {
      setErro((e as Error).message);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <div className="pagina estreita">
      {!modoDemo && <button className="link sair-topo" onClick={sair}>Sair</button>}
      <h1>Olá, {me!.usuario.nome.split(" ")[0]}</h1>
      <p className="mut">{meus && meus.length > 0 ? "Seus horários marcados ficam aqui." : "Agende num salão ou cadastre o seu."}</p>

      <section className="cartao">
        <h2>Sua foto</h2>
        <EnviarFoto nome={me!.usuario.nome} foto={me!.contaFotoUrl} caminho="/v1/me/foto" onMudou={() => { void recarregar(); }} />
        <p className="mut pequeno">Opcional. Os salões onde você agenda com esta conta veem a sua foto.</p>
      </section>

      {me!.sistemaAdmin && <Link className="btn" to="/admin">Abrir a administração do sistema</Link>}

      <section className="cartao">
        <h2>Meus agendamentos</h2>
        {meus === null ? <p className="mut">Carregando…</p> : meus.length === 0 ? (
          <p className="mut">Você ainda não tem agendamentos.</p>
        ) : (
          <ul className="lista">
            {meus.map((a) => (
              <li key={a.token}>
                <b className="hora">{horaDe(a.inicio)}</b>
                <div>
                  <b>{a.servicoNome} · {a.salaoNome}</b>
                  <span className="mut">{diaPorExtenso(a.inicio)} · com {a.profissionalNome}</span>
                </div>
                <span className={`tag st-${a.status.toLowerCase()}`}>{nomeStatus[a.status]}</span>
                <Link to={`/a/${a.token}`}>Ver</Link>
              </li>
            ))}
          </ul>
        )}
        {modoDemo && <p><Link className="btn sec" to="/s/studio-demo">Agendar no Studio Demo elifee</Link></p>}
        <p className="mut pequeno">Recebeu um convite para trabalhar num salão? Abra o link do convite.</p>
      </section>

      {meus && meus.length > 0 && !abrirSalao ? (
        <p className="mut">É dono de salão ou barbearia? <button className="link" onClick={() => setAbrirSalao(true)}>Cadastrar meu salão</button></p>
      ) : (
      <form className="cartao" onSubmit={criar}>
        <h2>Cadastrar meu salão</h2>
        <p className="mut">Você será o master: configura o salão, a equipe (até 2 profissionais) e também pode atender.</p>
        <label htmlFor="s-nome">Nome do salão</label>
        <input id="s-nome" required maxLength={120} value={form.nome} onChange={(e) => set("nome", e.target.value)} />

        <fieldset>
          <legend>Público</legend>
          <div className="segmentos">
            {(Object.keys(nomePublico) as Publico[]).map((p) => (
              <label key={p} className={form.publico === p ? "on" : ""}>
                <input type="radio" name="publico" id={`s-pub-${p}`} checked={form.publico === p} onChange={() => set("publico", p)} />
                {nomePublico[p]}
              </label>
            ))}
          </div>
        </fieldset>

        <div className="grade3">
          <div>
            <label htmlFor="s-tel">Telefone</label>
            <input id="s-tel" value={form.telefone} onChange={(e) => set("telefone", e.target.value)} placeholder="(11) 4000-0000" />
          </div>
          <div>
            <label htmlFor="s-cid">Cidade</label>
            <input id="s-cid" value={form.cidade} onChange={(e) => set("cidade", e.target.value)} />
          </div>
          <div>
            <label htmlFor="s-uf">UF</label>
            <input id="s-uf" maxLength={2} value={form.uf} onChange={(e) => set("uf", e.target.value)} />
          </div>
        </div>

        <label className="check">
          <input type="checkbox" id="s-atende" checked={form.masterAtende} onChange={(e) => set("masterAtende", e.target.checked)} />
          Também atendo clientes (terei agenda própria)
        </label>

        {erro && <p className="erro">{erro}</p>}
        <button className="btn" disabled={enviando}>{enviando ? "Criando…" : "Criar salão"}</button>
      </form>
      )}
    </div>
  );
}
