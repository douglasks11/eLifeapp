import { useEffect, useMemo, useState, type FormEvent } from "react";
import { api, ApiError } from "../api/client";
import type { Agendamento, Cliente, CupomAplicado, Disponibilidade, Membro, Servico } from "../api/types";
import CampoCupom from "./CampoCupom";
import { diaPorExtenso } from "./datas";
import Modal from "./Modal";
import { duracao, reais } from "./ui";

const CONFLITOS = ["horario_ocupado", "fora_da_jornada", "horario_bloqueado"];

export default function NovoAgendamento({ membros, inicial, onFechar, onCriado }: {
  membros: Membro[]; inicial: { membroId: string; inicio: string };
  onFechar(): void; onCriado(a: Agendamento): void;
}) {
  const [membroId, setMembroId] = useState(membros.some((m) => m.id === inicial.membroId) ? inicial.membroId : membros[0]?.id);
  const [servicos, setServicos] = useState<Servico[]>([]);
  const [servicoId, setServicoId] = useState("");
  const [data, setData] = useState(inicial.inicio.slice(0, 10));
  const [horario, setHorario] = useState(inicial.inicio.slice(11, 16));
  const [livres, setLivres] = useState<string[] | null>(null);
  const [clientes, setClientes] = useState<Cliente[]>([]);
  const [busca, setBusca] = useState("");
  const [clienteId, setClienteId] = useState<string | null>(null);
  const [novoCliente, setNovoCliente] = useState(false);
  const [nc, setNc] = useState({ nome: "", telefone: "" });
  const [obs, setObs] = useState("");
  const [cupom, setCupom] = useState<CupomAplicado | null>(null);
  const [erro, setErro] = useState<{ t: string; conflito: boolean } | null>(null);
  const [enviando, setEnviando] = useState(false);

  useEffect(() => { api<Cliente[]>("/v1/salao/clientes").then(setClientes).catch(() => {}); }, []);
  useEffect(() => {
    if (!membroId) return;
    api<Servico[]>(`/v1/salao/membros/${membroId}/servicos`).then((l) => {
      const ativos = l.filter((s) => s.ativo);
      setServicos(ativos);
      setServicoId((atual) => (ativos.some((s) => s.id === atual) ? atual : ativos[0]?.id ?? ""));
    });
  }, [membroId]);
  useEffect(() => {
    if (!membroId || !servicoId || !data) return;
    setLivres(null);
    api<Disponibilidade>(`/v1/salao/agenda/disponibilidade?membroId=${membroId}&servicoId=${servicoId}&data=${data}`)
      .then((d) => setLivres(d.horarios)).catch(() => setLivres([]));
  }, [membroId, servicoId, data]);

  const servico = servicos.find((s) => s.id === servicoId);
  const termo = busca.trim().toLowerCase();
  const filtrados = useMemo(() => clientes.filter((c) => !termo || c.nome.toLowerCase().includes(termo) || (c.telefone ?? "").includes(termo)).slice(0, 6), [clientes, termo]);
  const foraDosLivres = livres !== null && horario !== "" && !livres.includes(horario);

  async function enviar(encaixe: boolean, e?: FormEvent) {
    e?.preventDefault();
    if (!clienteId && !novoCliente) { setErro({ t: "Escolha um cliente ou cadastre um novo.", conflito: false }); return; }
    setEnviando(true);
    setErro(null);
    try {
      const a = await api<Agendamento>("/v1/salao/agendamentos", {
        method: "POST",
        body: {
          membroId, servicoId, inicio: `${data}T${horario}`, encaixe, observacoes: obs || null,
          clienteId: novoCliente ? null : clienteId, cupom: cupom?.codigo ?? null,
          novoCliente: novoCliente ? { nome: nc.nome, telefone: nc.telefone || null } : null,
        },
      });
      onCriado(a);
    } catch (err) {
      const conflito = err instanceof ApiError && CONFLITOS.includes(err.codigo);
      setErro({ t: (err as Error).message, conflito });
    } finally {
      setEnviando(false);
    }
  }

  return (
    <Modal titulo="Novo agendamento" onFechar={onFechar}>
      <form onSubmit={(e) => enviar(false, e)}>
        <div className="grade2">
          <div>
            <label htmlFor="na-membro">Profissional</label>
            <select id="na-membro" value={membroId} onChange={(e) => setMembroId(e.target.value)}>
              {membros.map((m) => <option key={m.id} value={m.id}>{m.nome}</option>)}
            </select>
          </div>
          <div>
            <label htmlFor="na-servico">Serviço</label>
            <select id="na-servico" value={servicoId} onChange={(e) => setServicoId(e.target.value)} required>
              {servicos.length === 0 && <option value="">Sem serviços ativos</option>}
              {servicos.map((s) => <option key={s.id} value={s.id}>{s.nome} · {duracao(s.duracaoMin)} · {reais(s.precoCentavos)}</option>)}
            </select>
          </div>
        </div>

        <label htmlFor="na-data">Data</label>
        <input id="na-data" type="date" required value={data} onChange={(e) => setData(e.target.value)} />
        <p className="mut">{data && diaPorExtenso(data)}</p>

        <fieldset>
          <legend>Horário {servico && <span className="mut">({duracao(servico.duracaoMin)}{servico.intervaloMin ? ` + ${servico.intervaloMin} min de limpeza` : ""})</span>}</legend>
          {livres === null ? <p className="mut">Calculando horários livres…</p> : livres.length === 0 ? (
            <p className="mut">Nenhum horário livre nesse dia. Use "Outro horário" para encaixar.</p>
          ) : (
            <div className="slots">
              {livres.map((h) => (
                <button type="button" key={h} className={h === horario ? "on" : ""} onClick={() => setHorario(h)}>{h}</button>
              ))}
            </div>
          )}
          <label htmlFor="na-hora">Outro horário</label>
          <input id="na-hora" type="time" step={900} required value={horario} onChange={(e) => setHorario(e.target.value)} />
          {foraDosLivres && <p className="mut">Esse horário não está entre os livres: se der conflito, você poderá encaixar.</p>}
        </fieldset>

        <fieldset>
          <legend>Cliente</legend>
          {!novoCliente ? (
            <>
              <label className="sr" htmlFor="na-busca">Buscar cliente</label>
              <input id="na-busca" placeholder="Buscar por nome ou WhatsApp" value={busca}
                     onChange={(e) => { setBusca(e.target.value); setClienteId(null); }} />
              <ul className="opcoes">
                {filtrados.map((c) => (
                  <li key={c.id}>
                    <button type="button" className={c.id === clienteId ? "on" : ""} onClick={() => { setClienteId(c.id); setBusca(c.nome); }}>
                      <b>{c.nome}</b> <span className="mut">{c.telefone}</span>
                    </button>
                  </li>
                ))}
              </ul>
              <button type="button" className="link" onClick={() => { setNovoCliente(true); setNc({ nome: busca, telefone: "" }); }}>+ Cadastrar cliente novo</button>
            </>
          ) : (
            <>
              <div className="grade2">
                <div>
                  <label htmlFor="nc-nome">Nome</label>
                  <input id="nc-nome" required value={nc.nome} onChange={(e) => setNc({ ...nc, nome: e.target.value })} />
                </div>
                <div>
                  <label htmlFor="nc-tel">WhatsApp</label>
                  <input id="nc-tel" inputMode="tel" placeholder="(11) 90000-0000" value={nc.telefone} onChange={(e) => setNc({ ...nc, telefone: e.target.value })} />
                </div>
              </div>
              <button type="button" className="link" onClick={() => setNovoCliente(false)}>Escolher cliente existente</button>
            </>
          )}
        </fieldset>

        {servico && (
          <CampoCupom aplicado={cupom} onAplicado={setCupom}
                      chave={`${servicoId}|${data}|${horario}|${novoCliente ? "novo" : clienteId ?? ""}`}
                      validar={(codigo) => api<CupomAplicado>("/v1/salao/cupons/validar", {
                        method: "POST",
                        body: { codigo, servicoId, inicio: `${data}T${horario}`, clienteId: novoCliente ? null : clienteId },
                      })} />
        )}

        <label htmlFor="na-obs">Observações</label>
        <input id="na-obs" maxLength={500} value={obs} onChange={(e) => setObs(e.target.value)} />

        {erro && (
          <div className="aviso destaque" role="alert">
            <b>{erro.t}</b>
            {erro.conflito && <div className="botoes"><button type="button" className="btn" onClick={() => enviar(true)}>Encaixar mesmo assim</button></div>}
          </div>
        )}
        <button className="btn" disabled={enviando || !servicoId}>{enviando ? "Agendando…" : "Agendar"}</button>
      </form>
    </Modal>
  );
}
