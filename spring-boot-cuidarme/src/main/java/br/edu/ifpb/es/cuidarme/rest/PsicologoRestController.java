package br.edu.ifpb.es.cuidarme.rest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.edu.ifpb.es.cuidarme.exception.ConflitoException;
import br.edu.ifpb.es.cuidarme.exception.NaoEncontradoException;
import br.edu.ifpb.es.cuidarme.exception.SistemaException;
import br.edu.ifpb.es.cuidarme.mapper.AtendimentoMapper;
import br.edu.ifpb.es.cuidarme.mapper.PacienteMapper;
import br.edu.ifpb.es.cuidarme.mapper.PagamentoMapper;
import br.edu.ifpb.es.cuidarme.mapper.PsicologoMapper;
import br.edu.ifpb.es.cuidarme.model.Atendimento;
import br.edu.ifpb.es.cuidarme.model.Paciente;
import br.edu.ifpb.es.cuidarme.model.Pagamento;
import br.edu.ifpb.es.cuidarme.model.Psicologo;
import br.edu.ifpb.es.cuidarme.rest.dto.Atendimento.AtendimentoResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Paciente.PacienteResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Paciente.PacienteSalvarRequestDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Pagamento.PagamentoResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Psicologo.PsicologoLoginRequestDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Psicologo.PsicologoLoginResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Psicologo.PsicologoResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Psicologo.PsicologoSalvarRequestDTO;
import br.edu.ifpb.es.cuidarme.service.AcessoService;
import br.edu.ifpb.es.cuidarme.service.PacienteService;
import br.edu.ifpb.es.cuidarme.service.PagamentoService;
import br.edu.ifpb.es.cuidarme.service.PsicologoService;
import br.edu.ifpb.es.cuidarme.service.TokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/psicologos")
public class PsicologoRestController implements PsicologoRestControllerApi {

    @Autowired
    private PsicologoMapper psicologoMapper;

    @Autowired
    private PsicologoService psicologoService;

    @Autowired
    private PacienteService pacienteService;

    @Autowired
    private PacienteMapper pacienteMapper;

    @Autowired
    private AtendimentoMapper atendimentoMapper;

    @Autowired
    private PagamentoService pagamentoService;

    @Autowired
    private PagamentoMapper pagamentoMapper;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private AcessoService acessoService;

    @Override
    @PostMapping("/cadastrar")
    public ResponseEntity<PsicologoLoginResponseDTO> adicionar(@RequestBody @Valid PsicologoSalvarRequestDTO dto) throws SistemaException {
        Psicologo objNovo = psicologoMapper.from(dto);
        Psicologo objCriado = psicologoService.criar(objNovo);

        return new ResponseEntity<>(comToken(objCriado), HttpStatus.OK);
    }

    @Override
    @PostMapping("/login")
    public ResponseEntity<PsicologoLoginResponseDTO> login(@RequestBody @Valid PsicologoLoginRequestDTO loginRequestDTO) throws SistemaException {
        Psicologo psicologo = psicologoService.validarLogin(loginRequestDTO.getEmail(), loginRequestDTO.getSenha());
        return new ResponseEntity<>(comToken(psicologo), HttpStatus.OK);
    }

    @Override
    @PostMapping("/cadastrar-pacientes/{psicologoId}")
    public ResponseEntity<PacienteResponseDTO> adicionarPaciente(@PathVariable UUID psicologoId, @RequestBody @Valid PacienteSalvarRequestDTO dto) throws SistemaException {
        Psicologo psicologo = validarExiste(psicologoId);

        if (dto.getLookupId() != null) {
            Optional<Paciente> existente = pacienteService.buscarPor(dto.getLookupId());
            if (existente.isPresent()) {
                Paciente paciente = existente.get();
                if (paciente.getPsicologo() == null
                        || !psicologoId.equals(paciente.getPsicologo().getLookupId())) {
                    throw new ConflitoException("Já existe um paciente com o ID " + dto.getLookupId() + ".");
                }
                return new ResponseEntity<>(pacienteMapper.from(paciente), HttpStatus.OK);
            }
        }

        Paciente novoPaciente = pacienteMapper.from(dto);
        novoPaciente.setPsicologo(psicologo);
        Paciente pacienteCriado = pacienteService.criar(novoPaciente);
        PacienteResponseDTO resultado = pacienteMapper.from(pacienteCriado);

        return new ResponseEntity<>(resultado, HttpStatus.CREATED);
    }

    @Override
    @GetMapping("/pacientes/{psicologoId}")
    public ResponseEntity<List<PacienteResponseDTO>> listarPacientesPorPsicologo(@PathVariable UUID psicologoId) throws SistemaException {
        Psicologo psicologo = validarExiste(psicologoId);
        List<Paciente> pacientes = psicologo.getPacientes();
        List<PacienteResponseDTO> resultado = pacientes.stream()
                .map(pacienteMapper::from)
                .toList();

        return new ResponseEntity<>(resultado, HttpStatus.OK);
    }

    @Override
    @GetMapping("/atendimentos/{psicologoId}")
    public ResponseEntity<List<AtendimentoResponseDTO>> listarAtendimentosPorPsicologo(@PathVariable UUID psicologoId) throws SistemaException {
        Psicologo psicologo = validarExiste(psicologoId);
        List<Atendimento> atendimentos = psicologo.getAtendimentos();
        List<AtendimentoResponseDTO> resultado = atendimentos.stream()
                .map(atendimentoMapper::from)
                .toList();

        return new ResponseEntity<>(resultado, HttpStatus.OK);
    }

    @Override
    @GetMapping("/pagamentos/{psicologoId}")
    public ResponseEntity<List<PagamentoResponseDTO>> listarPagamentosPorPsicologo(@PathVariable UUID psicologoId) throws SistemaException {
        validarExiste(psicologoId);
        List<Pagamento> pagamentos = pagamentoService.recuperarPorPsicologo(psicologoId);
        List<PagamentoResponseDTO> resultado = pagamentos.stream()
                .map(pagamentoMapper::from)
                .toList();

        return new ResponseEntity<>(resultado, HttpStatus.OK);
    }

    @Override
    @PatchMapping("/atualizar/{psicologoId}")
    public ResponseEntity<PsicologoResponseDTO> atualizar(@PathVariable UUID psicologoId, @RequestBody @Valid PsicologoSalvarRequestDTO dto) throws SistemaException {
        Psicologo objExistente = validarExiste(psicologoId);
        objExistente.setNome(dto.getNome());
        objExistente.setEmail(dto.getEmail());
        psicologoService.definirSenha(objExistente, dto.getSenha());
        Psicologo objAtualizado = psicologoService.atualizar(objExistente);
        PsicologoResponseDTO resultado = psicologoMapper.from(objAtualizado);

        return new ResponseEntity<>(resultado, HttpStatus.OK);
    }

    @Override
    @DeleteMapping("/remover/{psicologoId}")
    public ResponseEntity<Void> remover(@PathVariable UUID psicologoId) throws SistemaException {
        Psicologo obj = validarExiste(psicologoId);
        psicologoService.remover(obj);

        return ResponseEntity.noContent().build();
    }

    private PsicologoLoginResponseDTO comToken(Psicologo psicologo) {
        TokenService.TokenGerado token = tokenService.gerar(psicologo);
        return psicologoMapper.comToken(psicologo, token.token(), token.expiraEm());
    }

    private Psicologo validarExiste(UUID lookupId) throws SistemaException {
        acessoService.garantirPsicologo(lookupId);
        Optional<Psicologo> opt = psicologoService.buscarPor(lookupId);
        if (opt.isEmpty()) {
            throw new NaoEncontradoException("Psicólogo com o ID " + lookupId + " não foi encontrado.");
        }
        return opt.get();
    }
}
