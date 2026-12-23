import type { CartaoFidelidade } from "../api/types";
import { desconto } from "./promo";

const fmt = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "2-digit" });

/** Cartão de carimbos: um círculo por visita; o último é o prêmio. */
export default function CartaoFiel({ cartao: c, compacto = false }: { cartao: CartaoFidelidade; compacto?: boolean }) {
  const faltam = c.visitas - c.carimbos;
  const validos = c.premios.filter((p) => !p.usado && !p.vencido);
  return (
    <div className={`cartao-fiel${compacto ? " compacto" : ""}`}>
      <div className="cf-topo">
        <b>{c.nome}</b>
        <span>{c.ativo ? `${c.carimbos} de ${c.visitas}` : "programa desligado"}</span>
      </div>
      <div className="cf-carimbos" role="img" aria-label={`${c.carimbos} de ${c.visitas} visitas`}>
        {Array.from({ length: c.visitas }, (_, i) => (
          <span key={i} className={`cf-c${i < c.carimbos ? " on" : ""}${i === c.visitas - 1 ? " premio" : ""}`}
                style={{ animationDelay: `${i * 60}ms` }}>
            {i === c.visitas - 1 ? "★" : i < c.carimbos ? "✓" : ""}
          </span>
        ))}
      </div>
      {c.ativo && (
        <p className="cf-txt">
          {faltam === 1 ? "Na próxima visita" : `Faltam ${faltam} visitas`} para ganhar <b>{desconto(c.tipo, c.valor)}</b> de desconto.
        </p>
      )}
      {validos.length > 0 && (
        <ul className="cf-premios">
          {validos.map((p) => (
            <li key={p.codigo}>
              <span className="cupom-mini">{p.codigo}</span>
              <span>{desconto(p.tipo, p.valor)} de desconto{p.validoAte ? ` · até ${fmt.format(new Date(p.validoAte + "T12:00"))}` : ""}</span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
