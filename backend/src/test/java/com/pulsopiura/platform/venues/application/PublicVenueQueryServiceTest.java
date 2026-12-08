package com.pulsopiura.platform.venues.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pulsopiura.platform.organizations.application.OrganizationSettingsQuery;
import com.pulsopiura.platform.venues.domain.VenueStatus;
import com.pulsopiura.platform.venues.infrastructure.persistence.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

class PublicVenueQueryServiceTest {
    private final VenueRepository venues = mock(VenueRepository.class);
    private final SportSpaceRepository spaces = mock(SportSpaceRepository.class);
    private final AvailabilityRuleRepository rules = mock(AvailabilityRuleRepository.class);
    private final AvailabilityExceptionRepository exceptions =
            mock(AvailabilityExceptionRepository.class);
    private final AmenityService amenities = mock(AmenityService.class);
    private final OrganizationSettingsQuery settings = mock(OrganizationSettingsQuery.class);
    private final PublicVenueCatalogRepository catalog = mock(PublicVenueCatalogRepository.class);
    private PublicVenueQueryService service;

    @BeforeEach
    void setUp() {
        service =
                new PublicVenueQueryService(
                        venues, spaces, rules, exceptions, amenities, settings, catalog);
    }

    @Test
    void districtOptionsComeOnlyFromPublishedVenuesAndAreUnique() {
        var piura = mock(VenueEntity.class);
        var duplicate = mock(VenueEntity.class);
        var castilla = mock(VenueEntity.class);
        when(piura.districtCode()).thenReturn("PIURA");
        when(duplicate.districtCode()).thenReturn(" piura ");
        when(castilla.districtCode()).thenReturn("CASTILLA");
        when(venues.findAllByStatusOrderByNameAsc(VenueStatus.PUBLISHED))
                .thenReturn(List.of(piura, duplicate, castilla));
        assertThat(service.districts()).containsExactly("Castilla", "Piura");
        verify(venues).findAllByStatusOrderByNameAsc(VenueStatus.PUBLISHED);
    }

    @Test
    void buildsSlotsInOrganizationTimezoneAndAppliesExceptions() {
        var organizationId = UUID.randomUUID();
        var actorId = UUID.randomUUID();
        var now = Instant.parse("2026-09-04T12:00:00Z");
        var venue =
                VenueEntity.create(
                        organizationId,
                        actorId,
                        "Complejo Norte",
                        "complejo-norte",
                        "Piura",
                        "PIURA",
                        null,
                        null,
                        null,
                        now);
        venue.publish(now);
        var space =
                SportSpaceEntity.create(
                        organizationId,
                        venue.id(),
                        actorId,
                        "Cancha 1",
                        "FOOTBALL",
                        "FOOTBALL_7",
                        14,
                        "SYNTHETIC_GRASS",
                        false,
                        now);
        space.publish(now);
        var date = LocalDate.of(2026, 9, 7);
        var rule =
                AvailabilityRuleEntity.create(
                        organizationId,
                        space.id(),
                        actorId,
                        1,
                        LocalTime.of(18, 0),
                        LocalTime.of(20, 0),
                        60,
                        9000,
                        date,
                        null,
                        now);
        var closure =
                AvailabilityExceptionEntity.create(
                        organizationId,
                        space.id(),
                        actorId,
                        Instant.parse("2026-09-07T23:00:00Z"),
                        Instant.parse("2026-09-08T00:00:00Z"),
                        "CLOSED",
                        null,
                        "Mantenimiento",
                        now);
        var specialPrice =
                AvailabilityExceptionEntity.create(
                        organizationId,
                        space.id(),
                        actorId,
                        Instant.parse("2026-09-08T00:00:00Z"),
                        Instant.parse("2026-09-08T01:00:00Z"),
                        "SPECIAL_PRICE",
                        7000L,
                        null,
                        now);

        when(spaces.findByIdAndStatus(space.id(), VenueStatus.PUBLISHED))
                .thenReturn(Optional.of(space));
        when(venues.findByIdAndOrganizationId(venue.id(), organizationId))
                .thenReturn(Optional.of(venue));
        when(settings.requireActiveTimezone(organizationId)).thenReturn(ZoneId.of("America/Lima"));
        when(rules.findAllByOrganizationIdAndSportSpaceIdOrderByDayOfWeekAscStartLocalTimeAsc(
                        organizationId, space.id()))
                .thenReturn(List.of(rule));
        when(exceptions.findAllByOrganizationIdAndSportSpaceIdOrderByStartsAtAsc(
                        organizationId, space.id()))
                .thenReturn(List.of(closure, specialPrice));

        var result = service.availability(space.id(), date);

        assertThat(result.timezone()).isEqualTo("America/Lima");
        assertThat(result.slots()).hasSize(1);
        assertThat(result.slots().getFirst().startsAt())
                .isEqualTo(Instant.parse("2026-09-08T00:00:00Z"));
        assertThat(result.slots().getFirst().priceMinor()).isEqualTo(7000);
        verify(venues).findByIdAndOrganizationId(venue.id(), organizationId);

        var quote =
                service.requireBookableSlot(
                        space.id(),
                        Instant.parse("2026-09-08T00:00:00Z"),
                        Instant.parse("2026-09-08T01:00:00Z"));
        assertThat(quote.organizationId()).isEqualTo(organizationId);
        assertThat(quote.priceMinor()).isEqualTo(7000);
    }

    @Test
    void stopsSlotGenerationAtLateDayBoundaryWithoutWrappingToNextDay() {
        var organizationId = UUID.randomUUID();
        var actorId = UUID.randomUUID();
        var now = Instant.parse("2026-09-04T12:00:00Z");
        var date = LocalDate.of(2026, 9, 7);
        var venue = publishedVenue(organizationId, actorId, now);
        var space = publishedSpace(organizationId, venue.id(), actorId, now);
        var rule =
                AvailabilityRuleEntity.create(
                        organizationId,
                        space.id(),
                        actorId,
                        1,
                        LocalTime.of(8, 0),
                        LocalTime.of(23, 0),
                        60,
                        9000,
                        date,
                        null,
                        now);

        when(spaces.findByIdAndStatus(space.id(), VenueStatus.PUBLISHED))
                .thenReturn(Optional.of(space));
        when(venues.findByIdAndOrganizationId(venue.id(), organizationId))
                .thenReturn(Optional.of(venue));
        when(settings.requireActiveTimezone(organizationId)).thenReturn(ZoneId.of("America/Lima"));
        when(rules.findAllByOrganizationIdAndSportSpaceIdOrderByDayOfWeekAscStartLocalTimeAsc(
                        organizationId, space.id()))
                .thenReturn(List.of(rule));
        when(exceptions.findAllByOrganizationIdAndSportSpaceIdOrderByStartsAtAsc(
                        organizationId, space.id()))
                .thenReturn(List.of());

        var result = service.availability(space.id(), date);

        assertThat(result.slots()).hasSize(15);
        assertThat(result.slots().getLast().endsAt())
                .isEqualTo(Instant.parse("2026-09-08T04:00:00Z"));
    }

    @Test
    void quotesMultipleConsecutiveSlotsAsOneReservation() {
        var organizationId = UUID.randomUUID();
        var actorId = UUID.randomUUID();
        var now = Instant.parse("2026-09-04T12:00:00Z");
        var date = LocalDate.of(2026, 9, 7);
        var venue = publishedVenue(organizationId, actorId, now);
        var space = publishedSpace(organizationId, venue.id(), actorId, now);
        var rule =
                AvailabilityRuleEntity.create(
                        organizationId,
                        space.id(),
                        actorId,
                        1,
                        LocalTime.of(18, 0),
                        LocalTime.of(21, 0),
                        60,
                        9000,
                        date,
                        null,
                        now);

        when(spaces.findByIdAndStatus(space.id(), VenueStatus.PUBLISHED))
                .thenReturn(Optional.of(space));
        when(venues.findByIdAndOrganizationId(venue.id(), organizationId))
                .thenReturn(Optional.of(venue));
        when(settings.requireActiveTimezone(organizationId)).thenReturn(ZoneId.of("America/Lima"));
        when(rules.findAllByOrganizationIdAndSportSpaceIdOrderByDayOfWeekAscStartLocalTimeAsc(
                        organizationId, space.id()))
                .thenReturn(List.of(rule));
        when(exceptions.findAllByOrganizationIdAndSportSpaceIdOrderByStartsAtAsc(
                        organizationId, space.id()))
                .thenReturn(List.of());

        var quote =
                service.requireBookableSlot(
                        space.id(),
                        Instant.parse("2026-09-07T23:00:00Z"),
                        Instant.parse("2026-09-08T02:00:00Z"));

        assertThat(quote.startsAt()).isEqualTo(Instant.parse("2026-09-07T23:00:00Z"));
        assertThat(quote.endsAt()).isEqualTo(Instant.parse("2026-09-08T02:00:00Z"));
        assertThat(quote.priceMinor()).isEqualTo(27000);
        assertThat(quote.currency()).isEqualTo("PEN");
    }

    @Test
    void canonicalizesFiltersWithoutChangingPagination() {
        var date = LocalDate.of(2026, 9, 7);
        var expected = new PublicVenueViews.VenuePage(List.of(), 3, 5, 11);
        when(catalog.search("Veintiséis de Octubre", "FOOTBALL", date, 3, 5)).thenReturn(expected);
        assertThat(service.search(" 26 de octubre ", " football ", date, 3, 5)).isEqualTo(expected);
        assertThat(service.search("No es un distrito", null, date, 0, 5).total()).isZero();
    }

    @Test
    void doesNotExposeDraftSpaceThroughPublicAvailability() {
        var spaceId = UUID.randomUUID();
        when(spaces.findByIdAndStatus(spaceId, VenueStatus.PUBLISHED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.availability(spaceId, LocalDate.of(2026, 9, 7)))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessage("Cancha no encontrada");
    }

    @Test
    void resolvesPublicVenueOnlyWithPublishedStatus() {
        var organizationId = UUID.randomUUID();
        var actorId = UUID.randomUUID();
        var now = Instant.parse("2026-09-04T12:00:00Z");
        var venue = publishedVenue(organizationId, actorId, now);
        when(venues.findByPublicSlugAndStatus(venue.publicSlug(), VenueStatus.PUBLISHED))
                .thenReturn(Optional.of(venue));
        when(amenities.venueAmenities(organizationId, venue.id())).thenReturn(java.util.Set.of());

        var result = service.getVenue(venue.publicSlug());

        assertThat(result.publicSlug()).isEqualTo(venue.publicSlug());
        assertThat(result.adminRating()).isNull();
        assertThat(result.adminRatingCount()).isNull();
        verify(venues).findByPublicSlugAndStatus(venue.publicSlug(), VenueStatus.PUBLISHED);
    }

    @Test
    void exposesConfiguredAdminRatingInPublicVenue() {
        var organizationId = UUID.randomUUID();
        var actorId = UUID.randomUUID();
        var now = Instant.parse("2026-09-04T12:00:00Z");
        var venue =
                VenueEntity.create(
                        organizationId,
                        actorId,
                        "Complejo Norte",
                        "complejo-norte",
                        "Piura",
                        "PIURA",
                        null,
                        null,
                        null,
                        new BigDecimal("4.9"),
                        142,
                        now);
        venue.publish(now);
        when(venues.findByPublicSlugAndStatus(venue.publicSlug(), VenueStatus.PUBLISHED))
                .thenReturn(Optional.of(venue));
        when(amenities.venueAmenities(organizationId, venue.id())).thenReturn(java.util.Set.of());

        var result = service.getVenue(venue.publicSlug());

        assertThat(result.adminRating()).isEqualByComparingTo("4.9");
        assertThat(result.adminRatingCount()).isEqualTo(142);
    }

    private VenueEntity publishedVenue(UUID organizationId, UUID actorId, Instant now) {
        var venue =
                VenueEntity.create(
                        organizationId,
                        actorId,
                        "Complejo Norte",
                        "complejo-norte",
                        "Piura",
                        "PIURA",
                        null,
                        null,
                        null,
                        now);
        venue.publish(now);
        return venue;
    }

    private SportSpaceEntity publishedSpace(
            UUID organizationId, UUID venueId, UUID actorId, Instant now) {
        var space =
                SportSpaceEntity.create(
                        organizationId,
                        venueId,
                        actorId,
                        "Cancha 1",
                        "FOOTBALL",
                        "FOOTBALL_7",
                        14,
                        "SYNTHETIC_GRASS",
                        false,
                        now);
        space.publish(now);
        return space;
    }
}
