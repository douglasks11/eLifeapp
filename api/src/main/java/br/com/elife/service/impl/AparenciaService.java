package br.com.elife.service.impl;

import br.com.elife.dto.response.SalaoResponse;
import br.com.elife.entity.SalaoEntity;
import br.com.elife.exception.RegraNegocioException;
import br.com.elife.repository.SalaoRepositoryInterface;
import br.com.elife.service.AcessoService;
import br.com.elife.service.AparenciaServiceInterface;
import br.com.elife.storage.FotoStorage;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/** Capa e plano de fundo da página pública. Só o master mexe. */
@ApplicationScoped
public class AparenciaService implements AparenciaServiceInterface {

    private final AcessoService acesso;
    private final SalaoRepositoryInterface saloes;
    private final FotoStorage fotos;

    @Inject
    public AparenciaService(AcessoService acesso, SalaoRepositoryInterface saloes, FotoStorage fotos) {
        this.acesso = acesso;
        this.saloes = saloes;
        this.fotos = fotos;
    }

    @Override
    public SalaoResponse definirCapa(String sub, byte[] imagem) {
        SalaoEntity s = meuSalao(sub);
        String antiga = s.getCapaKey();
        s.setCapaKey(fotos.guardar(FotoStorage.prefixoAparencia(s.getId()), imagem));
        return salvar(s, antiga);
    }

    @Override
    public SalaoResponse removerCapa(String sub) {
        SalaoEntity s = meuSalao(sub);
        String antiga = s.getCapaKey();
        s.setCapaKey(null);
        return salvar(s, antiga);
    }

    @Override
    public SalaoResponse escolherFundo(String sub, String fundo) {
        SalaoEntity s = meuSalao(sub);
        if (SalaoEntity.FUNDO_FOTO.equals(fundo) && s.getFundoKey() == null) {
            throw new RegraNegocioException("fundo_sem_foto", "Envie uma foto para usar como plano de fundo.");
        }
        s.setFundo(fundo);
        return salvar(s, null);
    }

    @Override
    public SalaoResponse definirFotoFundo(String sub, byte[] imagem) {
        SalaoEntity s = meuSalao(sub);
        String antiga = s.getFundoKey();
        s.setFundoKey(fotos.guardar(FotoStorage.prefixoAparencia(s.getId()), imagem));
        s.setFundo(SalaoEntity.FUNDO_FOTO);
        return salvar(s, antiga);
    }

    @Override
    public SalaoResponse removerFotoFundo(String sub) {
        SalaoEntity s = meuSalao(sub);
        String antiga = s.getFundoKey();
        s.setFundoKey(null);
        if (SalaoEntity.FUNDO_FOTO.equals(s.getFundo())) s.setFundo(SalaoEntity.FUNDO_PADRAO);
        return salvar(s, antiga);
    }

    private SalaoEntity meuSalao(String sub) {
        return saloes.buscarPorId(acesso.masterObrigatorio(sub).getSalaoId());
    }

    /** Grava e só depois apaga o arquivo que deixou de ser usado. */
    private SalaoResponse salvar(SalaoEntity s, String arquivoAntigo) {
        SalaoEntity salvo = saloes.atualizarAparencia(s);
        fotos.apagar(arquivoAntigo);
        return SalaoResponse.de(salvo, fotos::urlLeitura);
    }
}
