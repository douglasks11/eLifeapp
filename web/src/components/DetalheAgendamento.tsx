import { useState } from "react";
import type { Agendamento, StatusAgendamento } from "../api/types";
import { diaPorExtenso, horaDe } from "./datas";
import Modal from "./Modal";
import { duracao, reais } from "./ui";

export const nomeStatus: Record<StatusAgendamento, string> = {
  AGENDADO: "Agendado", CONFIRMADO: "Confirmado", CONCLUIDO: "Concluído", CANCELADO: "Cancelado", FALTOU: "Faltou",
};

/** Link de WhatsApp a partir de um telefone brasileiro qualquer. */
export function whatsapp(tel: string | null) {
  const d = (tel ?? "").replace(/\D/g, "");
  if (d.length < 10) return null;
  return `https://wa.me/${d.length <= 11 ? "55" + d : d}`;
}

export default function DetalheAgendamento({ agendamento: a, onFechar, onStatus, onRemarcar }: {
  agendamento: Agendamento; onFechar(): void;
  onStatus(id: string, s: StatusAgendamento): void; onRemarcar(inicio: string): Promise<void>;
}) {
  const [novoInicio, setNovoInicio] = useState(a.inicio.slice(0, 16));
  const ativo = a.status === "AGENDADO" || a.status === "CONFIRMADO";
  const wa = whatsapp(a.clienteTelefone);

  return (
    <Modal titulo={a.clienteNome} onFechar={onFechar}>
      <p className={`tag st-${a.status.toLowerCase()}`}>{nomeStatus[a.status]}{a.encaixe ? " · encaixe" : ""}{a.origem === "LINK" ? " · pelo link" : ""}</p>
      <dl className="detalhes">
        <dt>Serviço</dt><dd>{a.servicoNome} · {duracao(a.duracaoMin)} · {reais(a.precoCentavos)}</dd>
        {a.descontoCentavos > 0 && (
          <><dt>Desconto</dt><dd><span className="cupom-mini">{a.cupomCodigo ?? "cupom"}</span> −{reais(a.descontoCentavos)} (de {reais(a.precoCentavos + a.descontoCentavos)})</dd></>
        )}
        <dt>Quando</dt><dd>{diaPorExtenso(a.inicio)}, {horaDe(a.inicio)}–{horaDe(a.fim)}</dd>
        <dt>Profissional</dt><dd>{a.membroNome}</dd>
        <dt>WhatsApp</dt>
        <dd>{a.clienteTelefone ?? "—"} {wa && <a href={wa} target="_blank" rel="noreferrer">Abrir conversa</a>}</dd>
        {a.observacoes && <><dt>Observações</dt><dd>{a.observacoes}</dd></>}
      </dl>

      <div className="botoes">
        {a.status === "AGENDADO" && <button className="btn" onClick={() => onStatus(a.id, "CONFIRMADO")}>Confirmar</button>}
        {ativo && <button className="btn" onClick={() => onStatus(a.id, "CONCLUIDO")}>Concluir</button>}
        {ativo && <button className="btn sec" onClick={() => onStatus(a.id, "FALTOU")}>Faltou</button>}
        {ativo && <button className="link perigo" onClick={() => onStatus(a.id, "CANCELADO")}>Cancelar agendamento</button>}
        {!ativo && <button className="btn sec" onClick={() => onStatus(a.id, "AGENDADO")}>Reabrir</button>}
      </div>

      {ativo && (
        <div className="remarcar">
          <label htmlFor="rm-inicio">Remarcar para</label>
          <div className="linha">
            <input id="rm-inicio" type="datetime-local" step={900} value={novoInicio} onChange={(e) => setNovoInicio(e.target.value)} />
            <button className="btn sec" onClick={() => onRemarcar(novoInicio)}>Remarcar</button>
          </div>
        </div>
      )}
    </Modal>
  );
}
