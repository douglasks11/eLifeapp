package br.com.elife.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** persona: master, prof1, prof2, cliente ou novo. nome só vale para "novo". */
public record DemoLoginRequest(@NotBlank String persona, @Size(max = 120) String nome) {
}
