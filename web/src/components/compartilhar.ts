/** Compartilha o link de agendamento (folha nativa no celular; no computador, copia). Guarda que já foi feito. */
export async function compartilharLink(salaoId: string, nome: string, link: string): Promise<"compartilhado" | "copiado" | "falhou"> {
  const texto = `Agende seu horário no ${nome}:`;
  let r: "compartilhado" | "copiado" | "falhou" = "falhou";
  if (navigator.share && matchMedia("(max-width: 800px)").matches) {
    try { await navigator.share({ title: nome, text: texto, url: link }); r = "compartilhado"; } catch { return "falhou"; }
  } else {
    try { await navigator.clipboard.writeText(link); r = "copiado"; } catch { return "falhou"; }
  }
  marcarCompartilhado(salaoId);
  return r;
}

export function marcarCompartilhado(salaoId: string) {
  localStorage.setItem(`elife.link.${salaoId}`, "1");
  dispatchEvent(new Event("elife:link"));
}

/** Abre o WhatsApp com o convite pronto; a pessoa escolhe "Meu status" ou uma conversa. */
export function linkAgendaAberta(nome: string, link: string) {
  return `https://wa.me/?text=${encodeURIComponent(`📅 *Agenda aberta no ${nome}!*\nEscolha o serviço, o dia e o horário e já deixe marcado:\n${link}`)}`;
}

export const linkJaCompartilhado = (salaoId: string) => localStorage.getItem(`elife.link.${salaoId}`) !== null;
