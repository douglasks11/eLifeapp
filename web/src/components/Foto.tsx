import { useRef, useState } from "react";
import { api } from "../api/client";
import { iniciais } from "./ui";

/** Foto redonda; sem foto (ou se a imagem falhar) mostra as iniciais. */
export function Avatar({ nome, foto, classe = "" }: { nome: string; foto?: string | null; classe?: string }) {
  const [falhou, setFalhou] = useState(false);
  if (foto && !falhou) {
    return <img className={`avatar foto ${classe}`} src={foto} alt="" onError={() => setFalhou(true)} />;
  }
  return <span className={`avatar ${classe}`}>{iniciais(nome)}</span>;
}

const LADO = 512;

/**
 * Recorta o centro em quadrado, reduz para 512 px e regrava em JPEG.
 * Fica leve (dezenas de KB) e sai sem os metadados da câmera (inclusive localização).
 */
async function prepararFoto(arquivo: File): Promise<Blob> {
  let img: ImageBitmap;
  try {
    img = await createImageBitmap(arquivo);
  } catch {
    throw new Error("Não deu para abrir essa imagem. Use uma foto JPG ou PNG.");
  }
  const lado = Math.min(img.width, img.height);
  const canvas = document.createElement("canvas");
  canvas.width = canvas.height = Math.min(LADO, lado);
  const ctx = canvas.getContext("2d")!;
  ctx.drawImage(img, (img.width - lado) / 2, (img.height - lado) / 2, lado, lado, 0, 0, canvas.width, canvas.height);
  img.close();
  const blob = await new Promise<Blob | null>((ok) => canvas.toBlob(ok, "image/jpeg", 0.85));
  if (!blob) throw new Error("Não deu para preparar a foto.");
  return blob;
}

interface Props {
  alvo: "MEMBRO" | "CLIENTE";
  id: string;
  nome: string;
  foto: string | null;
  /** Endpoint que confirma (PUT) e remove (DELETE) a foto. */
  caminho: string;
  onMudou(fotoUrl: string | null): void;
  classe?: string;
}

/** Foto com botões de trocar e remover. O arquivo vai direto do navegador para o S3, por URL pré-assinada. */
export function EnviarFoto({ alvo, id, nome, foto, caminho, onMudou, classe = "grande" }: Props) {
  const input = useRef<HTMLInputElement>(null);
  const [estado, setEstado] = useState<"parado" | "enviando">("parado");
  const [erro, setErro] = useState<string | null>(null);

  async function escolher(arquivo: File | undefined) {
    if (!arquivo) return;
    setErro(null);
    setEstado("enviando");
    try {
      const blob = await prepararFoto(arquivo);
      const up = await api<{ key: string; uploadUrl: string; contentType: string }>("/v1/salao/fotos/upload-url", {
        method: "POST", body: { alvo, id, contentType: blob.type, tamanhoBytes: blob.size },
      });
      const envio = await fetch(up.uploadUrl, { method: "PUT", headers: { "Content-Type": up.contentType }, body: blob })
        .catch(() => null);
      if (!envio?.ok) throw new Error("O envio da foto falhou. Confira a conexão e tente de novo.");
      const r = await api<{ fotoUrl: string }>(caminho, { method: "PUT", body: { key: up.key } });
      onMudou(r.fotoUrl);
    } catch (e) {
      setErro((e as Error).message);
    } finally {
      setEstado("parado");
      if (input.current) input.current.value = "";
    }
  }

  async function remover() {
    setErro(null);
    try {
      await api(caminho, { method: "DELETE" });
      onMudou(null);
    } catch (e) {
      setErro((e as Error).message);
    }
  }

  return (
    <div className="enviar-foto">
      <button type="button" className="foto-botao" onClick={() => input.current?.click()} disabled={estado === "enviando"}
              aria-label={foto ? `Trocar a foto de ${nome}` : `Colocar foto de ${nome}`}>
        <Avatar nome={nome} foto={foto} classe={classe} />
        <span className="foto-camera" aria-hidden="true">
          {estado === "enviando" ? "…" : (
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M4 8h3l2-3h6l2 3h3v11H4z" /><circle cx="12" cy="13" r="3.5" />
            </svg>
          )}
        </span>
      </button>
      <div className="foto-acoes">
        <button type="button" className="link" onClick={() => input.current?.click()} disabled={estado === "enviando"}>
          {estado === "enviando" ? "Enviando…" : foto ? "Trocar foto" : "Colocar foto"}
        </button>
        {foto && estado === "parado" && <button type="button" className="link perigo" onClick={remover}>Remover</button>}
      </div>
      <input ref={input} type="file" accept="image/jpeg,image/png,image/webp" hidden
             onChange={(e) => escolher(e.target.files?.[0])} />
      {erro && <p className="erro">{erro}</p>}
    </div>
  );
}
