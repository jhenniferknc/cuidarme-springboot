package br.edu.ifpb.es.cuidarme.pagamento;

import br.edu.ifpb.es.cuidarme.mapper.PagamentoMapper;
import br.edu.ifpb.es.cuidarme.model.Atendimento;
import br.edu.ifpb.es.cuidarme.model.Metodo;
import br.edu.ifpb.es.cuidarme.model.Paciente;
import br.edu.ifpb.es.cuidarme.model.Pagamento;
import br.edu.ifpb.es.cuidarme.model.StatusPagamento;
import br.edu.ifpb.es.cuidarme.rest.dto.Pagamento.PagamentoResponseDTO;
import br.edu.ifpb.es.cuidarme.rest.dto.Pagamento.PagamentoSalvarRequestDTO;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PagamentoMapperTest {

    private final PagamentoMapper mapper = new PagamentoMapper();

    @Test
    void semStatusNemDataDeveSerPagoAgora() {
        PagamentoSalvarRequestDTO dto = new PagamentoSalvarRequestDTO();
        dto.setValor(150);
        dto.setMetodo(Metodo.PIX);

        Pagamento pagamento = mapper.from(dto);

        assertEquals(StatusPagamento.PAGO, pagamento.getStatusPagamento());
        assertNotNull(pagamento.getData());
    }

    @Test
    void deveManterStatusEDataInformados() {
        LocalDateTime data = LocalDateTime.of(2026, 12, 1, 14, 0);
        PagamentoSalvarRequestDTO dto = new PagamentoSalvarRequestDTO();
        dto.setValor(150);
        dto.setMetodo(Metodo.CARTAO);
        dto.setStatus("PENDENTE");
        dto.setData(data);

        Pagamento pagamento = mapper.from(dto);

        assertEquals(StatusPagamento.PENDENTE, pagamento.getStatusPagamento());
        assertEquals(data, pagamento.getData());
    }

    @Test
    void respostaDeveTrazerPacienteEConsulta() {
        Paciente paciente = new Paciente();
        paciente.setLookupId(UUID.randomUUID());
        paciente.setNome("Maria Souza");
        Atendimento atendimento = new Atendimento();
        atendimento.setLookupId(UUID.randomUUID());
        atendimento.setData(LocalDateTime.of(2026, 12, 1, 14, 0));

        Pagamento pagamento = new Pagamento();
        pagamento.setValor(150);
        pagamento.setStatusPagamento(StatusPagamento.PAGO);
        pagamento.setPaciente(paciente);
        pagamento.setAtendimento(atendimento);

        PagamentoResponseDTO dto = mapper.from(pagamento);

        assertEquals(paciente.getLookupId(), dto.getPacienteId());
        assertEquals("Maria Souza", dto.getPacienteNome());
        assertEquals(atendimento.getLookupId(), dto.getAtendimentoId());
        assertEquals(atendimento.getData(), dto.getAtendimentoData());
    }

    @Test
    void respostaSemPacienteNemConsultaNaoQuebra() {
        Pagamento pagamento = new Pagamento();
        pagamento.setValor(150);

        PagamentoResponseDTO dto = mapper.from(pagamento);

        assertNull(dto.getPacienteNome());
        assertNull(dto.getAtendimentoId());
    }

}
