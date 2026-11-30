package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.ResumoDashboardResponse;
import com.padaria.plataforma_padaria_back.model.Pedido;
import com.padaria.plataforma_padaria_back.model.Produto;
import com.padaria.plataforma_padaria_back.model.enums.StatusPedido;
import com.padaria.plataforma_padaria_back.repository.PedidoRepository;
import com.padaria.plataforma_padaria_back.repository.ProdutoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {
    private final PedidoRepository pedidos; private final ProdutoRepository produtos;
    public AdminDashboardController(PedidoRepository pedidos, ProdutoRepository produtos) { this.pedidos=pedidos; this.produtos=produtos; }
    @GetMapping @Transactional(readOnly=true)
    public ResumoDashboardResponse resumo() {
        List<Pedido> ps = pedidos.findAllByOrderByCriadoEmDesc();
        List<Produto> pr = produtos.findAllByOrderByNomeAsc();
        LocalDate hoje=LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        BigDecimal vendas=ps.stream().filter(p -> p.getCriadoEm()!=null && p.getCriadoEm().atZoneSameInstant(ZoneId.of("America/Sao_Paulo")).toLocalDate().equals(hoje))
            .filter(p -> p.getStatus()==StatusPedido.CONCLUIDO || p.getStatus()==StatusPedido.RETIRADO)
            .map(Pedido::getValorTotal).reduce(BigDecimal.ZERO,BigDecimal::add);
        return new ResumoDashboardResponse(ps.stream().filter(p->p.getStatus()==StatusPedido.PENDENTE).count(),
            ps.stream().filter(p->p.getStatus()==StatusPedido.RECEBIDO).count(),
            pr.stream().filter(Produto::getAtivo).count(),
            pr.stream().filter(p->p.getAtivo() && p.getEstoqueAtual().compareTo(p.getEstoqueMinimo())<=0).count(),vendas);
    }
}
