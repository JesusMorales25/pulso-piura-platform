package com.pulsopiura.platform.payments.api;

import com.pulsopiura.platform.identity.application.CurrentUserService;
import com.pulsopiura.platform.payments.application.PaymentNotice;
import com.pulsopiura.platform.payments.infrastructure.persistence.PaymentNoticeQuery;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.NoSuchElementException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/me/payment-notices")
public class PaymentNoticeController {
    private final CurrentUserService users;
    private final PaymentNoticeQuery notices;

    public PaymentNoticeController(CurrentUserService users, PaymentNoticeQuery notices) {
        this.users = users;
        this.notices = notices;
    }

    @GetMapping
    public ResponseEntity<PaymentNotice.Inbox> inbox(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(notices.inbox(users.provision(jwt).id()));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        if (!notices.markRead(users.provision(jwt).id(), id)) {
            throw new NoSuchElementException("Aviso no encontrado");
        }
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
