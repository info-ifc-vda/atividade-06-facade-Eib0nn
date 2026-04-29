import modelos.Pedido;
import modelos.ResultadoPedido;
import modelos.ResultadoColeta;
import modelos.ResultadoPagamento;
import sistemas.EstoqueService;
import sistemas.FreteService;
import sistemas.NotificacaoService;
import sistemas.PagamentoService;

/**
 * PedidoFacade fornece uma interface unificada e simplificada
 * para o processo de finalização de pedidos, ocultando a
 * complexidade dos subsistemas de Estoque, Pagamento, Frete
 * e Notificação do código cliente.
 */
public class PedidoFacade {
    private final EstoqueService     estoque     = new EstoqueService();
    private final PagamentoService   pagamento   = new PagamentoService();
    private final FreteService       frete       = new FreteService();
    private final NotificacaoService notificacao = new NotificacaoService();

    public ResultadoPedido finalizarPedido(Pedido pedido) {
        ResultadoPedido resultado = new ResultadoPedido();

        if (!estoque.verificarDisponibilidade(pedido.getProdutoId(), pedido.getQuantidade())) {
            resultado.setStatus("Falha: sem estoque");
            return resultado;
        }

        estoque.reservarItens(pedido.getProdutoId(), pedido.getQuantidade());

        if (!pagamento.validarCartao(pedido.getDadosCartao())) {
            resultado.setStatus("Falha: cartão inválido");
            return resultado;
        }

        ResultadoPagamento pagamentoResultado = pagamento.processarCobranca(
                pedido.getValorTotal(), pedido.getDadosCartao()
        );

        if (!pagamentoResultado.isSucesso()) {
            resultado.setStatus("Falha: pagamento recusado");
            return resultado;
        }

        resultado.setTransacaoId(pagamentoResultado.getTransacaoId());

        double freteValor = frete.calcularFrete(pedido.getCep(), pedido.getPeso());
        ResultadoColeta coleta = frete.agendarColeta(pedido.getCep(), pagamentoResultado.getTransacaoId());

        resultado.setFrete(freteValor);
        resultado.setPrazoEntrega(coleta.getPrazoEntrega());

        String mensagem = "Pedido confirmado! Transação: " + pagamentoResultado.getTransacaoId() +
                ", entrega em: " + coleta.getPrazoEntrega();
        notificacao.enviarEmail(pedido.getEmail(), mensagem);
        notificacao.enviarSMS(pedido.getTelefone(), mensagem);

        resultado.setStatus("Pedido finalizado com sucesso");
        return resultado;
    }

    public ResultadoPedido cancelarPedido(String produtoId, int quantidade, String transacaoId) {
        System.out.println("[Pagamento] Estornando transação " + transacaoId);
        System.out.println("[Estoque] Liberando " + quantidade + "x produto " + produtoId);

        ResultadoPedido resultado = new ResultadoPedido();
        resultado.setStatus("Pedido cancelado com sucesso");
        return resultado;
    }

    public String consultarStatus(String transacaoId) {
        return "Status da transação " + transacaoId + ": Processando ou Pago (simulado)";
    }
}