import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { api } from "../api/client";
import type { ConvitePublico } from "../api/types";
import { useAuth } from "../auth/AuthProvider";
import BotoesConta from "../components/BotoesConta";

export default function Convite() {
  const { token } = useParams();
  const { me, demoDisponivel, entrarComo, recarregar } = useAuth();
  const nav = useNavigate();
  const [convite, setConvite] = useState<ConvitePublico | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState(false);

  useEffect(() => {
    api<ConvitePublico>(`/v1/convites/${token}`).then(setConvite).catch((e) => setErro(e.message));
  }, [token]);

  async function aceitar(comoNovo: boolean) {
    setOcupado(true);
    setErro(null);
    try {
      if (comoNovo) await entrarComo("novo", convite!.nome);
      await api(`/v1/convites/${token}/aceitar`, { method: "POST" });
      await recarregar();
      nav("/");
    } catch (e) {
      setErro((e as Error).message);
    } finally {
      setOcupado(false);
    }
  }

  return (
    <div className="pagina estreita">
      <div className="cartao convite">
        {!convite && !erro && <p className="mut">Carregando convite…</p>}
        {convite && (
          <>
            <p className="mut">Convite para a equipe</p>
            <h1>{convite.salaoNome}</h1>
            <p>Olá, <b>{convite.nome}</b>. Você foi convidado(a) para atender como profissional.</p>
            {!convite.valido ? (
              <p className="erro">{convite.motivo}</p>
            ) : me?.papel ? (
              <p className="aviso">Você já faz parte do salão {me.salao?.nome}. Saia e entre com outra conta para aceitar.</p>
            ) : me ? (
              <button className="btn" disabled={ocupado} onClick={() => aceitar(false)}>Aceitar como {me.usuario.nome}</button>
            ) : (
              <>
                <p className="mut">Crie sua conta ou entre para aceitar.</p>
                <BotoesConta de={`/convite/${token}`} />
                {demoDisponivel && <button className="link" disabled={ocupado} onClick={() => aceitar(true)}>Aceitar com uma nova conta demo</button>}
              </>
            )}
          </>
        )}
        {erro && <p className="erro">{erro}</p>}
      </div>
    </div>
  );
}
