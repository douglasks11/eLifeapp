import { useEffect, useState } from "react";

/** true em telas largas (computador). No celular as telas mostram menos coisa de cara. */
export function useLargo(minimo = 801) {
  const q = `(min-width: ${minimo}px)`;
  const [largo, setLargo] = useState(() => matchMedia(q).matches);
  useEffect(() => {
    const m = matchMedia(q);
    const f = () => setLargo(m.matches);
    m.addEventListener("change", f);
    return () => m.removeEventListener("change", f);
  }, [q]);
  return largo;
}
