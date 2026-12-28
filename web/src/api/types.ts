export type Papel = "MASTER" | "PROFISSIONAL";
export type Publico = "FEMININO" | "MASCULINO" | "UNISSEX";

/** Plano de fundo da página pública: uma cor pronta ou a foto do salão. */
export type Fundo = "PADRAO" | "ROSE" | "AREIA" | "MENTA" | "CEU" | "LAVANDA" | "GRAFITE" | "FOTO";

export interface Usuario { sub: string; nome: string; email: string }

export interface Salao {
  id: string; nome: string; slug: string; publico: Publico;
  telefone: string | null; endereco: string | null; cidade: string | null; uf: string | null;
  demo: boolean;
  fuso: string; antecedenciaMinHoras: number; antecedenciaMaxDias: number;
  capaUrl: string | null; fundo: Fundo; fundoUrl: string | null;
}

export interface Me {
  usuario: Usuario;
  papel: Papel | null;
  membroId: string | null;
  atende: boolean | null;
  salao: Salao | null;
  /** Foto do profissional na equipe. */
  fotoUrl: string | null;
  /** Foto da pessoa como cliente, vista pelos salões onde agenda. */
  contaFotoUrl: string | null;
  bio: string | null;
  /** Permissão SYSTEM_ADMIN: vê e mantém o sistema inteiro. */
  sistemaAdmin: boolean;
}

export interface Membro { id: string; nome: string; email: string | null; papel: Papel; atende: boolean; euMesmo: boolean; fotoUrl: string | null; bio: string | null }
export interface Convite { id: string; nome: string; email: string; status: string; expiraEm: string; link: string }
export interface Equipe { membros: Membro[]; convitesPendentes: Convite[]; limiteProfissionais: number; vagasRestantes: number }
export interface ConvitePublico { salaoNome: string; nome: string; email: string; valido: boolean; motivo: string | null }
export interface Cliente { id: string; nome: string; telefone: string | null; email: string | null; observacoes: string | null }
export interface DemoPersona { chave: string; nome: string; email: string | null; papel: Papel | null; descricao: string }

export type Categoria = "CORTE" | "BARBA" | "COLORACAO" | "QUIMICA" | "TRATAMENTO" | "PENTEADO" | "UNHAS" | "ESTETICA" | "OUTRO";
export interface Servico {
  id: string; membroId: string; nome: string; categoria: Categoria; descricao: string | null;
  duracaoMin: number; intervaloMin: number; precoCentavos: number; ativo: boolean; retornoDias: number | null;
}
/** diaSemana: 1 = segunda ... 7 = domingo; horários "HH:mm". */
export interface Faixa { diaSemana: number; inicio: string; fim: string }
export interface Jornada { membroId: string; faixas: Faixa[] }
export type TipoBloqueio = "FOLGA" | "FERIAS" | "CURSO" | "OUTRO";
export interface Bloqueio { id: string; membroId: string; tipo: TipoBloqueio; inicio: string; fim: string; motivo: string | null }

export type StatusAgendamento = "AGENDADO" | "CONFIRMADO" | "CONCLUIDO" | "CANCELADO" | "FALTOU";
export interface Agendamento {
  id: string; membroId: string; membroNome: string; clienteId: string; clienteNome: string; clienteTelefone: string | null;
  servicoId: string; servicoNome: string; duracaoMin: number; precoCentavos: number;
  inicio: string; fim: string; fimOcupado: string; status: StatusAgendamento; origem: "PAINEL" | "LINK";
  encaixe: boolean; observacoes: string | null; descontoCentavos: number; cupomCodigo: string | null;
}
export interface FaixaMembro { membroId: string; diaSemana: number; inicio: string; fim: string }
export interface AgendaDados {
  de: string; ate: string; membros: Membro[]; jornadas: FaixaMembro[]; bloqueios: Bloqueio[]; agendamentos: Agendamento[];
}
export interface Disponibilidade { data: string; membroId: string; servicoId: string; horarios: string[] }

export interface SalaoPublico {
  nome: string; slug: string; publico: Publico; telefone: string | null; endereco: string | null; cidade: string | null; uf: string | null;
  antecedenciaMinHoras: number; antecedenciaMaxDias: number;
  profissionais: { id: string; nome: string; fotoUrl: string | null; bio: string | null; servicos: { id: string; nome: string; categoria: Categoria; descricao: string | null; duracaoMin: number; precoCentavos: number }[] }[];
  fidelidade: { nome: string; visitas: number; tipo: TipoDesconto; valor: number } | null;
  capaUrl: string | null; fundo: Fundo; fundoUrl: string | null;
}
export interface DiaDisponivel { data: string; livres: number }
export interface AgendamentoPublico {
  token: string; salaoNome: string; salaoSlug: string; salaoTelefone: string | null; servicoNome: string; profissionalNome: string;
  precoCentavos: number; inicio: string; fim: string; status: StatusAgendamento; podeCancelar: boolean; cancelavelAte: string;
  servicoId: string; membroId: string; descontoCentavos: number; cupomCodigo: string | null; cartao: CartaoFidelidade | null;
}

export type ComoConheceu = "INSTAGRAM" | "INDICACAO" | "GOOGLE" | "WHATSAPP" | "PASSANTE" | "OUTRO";
export interface ClienteResumo {
  id: string; nome: string; telefone: string | null; email: string | null; etiquetas: string[]; aceitaMensagens: boolean;
  dataNascimento: string | null; visitas: number; gastoCentavos: number; ticketMedioCentavos: number;
  primeiraVisita: string | null; ultimaVisita: string | null; proximo: string | null; faltas: number;
  frequenciaDias: number | null; diasSemVir: number | null; profissionalPreferido: string | null;
  fotoUrl: string | null;
}
export interface Segmento {
  chave: string; titulo: string; descricao: string; mensagem: string;
  clientes: { id: string; nome: string; telefone: string | null; aceitaMensagens: boolean; motivo: string; servico: string | null; fotoUrl: string | null }[];
}
export interface FichaCliente {
  resumo: ClienteResumo; observacoes: string | null; comoConheceu: ComoConheceu | null; cuidados: string | null;
  cuidadosConsentidoEm: string | null; retorno: { servicoNome: string; previstoEm: string } | null;
  historico: { id: string; inicio: string; servicoNome: string; profissional: string; precoCentavos: number; status: StatusAgendamento; origem: "PAINEL" | "LINK" }[];
  notas: { id: string; autorNome: string; texto: string; criadoEm: string; podeApagar: boolean }[];
}

// ---------------------------------------------------------------- cupons e fidelidade
export type TipoDesconto = "PERCENTUAL" | "VALOR";
export type CorCupom = "VINHO" | "CORAL" | "DOURADO" | "VERDE" | "AZUL" | "PRETO";
export type SituacaoCupom = "ATIVO" | "PAUSADO" | "PROGRAMADO" | "VENCIDO" | "ESGOTADO";
export interface CupomDados {
  codigo: string; descricao: string | null; tipo: TipoDesconto; valor: number; validoDe: string | null; validoAte: string | null;
  limiteUsos: number | null; limitePorCliente: number | null; minimoCentavos: number | null; categorias: Categoria[];
  diasSemana: number[]; soPrimeiraVisita: boolean; cor: CorCupom; ativo: boolean;
}
export interface Cupom extends CupomDados {
  id: string; origem: "MANUAL" | "FIDELIDADE"; usos: number; descontoTotalCentavos: number; situacao: SituacaoCupom;
}
export interface CupomAplicado { codigo: string; descricao: string | null; precoOriginalCentavos: number; descontoCentavos: number; precoFinalCentavos: number }
export interface FidelidadeDados {
  ativo: boolean; nome: string; visitas: number; tipo: TipoDesconto; valor: number; validadeDias: number; minimoCentavos: number; contaDesde: string;
}
export interface Fidelidade extends FidelidadeDados {
  premiosEmitidos: number; premiosUsados: number;
  pertos: { clienteId: string; nome: string; telefone: string | null; carimbos: number }[];
}
export interface CartaoFidelidade {
  ativo: boolean; nome: string; visitas: number; carimbos: number; tipo: TipoDesconto; valor: number;
  premios: { codigo: string; tipo: TipoDesconto; valor: number; validoAte: string | null; usado: boolean; vencido: boolean }[];
}

// ---------------------------------------------------------------- administração do sistema
export interface Pagina<T> { itens: T[]; total: number }
export interface AdminResumo {
  numeros: {
    saloes: number; saloes30d: number; saloesAtivos: number; clientes: number; cadastros: number; clientesMaisDeUmSalao: number;
    contas: number; contas30d: number; profissionais: number; agendamentos: number; agendamentos30d: number; peloLink30d: number;
    faltas30d: number; valorConcluido30dCentavos: number;
  };
  estados: { regiao: string; uf: string | null; saloes: number; clientes: number }[];
  meses: { mes: string; agendamentos: number; saloes: number; contas: number }[];
  problemaFotos: string | null;
}
export interface AdminSalao {
  id: string; nome: string; slug: string; telefone: string | null; cidade: string | null; uf: string | null; criadoEm: string;
  masterNome: string | null; masterEmail: string | null; profissionais: number; clientes: number; agendamentos30d: number; ultimoAgendamento: string | null;
}
export interface AdminCliente {
  nome: string; telefone: string | null; temConta: boolean; visitas: number; ultimoAgendamento: string | null;
  saloes: { id: string; nome: string; visitas: number }[];
}
export interface AdminConta {
  id: string; nome: string | null; email: string | null; sistemaAdmin: boolean; papel: Papel | null; salaoId: string | null; salaoNome: string | null;
  cadastrosDeCliente: number; criadoEm: string; ultimoAcesso: string | null; excluidoEm: string | null;
}
