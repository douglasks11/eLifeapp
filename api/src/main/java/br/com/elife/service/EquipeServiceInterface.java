package br.com.elife.service;

import br.com.elife.dto.request.CriarConviteRequest;
import br.com.elife.dto.response.ConvitePublicoResponse;
import br.com.elife.dto.response.ConviteResponse;
import br.com.elife.dto.response.EquipeResponse;
import br.com.elife.dto.response.MembroResponse;

import java.util.UUID;

public interface EquipeServiceInterface {
    EquipeResponse equipe(String sub);

    ConviteResponse convidar(String sub, CriarConviteRequest request);

    void cancelarConvite(String sub, UUID conviteId);

    void removerProfissional(String sub, UUID membroId);

    MembroResponse atualizarAtende(String sub, UUID membroId, boolean atende);

    ConvitePublicoResponse verConvite(String token);

    void aceitarConvite(String sub, String nome, String email, String token);
}
