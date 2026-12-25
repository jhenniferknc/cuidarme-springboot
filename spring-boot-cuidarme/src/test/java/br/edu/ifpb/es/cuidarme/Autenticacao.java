package br.edu.ifpb.es.cuidarme;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import java.util.UUID;

import org.springframework.test.web.servlet.request.RequestPostProcessor;

import br.edu.ifpb.es.cuidarme.model.Paciente;
import br.edu.ifpb.es.cuidarme.model.Psicologo;

public final class Autenticacao {

    public static final UUID PSICOLOGO_ID = UUID.fromString("7d3f0c5e-2b9a-4c1d-8e6f-1a2b3c4d5e6f");

    private Autenticacao() {
    }

    public static RequestPostProcessor logado() {
        return logadoComo(PSICOLOGO_ID);
    }

    public static RequestPostProcessor logadoComo(UUID psicologoId) {
        return jwt().jwt(token -> token.subject(psicologoId.toString()));
    }

    public static Psicologo psicologoLogado() {
        Psicologo psicologo = new Psicologo();
        psicologo.setLookupId(PSICOLOGO_ID);
        return psicologo;
    }

    public static Paciente pacienteDoLogado() {
        Paciente paciente = new Paciente();
        paciente.setPsicologo(psicologoLogado());
        return paciente;
    }

}
