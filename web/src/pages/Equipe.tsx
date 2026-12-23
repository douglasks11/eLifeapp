import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useSearchParams } from "react-router-dom";
import { api } from "../api/client";
import type { Convite, Equipe as EquipeT, Membro } from "../api/types";
import { useAuth } from "../auth/AuthProvider";
import { iniciais, nomePapel } from "../components/ui";
import { Avatar, EnviarFoto } from "../components/Foto";
import Modal from "../components/Modal";

/** Foto e apresentação que o cliente vê na página de agendamento. */
function EditarPerfil({ membro, onFechar, onMudou }: { membro: Membro; onFechar(): void; onMudou(): void }) {
  const [foto, setFoto] = useState(membro.fotoUrl);
  const [bio, setBio] = useState(membro.bio ?? "");
  const [erro, setErro] = useState<string | null>(null);
  const [salvo, setSalvo] = useState(false);

  async function salvar(e: FormEvent) {
    e.preventDefault();
    setErro(null);
    try {
      await api(`/v1/salao/membros/${membro.id}/bio`, { method: "PUT", body: { bio } });
      setSalvo(true);
      onMudou();
    } catch (err) {
      setErro((err as Error).message);
    }
  }

  return (
    <Modal titulo={membro.euMesmo ? "Seu perfil" : `Perfil de ${membro.nome}`} onFechar={onFechar}>
      <form className="perfil-form" onSubmit={salvar}>
        <EnviarFoto alvo="MEMBRO" id={membro.id} nome={membro.nome} foto={foto} caminho={`/v1/salao/membros/${membro.id}/foto`}
                    onMudou={(url) => { setFoto(url); onMudou(); }} />
        <div>
          <label htmlFor="p-bio">Apresentação</label>
          <textarea id="p-bio" rows={3} maxLength={200} value={bio} placeholder="Ex.: Barbeiro há 8 anos, especialista em degradê e barba."
                    onChange={(e) => { setBio(e.target.value); setSalvo(false); }} />
          <small className="mut">{bio.length}/200 · aparece para o cliente na página de agendamento, junto com a foto.</small>
        </div>
        {erro && <p className="erro">{erro}</p>}
        <div className="acoes">
          <button className="btn">Salvar apresentação</button>
          {salvo && <span className="mut">Salvo</span>}
        </div>
      </form>
    </Modal>
  );
}

export default function Equipe() {
  const { me, modoDemo } = useAuth();
  const master = me!.papel === "MASTER";
  const [equipe, setEquipe] = useState<EquipeT | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [nome, setNome] = useState("");
  const [email, setEmail] = useState("");
  const [novo, setNovo] = useState<Convite | null>(null);
  const [removendo, setRemovendo] = useState<string | null>(null);
  const [copiado, setCopiado] = useState<string | null>(null);
  const [perfil, setPerfil] = useState<Membro | null>(null);
  const [params, setParams] = useSearchParams();
  // /equipe?perfil=eu (do avatar no menu) já abre o próprio perfil.
  useEffect(() => {
    if (params.get("perfil") !== "eu" || !equipe) return;
    const eu = equipe.membros.find((m) => m.euMesmo);
    if (eu) setPerfil(eu);
    setParams({}, { replace: true });
  }, [params, equipe, setParams]);
  const { recarregar } = useAuth();

  const carregar = useCallback(() => api<EquipeT>("/v1/salao/equipe").then(setEquipe).catch((e) => setErro(e.message)), []);
  useEffect(() => { carregar(); }, [carregar]);

  async function acao(fn: () => Promise<unknown>) {
    setErro(null);
    try {
      await fn();
      await carregar();
    } catch (e) {
      setErro((e as Error).message);
    }
  }

  async function convidar(e: FormEvent) {
    e.preventDefault();
    await acao(async () => {
      const c = await api<Convite>("/v1/salao/equipe/convites", { method: "POST", body: { nome, email } });
      setNovo(c);
      setNome("");
      setEmail("");
    });
  }

  async function copiar(link: string) {
    try {
      await navigator.clipboard.writeText(link);
      setCopiado(link);
      setTimeout(() => setCopiado(null), 2000);
    } catch {
      setCopiado(null);
    }
  }

  if (!equipe) return <div className="pagina"><h1>Equipe</h1>{erro ? <p className="erro">{erro}</p> : <p className="mut">Carregando…</p>}</div>;

  const profissionais = equipe.membros.filter((m) => m.papel === "PROFISSIONAL").length;
  const ocupadas = profissionais + equipe.convitesPendentes.length;

  return (
    <div className="pagina">
      <h1>Equipe</h1>
      <div className="vagas">
        <div className="vagas-barra">
          {Array.from({ length: equipe.limiteProfissionais }, (_, i) => (
            <i key={i} className={i < profissionais ? "cheia" : i < ocupadas ? "pendente" : ""} />
          ))}
        </div>
        <span>
          {profissionais} de {equipe.limiteProfissionais} vagas de profissional ocupadas
          {equipe.convitesPendentes.length > 0 && ` · ${equipe.convitesPendentes.length} convite pendente`}
        </span>
      </div>

      {erro && <p className="erro">{erro}</p>}
      {perfil && (
        <EditarPerfil membro={perfil} onFechar={() => setPerfil(null)}
                      onMudou={() => { carregar(); if (perfil.euMesmo) recarregar(); }} />
      )}

      <ul className="lista">
        {equipe.membros.map((m) => (
          <li key={m.id}>
            <Avatar nome={m.nome} foto={m.fotoUrl} />
            <div>
              <b>{m.nome}{m.euMesmo && " (você)"}</b>
              <span className="mut">{m.bio ?? m.email}</span>
              {(master || m.euMesmo) && (
                <button className="link" id={`perfil-${m.id}`} onClick={() => setPerfil(m)}>
                  {m.fotoUrl ? "Editar foto e apresentação" : "Colocar foto e apresentação"}
                </button>
              )}
            </div>
            <span className="tag">{nomePapel(m.papel)}</span>
            {master ? (
              <label className="check mini">
                <input type="checkbox" id={`atende-${m.id}`} checked={m.atende}
                       onChange={(e) => acao(() => api(`/v1/salao/equipe/membros/${m.id}/atende`, { method: "PATCH", body: { atende: e.target.checked } }))} />
                Atende
              </label>
            ) : (
              <span className="mut">{m.atende ? "Atende" : "Não atende"}</span>
            )}
            {master && m.papel === "PROFISSIONAL" && (
              removendo === m.id ? (
                <span className="confirma">
                  Remover?
                  <button className="link perigo" onClick={() => acao(() => api(`/v1/salao/equipe/membros/${m.id}`, { method: "DELETE" })).then(() => setRemovendo(null))}>Sim</button>
                  <button className="link" onClick={() => setRemovendo(null)}>Não</button>
                </span>
              ) : (
                <button className="link" onClick={() => setRemovendo(m.id)}>Remover</button>
              )
            )}
          </li>
        ))}
      </ul>

      {master && (
        <>
          {novo && (
            <div className="aviso destaque">
              <b>Convite criado para {novo.nome}.</b>
              {modoDemo && " No modo demo nenhum e-mail é enviado: copie o link, abra em outra aba e entre como Nova conta para aceitar."}
              <div className="link-convite">
                <code>{novo.link}</code>
                <button className="btn sec" onClick={() => copiar(novo.link)}>{copiado === novo.link ? "Copiado" : "Copiar link"}</button>
              </div>
            </div>
          )}

          {equipe.convitesPendentes.length > 0 && (
            <>
              <h2>Convites pendentes</h2>
              <ul className="lista">
                {equipe.convitesPendentes.map((c) => (
                  <li key={c.id}>
                    <span className="avatar claro">{iniciais(c.nome)}</span>
                    <div>
                      <b>{c.nome}</b>
                      <span className="mut">{c.email} · expira em {new Date(c.expiraEm).toLocaleDateString("pt-BR")}</span>
                    </div>
                    <button className="link" onClick={() => copiar(c.link)}>{copiado === c.link ? "Copiado" : "Copiar link"}</button>
                    <button className="link perigo" onClick={() => acao(() => api(`/v1/salao/equipe/convites/${c.id}`, { method: "DELETE" }))}>Cancelar</button>
                  </li>
                ))}
              </ul>
            </>
          )}

          <form className="cartao" onSubmit={convidar}>
            <h2>Convidar profissional</h2>
            {equipe.vagasRestantes === 0 ? (
              <p className="mut">
                Todas as vagas estão ocupadas. Remova um profissional ou cancele um convite para convidar outra pessoa.
              </p>
            ) : (
              <>
                <div className="grade2">
                  <div>
                    <label htmlFor="c-nome">Nome</label>
                    <input id="c-nome" required value={nome} onChange={(e) => setNome(e.target.value)} />
                  </div>
                  <div>
                    <label htmlFor="c-email">E-mail</label>
                    <input id="c-email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
                  </div>
                </div>
                <button className="btn">Gerar convite</button>
              </>
            )}
          </form>
        </>
      )}
    </div>
  );
}
