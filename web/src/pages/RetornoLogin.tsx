import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthProvider";
import BotoesConta from "../components/BotoesConta";

/** Volta do Casdoor: troca o código pela sessão e segue para onde a pessoa queria ir. */
export default function RetornoLogin() {
  const { concluirLogin } = useAuth();
  const nav = useNavigate();
  const [falhou, setFalhou] = useState(false);

  useEffect(() => {
    let ativo = true;
    concluirLogin()
      .then((de) => { if (ativo) nav(de, { replace: true }); })
      .catch(() => { if (ativo) setFalhou(true); });
    return () => { ativo = false; };
  }, [concluirLogin, nav]);

  if (!falhou) return <div className="splash">elifee</div>;
  return (
    <div className="pagina estreita">
      <div className="cartao convite">
        <h1>Não deu para entrar</h1>
        <p>O link de entrada expirou ou já foi usado. Tente de novo.</p>
        <BotoesConta />
      </div>
    </div>
  );
}
