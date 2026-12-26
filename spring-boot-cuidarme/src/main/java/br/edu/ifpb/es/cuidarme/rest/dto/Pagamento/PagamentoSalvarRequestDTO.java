package br.edu.ifpb.es.cuidarme.rest.dto.Pagamento;

import br.edu.ifpb.es.cuidarme.model.Metodo;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PagamentoSalvarRequestDTO {

    @NotNull(message = "Informe o valor.")
    @Positive(message = "O valor deve ser maior que zero.")
    private Integer valor;
    private LocalDateTime data;
    @NotNull(message = "Informe o método de pagamento.")
    private Metodo metodo;
    @Pattern(regexp = "PAGO|PENDENTE|CANCELADO", message = "O status deve ser PAGO, PENDENTE ou CANCELADO.")
    private String status;

}
