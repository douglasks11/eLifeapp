import { useCallback, useEffect, useRef, useState } from "react";
import { api } from "../../api/client";
import type { Pagina } from "../../api/types";

const fmt = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "2-digit", year: "2-digit" });
export const data = (iso: string | null) => (iso ? fmt.format(new Date(iso)) : "nunca");
export const num = (n: number) => n.toLocaleString("pt-BR");
export const plural = (n: number, um: string, varios: string) => `${num(n)} ${n === 1 ? um : varios}`;

/** Lista paginada da administração: busca com espera curta e "Ver mais". */
export function useLista<T>(rota: string, filtros: Record<string, string>) {
  const [itens, setItens] = useState<T[] | null>(null);
  const [total, setTotal] = useState(0);
  const [erro, setErro] = useState<string | null>(null);
  const pagina = useRef(0);
  const pedido = useRef(0);
  const chave = new URLSearchParams(filtros).toString();

  const buscar = useCallback(async (p: number) => {
    const meu = ++pedido.current;
    try {
      const r = await api<Pagina<T>>(`/v1/admin/${rota}?${chave}&pagina=${p}`);
      if (meu !== pedido.current) return; // chegou depois de uma busca mais nova
      pagina.current = p;
      setItens((antes) => (p === 0 ? r.itens : [...(antes ?? []), ...r.itens]));
      if (p === 0 || r.total) setTotal(r.total);
      setErro(null);
    } catch (e) {
      if (meu === pedido.current) setErro((e as Error).message);
    }
  }, [rota, chave]);

  useEffect(() => { const t = setTimeout(() => buscar(0), 250); return () => clearTimeout(t); }, [buscar]);
  return { itens, total, erro, recarregar: () => buscar(0), mais: () => buscar(pagina.current + 1) };
}

export function Rodape({ lista }: { lista: { itens: unknown[] | null; total: number; erro: string | null; mais(): void } }) {
  if (lista.erro) return <p className="erro" role="alert">{lista.erro}</p>;
  if (!lista.itens) return <p className="mut">Carregando…</p>;
  if (lista.itens.length === 0) return <p className="vazio">Nada encontrado.</p>;
  return lista.itens.length < lista.total
    ? <button className="btn sec admin-mais" onClick={lista.mais}>Ver mais ({num(lista.total - lista.itens.length)})</button> : null;
}
