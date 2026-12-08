package com.pulsopiura.platform.payments.infrastructure.persistence;

import com.pulsopiura.platform.payments.application.PaymentNotice;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class PaymentNoticeQuery {
    // A notice is a view of committed payment events, not a second payment state.
    // Re-evaluate tenant membership at read time, including when marking an event as read.
    private static final String VISIBLE =
            """
            with visible as (
              select e.id, p.target_type, p.target_id, p.id as proof_id, e.action,
                p.observation_count, e.occurred_at
              from app.external_payment_events e
              join app.external_payment_proofs p on p.id = e.proof_id
              where e.occurred_at >= now() - interval '30 days'
                and (
                  (p.payer_user_id = :actor and e.action in
                    ('CONFIRMED', 'CORRECTION_REQUIRED', 'REJECTED', 'NEEDS_RESOLUTION'))
                  or
                  (p.payer_user_id <> :actor and (
                      (e.action = 'PROOF_SUBMITTED' and p.status = 'PENDING_REVIEW')
                      or (e.action = 'NEEDS_RESOLUTION' and p.status = 'NEEDS_RESOLUTION')
                    ) and (
                      (p.target_type = 'RESERVATION' and exists (
                        select 1 from app.reservations r
                        join app.organization_memberships m on m.organization_id = r.organization_id
                        where r.id = p.target_id and r.organization_id = p.receiver_id
                          and m.user_id = :actor and m.status = 'ACTIVE' and m.role = 'OWNER'
                      ))
                      or
                      (p.target_type = 'MATCH' and exists (
                        select 1 from app.sports_matches m
                        where m.id = p.target_id and m.organizer_user_id = :actor
                      ))
                    ))
                )
            )
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public PaymentNoticeQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public PaymentNotice.Inbox inbox(UUID actor) {
        var rows =
                jdbc.query(
                        VISIBLE
                                + """
                                select v.*, r.event_id is not null as is_read,
                                  count(*) filter (where r.event_id is null) over () as unread
                                from visible v
                                left join app.payment_notice_reads r on r.event_id = v.id and r.user_id = :actor
                                order by v.occurred_at desc, v.id desc limit 40
                                """,
                        Map.of("actor", actor),
                        (rs, i) ->
                                new InboxRow(
                                        new PaymentNotice(
                                                rs.getObject("id", UUID.class),
                                                rs.getString("target_type"),
                                                rs.getObject("target_id", UUID.class),
                                                rs.getObject("proof_id", UUID.class),
                                                rs.getString("action"),
                                                rs.getInt("observation_count"),
                                                rs.getTimestamp("occurred_at").toInstant(),
                                                rs.getBoolean("is_read")),
                                        rs.getLong("unread")));
        return rows.isEmpty()
                ? new PaymentNotice.Inbox(List.of(), 0)
                : new PaymentNotice.Inbox(
                        rows.stream().map(InboxRow::notice).toList(), rows.getFirst().unread());
    }

    public boolean markRead(UUID actor, UUID event) {
        return jdbc.update(
                        VISIBLE
                                + """
                                insert into app.payment_notice_reads as receipt (user_id, event_id)
                                select :actor, id from visible where id = :event
                                on conflict (user_id, event_id) do update set read_at = receipt.read_at
                                """,
                        Map.of("actor", actor, "event", event))
                > 0;
    }

    private record InboxRow(PaymentNotice notice, long unread) {}
}
