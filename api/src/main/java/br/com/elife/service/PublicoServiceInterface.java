package br.com.elife.service;

import br.com.elife.dto.request.AgendamentoPublicoRequest;
import br.com.elife.dto.request.ValidarCupomRequest;
import br.com.elife.dto.response.CupomAplicadoResponse;
import br.com.elife.dto.response.AgendamentoPublicoResponse;
import br.com.elife.dto.response.DiaDisponivelResponse;
import br.com.elife.dto.response.DisponibilidadeResponse;
import br.com.elife.dto.response.SalaoPublicoResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface PublicoServiceInterface {
    SalaoPublicoResponse salao(String slug);

    List<DiaDisponivelResponse> dias(String slug, UUID servicoId, LocalDate de, int quantos);

    DisponibilidadeResponse horarios(String slug, UUID servicoId, LocalDate data);

    /** usuarioSub/nome/email vêm do token quando o cliente está logado; senão são null. */
    AgendamentoPublicoResponse agendar(String slug, AgendamentoPublicoRequest request, String usuarioSub, String email);

    AgendamentoPublicoResponse verPorToken(String token, String usuarioSub);

    /** Prévia do desconto no link público (procura o cliente pelo login ou telefone). */
    CupomAplicadoResponse validarCupom(String slug, ValidarCupomRequest r, String usuarioSub);

    AgendamentoPublicoResponse cancelarPorToken(String token);

    List<AgendamentoPublicoResponse> doUsuario(String usuarioSub);
}
