package br.com.elife.dto.response;

import java.util.List;

/** Uma página da lista e o total sem paginação. */
public record AdminPaginaResponse<T>(List<T> itens, long total) {
}
