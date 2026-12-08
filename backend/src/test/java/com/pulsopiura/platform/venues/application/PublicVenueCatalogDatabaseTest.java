package com.pulsopiura.platform.venues.application;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManagerFactory;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@SpringBootTest
@EnabledIfSystemProperty(named = "runExternalDatabaseTests", matches = "true")
@Transactional
class PublicVenueCatalogDatabaseTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired PublicVenueQueryService catalog;
    @Autowired EntityManagerFactory emf;

    @Test
    void dateAndSportFilterPreservesTotalAndDoesNotLoadEntitiesForEveryVenue() throws Exception {
        try (var connection = Objects.requireNonNull(jdbc.getDataSource()).getConnection()) {
            assertThat(connection.getMetaData().getURL())
                    .matches("jdbc:postgresql://(127\\.0\\.0\\.1|localhost):[0-9]+/.*test.*");
        }
        var actor = UUID.randomUUID();
        var org = UUID.randomUUID();
        jdbc.update(
                """
                insert into app.users(id,identity_subject,email,email_verified,display_name,status,created_at,updated_at)
                values (?,?,?,true,'Test catalog','ACTIVE',now(),now())
                """,
                actor,
                "cat|" + actor,
                actor + "@example.test");
        jdbc.update(
                """
                insert into app.organizations(id,name,slug,status,created_by,created_at,updated_at)
                values (?,'Test catalog',?,'ACTIVE',?,now(),now())
                """,
                org,
                "catalog-" + org,
                actor);
        var day = LocalDate.of(2026, 12, 14);
        for (int x = 0; x < 15; x++) {
            var venue = UUID.randomUUID();
            var space = UUID.randomUUID();
            String name = "Cancha de prueba %02d".formatted(x);
            jdbc.update(
                    """
                    insert into app.venues(id,organization_id,name,slug,public_slug,address,district_code,status,created_by,created_at,updated_at)
                    values (?,?,?,?,?,?,?,?,?,now(),now())
                    """,
                    venue,
                    org,
                    name,
                    "loc-" + x,
                    "loc-" + x,
                    "Dirección " + x,
                    x == 14 ? "Castilla" : (x == 2 ? "26 de octubre" : "Veintiséis de Octubre"),
                    x == 13 ? "DRAFT" : "PUBLISHED",
                    actor);
            jdbc.update(
                    """
                    insert into app.sport_spaces(id,organization_id,venue_id,name,sport_code,format_code,capacity,status,created_by,created_at,updated_at)
                    values (?,?,?,'Prueba',?,?,14,?,?,now(),now())
                    """,
                    space,
                    org,
                    venue,
                    x == 12 ? "VOLLEYBALL" : "FOOTBALL",
                    x == 12 ? "VOLLEYBALL_6" : "FOOTBALL_7",
                    x == 11 ? "DRAFT" : "PUBLISHED",
                    actor);
            jdbc.update(
                    """
                    insert into app.availability_rules(id,organization_id,sport_space_id,day_of_week,start_local_time,end_local_time,slot_minutes,price_minor,currency,valid_from,status,created_by,created_at,updated_at)
                    values (?,?,?,1,time '18:00',time '20:00',60,9000,'PEN',?,'ACTIVE',?,now(),now())
                    """,
                    UUID.randomUUID(),
                    org,
                    space,
                    day,
                    actor);
            if (x == 2) {
                jdbc.update(
                        """
                        insert into app.venue_amenities(id,organization_id,venue_id,amenity_code)
                        values (?,?,?,'PARKING')
                        """,
                        UUID.randomUUID(),
                        org,
                        venue);
            }
            if (x <= 1) {
                jdbc.update(
                        """
                        insert into app.availability_exceptions(id,organization_id,sport_space_id,starts_at,ends_at,type,status,created_by,created_at,updated_at)
                        values (?,?,?,timestamptz '2026-12-14 23:00Z',case when ?=0 then timestamptz '2026-12-15 01:00Z' else timestamptz '2026-12-15 00:00Z' end,
                        'CLOSED','ACTIVE',?,now(),now())
                        """,
                        UUID.randomUUID(),
                        org,
                        space,
                        x,
                        actor);
            }
        }
        var stats = emf.unwrap(SessionFactory.class).getStatistics();
        var previouslyEnabled = stats.isStatisticsEnabled();
        stats.setStatisticsEnabled(true);
        stats.clear();
        try {
            var first = catalog.search(" 26 de Octubre ", "football", day, 0, 2);
            assertThat(first.items())
                    .extracting(PublicVenueViews.Venue::publicSlug)
                    .containsExactly("loc-1", "loc-2");
            assertThat(first.total()).isEqualTo(10);
            assertThat(first.items().get(1).amenityCodes()).containsExactly("PARKING");
            assertThat(stats.getEntityLoadCount()).isLessThanOrEqualTo(2);
        } finally {
            stats.setStatisticsEnabled(previouslyEnabled);
        }
        var sportOnly = catalog.search("Veintiséis de Octubre", "FOOTBALL", null, 0, 1);
        assertThat(sportOnly.items().getFirst().publicSlug()).isEqualTo("loc-0");
        assertThat(sportOnly.total()).isEqualTo(11);
        assertThat(catalog.search(null, null, null, 0, 3).total()).isEqualTo(14);
        var beyond = catalog.search("Veintiseis de Octubre", "FOOTBALL", day, 9, 2);
        assertThat(beyond.items()).isEmpty();
        assertThat(beyond.total()).isEqualTo(10);
        assertThat(catalog.search("Piura", null, day, 0, 2).total()).isZero();
        assertThat(catalog.search("Veintiséis de Octubre", null, day.plusDays(1), 0, 2).total())
                .isZero();
    }
}
