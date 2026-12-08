package com.pulsopiura.platform.venues.infrastructure.persistence;

import com.pulsopiura.platform.venues.application.PublicVenueViews;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Public projection; brings back only the requested page plus its accurate total. */
@Repository
public class PublicVenueCatalogRepository {
    private static final String SPORT_FILTER =
            """
            and exists (
                select 1 from app.sport_spaces s
                where s.venue_id = v.id and s.organization_id = v.organization_id
                  and s.status = 'PUBLISHED' and s.sport_code = :sport
            )
            """;

    private static final String DATE_FILTER =
            """
            and exists (
                select 1
                from app.sport_spaces s
                join app.organizations o on o.id = s.organization_id and o.status = 'ACTIVE'
                join app.availability_rules r on r.organization_id = s.organization_id
                  and r.sport_space_id = s.id and r.status = 'ACTIVE'
                cross join lateral generate_series(
                    cast(:day as date) + r.start_local_time,
                    cast(:day as date) + r.end_local_time - make_interval(mins => r.slot_minutes),
                    make_interval(mins => r.slot_minutes)
                ) slot(local_start)
                where s.venue_id = v.id and s.organization_id = v.organization_id
                  and s.status = 'PUBLISHED' and (:sport is null or s.sport_code = :sport)
                  and r.day_of_week = :weekday and r.valid_from <= :day
                  and (r.valid_to is null or r.valid_to >= :day)
                  and not exists (
                    select 1 from app.availability_exceptions e
                    where e.organization_id = s.organization_id and e.sport_space_id = s.id
                      and e.status = 'ACTIVE' and e.type in ('CLOSED', 'MAINTENANCE')
                      and e.starts_at < ((slot.local_start + make_interval(mins => r.slot_minutes)) at time zone o.timezone)
                      and e.ends_at > (slot.local_start at time zone o.timezone)
                  )
            )
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public PublicVenueCatalogRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public PublicVenueViews.VenuePage search(
            String canonicalDistrict, String sport, LocalDate day, int page, int size) {
        var parameters =
                new MapSqlParameterSource()
                        .addValue("district", canonicalDistrict, Types.VARCHAR)
                        .addValue("sport", sport, Types.VARCHAR)
                        .addValue("day", day, Types.DATE)
                        .addValue("weekday", day == null ? 0 : day.getDayOfWeek().getValue())
                        .addValue("offset", (long) page * size)
                        .addValue("size", size);
        // Only fixed query fragments vary. Request values are bound as SQL parameters.
        var search =
                """
                with eligible as materialized (
                    select v.id, v.name from app.venues v
                    where v.status = 'PUBLISHED'
                """
                        + (canonicalDistrict == null
                                ? ""
                                : " and app.canonical_piura_district(v.district_code) ="
                                        + " :district\n")
                        + (day != null ? DATE_FILTER : sport != null ? SPORT_FILTER : "")
                        + """
                        ), paginated as (
                            select id from eligible order by name, id limit :size offset :offset
                        )
                        select totals.total, v.id, v.public_slug, v.name, v.address, v.district_code,
                               v.latitude, v.longitude, v.public_phone, v.admin_rating, v.admin_rating_count,
                               array(select a.amenity_code from app.venue_amenities a
                                  where a.venue_id = v.id and a.organization_id = v.organization_id) amenity_codes
                        from (select count(*) total from eligible) totals
                        left join paginated p on true
                        left join app.venues v on v.id = p.id
                        order by v.name, v.id
                        """;
        return jdbc.query(
                search,
                parameters,
                rs -> {
                    var items = new ArrayList<PublicVenueViews.Venue>();
                    long total = 0;
                    while (rs.next()) {
                        total = rs.getLong("total");
                        if (rs.getObject("id") == null) continue;
                        items.add(
                                new PublicVenueViews.Venue(
                                        rs.getString("public_slug"),
                                        rs.getString("name"),
                                        rs.getString("address"),
                                        rs.getString("district_code"),
                                        rs.getBigDecimal("latitude"),
                                        rs.getBigDecimal("longitude"),
                                        rs.getString("public_phone"),
                                        rs.getBigDecimal("admin_rating"),
                                        rs.getObject("admin_rating_count", Integer.class),
                                        amenityCodes(rs.getArray("amenity_codes"))));
                    }
                    return new PublicVenueViews.VenuePage(items, page, size, total);
                });
    }

    private Set<String> amenityCodes(java.sql.Array value) throws SQLException {
        try {
            return Set.copyOf(Arrays.asList((String[]) value.getArray()));
        } finally {
            value.free();
        }
    }
}
