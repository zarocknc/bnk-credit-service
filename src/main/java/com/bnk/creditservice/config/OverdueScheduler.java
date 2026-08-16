package com.bnk.creditservice.config;

import com.bnk.creditservice.service.CreditService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Job programado de detección de créditos vencidos (Parte III).
 *
 * <p>Ejecuta {@link CreditService#markOverdue()} cada 60 segundos. Los créditos con
 * {@code dueDate < hoy} y {@code remaining > 0} se marcan como {@code OVERDUE} y se
 * publica el evento {@code bnk.credit.overdue}. También existe un disparo manual en
 * {@code POST /credits/check-overdue}.</p>
 *
 * @author BNK event-builder
 */
@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class OverdueScheduler {

    private static final Logger log = LoggerFactory.getLogger(OverdueScheduler.class);

    private final CreditService creditService;

    /**
     * Detecta y marca los créditos vencidos, publicando el evento correspondiente.
     */
    @Scheduled(fixedDelay = 60000)
    public void checkOverdueCredits() {
        creditService.markOverdue().subscribe(
            marked -> log.info("Overdue check completed: {} credits marked", marked.size()),
            error -> log.error("Overdue check failed", error));
    }
}
