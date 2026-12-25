package br.edu.ifpb.es.cuidarme.rest.dto.Psicologo;

import java.time.Instant;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class PsicologoLoginResponseDTO extends PsicologoResponseDTO {

    private String token;
    private Instant expiraEm;

}
