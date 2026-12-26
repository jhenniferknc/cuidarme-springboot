package br.edu.ifpb.es.cuidarme.atendimento;

import static br.edu.ifpb.es.cuidarme.Autenticacao.PSICOLOGO_ID;
import static br.edu.ifpb.es.cuidarme.Autenticacao.logado;
import static br.edu.ifpb.es.cuidarme.Autenticacao.pacienteDoLogado;
import br.edu.ifpb.es.cuidarme.config.SegurancaConfig;
import br.edu.ifpb.es.cuidarme.service.AcessoService;
import org.springframework.context.annotation.Import;

import br.edu.ifpb.es.cuidarme.exception.EstadoInvalidoException;
import static org.mockito.ArgumentMatchers.eq;
import br.edu.ifpb.es.cuidarme.mapper.AtendimentoMapper;
import br.edu.ifpb.es.cuidarme.mapper.PagamentoMapper;
import br.edu.ifpb.es.cuidarme.model.*;
import br.edu.ifpb.es.cuidarme.rest.AtendimentoRestController;
import br.edu.ifpb.es.cuidarme.rest.dto.Atendimento.AtendimentoResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Atendimento.AtendimentoSalvarRequestDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Pagamento.PagamentoResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Pagamento.PagamentoSalvarRequestDTO;
import br.edu.ifpb.es.cuidarme.service.AtendimentoService;
import br.edu.ifpb.es.cuidarme.service.PagamentoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import({SegurancaConfig.class, AcessoService.class})
@WebMvcTest({AtendimentoRestController.class})
@AutoConfigureMockMvc
public class AtendimentoRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AtendimentoService atendimentoService;

    @MockitoBean
    private AtendimentoMapper atendimentoMapper;

    @MockitoBean
    private PagamentoService pagamentoService;

    @MockitoBean
    private PagamentoMapper pagamentoMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveCadastrarPagamentoAtreladoAoAtendimento() throws Exception {
        UUID atendimentoId = UUID.randomUUID();

        Paciente paciente = pacienteDoLogado();
        Atendimento atendimento = mock(Atendimento.class);
        when(atendimento.getPaciente()).thenReturn(paciente);

        PagamentoSalvarRequestDTO requestDTO = new PagamentoSalvarRequestDTO();
        requestDTO.setValor(150);
        requestDTO.setData(LocalDateTime.now());
        requestDTO.setMetodo(Metodo.PIX);
        requestDTO.setStatus("PENDENTE");

        Pagamento pagamentoMapeado = new Pagamento();
        pagamentoMapeado.setStatusPagamento(StatusPagamento.PENDENTE);
        Pagamento pagamentoSalvo = new Pagamento();
        pagamentoSalvo.setLookupId(UUID.randomUUID());

        PagamentoResponseDTO responseDTO = new PagamentoResponseDTO();
        responseDTO.setLookupId(pagamentoSalvo.getLookupId());
        responseDTO.setStatus(StatusPagamento.PENDENTE);

        when(atendimentoService.buscarPor(atendimentoId))
                .thenReturn(Optional.of(atendimento));

        when(pagamentoMapper.from(any(PagamentoSalvarRequestDTO.class)))
                .thenReturn(pagamentoMapeado);

        when(pagamentoService.criar(any(Pagamento.class)))
                .thenReturn(pagamentoSalvo);

        when(pagamentoMapper.from(pagamentoSalvo))
                .thenReturn(responseDTO);

        mockMvc.perform(post("/atendimentos/cadastrar-pagamento/{atendimentoId}", atendimentoId).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"));

        verify(atendimento, never()).setStatus(any());
        verify(atendimentoService, never()).atualizar(any());
        verify(pagamentoService).criar(argThat(pagamento ->
                pagamento.getAtendimento() == atendimento &&
                        pagamento.getPaciente() == paciente &&
                        pagamento.getStatusPagamento() == StatusPagamento.PENDENTE
        ));
    }

    @Test
    void segundoPagamentoDaMesmaConsultaDeveRetornar409() throws Exception {
        UUID atendimentoId = UUID.randomUUID();
        Atendimento atendimento = new Atendimento();
        atendimento.setPaciente(pacienteDoLogado());
        when(atendimentoService.buscarPor(atendimentoId)).thenReturn(Optional.of(atendimento));
        when(pagamentoService.existePagamentoDoAtendimento(atendimentoId)).thenReturn(true);

        mockMvc.perform(post("/atendimentos/cadastrar-pagamento/{atendimentoId}", atendimentoId).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\": 150, \"metodo\": \"PIX\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Esta consulta já tem um pagamento registrado."));

        verify(pagamentoService, never()).criar(any());
    }

    @Test
    void pagamentoSemValorOuComStatusInvalidoDeveRetornar400() throws Exception {
        mockMvc.perform(post("/atendimentos/cadastrar-pagamento/{atendimentoId}", UUID.randomUUID()).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\": 0, \"metodo\": \"PIX\", \"status\": \"PAGA\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.valor").value("O valor deve ser maior que zero."))
                .andExpect(jsonPath("$.erros.status").value("O status deve ser PAGO, PENDENTE ou CANCELADO."));

        mockMvc.perform(post("/atendimentos/cadastrar-pagamento/{atendimentoId}", UUID.randomUUID()).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metodo\": \"PIX\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.valor").value("Informe o valor."));

        verifyNoInteractions(pagamentoService);
    }

    @Test
    void deveLancarExcecaoAoBuscarPagamentoInexistente() throws Exception {
        UUID idInexistente = UUID.randomUUID();

        PagamentoSalvarRequestDTO requestDTO = new PagamentoSalvarRequestDTO();
        requestDTO.setValor(100);
        requestDTO.setMetodo(Metodo.PIX);
        requestDTO.setStatus("PAGO");

        when(pagamentoService.buscarPor(idInexistente))
                .thenReturn(Optional.empty());

        mockMvc.perform(patch("/pagamentos/atualizar/{pagamentoId}", idInexistente).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isNotFound());

        verify(pagamentoService, never()).criar(any(Pagamento.class));
    }

    @Test
    void deveRetornarTodosOsAtendimentos() throws Exception {
        Atendimento atendimento1 = mock(Atendimento.class);
        Atendimento atendimento2 = mock(Atendimento.class);

        when(atendimentoService.recuperarPorPsicologo(PSICOLOGO_ID)).thenReturn(List.of(atendimento1, atendimento2));

        AtendimentoResponseDTO dto1 = new AtendimentoResponseDTO();
        dto1.setLookupId(UUID.randomUUID());
        dto1.setLocalidade("Esperança-PB");

        AtendimentoResponseDTO dto2 = new AtendimentoResponseDTO();
        dto2.setLookupId(UUID.randomUUID());
        dto2.setLocalidade("Lagoa de Roça-PB");

        when(atendimentoMapper.from(atendimento1)).thenReturn(dto1);
        when(atendimentoMapper.from(atendimento2)).thenReturn(dto2);

        mockMvc.perform(get("/atendimentos/listar").with(logado()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].localidade").value("Esperança-PB"))
                .andExpect(jsonPath("$[1].localidade").value("Lagoa de Roça-PB"));
    }

    @Test
    void deveBuscarOsAtendimentosExistentes() throws Exception {
        UUID id = UUID.randomUUID();
        Atendimento a = mock(Atendimento.class);
        when(a.getPaciente()).thenReturn(pacienteDoLogado());
        when(atendimentoService.buscarPor(id)).thenReturn(Optional.of(a));

        AtendimentoResponseDTO dto = new AtendimentoResponseDTO();
        dto.setLookupId(id);
        dto.setLocalidade("Esperança-PB");
        when(atendimentoMapper.from(a)).thenReturn(dto);

        mockMvc.perform(get("/atendimentos/buscar/{atendimentoId}", id).with(logado()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lookupId").value(id.toString()))
                .andExpect(jsonPath("$.localidade").value("Esperança-PB"));
    }

    @Test
    void deveAtualizarAtendimento() throws Exception {
        UUID atendimentoId = UUID.randomUUID();
        Atendimento atendimentoExistente = mock(Atendimento.class);
        when(atendimentoExistente.getPaciente()).thenReturn(pacienteDoLogado());
        Atendimento atendimentoAtualizado = mock(Atendimento.class);

        AtendimentoSalvarRequestDTO requestDTO = new AtendimentoSalvarRequestDTO();
        requestDTO.setData(LocalDateTime.of(2026, 6, 20, 14, 0));
        requestDTO.setLocalidade("Campina Grande-PB");
        requestDTO.setStatus(StatusAtendimento.CONCLUIDO);

        AtendimentoResponseDTO responseDTO = new AtendimentoResponseDTO();
        responseDTO.setLookupId(atendimentoId);
        responseDTO.setData(requestDTO.getData());
        responseDTO.setLocalidade(requestDTO.getLocalidade());
        responseDTO.setStatus(requestDTO.getStatus());

        when(atendimentoService.buscarPor(atendimentoId)).thenReturn(Optional.of(atendimentoExistente));
        when(atendimentoService.atualizar(any(Atendimento.class))).thenReturn(atendimentoAtualizado);
        when(atendimentoMapper.from(atendimentoAtualizado)).thenReturn(responseDTO);

        mockMvc.perform(patch("/atendimentos/atualizar/{atendimentoId}", atendimentoId).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lookupId").value(atendimentoId.toString()))
                .andExpect(jsonPath("$.localidade").value("Campina Grande-PB"))
                .andExpect(jsonPath("$.status").value("CONCLUIDO"));

        verify(atendimentoExistente).setLocalidade(requestDTO.getLocalidade());
        verify(atendimentoExistente).setStatus(requestDTO.getStatus());
    }

    @Test
    void deveLancarExcecaoAoAtualizarAtendimentoInexistente() throws Exception {
        UUID idInexistente = UUID.randomUUID();

        AtendimentoSalvarRequestDTO requestDTO = new AtendimentoSalvarRequestDTO();
        requestDTO.setData(LocalDateTime.of(2026, 6, 20, 14, 0));
        requestDTO.setLocalidade("Qualquer Lugar");
        requestDTO.setStatus(StatusAtendimento.CONCLUIDO);

        when(atendimentoService.buscarPor(idInexistente))
                .thenReturn(Optional.empty());

        mockMvc.perform(patch("/atendimentos/atualizar/{atendimentoId}", idInexistente).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isNotFound());

        verify(atendimentoService, never()).atualizar(any(Atendimento.class));
    }

    @Test
    void deveLancarExcecaoAoAdicionarPagamentoEmAtendimentoInexistente() throws Exception {
        UUID id = UUID.randomUUID();
        PagamentoSalvarRequestDTO dto = new PagamentoSalvarRequestDTO();
        dto.setValor(100);
        dto.setData(LocalDateTime.now());
        dto.setMetodo(Metodo.PIX);
        dto.setStatus("PAGO");

        when(atendimentoService.buscarPor(id)).thenReturn(Optional.empty());

        mockMvc.perform(post("/atendimentos/cadastrar-pagamento/{atendimentoId}", id).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveSetarDataAtualQuandoOModeloMapeadoVierSemData() throws Exception {
        UUID atendimentoId = UUID.randomUUID();
        Atendimento atendimento = mock(Atendimento.class);
        when(atendimento.getPaciente()).thenReturn(pacienteDoLogado());
        when(atendimentoService.buscarPor(atendimentoId)).thenReturn(Optional.of(atendimento));

        PagamentoSalvarRequestDTO requestDTO = new PagamentoSalvarRequestDTO();
        requestDTO.setValor(200);
        requestDTO.setData(LocalDateTime.now());
        requestDTO.setMetodo(Metodo.PIX);
        requestDTO.setStatus("PAGO");

        Pagamento pagamentoVindoDoMapper = new Pagamento();
        pagamentoVindoDoMapper.setData(null);

        when(pagamentoMapper.from(any(PagamentoSalvarRequestDTO.class)))
                .thenReturn(pagamentoVindoDoMapper);

        when(pagamentoService.criar(any(Pagamento.class)))
                .thenReturn(pagamentoVindoDoMapper);

        when(pagamentoMapper.from(any(Pagamento.class)))
                .thenReturn(new PagamentoResponseDTO());

        mockMvc.perform(post("/atendimentos/cadastrar-pagamento/{atendimentoId}", atendimentoId).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated());

        org.junit.jupiter.api.Assertions.assertNotNull(pagamentoVindoDoMapper.getData());
    }

    @Test
    void deveSetarDataAtualQuandoModeloMapeadoVierSemData() throws Exception {
        UUID atendimentoId = UUID.randomUUID();
        Atendimento atendimentoMock = mock(Atendimento.class);
        Paciente pacienteMock = pacienteDoLogado();

        when(atendimentoService.buscarPor(atendimentoId)).thenReturn(Optional.of(atendimentoMock));
        when(atendimentoMock.getPaciente()).thenReturn(pacienteMock);

        PagamentoSalvarRequestDTO requestDTO = new PagamentoSalvarRequestDTO();
        requestDTO.setValor(150);
        requestDTO.setData(LocalDateTime.now());
        requestDTO.setMetodo(Metodo.PIX);
        requestDTO.setStatus("PAGO");

        Pagamento pagamentoSemData = new Pagamento();
        pagamentoSemData.setData(null);

        when(pagamentoMapper.from(any(PagamentoSalvarRequestDTO.class))).thenReturn(pagamentoSemData);

        when(pagamentoService.criar(any(Pagamento.class))).thenReturn(pagamentoSemData);
        when(pagamentoMapper.from(any(Pagamento.class))).thenReturn(new PagamentoResponseDTO());

        mockMvc.perform(post("/atendimentos/cadastrar-pagamento/{atendimentoId}", atendimentoId).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated());

        org.junit.jupiter.api.Assertions.assertNotNull(pagamentoSemData.getData(),
                "A data deveria ter sido preenchida pelo Controller dentro do bloco IF");
    }

    @Test
    void naoDeveAlterarDataQuandoJaEstiverPreenchida() throws Exception {
        UUID atendimentoId = UUID.randomUUID();
        Atendimento atendimento = mock(Atendimento.class);
        Paciente paciente = pacienteDoLogado();

        when(atendimentoService.buscarPor(atendimentoId)).thenReturn(Optional.of(atendimento));
        when(atendimento.getPaciente()).thenReturn(paciente);

        LocalDateTime dataEsperada = LocalDateTime.of(2025, 1, 1, 10, 0);

        Pagamento pagamentoComData = new Pagamento();
        pagamentoComData.setData(dataEsperada); // data já preenchida

        when(pagamentoMapper.from(any(PagamentoSalvarRequestDTO.class))).thenReturn(pagamentoComData);
        when(pagamentoService.criar(any())).thenReturn(pagamentoComData);
        when(pagamentoMapper.from(any(Pagamento.class))).thenReturn(new PagamentoResponseDTO());

        PagamentoSalvarRequestDTO dto = new PagamentoSalvarRequestDTO();
        dto.setValor(100);
        dto.setData(LocalDateTime.now());
        dto.setMetodo(Metodo.PIX);
        dto.setStatus("PAGO");

        mockMvc.perform(post("/atendimentos/cadastrar-pagamento/{atendimentoId}", atendimentoId).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated());

        assertEquals(dataEsperada, pagamentoComData.getData());
    }

    @Test
    void deveRemarcarAtendimento() throws Exception {
        UUID id = UUID.randomUUID();
        Atendimento atendimento = new Atendimento();
        atendimento.setPaciente(pacienteDoLogado());
        Atendimento remarcado = new Atendimento();
        AtendimentoResponseDTO resposta = new AtendimentoResponseDTO();
        resposta.setLookupId(id);
        resposta.setStatus(StatusAtendimento.REMARCADO);

        when(atendimentoService.buscarPor(id)).thenReturn(Optional.of(atendimento));
        when(atendimentoService.remarcar(eq(atendimento), eq(LocalDateTime.of(2026, 12, 3, 9, 30)), eq("Consultório")))
                .thenReturn(remarcado);
        when(atendimentoMapper.from(remarcado)).thenReturn(resposta);

        mockMvc.perform(patch("/atendimentos/remarcar/{id}", id).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\": \"2026-12-03T09:30:00\", \"localidade\": \"Consultório\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REMARCADO"));
    }

    @Test
    void remarcarSemLocalidadeDeveRetornar400() throws Exception {
        mockMvc.perform(patch("/atendimentos/remarcar/{id}", UUID.randomUUID()).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\": \"2026-12-03T09:30:00\", \"localidade\": \"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(atendimentoService);
    }

    @Test
    void remarcarAtendimentoCanceladoDeveRetornar400() throws Exception {
        UUID id = UUID.randomUUID();
        Atendimento atendimento = new Atendimento();
        atendimento.setPaciente(pacienteDoLogado());
        when(atendimentoService.buscarPor(id)).thenReturn(Optional.of(atendimento));
        when(atendimentoService.remarcar(any(), any(), any()))
                .thenThrow(new EstadoInvalidoException("Não é possível remarcar um atendimento cancelado."));

        mockMvc.perform(patch("/atendimentos/remarcar/{id}", id).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\": \"2026-12-03T09:30:00\", \"localidade\": \"Online\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Não é possível remarcar um atendimento cancelado."));
    }

    @Test
    void remarcarAtendimentoInexistenteDeveRetornar404() throws Exception {
        UUID id = UUID.randomUUID();
        when(atendimentoService.buscarPor(id)).thenReturn(Optional.empty());

        mockMvc.perform(patch("/atendimentos/remarcar/{id}", id).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\": \"2026-12-03T09:30:00\", \"localidade\": \"Online\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveCancelarAtendimento() throws Exception {
        UUID id = UUID.randomUUID();
        Atendimento atendimento = new Atendimento();
        atendimento.setPaciente(pacienteDoLogado());
        AtendimentoResponseDTO resposta = new AtendimentoResponseDTO();
        resposta.setStatus(StatusAtendimento.CANCELADO);

        when(atendimentoService.buscarPor(id)).thenReturn(Optional.of(atendimento));
        when(atendimentoService.cancelar(atendimento)).thenReturn(atendimento);
        when(atendimentoMapper.from(atendimento)).thenReturn(resposta);

        mockMvc.perform(patch("/atendimentos/cancelar/{id}", id).with(logado()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));
    }

    @Test
    void cancelarAtendimentoDeOutroPsicologoDeveRetornar403() throws Exception {
        UUID id = UUID.randomUUID();
        Psicologo outro = new Psicologo();
        outro.setLookupId(UUID.randomUUID());
        Paciente paciente = new Paciente();
        paciente.setPsicologo(outro);
        Atendimento atendimento = new Atendimento();
        atendimento.setPaciente(paciente);
        when(atendimentoService.buscarPor(id)).thenReturn(Optional.of(atendimento));

        mockMvc.perform(patch("/atendimentos/cancelar/{id}", id).with(logado()))
                .andExpect(status().isForbidden());

        verify(atendimentoService, never()).cancelar(any());
    }

    @Test
    void cancelarAtendimentoInexistenteDeveRetornar404() throws Exception {
        UUID id = UUID.randomUUID();
        when(atendimentoService.buscarPor(id)).thenReturn(Optional.empty());

        mockMvc.perform(patch("/atendimentos/cancelar/{id}", id).with(logado()))
                .andExpect(status().isNotFound());
    }

    @Test
    void metodoDePagamentoDesconhecidoDeveDizerAsOpcoes() throws Exception {
        mockMvc.perform(post("/atendimentos/cadastrar-pagamento/{atendimentoId}", UUID.randomUUID()).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\": 150, \"metodo\": \"BOLETO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Valor inválido no campo metodo. Use um destes: PIX, ESPECIE, CARTAO."))
                .andExpect(jsonPath("$.erros.metodo").value("Valor inválido no campo metodo. Use um destes: PIX, ESPECIE, CARTAO."));

        verifyNoInteractions(pagamentoService);
    }

    @Test
    void valorQueNaoENumeroDeveRetornar400() throws Exception {
        mockMvc.perform(post("/atendimentos/cadastrar-pagamento/{atendimentoId}", UUID.randomUUID()).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\": \"cento e cinquenta\", \"metodo\": \"PIX\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.valor").value("O campo valor deve ser um número inteiro."));
    }

    @Test
    void valorComCentavosDeveSerRecusadoEmVezDeCortado() throws Exception {
        mockMvc.perform(post("/atendimentos/cadastrar-pagamento/{atendimentoId}", UUID.randomUUID()).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\": 150.5, \"metodo\": \"PIX\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.valor").value("O campo valor deve ser um número inteiro."));

        verifyNoInteractions(pagamentoService);
    }

    @Test
    void dataMalFormatadaDeveDizerOFormato() throws Exception {
        mockMvc.perform(patch("/atendimentos/remarcar/{id}", UUID.randomUUID()).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\": \"03/12/2026 09:30\", \"localidade\": \"Online\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.data").value("Data inválida no campo data. Use o formato 2026-12-01T14:00:00."));

        verifyNoInteractions(atendimentoService);
    }

    @Test
    void corpoMalFormadoDeveRetornar400() throws Exception {
        mockMvc.perform(patch("/atendimentos/remarcar/{id}", UUID.randomUUID()).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O corpo da requisição está vazio ou mal formado."))
                .andExpect(jsonPath("$.erros").doesNotExist());
    }

}
