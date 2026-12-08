package com.pulsopiura.platform.payments.application;

import com.pulsopiura.platform.payments.infrastructure.persistence.ExternalPaymentStore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

/** Records expiration as a regular payment transition, independently of browser activity. */
@Component
public class PaymentReviewExpiry {
    private static final Logger LOG = LoggerFactory.getLogger(PaymentReviewExpiry.class);
    private final ExternalPaymentStore store;
    private final ExternalPaymentService payments;

    public PaymentReviewExpiry(ExternalPaymentStore store, ExternalPaymentService payments) {
        this.store = store;
        this.payments = payments;
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void expireBatch() {
        if (!payments.enabled()) return;
        for (var id : store.expiredProofs(Instant.now())) {
            try {
                payments.expireIfDue(id);
            } catch (RuntimeException failure) {
                LOG.warn("Could not resolve expiration for payment proof {}", id, failure);
            }
        }
    }
}
