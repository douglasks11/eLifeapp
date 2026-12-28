import { useRef, useState } from "react";
import { api } from "../api/client";
import { iniciais } from "./ui";

/** Foto redonda; sem foto (ou se a imagem falhar) mostra as iniciais. */
export function Avatar({ nome, foto, classe = "" }: { nome: string; foto?: string | null; classe?: string }) {
  const [falhou, setFalhou] = useState<string | null>(null);
  if (foto && falhou !== foto) {
    return <img className={`avatar foto ${classe}`} src={foto} alt="" onError={() => setFalhou(foto)} />;
  }
  return <span className={`avatar ${classe}`}>{iniciais(nome)}</span>;
}

async function abrir(arquivo: File): Promise<ImageBitmap | HTMLImageElement> {
  try {
    return await createImageBitmap(arquivo);
  } catch {
    // Alguns navegadores só abrem certos arquivos pela tag <img>.
    const img = new Image();
    const url = URL.createObjectURL(arquivo);
    try {
      img.src = url;
      await img.decode();
      return img;
    } catch {
      throw new Error("Não deu para abrir essa imagem. Use uma foto JPG ou PNG.");
    } finally {
      URL.revokeObjectURL(url);
    }
  }
}

/**
 * Reduz a foto e regrava em JPEG: fica leve e sai sem os metadados da câmera (inclusive localização).
 * quadrada = recorta o centro (foto de rosto); senão mantém a proporção (capa e fundo).
 */
export async function prepararFoto(arquivo: File, ladoMaior: number, quadrada: boolean): Promise<Blob> {
  const img = await abrir(arquivo);
  const w = quadrada ? Math.min(img.width, img.height) : img.width;
  const h = quadrada ? w : img.height;
  const escala = Math.min(1, ladoMaior / Math.max(w, h));
  const canvas = document.createElement("canvas");
  canvas.width = Math.max(1, Math.round(w * escala));
  canvas.height = Math.max(1, Math.round(h * escala));
  const ctx = canvas.getContext("2d")!;
  // JPEG não tem transparência: sem isto, um PNG transparente ficaria com fundo preto.
  ctx.fillStyle = "#fff";
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  ctx.drawImage(img, (img.width - w) / 2, (img.height - h) / 2, w, h, 0, 0, canvas.width, canvas.height);
  if ("close" in img) img.close();
  const blob = await new Promise<Blob | null>((ok) => canvas.toBlob(ok, "image/jpeg", 0.85));
  if (!blob) throw new Error("Não deu para preparar a foto.");
  return blob;
}

interface Props {
  nome: string;
  foto: string | null;
  /** Endpoint que recebe (PUT) e remove (DELETE) a foto. */
  caminho: string;
  onMudou(fotoUrl: string | null): void;
  classe?: string;
}

/** Foto com botões de trocar e remover. */
export function EnviarFoto({ nome, foto, caminho, onMudou, classe = "grande" }: Props) {
  const input = useRef<HTMLInputElement>(null);
  const [estado, setEstado] = useState<"parado" | "enviando">("parado");
  const [erro, setErro] = useState<string | null>(null);

  async function escolher(arquivo: File | undefined) {
    if (!arquivo) return;
    setErro(null);
    setEstado("enviando");
    try {
      const r = await api<{ fotoUrl: string }>(caminho, { method: "PUT", body: await prepararFoto(arquivo, 512, true) });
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
