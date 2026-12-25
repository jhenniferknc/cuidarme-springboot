package br.edu.ifpb.es.cuidarme.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import br.edu.ifpb.es.cuidarme.model.Psicologo;

@Service
public class TokenService {

    private final JwtEncoder jwtEncoder;

    private final Duration validade;

    public TokenService(JwtEncoder jwtEncoder, @Value("${jwt.validade-horas:168}") long validadeHoras) {
        this.jwtEncoder = jwtEncoder;
        this.validade = Duration.ofHours(validadeHoras);
    }

    public TokenGerado gerar(Psicologo psicologo) {
        Instant agora = Instant.now();
        Instant expiraEm = agora.plus(validade);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("cuidarme")
                .subject(psicologo.getLookupId().toString())
                .issuedAt(agora)
                .expiresAt(expiraEm)
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
        return new TokenGerado(token, expiraEm);
    }

    public record TokenGerado(String token, Instant expiraEm) {
    }

}
