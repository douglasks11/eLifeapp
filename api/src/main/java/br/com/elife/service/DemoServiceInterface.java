package br.com.elife.service;

import br.com.elife.dto.request.DemoLoginRequest;
import br.com.elife.dto.response.DemoLoginResponse;
import br.com.elife.dto.response.DemoPersonaResponse;

import java.util.List;

public interface DemoServiceInterface {
    boolean habilitado();

    List<DemoPersonaResponse> personas();

    DemoLoginResponse login(DemoLoginRequest request);

    /** Apaga os dados demo (inclusive salões criados por contas demo) e recria o salão de exemplo. */
    void resetar();
}
