package com.padaria.plataforma_padaria_back.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PedidoExpiracaoJob {
    private static final Logger log = LoggerFactory.getLogger(PedidoExpiracaoJob.class);
    private final PedidoService pedidos;

    public PedidoExpiracaoJob(PedidoService pedidos) { this.pedidos = pedidos; }

    @Scheduled(fixedDelayString = "${app.pedidos.expiracao-interval-ms:60000}", initialDelay = 30000)
    public void expirarPedidosVencidos() {
        try {
            int total = pedidos.expirarPedidosVencidos();
            if (total > 0) log.info("{} pedido(s) expirado(s) automaticamente.", total);
        } catch (Exception ex) {
            log.error("Falha ao expirar pedidos vencidos. A rotina tentará novamente no próximo ciclo.", ex);
        }
    }
}
