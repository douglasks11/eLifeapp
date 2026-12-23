import { useEffect, type ReactNode } from "react";

/** Painel sobreposto simples; fecha com Esc ou clicando fora. */
export default function Modal({ titulo, onFechar, children }: { titulo: string; onFechar(): void; children: ReactNode }) {
  useEffect(() => {
    const esc = (e: KeyboardEvent) => e.key === "Escape" && onFechar();
    addEventListener("keydown", esc);
    return () => removeEventListener("keydown", esc);
  }, [onFechar]);
  return (
    <div className="modal-fundo" onMouseDown={(e) => e.target === e.currentTarget && onFechar()}>
      <section className="modal" role="dialog" aria-modal="true" aria-label={titulo}>
        <header>
          <h2>{titulo}</h2>
          <button className="link" onClick={onFechar} aria-label="Fechar">Fechar</button>
        </header>
        {children}
      </section>
    </div>
  );
}
