/** Compartilha o link de agendamento (folha nativa no celular; no computador, copia). Guarda que já foi feito. */
export async function compartilharLink(salaoId: string, nome: string, link: string): Promise<"compartilhado" | "copiado" | "falhou"> {
  const texto = `Agende seu horário no ${nome}:`;
  let r: "compartilhado" | "copiado" | "falhou" = "falhou";
  if (navigator.share && matchMedia("(max-width: 800px)").matches) {
    try { await navigator.share({ title: nome, text: texto, url: link }); r = "compartilhado"; } catch { return "falhou"; }
  } else {
    try { await navigator.clipboard.writeText(link); r = "copiado"; } catch { return "falhou"; }
  }
  localStorage.setItem(`elife.link.${salaoId}`, "1");
  dispatchEvent(new Event("elife:link"));
  return r;
}

export const linkJaCompartilhado = (salaoId: string) => localStorage.getItem(`elife.link.${salaoId}`) !== null;
