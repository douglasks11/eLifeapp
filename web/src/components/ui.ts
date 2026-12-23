import type { Categoria, Papel, Publico, TipoBloqueio } from "../api/types";

export const nomePapel = (p: Papel | null) =>
  p === "MASTER" ? "Master" : p === "PROFISSIONAL" ? "Profissional" : "Cliente";

export const nomePublico: Record<Publico, string> = {
  FEMININO: "Feminino",
  MASCULINO: "Masculino / barbearia",
  UNISSEX: "Unissex",
};

export const iniciais = (nome: string) =>
  nome.split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0]!.toUpperCase()).join("");

export const nomeCategoria: Record<Categoria, string> = {
  CORTE: "Corte", BARBA: "Barba", COLORACAO: "Coloração", QUIMICA: "Química", TRATAMENTO: "Tratamento",
  PENTEADO: "Penteado", UNHAS: "Unhas", ESTETICA: "Estética", OUTRO: "Outro",
};

export const nomeTipoBloqueio: Record<TipoBloqueio, string> = {
  FOLGA: "Folga", FERIAS: "Férias", CURSO: "Curso", OUTRO: "Outro",
};

export const DIAS = ["", "Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo"];

const brl = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
export const reais = (centavos: number) => brl.format(centavos / 100);

/** "45,90" ou "45.9" -> 4590. Retorna null se inválido. */
export function centavos(texto: string): number | null {
  const limpo = texto.replace(/[^\d,.-]/g, "").replace(/\.(?=\d{3}(\D|$))/g, "").replace(",", ".");
  if (limpo === "") return null;
  const v = Number(limpo);
  return Number.isFinite(v) && v >= 0 ? Math.round(v * 100) : null;
}

export const duracao = (min: number) =>
  min < 60 ? `${min} min` : `${Math.floor(min / 60)}h${min % 60 ? String(min % 60).padStart(2, "0") : ""}`;
