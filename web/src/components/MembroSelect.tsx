import { useEffect, useState } from "react";
import { api } from "../api/client";
import type { Equipe, Membro } from "../api/types";
import { useAuth } from "../auth/AuthProvider";

/**
 * Escolha do profissional cujos dados a tela mostra.
 * Master vê todos; profissional vê a equipe mas, por padrão, fica em si mesmo.
 */
export function useMembros() {
  const { me } = useAuth();
  const [membros, setMembros] = useState<Membro[]>([]);
  const [selecionado, setSelecionado] = useState<string>(me!.membroId!);
  useEffect(() => {
    api<Equipe>("/v1/salao/equipe").then((e) => setMembros(e.membros)).catch(() => {});
  }, []);
  const podeEditar = me!.papel === "MASTER" || selecionado === me!.membroId;
  return { membros, selecionado, setSelecionado, podeEditar };
}

export default function MembroSelect({ membros, valor, onChange }: { membros: Membro[]; valor: string; onChange(id: string): void }) {
  if (membros.length <= 1) return null;
  return (
    <div className="chips-membros" role="tablist" aria-label="Profissional">
      {membros.map((m) => (
        <button key={m.id} id={`membro-${m.id}`} role="tab" aria-selected={m.id === valor}
                className={m.id === valor ? "on" : ""} onClick={() => onChange(m.id)}>
          {m.nome.split(" ")[0]}{m.euMesmo ? " (você)" : ""}
        </button>
      ))}
    </div>
  );
}
