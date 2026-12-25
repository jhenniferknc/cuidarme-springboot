package br.edu.ifpb.es.cuidarme.mapper;

import java.time.Instant;

import br.edu.ifpb.es.cuidarme.model.Psicologo;
import br.edu.ifpb.es.cuidarme.rest.dto.Psicologo.PsicologoLoginResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Psicologo.PsicologoResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Psicologo.PsicologoSalvarRequestDTO;
import org.springframework.stereotype.Component;

@Component
public class PsicologoMapper {

    public Psicologo from(PsicologoSalvarRequestDTO from) {
        Psicologo psicologo = new Psicologo();
        psicologo.setNome(from.getNome());
        psicologo.setEmail(from.getEmail());
        psicologo.setSenha(from.getSenha());
        return psicologo;
    }

    public PsicologoResponseDTO from(Psicologo from) {
        PsicologoResponseDTO psicologoResponseDTO = new PsicologoResponseDTO();
        psicologoResponseDTO.setNome(from.getNome());
        psicologoResponseDTO.setLookupId(from.getLookupId());
        psicologoResponseDTO.setEmail(from.getEmail());
        return psicologoResponseDTO;
    }

    public PsicologoLoginResponseDTO comToken(Psicologo from, String token, Instant expiraEm) {
        PsicologoLoginResponseDTO dto = new PsicologoLoginResponseDTO();
        dto.setNome(from.getNome());
        dto.setLookupId(from.getLookupId());
        dto.setEmail(from.getEmail());
        dto.setToken(token);
        dto.setExpiraEm(expiraEm);
        return dto;
    }

}