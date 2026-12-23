package br.com.elife.dto.request;

import jakarta.validation.constraints.Size;

public record BioRequest(@Size(max = 200, message = "A apresentação pode ter até 200 letras") String bio) {
}
