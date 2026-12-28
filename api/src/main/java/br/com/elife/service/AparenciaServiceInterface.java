package br.com.elife.service;

import br.com.elife.dto.response.SalaoResponse;

public interface AparenciaServiceInterface {
    SalaoResponse definirCapa(String sub, byte[] imagem);

    SalaoResponse removerCapa(String sub);

    SalaoResponse escolherFundo(String sub, String fundo);

    SalaoResponse definirFotoFundo(String sub, byte[] imagem);

    SalaoResponse removerFotoFundo(String sub);
}
