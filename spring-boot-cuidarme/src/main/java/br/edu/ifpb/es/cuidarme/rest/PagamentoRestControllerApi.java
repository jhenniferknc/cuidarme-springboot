package br.edu.ifpb.es.cuidarme.rest;

import java.util.List;
import java.util.UUID;

import br.edu.ifpb.es.cuidarme.exception.SistemaException;
import br.edu.ifpb.es.cuidarme.rest.dto.Pagamento.PagamentoResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Pagamento.PagamentoSalvarRequestDTO;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "pagamento", description = "API Pagamentos")
public interface PagamentoRestControllerApi {

    @Operation(summary = "Retornar todos os pagamentos.",
               description = "Retorna todos os pagamentos que estão armazenados, sem restrição alguma de quantidade.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "Operação realizada com sucesso.",
                    content = @Content(mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = PagamentoResponseDTO.class)))),
            @ApiResponse(responseCode = "500",
                    description = "Erro inesperado.",
                    content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = ProblemDetail.class))),
    })
    ResponseEntity<List<PagamentoResponseDTO>> listar() throws SistemaException;

    @Operation(summary = "Buscar um pagamento existente.",
            description = "Recuper um pagamento existente com base no seu lookupId.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "Operação realizada com sucesso.",
                    content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = PagamentoResponseDTO.class))),
            @ApiResponse(responseCode = "400",
                    description = "Pagamento com lookupId não encontrado.",
                    content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "500",
                    description = "Erro inesperado.",
                    content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = ProblemDetail.class))),
    })
    ResponseEntity<PagamentoResponseDTO> buscarPor(@Parameter(description = "LookupId do pagamento a ser recuperado.")
                                                        UUID lookupId) throws SistemaException;

    @Operation(summary = "Atualizar dados de um pagamento existente.",
            description = "Atualiza valor e método do pagamento. Data e status só mudam se vierem no corpo.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "Operação realizada com sucesso.",
                    content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = PagamentoResponseDTO.class))),
            @ApiResponse(responseCode = "400",
                    description = "Pagamento com lookupId não encontrado.",
                    content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "500",
                    description = "Erro inesperado.",
                    content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = ProblemDetail.class))),
    })
    ResponseEntity<PagamentoResponseDTO> atualizar(@Parameter(description = "LookupId do pagamento a ser atualizado.")
                                                     UUID lookupId,
                                                     @RequestBody(description = "Dados do pagamento a ser atualizado.")
                                                   PagamentoSalvarRequestDTO dto) throws SistemaException;

    @Operation(summary = "Remover um pagamento existente.",
            description = "Remove um pagamento existente com base no seu lookupId.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204",
                    description = "Operação realizada com sucesso.",
                    content = @Content),
            @ApiResponse(responseCode = "400",
                    description = "Pagamento com lookupId não encontrado.",
                    content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "500",
                    description = "Erro inesperado.",
                    content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = ProblemDetail.class))),
    })
    ResponseEntity<Void> remover(@Parameter(description = "LookupId do pagamento a ser removido.")
                                 UUID lookupId) throws SistemaException;

}
