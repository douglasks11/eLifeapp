package br.com.elife.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CriarSalaoRequest(
        @NotBlank(message = "Informe o nome do salão") @Size(max = 120) String nome,
        @Pattern(regexp = "FEMININO|MASCULINO|UNISSEX", message = "Público deve ser FEMININO, MASCULINO ou UNISSEX") String publico,
        @Size(max = 20) String telefone,
        @Size(max = 255) String endereco,
        @Size(max = 80) String cidade,
        @Pattern(regexp = "[A-Z]{2}", message = "UF com 2 letras maiúsculas") String uf,
        Boolean masterAtende) {
}
