import { useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import type { AdminCliente } from "../../api/types";
import { data, plural, Rodape, useLista } from "./lista";

/** Cada pessoa aparece uma vez (mesmo telefone), com todos os salões que usa. */
export default function Clientes() {
  const [params, setParams] = useSearchParams();
  const salao = params.get("salao") ?? "";
  const [busca, setBusca] = useState("");
  const lista = useLista<AdminCliente>("clientes", salao ? { busca, salaoId: salao } : { busca });

  return (
    <>
      <h1 className="sr">Clientes</h1>
      <input className="busca" type="search" aria-label="Buscar cliente" placeholder="Nome ou telefone" value={busca} onChange={(e) => setBusca(e.target.value)} />
      {salao && <p className="chips"><button className="on" onClick={() => setParams({}, { replace: true })}>{params.get("nome") ?? "Um salão"} ×</button></p>}
      {lista.itens && lista.itens.length > 0 && (
        <>
          <p className="mut">{plural(lista.total, "cliente", "clientes")}</p>
          <ul className="admin-lista">
            {lista.itens.map((c, i) => (
              <li key={i}>
                <div className="admin-linha">
                  <span><b>{c.nome}</b><small>{c.telefone ?? "Sem telefone"} · {plural(c.visitas, "visita", "visitas")} · último horário {data(c.ultimoAgendamento)}</small></span>
                  <span className="admin-tags">
                    {c.saloes.map((s) => (
                      <Link key={s.id} className="tag" to={`/admin/clientes?salao=${s.id}&nome=${encodeURIComponent(s.nome)}`} title={plural(s.visitas, "visita", "visitas")}>{s.nome}</Link>
                    ))}
                  </span>
                </div>
              </li>
            ))}
          </ul>
        </>
      )}
      <Rodape lista={lista} />
    </>
  );
}
