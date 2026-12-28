/** Ícones de traço (24x24), sempre acompanhados de texto: o ícone ajuda a achar, o nome diz o que é. */
const P: Record<string, string> = {
  inicio: "M3 11l9-7 9 7M5 10v10h5v-6h4v6h5V10",
  agenda: "M4 6h16v14H4zM4 10h16M8 3v5M16 3v5",
  clientes: "M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM2 21a7 7 0 0 1 14 0M17 11a3 3 0 1 0 0-6M22 21a6 6 0 0 0-5-6",
  servicos: "M6 4a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM6 14a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM8.5 8.5L20 19M8.5 15.5L20 5",
  horarios: "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 7v5l3 2",
  equipe: "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21a8 8 0 0 1 16 0",
  promo: "M3 12V4h8l10 10-8 8zM7.5 7.5h.01",
  salao: "M3 9l1-5h16l1 5M4 9v11h16V9M3 9h18M9 20v-6h6v6",
  mais: "M5 12h.01M12 12h.01M19 12h.01",
  mais2: "M4 6h16M4 12h16M4 18h16",
  mais_: "M12 5v14M5 12h14",
  guia: "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM9.5 9a2.5 2.5 0 1 1 3.5 2.3c-.6.3-1 .9-1 1.6V14M12 17h.01",
  perfil: "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21a8 8 0 0 1 16 0",
  compartilhar: "M4 12v8h16v-8M12 3v13M7 8l5-5 5 5",
  sair: "M10 4H5v16h5M15 8l4 4-4 4M19 12H9",
  check: "M5 12l5 5 9-10",
  seta: "M9 6l6 6-6 6",
  voltar: "M15 6l-6 6 6 6",
  filtro: "M4 5h16l-6 8v6l-4-2v-4z",
  admin: "M4 20V10M10 20V4M16 20v-7M21 20H3",
  whatsapp: "M4 20l1.3-4A8 8 0 1 1 8.2 19zM9 8.5c0 3.5 3 6.5 6.5 6.5l1-2-2.2-1-1 .9a5 5 0 0 1-2.2-2.2l.9-1-1-2.2z",
  fechar: "M6 6l12 12M18 6L6 18",
};

export default function Icone({ nome, tamanho = 22 }: { nome: keyof typeof P | string; tamanho?: number }) {
  return (
    <svg className="icone" viewBox="0 0 24 24" width={tamanho} height={tamanho} fill="none" stroke="currentColor"
         strokeWidth={nome === "mais" ? 3.2 : 1.8} strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d={P[nome] ?? ""} />
    </svg>
  );
}
