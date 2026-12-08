"use client";

import { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { Funnel, X } from "@phosphor-icons/react";
import { FormSheet } from "@/components/forms/FormSheet";
import { CardSkeletons } from "@/features/feedback/CardSkeletons";
import { FeaturedMatchCardV2 } from "@/features/home/FeaturedMatchCardV2";
import { apiRequest } from "@/lib/api";
import { useLocation } from "@/features/navigation/LocationProvider";
import type { MatchSummary } from "./types";

const sports = [
  { label: "Todos", value: "" },
  { label: "Fútbol", value: "FOOTBALL" },
  { label: "Vóley", value: "VOLLEYBALL" },
  { label: "Básquet", value: "BASKETBALL" },
  { label: "Pádel", value: "PADEL" },
];

const localStartHour = (isoValue: string) =>
  Number(
    new Intl.DateTimeFormat("en-US", {
      hour: "2-digit",
      hourCycle: "h23",
      timeZone: "America/Lima",
    }).format(new Date(isoValue)),
  );

export function MatchCatalog() {
  const router = useRouter();
  const { district } = useLocation();
  const [sport, setSport] = useState("");
  const [items, setItems] = useState<MatchSummary[]>([]);
  const [zone, setZone] = useState("");
  const [minimumPlayers, setMinimumPlayers] = useState("");
  const [maximumPrice, setMaximumPrice] = useState("");
  const [teamSize, setTeamSize] = useState("");
  const [timeRange, setTimeRange] = useState("");
  const [loading, setLoading] = useState(true);
  const [filtersOpen, setFiltersOpen] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    void apiRequest<MatchSummary[]>(
      `/matches?${new URLSearchParams({ ...(sport ? { sport } : {}), ...(district ? { district } : {}) })}`,
      null,
      { signal: controller.signal },
    )
      .then((result) => {
        if (!controller.signal.aborted) {
          setItems(result);
          setError("");
        }
      })
      .catch((reason) => {
        if (!controller.signal.aborted) {
          setError(
            reason instanceof Error
              ? reason.message
              : "No pudimos cargar los partidos.",
          );
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [sport, district]);

  const zones = useMemo(
    () =>
      Array.from(
        new Set(items.map((item) => item.venueAddress).filter(Boolean)),
      ).sort(),
    [items],
  );
  const teamSizes = useMemo(
    () =>
      Array.from(new Set(items.map((item) => item.maxPlayers))).sort(
        (left, right) => left - right,
      ),
    [items],
  );
  const filteredItems = items.filter((item) => {
    const hour = localStartHour(item.startsAt);
    const matchesTime =
      !timeRange ||
      (timeRange === "EARLY"
        ? hour < 20
        : timeRange === "PRIME"
          ? hour >= 20 && hour < 22
          : hour >= 22);
    return (
      (!zone || item.venueAddress === zone) &&
      (!minimumPlayers || item.availablePlayers >= Number(minimumPlayers)) &&
      (!maximumPrice || item.priceMinor <= Number(maximumPrice) * 100) &&
      (!teamSize || item.maxPlayers === Number(teamSize)) &&
      matchesTime
    );
  });
  const activeFilters = [
    zone,
    minimumPlayers,
    maximumPrice,
    teamSize,
    timeRange,
  ].filter(Boolean).length;

  const clearFilters = () => {
    setZone("");
    setMinimumPlayers("");
    setMaximumPrice("");
    setTeamSize("");
    setTimeRange("");
  };

  return (
    <main className="section matchCatalogPage">
      <p className="eyebrow">PARTIDOS ABIERTOS</p>
      <h1>Encuentra tu próximo partido</h1>
      <p className="pageLead">
        Eventos publicados con cancha confirmada, cupos y precio visible.
      </p>

      <div className="sportChips matchCatalogFilters">
        {sports.map((item) => (
          <button
            aria-pressed={sport === item.value}
            className={sport === item.value ? "active" : ""}
            key={item.label}
            onClick={() => {
              setLoading(true);
              setError("");
              setSport(item.value);
            }}
          >
            {item.label}
          </button>
        ))}
      </div>

      {!loading && items.length > 0 && (
        <>
          <div className="catalogFilterBar">
            <span className="muted" role="status">
              {filteredItems.length}{" "}
              {filteredItems.length === 1 ? "partido" : "partidos"}
            </span>
            <button
              className="secondary"
              type="button"
              aria-haspopup="dialog"
              aria-expanded={filtersOpen}
              onClick={() => setFiltersOpen(true)}
            >
              <Funnel aria-hidden="true" size={18} />
              Filtros{activeFilters > 0 ? ` (${activeFilters})` : ""}
            </button>
          </div>
          <FormSheet
            open={filtersOpen}
            title="Filtros de partidos"
            onClose={() => setFiltersOpen(false)}
          >
            <section
              className="catalogRefinements"
              aria-label="Afinar resultados"
            >
              <label>
                <span>Zona</span>
                <select
                  value={zone}
                  onChange={(event) => setZone(event.target.value)}
                >
                  <option value="">Todas las zonas</option>
                  {zones.map((item) => (
                    <option key={item} value={item}>
                      {item}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                <span>Cupos que necesitas</span>
                <select
                  value={minimumPlayers}
                  onChange={(event) => setMinimumPlayers(event.target.value)}
                >
                  <option value="">Cualquier cantidad</option>
                  {[1, 2, 3, 5].map((amount) => (
                    <option key={amount} value={amount}>
                      {amount} o más
                    </option>
                  ))}
                </select>
              </label>
              <label>
                <span>Tamaño del partido</span>
                <select
                  value={teamSize}
                  onChange={(event) => setTeamSize(event.target.value)}
                >
                  <option value="">Cualquier tamaño</option>
                  {teamSizes.map((size) => (
                    <option key={size} value={size}>
                      {size} jugadores
                    </option>
                  ))}
                </select>
              </label>
              <label>
                <span>Horario</span>
                <select
                  value={timeRange}
                  onChange={(event) => setTimeRange(event.target.value)}
                >
                  <option value="">Cualquier horario</option>
                  <option value="EARLY">Antes de 8 p. m.</option>
                  <option value="PRIME">8 a 10 p. m.</option>
                  <option value="LATE">Después de 10 p. m.</option>
                </select>
              </label>
              <label>
                <span>Precio máximo</span>
                <select
                  value={maximumPrice}
                  onChange={(event) => setMaximumPrice(event.target.value)}
                >
                  <option value="">Cualquier precio</option>
                  {[10, 15, 20, 30].map((price) => (
                    <option key={price} value={price}>
                      S/ {price}
                    </option>
                  ))}
                </select>
              </label>
            </section>
            <div className="catalogFilterBar">
              {activeFilters > 0 && (
                <button
                  className="secondary"
                  type="button"
                  onClick={clearFilters}
                >
                  <X aria-hidden="true" size={16} /> Limpiar
                </button>
              )}
              <button
                className="primary"
                type="button"
                onClick={() => setFiltersOpen(false)}
              >
                Ver resultados
              </button>
            </div>
          </FormSheet>
        </>
      )}

      {loading && (
        <CardSkeletons count={3} label="Buscando partidos disponibles" />
      )}
      {error && <p className="inlineAlert errorNotice">{error}</p>}
      {!loading && items.length === 0 && (
        <div className="empty">
          <h2>No hay partidos disponibles</h2>
          <p>Prueba otro deporte o vuelve más tarde.</p>
        </div>
      )}
      {!loading && items.length > 0 && filteredItems.length === 0 && (
        <div className="empty">
          <h2>No encontramos coincidencias</h2>
          <p>Amplía la zona, los cupos, el horario o el precio máximo.</p>
        </div>
      )}

      <div className="matchCatalogGrid matchCatalogFeaturedGrid">
        {filteredItems.map((match) => (
          <FeaturedMatchCardV2
            busy={false}
            featured={false}
            key={match.id}
            match={match}
            onJoin={() => router.push(`/partidos/${match.publicSlug}`)}
            participation={null}
          />
        ))}
      </div>
    </main>
  );
}
