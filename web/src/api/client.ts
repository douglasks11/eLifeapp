const BASE = import.meta.env.VITE_API_URL ?? "http://localhost:8085";

export class ApiError extends Error {
  constructor(public status: number, public codigo: string, mensagem: string) {
    super(mensagem);
  }
}

let tokenProvider: () => Promise<string | null> = async () => null;
let onUnauthorized: () => Promise<void> = async () => {};

/** O AuthProvider registra aqui de onde vem o token e o que fazer num 401. */
export function configurarAuth(provider: () => Promise<string | null>, unauthorized: () => Promise<void>) {
  tokenProvider = provider;
  onUnauthorized = unauthorized;
}

/** body Blob (foto) vai como está; o resto vai em JSON. */
export async function api<T>(path: string, init: { method?: string; body?: unknown } = {}): Promise<T> {
  const headers: Record<string, string> = {};
  const token = await tokenProvider();
  if (token) headers.Authorization = `Bearer ${token}`;
  const arquivo = init.body instanceof Blob ? init.body : null;
  if (init.body !== undefined) headers["Content-Type"] = arquivo ? arquivo.type : "application/json";

  let res: Response;
  try {
    res = await fetch(BASE + path, {
      method: init.method ?? "GET",
      headers,
      body: arquivo ?? (init.body !== undefined ? JSON.stringify(init.body) : undefined),
    });
  } catch {
    throw new ApiError(0, "sem_conexao", "Não foi possível falar com a API. Ela está rodando?");
  }

  if (res.status === 401) {
    await onUnauthorized();
    throw new ApiError(401, "nao_autenticado", "Sua sessão expirou. Entre novamente.");
  }
  if (res.status === 204) return undefined as T;

  const data = await res.json().catch(() => null);
  if (!res.ok) {
    // Erros de validação do Hibernate Validator vêm como { violations: [{ message }] }.
    const violacao = data?.violations?.[0]?.message;
    throw new ApiError(res.status, data?.erro ?? "erro", data?.mensagem ?? violacao ?? `Erro ${res.status}`);
  }
  return data as T;
}
