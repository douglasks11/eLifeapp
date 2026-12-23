/** Datas no horário local do salão, sem passar por UTC (nunca toISOString). */
export const pad = (n: number) => String(n).padStart(2, "0");
export const isoDia = (d: Date) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
export const deIso = (s: string) => { const [y, m, d] = s.slice(0, 10).split("-").map(Number); return new Date(y, m - 1, d); };
export const somaDias = (s: string, n: number) => { const d = deIso(s); d.setDate(d.getDate() + n); return isoDia(d); };
export const hoje = () => isoDia(new Date());
/** Segunda-feira da semana de s. */
export const segundaDe = (s: string) => { const d = deIso(s); const dow = (d.getDay() + 6) % 7; d.setDate(d.getDate() - dow); return isoDia(d); };
/** 1 = segunda ... 7 = domingo. */
export const diaSemanaIso = (s: string) => ((deIso(s).getDay() + 6) % 7) + 1;
/** "2026-12-21T09:30:00" -> minutos desde 00:00. */
export const minutosDe = (dt: string) => Number(dt.slice(11, 13)) * 60 + Number(dt.slice(14, 16));
export const hhmm = (min: number) => `${pad(Math.floor(min / 60))}:${pad(min % 60)}`;
export const horaDe = (dt: string) => dt.slice(11, 16);
const fmtDia = new Intl.DateTimeFormat("pt-BR", { weekday: "long", day: "numeric", month: "long" });
const fmtCurto = new Intl.DateTimeFormat("pt-BR", { weekday: "short", day: "2-digit", month: "2-digit" });
export const diaPorExtenso = (s: string) => fmtDia.format(deIso(s));
export const diaCurto = (s: string) => fmtCurto.format(deIso(s));
/** "09:30" -> 570. */
export const minutosHora = (h: string) => Number(h.slice(0, 2)) * 60 + Number(h.slice(3, 5));
