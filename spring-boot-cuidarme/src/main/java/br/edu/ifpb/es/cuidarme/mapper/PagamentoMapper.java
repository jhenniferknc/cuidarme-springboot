package br.edu.ifpb.es.cuidarme.mapper;

import br.edu.ifpb.es.cuidarme.model.Pagamento;
import br.edu.ifpb.es.cuidarme.model.StatusPagamento;
import br.edu.ifpb.es.cuidarme.rest.dto.Pagamento.PagamentoResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Pagamento.PagamentoSalvarRequestDTO;
import br.edu.ifpb.es.cuidarme.service.PacienteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class PagamentoMapper {

    @Autowired
    private PacienteService pacienteService;

    public Pagamento from(PagamentoSalvarRequestDTO from) {
        Pagamento pagamento = new Pagamento();
        pagamento.setData(from.getData() != null ? from.getData() : LocalDateTime.now());
        pagamento.setValor(from.getValor());
        pagamento.setMetodo(from.getMetodo());
        pagamento.setStatusPagamento(from.getStatus() != null ? StatusPagamento.valueOf(from.getStatus()) : StatusPagamento.PAGO);
        return pagamento;
    }

    public PagamentoResponseDTO from(Pagamento from) {
        PagamentoResponseDTO pagamentoResponseDTO = new PagamentoResponseDTO();
        pagamentoResponseDTO.setLookupId(from.getLookupId());
        pagamentoResponseDTO.setData(from.getData());
        pagamentoResponseDTO.setValor(from.getValor());
        pagamentoResponseDTO.setMetodo(from.getMetodo());
        pagamentoResponseDTO.setStatus(from.getStatusPagamento());
        if (from.getPaciente() != null) {
            pagamentoResponseDTO.setPacienteId(from.getPaciente().getLookupId());
            pagamentoResponseDTO.setPacienteNome(from.getPaciente().getNome());
        }
        if (from.getAtendimento() != null) {
            pagamentoResponseDTO.setAtendimentoId(from.getAtendimento().getLookupId());
            pagamentoResponseDTO.setAtendimentoData(from.getAtendimento().getData());
        }
        return pagamentoResponseDTO;
    }

}