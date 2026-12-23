import type { CorCupom, TipoDesconto } from "../api/types";
import { reais } from "./ui";

/** "30%" ou "R$ 15,00". */
export const desconto = (tipo: TipoDesconto, valor: number) => (tipo === "PERCENTUAL" ? `${valor}%` : reais(valor));

export const CORES: { chave: CorCupom; nome: string }[] = [
  { chave: "VINHO", nome: "Vinho" }, { chave: "CORAL", nome: "Coral" }, { chave: "DOURADO", nome: "Dourado" },
  { chave: "VERDE", nome: "Verde" }, { chave: "AZUL", nome: "Azul" }, { chave: "PRETO", nome: "Preto" },
];

const LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
export function codigoAleatorio(prefixo = "") {
  let s = prefixo.normalize("NFD").replace(/[^A-Za-z0-9]/g, "").toUpperCase().slice(0, 10);
  const tamanho = s ? s.length + 3 : 8;
  while (s.length < tamanho) s += LETRAS[Math.floor(Math.random() * LETRAS.length)];
  return s;
}
