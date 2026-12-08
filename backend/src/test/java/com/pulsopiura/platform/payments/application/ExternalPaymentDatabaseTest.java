package com.pulsopiura.platform.payments.application;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.pulsopiura.platform.matches.application.*;
import com.pulsopiura.platform.matches.domain.*;
import com.pulsopiura.platform.payments.application.ExternalPaymentModels.*;
import com.pulsopiura.platform.payments.domain.*;
import com.pulsopiura.platform.payments.infrastructure.persistence.ExternalPaymentStore;
import com.pulsopiura.platform.payments.infrastructure.persistence.PaymentNoticeQuery;
import com.pulsopiura.platform.reservations.application.port.ReservationStore;
import com.pulsopiura.platform.reservations.domain.*;
import jakarta.persistence.EntityManager;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Opt-in only: generated fixtures roll back; requires an isolated local PostgreSQL database. */
@SpringBootTest(
        properties = {
            "app.payments.mode=external_manual",
            "app.payments.proof-directory=${java.io.tmpdir}/pulso-external-proof-db-tests"
        })
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named = "runExternalDatabaseTests", matches = "true")
@Transactional
class ExternalPaymentDatabaseTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired ExternalPaymentService payments;
    @Autowired ExternalPaymentStore proofs;
    @Autowired PaymentNoticeQuery notices;
    @Autowired PaymentProofRetention retention;
    @Autowired ReservationStore reservations;
    @Autowired MatchStore matches;
    @Autowired MatchActivityQueryService activity;
    @Autowired EntityManager entityManager;
    UUID owner, player, organization, venue, space;
    Instant now;

    @BeforeEach
    void fixture() throws Exception {
        try (var connection = Objects.requireNonNull(jdbc.getDataSource()).getConnection()) {
            assertThat(connection.getMetaData().getURL())
                    .as("Only an isolated local test database is supported")
                    .matches("jdbc:postgresql://(127\\.0\\.0\\.1|localhost):[0-9]+/.*test.*");
        }
        now = Instant.now();
        owner = user("Owner");
        player = user("Player");
        organization = UUID.randomUUID();
        venue = UUID.randomUUID();
        space = UUID.randomUUID();
        jdbc.update(
                "insert into"
                        + " app.organizations(id,name,slug,status,created_by,created_at,updated_at)"
                        + " values (?,?,?,'ACTIVE',?,now(),now())",
                organization,
                "DB Test",
                "test-" + organization,
                owner);
        jdbc.update(
                "insert into"
                        + " app.organization_memberships(id,organization_id,user_id,role,status,created_at)"
                        + " values (?,?,?,'OWNER','ACTIVE',now())",
                UUID.randomUUID(),
                organization,
                owner);
        jdbc.update(
                "insert into"
                        + " app.venues(id,organization_id,name,slug,public_slug,address,district_code,status,created_by,created_at,updated_at)"
                        + " values (?,?,?,?,?,?,?,'PUBLISHED',?,now(),now())",
                venue,
                organization,
                "Test Venue " + venue,
                "venue-" + venue,
                "public-" + venue,
                "Test address " + venue,
                "PIURA",
                owner);
        jdbc.update(
                "insert into"
                        + " app.sport_spaces(id,organization_id,venue_id,name,sport_code,format_code,capacity,status,created_by,created_at,updated_at)"
                        + " values (?,?,?,?,'FOOTBALL','FOOTBALL_7',14,'PUBLISHED',?,now(),now())",
                space,
                organization,
                venue,
                "Test court",
                owner);
    }

    UUID user(String name) {
        UUID id = UUID.randomUUID();
        jdbc.update(
                "insert into"
                        + " app.users(id,identity_subject,email,email_verified,display_name,status,created_at,updated_at)"
                        + " values (?,?,?,true,?,'ACTIVE',now(),now())",
                id,
                "db-test|" + id,
                id + "@example.test",
                name);
        return id;
    }

    Reservation reservation(UUID customer, int offset, long deposit) {
        var start = now.plusSeconds(86400L + offset * 7200L);
        return reservations.save(
                Reservation.hold(
                        organization,
                        space,
                        customer,
                        new ReservationTimeRange(start, start.plusSeconds(3600)),
                        ReservationMoney.pen(9000),
                        ReservationMoney.pen(deposit),
                        now.plusSeconds(600),
                        new ReservationIdempotencyKey(UUID.randomUUID().toString()),
                        "a".repeat(64),
                        now));
    }

    byte[] image(int color) throws Exception {
        var image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, color);
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(image, "png", bytes);
        return bytes.toByteArray();
    }

    Destination configureReservation() {
        return payments.configureOrganization(
                owner, organization, "Owner receiver", "999888777", true, true);
    }

    @Test
    void realReservationDepositAndBalanceAreAuditedIdempotentAndSummed() throws Exception {
        var r = reservation(player, 0, 2250);
        var recipient = configureReservation();
        var file = image(0x112233);
        var first =
                payments.submit(
                        player,
                        TargetType.RESERVATION,
                        r.id(),
                        PaymentMethod.YAPE,
                        PaymentPlan.DEPOSIT,
                        "OP-DEPOSIT",
                        "deposit-key",
                        recipient.version(),
                        file);
        assertThat(first.amountMinor()).isEqualTo(2250);
        assertThat(reservations.findByIdForUpdate(r.id()).orElseThrow().status())
                .isEqualTo(ReservationStatus.PENDING_PAYMENT_CONFIRMATION);
        assertThat(
                        payments.submit(
                                        player,
                                        TargetType.RESERVATION,
                                        r.id(),
                                        PaymentMethod.YAPE,
                                        PaymentPlan.DEPOSIT,
                                        "OP-DEPOSIT",
                                        "deposit-key",
                                        recipient.version(),
                                        file)
                                .id())
                .isEqualTo(first.id());
        var ownerInbox = notices.inbox(owner);
        assertThat(ownerInbox.unread()).isOne();
        assertThat(ownerInbox.items()).hasSize(1);
        var notice = ownerInbox.items().getFirst();
        assertThat(notice.targetId()).isEqualTo(r.id());
        assertThat(notice.action()).isEqualTo("PROOF_SUBMITTED");
        assertThat(notices.inbox(player).items()).isEmpty();
        assertThat(notices.markRead(player, notice.id())).isFalse();
        mvc.perform(get("/api/v1/me/payment-notices")).andExpect(status().isUnauthorized());
        mvc.perform(
                        get("/api/v1/me/payment-notices")
                                .with(
                                        jwt().jwt(
                                                        token ->
                                                                token.subject("db-test|" + owner)
                                                                        .issuer(
                                                                                "http://localhost:8180/realms/pulso-piura"))))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.items[0].id").value(notice.id().toString()))
                .andExpect(jsonPath("$.items[0].phone").doesNotExist())
                .andExpect(jsonPath("$.unread").value(1));
        mvc.perform(
                        put("/api/v1/me/payment-notices/{id}/read", notice.id())
                                .with(
                                        jwt().jwt(
                                                        token ->
                                                                token.subject("db-test|" + player)
                                                                        .issuer(
                                                                                "http://localhost:8180/realms/pulso-piura"))))
                .andExpect(status().isNotFound());

        var stranger = user("Stranger");
        assertThat(notices.inbox(stranger).items()).isEmpty();
        assertThat(notices.markRead(stranger, notice.id())).isFalse();
        jdbc.update(
                "update app.organization_memberships set status='REVOKED' where user_id=?", owner);
        assertThat(notices.inbox(owner).items()).isEmpty();
        assertThat(notices.markRead(owner, notice.id())).isFalse();
        jdbc.update(
                "update app.organization_memberships set status='ACTIVE' where user_id=?", owner);
        mvc.perform(
                        put("/api/v1/me/payment-notices/{id}/read", notice.id())
                                .with(
                                        jwt().jwt(
                                                        token ->
                                                                token.subject("db-test|" + owner)
                                                                        .issuer(
                                                                                "http://localhost:8180/realms/pulso-piura"))))
                .andExpect(status().isNoContent());
        assertThat(notices.markRead(owner, notice.id())).isTrue();
        assertThat(notices.inbox(owner).unread()).isZero();
        assertThat(notices.inbox(owner).items().getFirst().read()).isTrue();
        payments.configureOrganization(
                owner, organization, "New receiver", "999888776", true, true);
        assertThat(proofs.get(first.id()).phone()).isEqualTo("999888777");
        assertThat(payments.decide(owner, first.id(), Decision.CONFIRMED, null).status())
                .isEqualTo("CONFIRMED");
        payments.decide(owner, first.id(), Decision.CONFIRMED, null);
        assertThat(
                        jdbc.queryForObject(
                                "select sum(amount_minor) from app.payment_orders where"
                                        + " reservation_id=? and status='PAID' and simulated=false",
                                Long.class,
                                r.id()))
                .isEqualTo(2250);
        recipient = payments.destination(player, TargetType.RESERVATION, r.id());
        var balance =
                payments.submit(
                        player,
                        TargetType.RESERVATION,
                        r.id(),
                        PaymentMethod.PLIN,
                        PaymentPlan.BALANCE,
                        "OP-BALANCE",
                        "balance-key",
                        recipient.version(),
                        image(0x445566));
        assertThat(balance.amountMinor()).isEqualTo(6750);
        assertThat(reservations.findByIdForUpdate(r.id()).orElseThrow().status())
                .isEqualTo(ReservationStatus.CONFIRMED);
        payments.decide(owner, balance.id(), Decision.CONFIRMED, null);
        assertThat(
                        jdbc.queryForObject(
                                "select sum(amount_minor) from app.payment_orders where"
                                        + " reservation_id=? and status='PAID' and simulated=false",
                                Long.class,
                                r.id()))
                .isEqualTo(9000);
        assertThat(
                        jdbc.queryForObject(
                                "select count(*) from app.external_payment_events where proof_id=?"
                                        + " and action='CONFIRMED'",
                                Long.class,
                                first.id()))
                .isEqualTo(1);
    }

    @Test
    void correctedProofReusesSameOperationAndImageWithPreservedLineage() throws Exception {
        var r = reservation(player, 1, 2250);
        var recipient = configureReservation();
        var file = image(0x223344);
        var first =
                payments.submit(
                        player,
                        TargetType.RESERVATION,
                        r.id(),
                        PaymentMethod.YAPE,
                        PaymentPlan.FULL,
                        "OP-CORRECT",
                        "first-key",
                        recipient.version(),
                        file);
        payments.decide(
                owner, first.id(), Decision.CORRECTION_REQUIRED, "Adjunta la captura completa");
        assertThat(reservations.findByIdForUpdate(r.id()).orElseThrow().status())
                .isEqualTo(ReservationStatus.PENDING_PAYMENT_CONFIRMATION);
        var replacement = payments.correct(player, first.id(), "replacement-key", file);
        assertThat(replacement.id()).isNotEqualTo(first.id());
        assertThat(payments.correct(player, first.id(), "replacement-key", file).id())
                .isEqualTo(replacement.id());
        assertThat(
                        jdbc.queryForObject(
                                "select supersedes_proof_id from app.external_payment_proofs where"
                                        + " id=?",
                                UUID.class,
                                replacement.id()))
                .isEqualTo(first.id());
        assertThat(proofs.get(first.id()).status()).isEqualTo("CORRECTION_REQUIRED");
        payments.decide(owner, replacement.id(), Decision.CONFIRMED, "Verificado");
        assertThat(
                        proofs.referenceExists(
                                recipient.phone(),
                                "YAPE",
                                "OP-CORRECT",
                                player,
                                TargetType.RESERVATION,
                                r.id()))
                .isTrue();
        assertThat(proofs.list(TargetType.RESERVATION, r.id())).hasSize(2);
    }

    @Test
    void retentionOnlyPurgesSupersededImagesAfterTheLatestVersionSettles() throws Exception {
        var r = reservation(player, 1, 2250);
        var recipient = configureReservation();
        var first =
                payments.submit(
                        player,
                        TargetType.RESERVATION,
                        r.id(),
                        PaymentMethod.YAPE,
                        PaymentPlan.DEPOSIT,
                        "OP-RETAIN",
                        "retention-first",
                        recipient.version(),
                        image(0x123456));
        payments.decide(owner, first.id(), Decision.CORRECTION_REQUIRED, "Captura incompleta");
        var second = payments.correct(player, first.id(), "retention-second", image(0x654321));
        payments.decide(owner, second.id(), Decision.CORRECTION_REQUIRED, "No se ve la operación");
        var third = payments.correct(player, second.id(), "retention-third", image(0x114422));
        jdbc.update(
                "update app.external_payment_proofs set reviewed_at=now() - interval '91 days'"
                        + " where id in (?, ?)",
                first.id(),
                second.id());
        assertThat(proofs.retentionCandidates(90)).isEmpty();
        assertThat(payments.image(player, first.id())).isNotEmpty();

        payments.decide(owner, third.id(), Decision.CONFIRMED, "Verificado");
        assertThat(proofs.retentionCandidates(90)).isEmpty();
        jdbc.update(
                "update app.external_payment_proofs set reviewed_at=now() - interval '91 days'"
                        + " where id=?",
                third.id());
        assertThat(proofs.retentionCandidates(90))
                .extracting(Proof::id)
                .containsExactlyInAnyOrder(first.id(), second.id(), third.id());

        retention.purge();
        retention.purge();
        assertThat(proofs.retentionCandidates(90)).isEmpty();
        var evidence = proofs.list(TargetType.RESERVATION, r.id());
        assertThat(evidence).hasSize(3).allMatch(p -> p.storageKey() == null);
        assertThat(evidence)
                .extracting(Proof::status)
                .containsExactly("CORRECTION_REQUIRED", "CORRECTION_REQUIRED", "CONFIRMED");
        assertThat(evidence).allMatch(p -> "OP-RETAIN".equals(p.reference()));
        assertThat(proofs.history(TargetType.RESERVATION, r.id()))
                .filteredOn(event -> "IMAGE_RETENTION_PURGED".equals(event.action()))
                .extracting(HistoryEvent::proofId)
                .containsExactlyInAnyOrder(first.id(), second.id(), third.id());
        assertThatThrownBy(() -> payments.image(player, third.id()))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void thirdObservationAllowsOneLastPrivateCorrectionThenManualResolution() throws Exception {
        var reservation = reservation(player, 5, 2250);
        var recipient = configureReservation();
        var deadlineProof =
                payments.submit(
                        player,
                        TargetType.RESERVATION,
                        reservation.id(),
                        PaymentMethod.YAPE,
                        PaymentPlan.DEPOSIT,
                        "OP-THREE",
                        "three",
                        recipient.version(),
                        image(0x00abcd));
        var current = deadlineProof;
        var stranger = user("Stranger");
        for (int count = 1; count <= 3; count++) {
            var proofId = current.id();
            assertThat(
                            payments.decide(
                                            owner,
                                            proofId,
                                            Decision.CORRECTION_REQUIRED,
                                            "Motivo " + count)
                                    .observationCount())
                    .isEqualTo(count);
            assertThat(notices.inbox(player).items())
                    .anyMatch(
                            n ->
                                    n.proofId().equals(proofId)
                                            && n.action().equals("CORRECTION_REQUIRED"));
            assertThat(notices.inbox(owner).items()).isEmpty();
            assertThat(notices.inbox(stranger).items()).isEmpty();
            assertThatThrownBy(
                            () -> payments.correct(stranger, proofId, "not-my-proof", new byte[0]))
                    .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
            assertThatThrownBy(
                            () ->
                                    payments.prepare(
                                            player,
                                            TargetType.RESERVATION,
                                            reservation.id(),
                                            PaymentMethod.YAPE,
                                            PaymentPlan.DEPOSIT,
                                            "no-new-transfer"))
                    .hasMessageContaining("no vuelvas a transferir");
            current =
                    payments.correct(player, proofId, "revision-" + count, image(0x440000 + count));
            assertThat(current.observationCount()).isEqualTo(count);
            assertThat(current.amountMinor()).isEqualTo(deadlineProof.amountMinor());
            assertThat(current.reviewExpiresAt())
                    .isEqualTo(proofs.get(deadlineProof.id()).reviewExpiresAt());
            assertThat(current.reference()).isEqualTo("OP-THREE");
            assertThat(notices.inbox(owner).items())
                    .extracting(PaymentNotice::proofId)
                    .containsExactly(current.id());
            assertThatThrownBy(() -> payments.correct(player, proofId, "fresh-key", new byte[0]))
                    .hasMessageContaining("ya fue corregido");
        }
        var last = current.id();
        assertThatThrownBy(
                        () -> payments.decide(owner, last, Decision.CORRECTION_REQUIRED, "Cuarta"))
                .hasMessageContaining("tres observaciones");
        assertThat(
                        payments.decide(owner, last, Decision.NEEDS_RESOLUTION, "Revisar abono")
                                .status())
                .isEqualTo("NEEDS_RESOLUTION");
        assertThat(notices.inbox(owner).items())
                .extracting(PaymentNotice::action)
                .containsExactly("NEEDS_RESOLUTION");
        assertThat(notices.inbox(player).items())
                .extracting(PaymentNotice::action)
                .contains("NEEDS_RESOLUTION");
        assertThatThrownBy(() -> payments.correct(player, last, "extra", new byte[0]))
                .hasMessageContaining("ya fue corregido");
        jdbc.update(
                "update app.external_payment_proofs set reviewed_at=now() - interval '91 days'"
                        + " where target_id=?",
                reservation.id());
        assertThat(proofs.retentionCandidates(90)).isEmpty();
        assertThat(payments.image(player, deadlineProof.id())).isNotEmpty();
        assertThat(
                        jdbc.queryForObject(
                                "select count(*) from app.payment_orders where reservation_id=?",
                                Long.class,
                                reservation.id()))
                .isZero();
    }

    @Test
    void expiredReservationWithEvidenceRemainsInCustomerHistory() throws Exception {
        var r = reservation(player, 2, 2250);
        var recipient = configureReservation();
        var proof =
                payments.submit(
                        player,
                        TargetType.RESERVATION,
                        r.id(),
                        PaymentMethod.YAPE,
                        PaymentPlan.FULL,
                        "OP-LATE",
                        "late-key",
                        recipient.version(),
                        image(0x334455));
        jdbc.update(
                "update app.reservations set status='EXPIRED',expires_at=null where id=?", r.id());
        jdbc.update(
                "update app.external_payment_proofs set review_expires_at=? where id=?",
                Timestamp.from(now.minusSeconds(1)),
                proof.id());
        entityManager.clear();
        assertThat(proofs.expiredProofs(Instant.now())).contains(proof.id());
        payments.expireIfDue(proof.id());
        payments.expireIfDue(proof.id());
        assertThat(notices.inbox(owner).items())
                .extracting(PaymentNotice::action)
                .containsExactly("NEEDS_RESOLUTION");
        assertThat(notices.inbox(player).items())
                .extracting(PaymentNotice::action)
                .containsExactly("NEEDS_RESOLUTION");
        assertThat(reservations.findByCustomer(player, 0, 20))
                .extracting(Reservation::id)
                .contains(r.id());
        assertThat(reservations.countByCustomer(player)).isEqualTo(1);
        assertThat(payments.list(player, TargetType.RESERVATION, r.id()))
                .extracting(ProofView::status)
                .containsExactly("NEEDS_RESOLUTION");
        assertThat(
                        jdbc.queryForObject(
                                "select count(*) from app.payment_orders where reservation_id=?",
                                Long.class,
                                r.id()))
                .isZero();
    }

    @Test
    void matchProofAppearsBeforeJoiningAndConfirmationCreatesRealParticipantLedger()
            throws Exception {
        var r = reservation(owner, 3, 0);
        r.confirmWithoutPayment(now);
        r = reservations.save(r);
        var match =
                SportsMatch.draft(
                        organization,
                        r.id(),
                        space,
                        owner,
                        "Database match",
                        "FOOTBALL",
                        "FOOTBALL_7",
                        SkillLevel.ALL_LEVELS,
                        1,
                        4,
                        false,
                        1500,
                        MatchVisibility.PUBLIC,
                        "No refunds",
                        r.timeRange().startsAt(),
                        r.timeRange().endsAt(),
                        now);
        match.publish(owner, now);
        match = matches.save(match);
        var recipient =
                payments.configure(
                        owner,
                        TargetType.MATCH,
                        match.id(),
                        "Match receiver",
                        "999888775",
                        true,
                        true);
        var prepared =
                payments.prepare(
                        player,
                        TargetType.MATCH,
                        match.id(),
                        PaymentMethod.YAPE,
                        PaymentPlan.FULL,
                        "prepare-match-key");
        assertThat(prepared.amountMinor()).isEqualTo(1500);
        assertThat(prepared.expiresAt()).isBeforeOrEqualTo(Instant.now().plusSeconds(300));
        var proof =
                payments.submit(
                        player,
                        TargetType.MATCH,
                        match.id(),
                        PaymentMethod.YAPE,
                        PaymentPlan.FULL,
                        "OP-MATCH",
                        "match-key",
                        recipient.version(),
                        image(0x556677));
        assertThat(notices.inbox(owner).items())
                .extracting(PaymentNotice::action)
                .containsExactly("PROOF_SUBMITTED");
        assertThat(notices.inbox(player).items()).isEmpty();
        var pending = activity.forPlayer(player);
        assertThat(pending).hasSize(1);
        assertThat(pending.getFirst().participationStatus()).isEqualTo("PENDING_REVIEW");
        assertThat(pending.getFirst().paidMinor()).isZero();
        payments.decide(owner, proof.id(), Decision.CORRECTION_REQUIRED, "Imagen incompleta");
        var matchRevision =
                payments.correct(player, proof.id(), "match-correction", image(0x558888));
        assertThat(proofs.get(matchRevision.id()).ledgerOrderId())
                .isEqualTo(proofs.get(proof.id()).ledgerOrderId());
        assertThat(payments.decide(owner, matchRevision.id(), Decision.CONFIRMED, null).status())
                .isEqualTo("CONFIRMED");
        assertThat(notices.inbox(owner).items()).isEmpty();
        assertThat(notices.inbox(player).unread()).isEqualTo(2);
        var outcome =
                notices.inbox(player).items().stream()
                        .filter(n -> n.action().equals("CONFIRMED"))
                        .findFirst()
                        .orElseThrow();
        assertThat(outcome.targetType()).isEqualTo("MATCH");
        assertThat(outcome.targetId()).isEqualTo(match.id());
        assertThat(outcome.action()).isEqualTo("CONFIRMED");
        assertThat(notices.markRead(owner, outcome.id())).isFalse();
        assertThat(notices.markRead(player, outcome.id())).isTrue();
        assertThat(notices.inbox(player).unread()).isOne();
        var confirmed = activity.forPlayer(player);
        assertThat(confirmed).hasSize(1);
        assertThat(confirmed.getFirst().participationStatus()).isEqualTo("JOINED");
        assertThat(confirmed.getFirst().paidMinor()).isEqualTo(1500);
        assertThat(
                        jdbc.queryForObject(
                                "select simulated from app.match_join_orders where id=?",
                                Boolean.class,
                                proofs.get(proof.id()).ledgerOrderId()))
                .isFalse();
    }

    @Test
    void receiptReviewKeepsDatabaseOverlapProtection() throws Exception {
        var r = reservation(player, 4, 2250);
        var recipient = configureReservation();
        payments.submit(
                player,
                TargetType.RESERVATION,
                r.id(),
                PaymentMethod.YAPE,
                PaymentPlan.DEPOSIT,
                "OP-BLOCK",
                "block-key",
                recipient.version(),
                image(0x123456));
        entityManager.flush();
        assertThat(
                        reservations.findBlocking(
                                space,
                                r.timeRange().startsAt(),
                                r.timeRange().endsAt(),
                                Instant.now()))
                .extracting(Reservation::id)
                .contains(r.id());
        jdbc.execute(
                (org.springframework.jdbc.core.ConnectionCallback<Void>)
                        connection -> {
                            var savepoint = connection.setSavepoint();
                            try (var statement =
                                    connection.prepareStatement(
                                            "insert into app.reservations"
                                                    + " (id,organization_id,sport_space_id,customer_user_id,starts_at,ends_at,status,total_minor,deposit_minor,currency,expires_at,idempotency_key,request_fingerprint,created_at,updated_at)"
                                                    + " select"
                                                    + " ?,organization_id,sport_space_id,customer_user_id,starts_at,ends_at,'HOLD',total_minor,deposit_minor,currency,expires_at,?,request_fingerprint,created_at,updated_at"
                                                    + " from app.reservations where id=?")) {
                                statement.setObject(1, UUID.randomUUID());
                                statement.setString(2, "overlap-" + UUID.randomUUID());
                                statement.setObject(3, r.id());
                                assertThatThrownBy(statement::executeUpdate)
                                        .isInstanceOf(java.sql.SQLException.class)
                                        .satisfies(
                                                ex ->
                                                        assertThat(
                                                                        ((java.sql.SQLException) ex)
                                                                                .getSQLState())
                                                                .isEqualTo("23P01"));
                            } finally {
                                connection.rollback(savepoint);
                                connection.releaseSavepoint(savepoint);
                            }
                            return null;
                        });
    }

    @Test
    void preparationPersistsSnapshotAndOneActiveProofSurvivesReload() throws Exception {
        var r = reservation(player, 0, 2250);
        var recipient = configureReservation();
        var prepared =
                payments.prepare(
                        player,
                        TargetType.RESERVATION,
                        r.id(),
                        PaymentMethod.YAPE,
                        PaymentPlan.DEPOSIT,
                        "prepare-reload");
        payments.configureOrganization(
                owner, organization, "Changed receiver", "988777666", true, true);
        var recovered = payments.preparation(player, TargetType.RESERVATION, r.id());
        assertThat(recovered.preparation().amountMinor()).isEqualTo(prepared.amountMinor());
        assertThat(recovered.preparation().expiresAt())
                .isEqualTo(prepared.expiresAt().truncatedTo(java.time.temporal.ChronoUnit.MICROS));
        assertThat(recovered.preparation().destination().phone()).isEqualTo(recipient.phone());
        assertThat(payments.preparation(owner, TargetType.RESERVATION, r.id())).isNull();
        payments.configureOrganization(
                owner, organization, "Owner receiver", "999888777", true, true);
        var proof =
                payments.submit(
                        player,
                        TargetType.RESERVATION,
                        r.id(),
                        PaymentMethod.YAPE,
                        PaymentPlan.DEPOSIT,
                        "RELOAD-OP",
                        "reload-upload",
                        recipient.version(),
                        image(0xabcdef));
        assertThat(payments.preparation(player, TargetType.RESERVATION, r.id())).isNull();
        assertThat(payments.list(player, TargetType.RESERVATION, r.id()))
                .extracting(ProofView::id)
                .containsExactly(proof.id());
        assertThatThrownBy(
                        () ->
                                payments.submit(
                                        player,
                                        TargetType.RESERVATION,
                                        r.id(),
                                        PaymentMethod.YAPE,
                                        PaymentPlan.DEPOSIT,
                                        "OTHER-OP",
                                        "other-upload",
                                        recipient.version(),
                                        image(0x123456)))
                .hasMessageContaining("comprobante pendiente");
        assertThat(
                        jdbc.queryForObject(
                                "select count(*) from app.external_payment_proofs where"
                                        + " target_id=?",
                                Long.class,
                                r.id()))
                .isEqualTo(1);

        jdbc.execute("SAVEPOINT duplicate_active_proof");
        try {
            assertThatThrownBy(
                            () ->
                                    jdbc.update(
                                            """
                                            insert into app.external_payment_proofs(id,target_type,target_id,receiver_id,payer_user_id,payer_name,amount_minor,method,plan,status,holder_name,phone,image_sha256,image_size,idempotency_key,created_at,review_expires_at)
                                            select gen_random_uuid(),target_type,target_id,receiver_id,payer_user_id,payer_name,amount_minor,method,plan,status,holder_name,phone,repeat('f',64),image_size,'bypass-new-key',created_at,review_expires_at
                                            from app.external_payment_proofs where id=?
                                            """,
                                            proof.id()))
                    .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class)
                    .hasMessageContaining("uq_external_payment_active_payer_target");
        } finally {
            jdbc.execute("ROLLBACK TO SAVEPOINT duplicate_active_proof");
        }
    }
}
