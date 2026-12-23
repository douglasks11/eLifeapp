package br.com.elife.controller;

import br.com.elife.auth.UsuarioAtual;
import br.com.elife.dto.request.BloqueioRequest;
import br.com.elife.dto.request.JornadaRequest;
import br.com.elife.dto.request.ServicoRequest;
import br.com.elife.dto.response.BloqueioResponse;
import br.com.elife.dto.response.JornadaResponse;
import br.com.elife.dto.response.ServicoResponse;
import br.com.elife.service.CatalogoServiceInterface;
import br.com.elife.service.JornadaServiceInterface;
import io.quarkus.security.Authenticated;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Tudo que é de um profissional: serviços, jornada e bloqueios. */
@Path("/v1/salao/membros/{membroId}")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
public class MembroController {

    @Inject
    UsuarioAtual usuario;
    @Inject
    CatalogoServiceInterface catalogo;
    @Inject
    JornadaServiceInterface jornadas;

    @GET
    @Path("/servicos")
    @RunOnVirtualThread
    @Operation(summary = "Serviços de um profissional")
    public List<ServicoResponse> servicos(@PathParam("membroId") UUID membroId) {
        return catalogo.doMembro(usuario.sub(), membroId);
    }

    @POST
    @Path("/servicos")
    @RunOnVirtualThread
    @Operation(summary = "Cria um serviço (master para qualquer um; profissional para si)")
    public Response criarServico(@PathParam("membroId") UUID membroId, @Valid ServicoRequest request) {
        return Response.status(Response.Status.CREATED).entity(catalogo.criar(usuario.sub(), membroId, request)).build();
    }

    @GET
    @Path("/jornada")
    @RunOnVirtualThread
    @Operation(summary = "Jornada semanal do profissional")
    public JornadaResponse jornada(@PathParam("membroId") UUID membroId) {
        return jornadas.jornada(usuario.sub(), membroId);
    }

    @PUT
    @Path("/jornada")
    @RunOnVirtualThread
    @Operation(summary = "Substitui a jornada semanal (faixas por dia; pausa = vão entre faixas)")
    public JornadaResponse salvarJornada(@PathParam("membroId") UUID membroId, @Valid JornadaRequest request) {
        return jornadas.salvarJornada(usuario.sub(), membroId, request);
    }

    @GET
    @Path("/bloqueios")
    @RunOnVirtualThread
    @Operation(summary = "Folgas e bloqueios do profissional no período (padrão: próximos 90 dias)")
    public List<BloqueioResponse> bloqueios(@PathParam("membroId") UUID membroId,
                                            @QueryParam("de") LocalDate de, @QueryParam("ate") LocalDate ate) {
        return jornadas.bloqueios(usuario.sub(), membroId, de, ate);
    }

    @POST
    @Path("/bloqueios")
    @RunOnVirtualThread
    @Operation(summary = "Cria folga, férias, curso ou bloqueio avulso")
    public Response criarBloqueio(@PathParam("membroId") UUID membroId, @Valid BloqueioRequest request) {
        return Response.status(Response.Status.CREATED).entity(jornadas.criarBloqueio(usuario.sub(), membroId, request)).build();
    }

    @jakarta.inject.Inject
    br.com.elife.service.PerfilServiceInterface perfil;

    @PUT
    @Path("/foto")
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "Confirma a foto do profissional já enviada ao S3")
    public br.com.elife.dto.response.FotoResponse definirFoto(@PathParam("membroId") java.util.UUID membroId,
                                                              @jakarta.validation.Valid br.com.elife.dto.request.FotoRequest request) {
        return perfil.definirFotoMembro(usuario.sub(), membroId, request.key());
    }

    @DELETE
    @Path("/foto")
    @RunOnVirtualThread
    @Operation(summary = "Remove a foto do profissional")
    public jakarta.ws.rs.core.Response removerFoto(@PathParam("membroId") java.util.UUID membroId) {
        perfil.removerFotoMembro(usuario.sub(), membroId);
        return jakarta.ws.rs.core.Response.noContent().build();
    }

    @PUT
    @Path("/bio")
    @Consumes(MediaType.APPLICATION_JSON)
    @RunOnVirtualThread
    @Operation(summary = "Apresentação curta do profissional, mostrada na página pública")
    public br.com.elife.dto.response.MembroResponse bio(@PathParam("membroId") java.util.UUID membroId,
                                                        @jakarta.validation.Valid br.com.elife.dto.request.BioRequest request) {
        return perfil.atualizarBio(usuario.sub(), membroId, request.bio());
    }
}
