package br.edu.ifpb.es.cuidarme.service;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import br.edu.ifpb.es.cuidarme.exception.AcessoNegadoException;
import br.edu.ifpb.es.cuidarme.exception.NaoAutorizadoException;
import br.edu.ifpb.es.cuidarme.exception.SistemaException;
import br.edu.ifpb.es.cuidarme.model.Paciente;

@Service
public class AcessoService {

    private static final String MENSAGEM_ACESSO_NEGADO = "Você não tem acesso a este recurso.";

    public UUID psicologoLogado() throws SistemaException {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (!(autenticacao instanceof JwtAuthenticationToken token)) {
            throw new NaoAutorizadoException("Sessão inválida ou expirada. Faça login novamente.");
        }
        try {
            return UUID.fromString(token.getName());
        } catch (IllegalArgumentException ex) {
            throw new NaoAutorizadoException("Sessão inválida ou expirada. Faça login novamente.");
        }
    }

    public void garantirPsicologo(UUID psicologoId) throws SistemaException {
        if (!psicologoLogado().equals(psicologoId)) {
            throw new AcessoNegadoException(MENSAGEM_ACESSO_NEGADO);
        }
    }

    public void garantirPaciente(Paciente paciente) throws SistemaException {
        if (paciente == null || paciente.getPsicologo() == null) {
            throw new AcessoNegadoException(MENSAGEM_ACESSO_NEGADO);
        }
        garantirPsicologo(paciente.getPsicologo().getLookupId());
    }

}
