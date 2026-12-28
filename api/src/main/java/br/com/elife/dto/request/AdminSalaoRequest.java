package br.com.elife.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** O link do salão (slug) não muda com o nome, para não quebrar o que já foi divulgado. */
public record AdminSalaoRequest(
        @NotBlank(message = "Informe o nome do salão") @Size(max = 120) String nome,
        @Size(max = 20) String telefone,
        @Size(max = 80) String cidade,
        @Pattern(regexp = "[A-Z]{2}", message = "UF com 2 letras maiúsculas") String uf) {
}
