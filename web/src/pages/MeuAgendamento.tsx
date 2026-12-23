import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api } from "../api/client";
import type { AgendamentoPublico } from "../api/types";
import { diaPorExtenso, horaDe } from "../components/datas";
import { nomeStatus, whatsapp } from "../components/DetalheAgendamento";
import { reais } from "../components/ui";
import CartaoFiel from "../components/CartaoFiel";

/** Link que o cliente guarda (/a/:token) para ver ou cancelar sem login. */
export default function MeuAgendamento() {
  const { token } = useParams();
  const [a, setA] = useState<AgendamentoPublico | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [confirmando, setConfirmando] = useState(false);

  useEffect(() => { api<AgendamentoPublico>(`/v1/publico/agendamentos/${token}`).then(setA).catch((e) => setErro(e.message)); }, [token]);

  async function cancelar() {
    try {
      setA(await api<AgendamentoPublico>(`/v1/publico/agendamentos/${token}/cancelar`, { method: "POST" }));
      setConfirmando(false);
    } catch (e) {
      setErro((e as Error).message);
    }
  }

  const wa = whatsapp(a?.salaoTelefone ?? null);
  return (
    <div className="pagina estreita">
      {!a && !erro && <p className="mut">Carregando…</p>}
      {a && (
        <section className="cartao confirmado">
          <p className="mut">{a.salaoNome}</p>
          <h1>{a.servicoNome}</h1>
          <p className={`tag st-${a.status.toLowerCase()}`}>{nomeStatus[a.status]}</p>
          <p className="grande">{diaPorExtenso(a.inicio)}, às {horaDe(a.inicio)}</p>
          <p>Com {a.profissionalNome} · {reais(a.precoCentavos)}
            {a.descontoCentavos > 0 && <span className="mut"> (cupom <b>{a.cupomCodigo}</b>, −{reais(a.descontoCentavos)})</span>}</p>
          {a.salaoTelefone && <p className="mut">Salão: {a.salaoTelefone} {wa && <a href={wa} target="_blank" rel="noreferrer">WhatsApp</a>}</p>}

          {a.podeCancelar && !confirmando && <button className="link perigo" onClick={() => setConfirmando(true)}>Cancelar agendamento</button>}
          {confirmando && (
            <div className="aviso destaque">
              <b>Cancelar mesmo?</b> O horário fica livre para outra pessoa.
              <div className="botoes">
                <button className="btn" onClick={cancelar}>Sim, cancelar</button>
                <button className="btn sec" onClick={() => setConfirmando(false)}>Voltar</button>
              </div>
            </div>
          )}
          {!a.podeCancelar && (a.status === "AGENDADO" || a.status === "CONFIRMADO") && (
            <p className="mut">O cancelamento pelo link já passou do prazo. Fale com o salão.</p>
          )}
          <div className="botoes">
            <Link className="btn" to={`/s/${a.salaoSlug}?prof=${a.membroId}&servico=${a.servicoId}`}>Agendar de novo</Link>
            <Link className="btn sec" to={`/s/${a.salaoSlug}`}>Outro serviço</Link>
          </div>
        </section>
      )}
      {a?.cartao && (
        <section className="cartao">
          <CartaoFiel cartao={a.cartao} />
          {a.cartao.premios.some((p) => !p.usado && !p.vencido) && (
            <p className="mut pequeno">Use o código do prêmio no campo "Tem cupom de desconto?" ao agendar.</p>
          )}
        </section>
      )}
      {erro && <p className="erro" role="alert">{erro}</p>}
    </div>
  );
}
