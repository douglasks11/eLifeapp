import { useEffect, useRef, useState } from "react";
import type { CupomAplicado } from "../api/types";
import { reais } from "./ui";

/**
 * "Tem cupom?" que abre um campo, confere no servidor e mostra o desconto.
 * Se o serviço, o horário ou o cliente mudarem (chave), confere de novo sozinho.
 */
export default function CampoCupom({ validar, chave, aplicado, onAplicado, inicial = "" }: {
  validar(codigo: string): Promise<CupomAplicado>; chave: string;
  aplicado: CupomAplicado | null; onAplicado(c: CupomAplicado | null): void; inicial?: string;
}) {
  const [aberto, setAberto] = useState(!!inicial);
  const [codigo, setCodigo] = useState(inicial);
  const [erro, setErro] = useState("");
  const [conferindo, setConferindo] = useState(false);
  const ultimaChave = useRef(chave);

  async function aplicar(c = codigo) {
    if (!c.trim()) return;
    setConferindo(true);
    setErro("");
    try {
      onAplicado(await validar(c.trim()));
    } catch (e) {
      onAplicado(null);
      setErro((e as Error).message);
    } finally {
      setConferindo(false);
    }
  }

  useEffect(() => {
    if (ultimaChave.current === chave) return;
    ultimaChave.current = chave;
    if (aplicado || (inicial && codigo === inicial)) aplicar(aplicado?.codigo ?? codigo);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [chave]);
  useEffect(() => { if (inicial) aplicar(inicial); /* cupom vindo do link */ // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  if (aplicado) {
    return (
      <div className="cupom-ok" role="status">
        <span className="cupom-ok-tag">{aplicado.codigo}</span>
        <span className="cupom-ok-txt">
          <s>{reais(aplicado.precoOriginalCentavos)}</s> <b>{reais(aplicado.precoFinalCentavos)}</b>
          <small>você economiza {reais(aplicado.descontoCentavos)}</small>
        </span>
        <button type="button" className="cupom-tirar" aria-label="Remover cupom" title="Remover cupom"
                onClick={() => { onAplicado(null); setCodigo(""); setAberto(true); }}>×</button>
      </div>
    );
  }
  if (!aberto) {
    return <button type="button" className="link cupom-abrir" onClick={() => setAberto(true)}>Tem cupom de desconto?</button>;
  }
  return (
    <div className="cupom-campo">
      <label className="sr" htmlFor="cupom-codigo">Cupom</label>
      <div className="cupom-linha">
        <input id="cupom-codigo" placeholder="Código do cupom" autoCapitalize="characters" autoComplete="off" maxLength={20}
               value={codigo} onChange={(e) => { setCodigo(e.target.value.toUpperCase()); setErro(""); }}
               onKeyDown={(e) => { if (e.key === "Enter") { e.preventDefault(); aplicar(); } }} autoFocus={!inicial} />
        <button type="button" className="btn sec" disabled={conferindo || !codigo.trim()} onClick={() => aplicar()}>
          {conferindo ? "…" : "Aplicar"}
        </button>
      </div>
      {erro && <p className="erro-campo" role="alert">{erro}</p>}
    </div>
  );
}
