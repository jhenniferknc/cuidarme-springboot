package br.edu.ifpb.es.cuidarme.prontuario;

import br.edu.ifpb.es.cuidarme.model.Paciente;
import br.edu.ifpb.es.cuidarme.model.Prontuario;
import br.edu.ifpb.es.cuidarme.model.Psicologo;
import br.edu.ifpb.es.cuidarme.repository.ProntuarioRepository;
import br.edu.ifpb.es.cuidarme.service.ProntuarioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ProntuarioServiceTest {

    @Mock
    private ProntuarioRepository repository;

    @InjectMocks
    private ProntuarioService service;

    private Prontuario prontuario(Psicologo psicologo, Paciente paciente, String descricao) {
        Prontuario prontuario = new Prontuario();
        prontuario.setLookupId(UUID.randomUUID());
        prontuario.setDescricao(descricao);
        prontuario.setPsicologo(psicologo);
        prontuario.setPaciente(paciente);
        psicologo.getProntuarios().add(prontuario);
        paciente.getProntuarios().add(prontuario);
        return prontuario;
    }

    @Test
    void removerDeveTirarOProntuarioDasListasDoPsicologoEDoPaciente() {
        Psicologo psicologo = new Psicologo();
        Paciente paciente = new Paciente();
        Prontuario removido = prontuario(psicologo, paciente, "Primeira sessão");
        Prontuario outro = prontuario(psicologo, paciente, "Segunda sessão");

        service.remover(removido);

        assertEquals(1, psicologo.getProntuarios().size());
        assertSame(outro, psicologo.getProntuarios().get(0));
        assertEquals(1, paciente.getProntuarios().size());
        assertSame(outro, paciente.getProntuarios().get(0));
        verify(repository).delete(removido);
    }

    @Test
    void removerProntuarioSemPsicologoNemPacienteDeveApagarDoMesmoJeito() {
        Prontuario antigo = new Prontuario();
        antigo.setLookupId(UUID.randomUUID());

        service.remover(antigo);

        verify(repository).delete(antigo);
    }

}
