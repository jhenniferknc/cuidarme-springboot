package br.edu.ifpb.es.cuidarme.psicologo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MvcResult;
import com.jayway.jsonpath.JsonPath;
import static br.edu.ifpb.es.cuidarme.Autenticacao.PSICOLOGO_ID;
import static br.edu.ifpb.es.cuidarme.Autenticacao.logado;
import br.edu.ifpb.es.cuidarme.config.SegurancaConfig;
import br.edu.ifpb.es.cuidarme.service.AcessoService;
import br.edu.ifpb.es.cuidarme.service.TokenService;

import br.edu.ifpb.es.cuidarme.exception.ConflitoException;
import br.edu.ifpb.es.cuidarme.exception.NaoAutorizadoException;
import br.edu.ifpb.es.cuidarme.mapper.AtendimentoMapper;
import br.edu.ifpb.es.cuidarme.mapper.PacienteMapper;
import br.edu.ifpb.es.cuidarme.mapper.PagamentoMapper;
import br.edu.ifpb.es.cuidarme.mapper.PsicologoMapper;
import br.edu.ifpb.es.cuidarme.model.Paciente;
import br.edu.ifpb.es.cuidarme.model.Pagamento;
import br.edu.ifpb.es.cuidarme.model.Psicologo;
import br.edu.ifpb.es.cuidarme.rest.PsicologoRestController;
import br.edu.ifpb.es.cuidarme.rest.dto.Paciente.PacienteResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Paciente.PacienteSalvarRequestDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Pagamento.PagamentoResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Psicologo.PsicologoLoginRequestDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Psicologo.PsicologoSalvarRequestDTO;
import br.edu.ifpb.es.cuidarme.service.PacienteService;
import br.edu.ifpb.es.cuidarme.service.PagamentoService;
import br.edu.ifpb.es.cuidarme.service.PsicologoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({ PsicologoRestController.class })
@Import({ PsicologoMapper.class, SegurancaConfig.class, AcessoService.class, TokenService.class })
class PsicologoRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private PsicologoService psicologoService;

    @MockitoBean
    private PacienteService pacienteService;

    @MockitoBean
    private PacienteMapper pacienteMapper;

    @MockitoBean
    private AtendimentoMapper atendimentoMapper;

    @MockitoBean
    private PagamentoService pagamentoService;

    @MockitoBean
    private PagamentoMapper pagamentoMapper;

    private Psicologo psicologoSalvo() {
        Psicologo p = new Psicologo();
        p.setLookupId(PSICOLOGO_ID);
        p.setNome("Ana");
        p.setEmail("ana@email.com");
        p.setSenha("$2a$10$hashqualquer");
        return p;
    }

    private String json(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    private PsicologoSalvarRequestDTO cadastro(String email, String senha) {
        PsicologoSalvarRequestDTO dto = new PsicologoSalvarRequestDTO();
        dto.setNome("Ana");
        dto.setEmail(email);
        dto.setSenha(senha);
        return dto;
    }

    private PsicologoLoginRequestDTO login(String email, String senha) {
        PsicologoLoginRequestDTO dto = new PsicologoLoginRequestDTO();
        dto.setEmail(email);
        dto.setSenha(senha);
        return dto;
    }

    @Test
    void loginValidoNaoDeveDevolverSenha() throws Exception {
        Psicologo p = psicologoSalvo();
        when(psicologoService.validarLogin("ana@email.com", "senha1234")).thenReturn(p);

        MvcResult resposta = mockMvc.perform(post("/psicologos/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(login("ana@email.com", "senha1234"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lookupId").value(p.getLookupId().toString()))
                .andExpect(jsonPath("$.email").value("ana@email.com"))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.expiraEm").exists())
                .andReturn();

        String token = JsonPath.read(resposta.getResponse().getContentAsString(), "$.token");
        assertEquals(p.getLookupId().toString(), jwtDecoder.decode(token).getSubject());
    }

    @Test
    void tokenDoLoginDeveAbrirAsRotasDoPsicologo() throws Exception {
        Psicologo p = psicologoSalvo();
        when(psicologoService.validarLogin("ana@email.com", "senha1234")).thenReturn(p);
        when(psicologoService.buscarPor(p.getLookupId())).thenReturn(Optional.of(p));

        MvcResult resposta = mockMvc.perform(post("/psicologos/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(login("ana@email.com", "senha1234"))))
                .andReturn();
        String token = JsonPath.read(resposta.getResponse().getContentAsString(), "$.token");

        mockMvc.perform(get("/psicologos/pacientes/{id}", p.getLookupId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void rotaDeOutroPsicologoDeveRetornar403() throws Exception {
        UUID outroId = UUID.randomUUID();

        mockMvc.perform(get("/psicologos/pacientes/{id}", outroId).with(logado()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Você não tem acesso a este recurso."));

        verify(psicologoService, never()).buscarPor(outroId);
    }

    @Test
    void rotaDoPsicologoSemTokenDeveRetornar401() throws Exception {
        mockMvc.perform(delete("/psicologos/remover/{id}", PSICOLOGO_ID))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(psicologoService);
    }

    @Test
    void loginInvalidoDeveRetornar401() throws Exception {
        when(psicologoService.validarLogin(any(), any()))
                .thenThrow(new NaoAutorizadoException("Email ou senha inválidos."));

        mockMvc.perform(post("/psicologos/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(login("ana@email.com", "errada123"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email ou senha inválidos."));
    }

    @Test
    void loginSemSenhaDeveRetornar400() throws Exception {
        mockMvc.perform(post("/psicologos/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(login("ana@email.com", ""))))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(psicologoService);
    }

    @Test
    void cadastroValidoNaoDeveDevolverSenha() throws Exception {
        when(psicologoService.criar(any(Psicologo.class))).thenReturn(psicologoSalvo());

        mockMvc.perform(post("/psicologos/cadastrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("ana@email.com", "senha1234"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Ana"))
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    void cadastroComSenhaFracaDeveRetornar400() throws Exception {
        mockMvc.perform(post("/psicologos/cadastrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("ana@email.com", "abcdefgh"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.senha").exists());

        verifyNoInteractions(psicologoService);
    }

    @Test
    void cadastroComEmailInvalidoDeveRetornar400() throws Exception {
        mockMvc.perform(post("/psicologos/cadastrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("nao-e-email", "senha1234"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.email").exists());

        verifyNoInteractions(psicologoService);
    }

    private static final String CORPO_PACIENTE = """
            {
              "lookupId": "%s",
              "nome": "Maria Souza", "cpf": "12345678901", "rg": "1234567",
              "dataNascimento": "1990-05-10", "sexo": "Feminino", "estadoCivil": "Solteira",
              "grauInstrucao": "Superior completo", "profissao": "Professora", "telefone": "83999998888",
              "enderecoPessoal": {"cep": "58135000", "logradouro": "Rua A", "numero": "10",
                                  "cidade": "Esperança", "estado": "PB"}
            }
            """;

    private PacienteResponseDTO respostaPaciente(UUID id) {
        PacienteResponseDTO dto = new PacienteResponseDTO();
        dto.setLookupId(id);
        dto.setNome("Maria Souza");
        return dto;
    }

    @Test
    void cadastrarPacienteNovoComIdDoAppDeveRetornar201() throws Exception {
        Psicologo psicologo = psicologoSalvo();
        UUID pacienteId = UUID.randomUUID();
        Paciente mapeado = new Paciente();
        mapeado.setLookupId(pacienteId);

        when(psicologoService.buscarPor(psicologo.getLookupId())).thenReturn(Optional.of(psicologo));
        when(pacienteService.buscarPor(pacienteId)).thenReturn(Optional.empty());
        when(pacienteMapper.from(any(PacienteSalvarRequestDTO.class))).thenReturn(mapeado);
        when(pacienteService.criar(mapeado)).thenReturn(mapeado);
        when(pacienteMapper.from(mapeado)).thenReturn(respostaPaciente(pacienteId));

        mockMvc.perform(post("/psicologos/cadastrar-pacientes/{id}", psicologo.getLookupId()).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_PACIENTE.formatted(pacienteId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lookupId").value(pacienteId.toString()));

        verify(pacienteService).criar(mapeado);
    }

    @Test
    void reenvioDoMesmoPacienteDeveRetornar200SemCriarDeNovo() throws Exception {
        Psicologo psicologo = psicologoSalvo();
        UUID pacienteId = UUID.randomUUID();
        Paciente existente = new Paciente();
        existente.setLookupId(pacienteId);
        existente.setPsicologo(psicologo);

        when(psicologoService.buscarPor(psicologo.getLookupId())).thenReturn(Optional.of(psicologo));
        when(pacienteService.buscarPor(pacienteId)).thenReturn(Optional.of(existente));
        when(pacienteMapper.from(existente)).thenReturn(respostaPaciente(pacienteId));

        mockMvc.perform(post("/psicologos/cadastrar-pacientes/{id}", psicologo.getLookupId()).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_PACIENTE.formatted(pacienteId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lookupId").value(pacienteId.toString()));

        verify(pacienteService, never()).criar(any());
    }

    @Test
    void idDePacienteDeOutroPsicologoDeveRetornar409() throws Exception {
        Psicologo psicologo = psicologoSalvo();
        Psicologo outro = psicologoSalvo();
        outro.setLookupId(UUID.randomUUID());
        UUID pacienteId = UUID.randomUUID();
        Paciente existente = new Paciente();
        existente.setLookupId(pacienteId);
        existente.setPsicologo(outro);

        when(psicologoService.buscarPor(psicologo.getLookupId())).thenReturn(Optional.of(psicologo));
        when(pacienteService.buscarPor(pacienteId)).thenReturn(Optional.of(existente));

        mockMvc.perform(post("/psicologos/cadastrar-pacientes/{id}", psicologo.getLookupId()).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_PACIENTE.formatted(pacienteId)))
                .andExpect(status().isConflict());

        verify(pacienteService, never()).criar(any());
    }

    @Test
    void cadastrarPacienteComCpfDuplicadoDeveRetornar409() throws Exception {
        Psicologo psicologo = psicologoSalvo();
        UUID pacienteId = UUID.randomUUID();

        when(psicologoService.buscarPor(psicologo.getLookupId())).thenReturn(Optional.of(psicologo));
        when(pacienteService.buscarPor(pacienteId)).thenReturn(Optional.empty());
        when(pacienteMapper.from(any(PacienteSalvarRequestDTO.class))).thenReturn(new Paciente());
        when(pacienteService.criar(any(Paciente.class)))
                .thenThrow(new ConflitoException("Já existe um paciente cadastrado com este CPF."));

        mockMvc.perform(post("/psicologos/cadastrar-pacientes/{id}", psicologo.getLookupId()).with(logado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_PACIENTE.formatted(pacienteId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe um paciente cadastrado com este CPF."));
    }

    @Test
    void listarPagamentosDeveTrazerSoOsDoPsicologo() throws Exception {
        Psicologo psicologo = psicologoSalvo();
        Pagamento pagamento = new Pagamento();
        PagamentoResponseDTO dto = new PagamentoResponseDTO();
        dto.setLookupId(UUID.randomUUID());

        when(psicologoService.buscarPor(psicologo.getLookupId())).thenReturn(Optional.of(psicologo));
        when(pagamentoService.recuperarPorPsicologo(psicologo.getLookupId())).thenReturn(List.of(pagamento));
        when(pagamentoMapper.from(pagamento)).thenReturn(dto);

        mockMvc.perform(get("/psicologos/pagamentos/{id}", psicologo.getLookupId()).with(logado()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].lookupId").value(dto.getLookupId().toString()));

        verify(pagamentoService).recuperarPorPsicologo(psicologo.getLookupId());
        verify(pagamentoService, never()).recuperarTodos();
    }

    @Test
    void listarPagamentosDePsicologoInexistenteDeveRetornar404() throws Exception {
        UUID psicologoId = PSICOLOGO_ID;
        when(psicologoService.buscarPor(psicologoId)).thenReturn(Optional.empty());

        mockMvc.perform(get("/psicologos/pagamentos/{id}", psicologoId).with(logado()))
                .andExpect(status().isNotFound());

        verify(pagamentoService, never()).recuperarPorPsicologo(any());
    }

}
