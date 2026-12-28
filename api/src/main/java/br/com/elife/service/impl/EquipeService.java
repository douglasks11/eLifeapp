package br.com.elife.service.impl;

import br.com.elife.dto.request.CriarConviteRequest;
import br.com.elife.dto.response.*;
import br.com.elife.entity.ConviteEntity;
import br.com.elife.entity.MembroEntity;
import br.com.elife.entity.SalaoEntity;
import br.com.elife.exception.NaoEncontradoException;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.agenda.AgendaCore;
import br.com.elife.repository.AgendamentoRepositoryInterface;
import br.com.elife.repository.ConviteRepositoryInterface;
import br.com.elife.repository.MembroRepositoryInterface;
import br.com.elife.repository.SalaoRepositoryInterface;
import br.com.elife.repository.support.JdbcRunner;
import br.com.elife.service.AcessoService;
import br.com.elife.service.EquipeServiceInterface;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

/**
 * Equipe do salão: 1 master + até N profissionais (N = elife.limites.profissionais-por-salao).
 * Convites pendentes também ocupam vaga, para o master não convidar mais gente do que cabe.
 */
@ApplicationScoped
@Slf4j
public class EquipeService implements EquipeServiceInterface {

    @jakarta.inject.Inject
    br.com.elife.repository.UsuarioRepositoryInterface usuarios;
    @jakarta.inject.Inject
    br.com.elife.storage.FotoStorage fotos;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final JdbcRunner jdbc;
    private final SalaoRepositoryInterface saloes;
    private final MembroRepositoryInterface membros;
    private final ConviteRepositoryInterface convites;
    private final AcessoService acesso;
    private final AgendamentoRepositoryInterface agendamentos;
    private final int limiteProfissionais;
    private final int validadeDias;
    private final String webUrl;

    @Inject
    public EquipeService(JdbcRunner jdbc, SalaoRepositoryInterface saloes, MembroRepositoryInterface membros,
                         ConviteRepositoryInterface convites, AcessoService acesso,
                         AgendamentoRepositoryInterface agendamentos,
                         @ConfigProperty(name = "elife.limites.profissionais-por-salao") int limiteProfissionais,
                         @ConfigProperty(name = "elife.convite.validade-dias") int validadeDias,
                         @ConfigProperty(name = "elife.web-url") String webUrl) {
        this.jdbc = jdbc;
        this.saloes = saloes;
        this.membros = membros;
        this.convites = convites;
        this.acesso = acesso;
        this.agendamentos = agendamentos;
        this.limiteProfissionais = limiteProfissionais;
        this.validadeDias = validadeDias;
        this.webUrl = webUrl;
    }

    @Override
    public EquipeResponse equipe(String sub) {
        MembroEntity eu = acesso.membroObrigatorio(sub);
        List<MembroEntity> lista = membros.listarDoSalao(eu.getSalaoId());
        long profissionais = lista.stream().filter(m -> !m.isMaster()).count();
        List<ConviteResponse> pendentes = convites.listarPendentes(eu.getSalaoId()).stream()
                .map(this::toResponse).toList();
        int vagas = (int) Math.max(0, limiteProfissionais - profissionais - pendentes.size());
        return new EquipeResponse(
                lista.stream().map(m -> MembroResponse.de(m, sub, fotos.urlLeitura(m.getFotoKey()))).toList(),
                eu.isMaster() ? pendentes : List.of(),
                limiteProfissionais, vagas);
    }

    @Override
    public ConviteResponse convidar(String sub, CriarConviteRequest r) {
        MembroEntity master = acesso.masterObrigatorio(sub);
        ConviteEntity criado = jdbc.inTransaction(c -> {
            saloes.travarPorId(c, master.getSalaoId());
            long ocupadas = membros.contarProfissionais(c, master.getSalaoId())
                    + convites.contarPendentes(c, master.getSalaoId());
            if (ocupadas >= limiteProfissionais) {
                throw limiteAtingido();
            }
            return convites.inserir(c, ConviteEntity.builder()
                    .salaoId(master.getSalaoId())
                    .nome(r.nome().trim())
                    .email(r.email().trim().toLowerCase())
                    .token(novoToken())
                    .criadoPorSub(sub)
                    .expiraEm(OffsetDateTime.now().plusDays(validadeDias))
                    .build());
        });
        log.info("[EQUIPE_SVC] Convite criado salao={} email={}", master.getSalaoId(), criado.getEmail());
        return toResponse(criado);
    }

    @Override
    public void cancelarConvite(String sub, UUID conviteId) {
        MembroEntity master = acesso.masterObrigatorio(sub);
        if (!convites.cancelar(conviteId, master.getSalaoId())) {
            throw new NaoEncontradoException("Convite pendente não encontrado.");
        }
    }

    @Override
    public void removerProfissional(String sub, UUID membroId) {
        MembroEntity master = acesso.masterObrigatorio(sub);
        SalaoEntity salao = saloes.buscarPorId(master.getSalaoId());
        long futuros = agendamentos.futurosDoMembro(membroId, AgendaCore.agora(salao));
        if (futuros > 0) {
            throw new RegraNegocioException("profissional_com_agenda",
                    "Esse profissional tem " + futuros + " agendamento(s) futuros. Cancele ou passe para outra pessoa antes de remover.");
        }
        MembroEntity alvo = membros.buscarPorIdNoSalao(membroId, master.getSalaoId());
        if (!membros.removerProfissional(membroId, master.getSalaoId())) {
            throw new NaoEncontradoException("Profissional não encontrado neste salão.");
        }
        if (alvo != null) fotos.apagar(alvo.getFotoKey());
        log.info("[EQUIPE_SVC] Profissional removido salao={} membro={}", master.getSalaoId(), membroId);
    }

    @Override
    public MembroResponse atualizarAtende(String sub, UUID membroId, boolean atende) {
        MembroEntity master = acesso.masterObrigatorio(sub);
        MembroEntity m = membros.atualizarAtende(membroId, master.getSalaoId(), atende);
        if (m == null) {
            throw new NaoEncontradoException("Membro não encontrado neste salão.");
        }
        return MembroResponse.de(m, sub, fotos.urlLeitura(m.getFotoKey()));
    }

    @Override
    public ConvitePublicoResponse verConvite(String token) {
        ConviteEntity cv = convites.buscarPorToken(token);
        if (cv == null) {
            throw new NaoEncontradoException("Convite não encontrado.");
        }
        SalaoEntity salao = saloes.buscarPorId(cv.getSalaoId());
        String motivo = motivoInvalido(cv);
        return new ConvitePublicoResponse(salao.getNome(), cv.getNome(), cv.getEmail(), motivo == null, motivo);
    }

    @Override
    public void aceitarConvite(String sub, String nome, String email, String token) {
        usuarios.registrarAcesso(sub, nome, email); // conta excluída não entra em equipe
        jdbc.inTransaction(c -> {
            ConviteEntity cv = convites.travarPorToken(c, token);
            if (cv == null) {
                throw new NaoEncontradoException("Convite não encontrado.");
            }
            String motivo = motivoInvalido(cv);
            if (motivo != null) {
                throw new RegraNegocioException("convite_invalido", motivo);
            }
            if (membros.buscarPorSub(c, sub) != null) {
                throw new RegraNegocioException("ja_tem_salao", "Sua conta já está vinculada a um salão.");
            }
            saloes.travarPorId(c, cv.getSalaoId());
            if (membros.contarProfissionais(c, cv.getSalaoId()) >= limiteProfissionais) {
                throw limiteAtingido();
            }
            membros.inserir(c, MembroEntity.builder()
                    .salaoId(cv.getSalaoId()).usuarioSub(sub)
                    .nome(nome != null ? nome : cv.getNome())
                    .email(email != null ? email : cv.getEmail())
                    .papel(MembroEntity.PROFISSIONAL).atende(true).build());
            convites.marcarAceito(c, cv.getId(), sub);
            log.info("[EQUIPE_SVC] Convite aceito salao={} sub={}", cv.getSalaoId(), sub);
            return null;
        });
    }

    private String motivoInvalido(ConviteEntity cv) {
        if (ConviteEntity.ACEITO.equals(cv.getStatus())) return "Este convite já foi usado.";
        if (ConviteEntity.CANCELADO.equals(cv.getStatus())) return "Este convite foi cancelado pelo salão.";
        if (!cv.isUtilizavel()) return "Este convite expirou. Peça um novo ao salão.";
        return null;
    }

    private RegraNegocioException limiteAtingido() {
        return new RegraNegocioException("limite_profissionais",
                "O salão já tem " + limiteProfissionais + " profissionais (contando convites pendentes). "
                        + "Remova um profissional ou cancele um convite para liberar a vaga.");
    }

    private ConviteResponse toResponse(ConviteEntity cv) {
        return new ConviteResponse(cv.getId(), cv.getNome(), cv.getEmail(), cv.getStatus(), cv.getExpiraEm(),
                webUrl + "/convite/" + cv.getToken());
    }

    private static String novoToken() {
        byte[] b = new byte[24];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
