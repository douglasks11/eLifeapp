import { useEffect } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "../auth/AuthProvider";
import BotoesConta from "../components/BotoesConta";

const PASSOS = [
  ["Cadastre serviços e horários", "Cada profissional coloca os próprios serviços, com duração e preço, e a jornada da semana com pausa para o almoço, folgas e cursos."],
  ["Divulgue seu link", "Seu salão ganha um endereço próprio. Coloque na bio do Instagram, no status do WhatsApp e no Google."],
  ["O cliente marca sozinho", "Ele escolhe o profissional, o serviço e um horário livre de verdade. Você só vê o agendamento aparecer na agenda."],
];

const RECURSOS: [string, string, boolean?][] = [
  ["Agenda compartilhada", "Uma coluna por profissional, no computador ou no celular. O dono vê todos, e cada profissional vê a própria agenda."],
  ["Agendamento online 24h", "O link do salão mostra só os horários que cabem de verdade, já descontando pausas, folgas e outros clientes."],
  ["Sem horário duplicado", "Dois clientes nunca ficam no mesmo horário com o mesmo profissional, mesmo marcando ao mesmo tempo."],
  ["Tempo de limpeza", "Defina o intervalo entre um atendimento e outro para arrumar a bancada e esterilizar o material."],
  ["Encaixe quando precisar", "Abra um horário fora da grade ou por cima de outro, com um aviso antes de confirmar."],
  ["Lembrete pelo WhatsApp", "Um toque abre a conversa com a mensagem de lembrete pronta. Confirme o cliente e diminua as faltas."],
  ["Cancelamento com prazo", "O cliente cancela pelo próprio link até o prazo que você definir, e o horário volta a ficar livre."],
  ["Lembretes automáticos", "Mensagem automática na véspera, sem você precisar enviar.", true],
  ["Caixa, comissões e relatórios", "Feche a comanda, veja quanto cada profissional tem a receber, o faturamento e os clientes que sumiram.", true],
];

const PAPEIS = [
  ["Dono do salão", "Vê a agenda de todo mundo, agenda por qualquer profissional, convida até 2 profissionais e configura o salão. Se também atende, tem a própria coluna."],
  ["Profissional", "Cuida da própria agenda e dos próprios serviços, monta a jornada e marca folgas. Não mexe na agenda dos colegas."],
  ["Cliente", "Marca pelo link sem baixar aplicativo e sem criar conta. Recebe um link para ver ou cancelar o horário."],
];

const PERGUNTAS = [
  ["Preciso instalar algum aplicativo?", "Não. O elifee funciona no navegador do celular e do computador, e o cliente também não precisa instalar nada."],
  ["Serve para barbearia?", "Sim. Ele foi pensado para salões femininos, barbearias e salões unissex."],
  ["Quantas pessoas podem usar?", "Um dono e até 2 profissionais por salão. O dono pode atender também ou só administrar."],
  ["O cliente precisa criar conta?", "Não. Basta o nome e o WhatsApp. Se ele já for cliente, o agendamento entra no cadastro dele pelo número."],
  ["E se eu precisar encaixar alguém?", "No painel, você pode marcar fora da grade ou por cima de outro horário. O app avisa do conflito e pede confirmação."],
  ["Como evito que o cliente marque em cima da hora?", "Você define a antecedência mínima (por exemplo, 2 horas) e até quantos dias à frente o link aceita agendamentos."],
];

/** Página de apresentação do elifee para quem ainda não entrou. */
export default function Landing() {
  const { demoDisponivel } = useAuth();
  useEffect(() => {
    const antes = document.title;
    document.title = "elifee: agenda online para salão de beleza e barbearia";
    return () => { document.title = antes; };
  }, []);

  return (
    <div className="lp">
      <header className="lp-nav">
        <div className="lp-in">
          <Link to="/" className="lp-logo">elifee</Link>
          <nav aria-label="Seções">
            <a href="#como-funciona">Como funciona</a>
            <a href="#recursos">Recursos</a>
            <a href="#perguntas">Perguntas</a>
          </nav>
          <Link to="/entrar" className="btn sec">Entrar</Link>
        </div>
      </header>

      <section className="lp-hero">
        <div className="lp-in">
          <div className="lp-hero-txt">
            <p className="lp-selo">Para salões, barbearias e espaços unissex</p>
            <h1>Agenda do salão, sem caderninho.</h1>
            <p className="lp-sub">Seus clientes marcam sozinhos pelo link, sua equipe vê a agenda no celular e você para de responder “tem horário hoje?” o dia inteiro.</p>
            <div className="lp-ctas">
              <Link to="/entrar" className="btn">Criar conta</Link>
              {demoDisponivel && <Link to="/s/studio-demo" className="btn sec">Ver um salão de exemplo</Link>}
            </div>
            <p className="lp-nota">Sem instalar nada. Funciona no navegador do celular e do computador.</p>
          </div>
          <div className="lp-hero-img" aria-hidden="true">
            <div className="lp-tela"><img src="/landing/agenda.webp" alt="" width="1280" height="720" /></div>
            <div className="lp-cel"><img src="/landing/celular.webp" alt="" width="390" height="780" /></div>
          </div>
        </div>
      </section>

      <section className="lp-faixa">
        <div className="lp-in">
          <p><b>1 dono + 2 profissionais</b> por salão</p>
          <p><b>Link próprio</b> para os clientes marcarem</p>
          <p><b>Zero</b> horário duplicado</p>
        </div>
      </section>

      <section id="como-funciona" className="lp-sec">
        <div className="lp-in">
          <h2>Como funciona</h2>
          <ol className="lp-passos">
            {PASSOS.map(([t, d], i) => (
              <li key={t}><span className="num">{i + 1}</span><h3>{t}</h3><p>{d}</p></li>
            ))}
          </ol>
        </div>
      </section>

      <section id="recursos" className="lp-sec lp-claro">
        <div className="lp-in">
          <h2>Tudo o que a agenda do salão precisa</h2>
          <p className="lp-lead">Feito a partir do dia a dia de quem atende: pausa para o almoço, tempo de limpeza, encaixe e cliente que esquece o horário.</p>
          <div className="lp-recursos">
            {RECURSOS.map(([t, d, breve]) => (
              <article key={t} className={breve ? "breve" : ""}>
                <h3>{t}{breve && <span className="tag">Em breve</span>}</h3>
                <p>{d}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="lp-sec">
        <div className="lp-in">
          <h2>Cada um vê o que precisa</h2>
          <div className="lp-papeis">
            {PAPEIS.map(([t, d]) => (
              <article key={t}><h3>{t}</h3><p>{d}</p></article>
            ))}
          </div>
        </div>
      </section>

      <section id="perguntas" className="lp-sec lp-claro">
        <div className="lp-in lp-faq">
          <h2>Perguntas frequentes</h2>
          <div>
            {PERGUNTAS.map(([q, r]) => (
              <details key={q}><summary>{q}</summary><p>{r}</p></details>
            ))}
          </div>
        </div>
      </section>

      <section className="lp-final">
        <div className="lp-in">
          <h2>Comece pelo seu salão</h2>
          <p>Crie sua conta, cadastre os serviços e mande o link para os clientes.</p>
          <BotoesConta />
        </div>
      </section>

      <footer className="lp-rodape">
        <div className="lp-in">
          <span className="lp-logo">elifee</span>
          <span>Agenda online para salões de beleza e barbearias.</span>
        </div>
      </footer>
    </div>
  );
}
