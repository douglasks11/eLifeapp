import { useState } from "react";
import { useAuth } from "../auth/AuthProvider";

/** Criar conta e Entrar: os dois levam ao Casdoor e voltam para `de`. */
export default function BotoesConta({ de = "/" }: { de?: string }) {
  const { entrar, criarConta } = useAuth();
  const [indo, setIndo] = useState(false);
  const [erro, setErro] = useState(false);

  async function ir(acao: (de?: string) => Promise<void>) {
    setIndo(true);
    setErro(false);
    try {
      await acao(de);
    } catch {
      setErro(true);
      setIndo(false);
    }
  }

  return (
    <>
      <div className="botoes-conta">
        <button className="btn" disabled={indo} onClick={() => ir(criarConta)}>Criar conta</button>
        <button className="btn sec" disabled={indo} onClick={() => ir(entrar)}>Já tenho conta</button>
      </div>
      {erro && <p className="erro">O login está fora do ar. Tente de novo em instantes.</p>}
    </>
  );
}
