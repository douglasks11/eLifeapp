import type { ComoConheceu } from "../api/types";
import { whatsapp } from "./DetalheAgendamento";

export const nomeOrigem: Record<ComoConheceu, string> = {
  INSTAGRAM: "Instagram", INDICACAO: "Indicação", GOOGLE: "Google", WHATSAPP: "WhatsApp", PASSANTE: "Passou na frente", OUTRO: "Outro",
};

/** Troca {nome}, {salao}, {link} e {servico} e devolve o link do WhatsApp com a mensagem pronta. */
export function linkMensagem(telefone: string | null, modelo: string, dados: { nome: string; salao: string; link: string; servico?: string | null }) {
  const base = whatsapp(telefone);
  if (!base) return null;
  const texto = modelo
    .replaceAll("{nome}", dados.nome.split(" ")[0])
    .replaceAll("{salao}", dados.salao)
    .replaceAll("{link}", dados.link)
    .replaceAll("{servico}", dados.servico ?? "serviço");
  return `${base}?text=${encodeURIComponent(texto)}`;
}

/** "hoje", "ontem", "há 12 dias", "há 3 meses". */
export function haQuanto(dias: number | null) {
  if (dias === null) return "nunca veio";
  if (dias <= 0) return "hoje";
  if (dias === 1) return "ontem";
  if (dias < 60) return `há ${dias} dias`;
  return `há ${Math.round(dias / 30)} meses`;
}
