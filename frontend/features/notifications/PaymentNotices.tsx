"use client";

import Link from "next/link";
import { Bell, Check } from "@phosphor-icons/react";
import { useCallback, useEffect, useRef, useState } from "react";
import { FormSheet } from "@/components/forms/FormSheet";
import { useAuth } from "@/features/auth/AuthProvider";
import { apiRequest } from "@/lib/api";
import styles from "./PaymentNotices.module.css";

const titles = {
  PROOF_SUBMITTED: "Comprobante por revisar",
  CONFIRMED: "Pago verificado",
  CORRECTION_REQUIRED: "Te pidieron corregir el comprobante",
  REJECTED: "Comprobante rechazado",
  NEEDS_RESOLUTION: "Pago que requiere atención",
} as const;
type Action = keyof typeof titles;
type Notice = {
  id: string;
  targetType: "MATCH" | "RESERVATION";
  targetId: string;
  proofId?: string;
  observationCount?: number;
  action: Action;
  occurredAt: string;
  read: boolean;
};
type Inbox = { items: Notice[]; unread: number };

const dateTime = new Intl.DateTimeFormat("es-PE", {
  dateStyle: "medium",
  timeStyle: "short",
  timeZone: "America/Lima",
});

export function PaymentNotices() {
  const { user, accessToken } = useAuth();
  return user && accessToken ? (
    <PaymentInbox key={user.profile.sub} token={accessToken} />
  ) : null;
}

function destination(item: Notice) {
  if (item.proofId) {
    const query = new URLSearchParams({
      tipo: item.targetType,
      objetivo: item.targetId,
    });
    return `/comprobantes/${encodeURIComponent(item.proofId)}?${query}`;
  }
  if (item.action === "PROOF_SUBMITTED") {
    return item.targetType === "MATCH" ? "/organizador" : "/reservas-cancha";
  }
  return item.targetType === "RESERVATION"
    ? `/actividad?reservation=${encodeURIComponent(item.targetId)}`
    : "/actividad";
}

function PaymentInbox({ token }: { token: string }) {
  const [inbox, setInbox] = useState<Inbox | null>(null);
  const [open, setOpen] = useState(false);
  const [error, setError] = useState("");
  const [marking, setMarking] = useState<string | null>(null);
  const request = useRef<AbortController | null>(null);

  const refresh = useCallback(async () => {
    request.current?.abort();
    const next = new AbortController();
    request.current = next;
    const timeout = window.setTimeout(() => next.abort(), 15_000);
    try {
      const result = await apiRequest<Inbox>("/me/payment-notices", token, {
        signal: next.signal,
        cache: "no-store",
      });
      if (
        !Array.isArray(result?.items) ||
        !Number.isSafeInteger(result.unread)
      ) {
        throw new Error("Respuesta no disponible");
      }
      if (!next.signal.aborted) {
        setInbox(result);
        setError("");
      }
    } catch {
      if (request.current === next) {
        setError("No pudimos cargar los avisos.");
      }
    } finally {
      window.clearTimeout(timeout);
      if (request.current === next) request.current = null;
    }
  }, [token]);

  useEffect(() => {
    const whenVisible = () => {
      if (document.visibilityState === "visible") void refresh();
    };
    whenVisible();
    const interval = window.setInterval(whenVisible, 60_000);
    document.addEventListener("visibilitychange", whenVisible);
    return () => {
      window.clearInterval(interval);
      document.removeEventListener("visibilitychange", whenVisible);
      const pending = request.current;
      request.current = null;
      pending?.abort();
    };
  }, [refresh]);

  async function markRead(item: Notice) {
    setMarking(item.id);
    try {
      await apiRequest<void>(`/me/payment-notices/${item.id}/read`, token, {
        method: "PUT",
      });
      await refresh();
    } catch {
      setError("No pudimos marcar el aviso como leído.");
    } finally {
      setMarking(null);
    }
  }

  const unread = inbox?.unread ?? 0;
  return (
    <>
      <button
        type="button"
        className={styles.bell}
        aria-label={
          unread ? `Avisos de pagos: ${unread} sin leer` : "Avisos de pagos"
        }
        aria-haspopup="dialog"
        onClick={() => {
          setOpen(true);
          void refresh();
        }}
      >
        <Bell aria-hidden="true" size={23} weight="bold" />
        {unread > 0 && (
          <span className={styles.badge} aria-hidden="true">
            {unread > 99 ? "99+" : unread}
          </span>
        )}
      </button>
      <FormSheet
        open={open}
        onClose={() => setOpen(false)}
        title="Avisos de pagos"
      >
        <p className={styles.intro}>
          Cambios recientes en tus pagos y comprobantes por revisar.
        </p>
        {error && (
          <div className={styles.error}>
            <p role="status">{error}</p>
            <button
              className="secondary"
              type="button"
              onClick={() => void refresh()}
            >
              Actualizar avisos
            </button>
          </div>
        )}
        {!inbox && !error && <p role="status">Cargando avisos…</p>}
        {inbox?.items.length === 0 && !error && (
          <p>No tienes avisos recientes.</p>
        )}
        {!!inbox?.items.length && (
          <ul className={styles.list}>
            {inbox.items.map((item) => (
              <li
                className={styles.item}
                key={item.id}
                data-unread={!item.read}
              >
                <div className={styles.meta}>
                  <span>
                    {item.targetType === "MATCH" ? "Partido" : "Reserva"}
                  </span>
                  {!item.read && (
                    <span className={styles.unread}>Sin leer</span>
                  )}
                </div>
                <p className={styles.title}>
                  {item.action === "CORRECTION_REQUIRED" &&
                  item.observationCount
                    ? `Comprobante observado ${item.observationCount}/3`
                    : titles[item.action]}
                </p>
                <time dateTime={item.occurredAt}>
                  {dateTime.format(new Date(item.occurredAt))}
                </time>
                {item.action === "NEEDS_RESOLUTION" && (
                  <p>El comprobante está en revisión manual.</p>
                )}
                <div className={styles.actions}>
                  <Link href={destination(item)} onClick={() => setOpen(false)}>
                    {item.action === "PROOF_SUBMITTED"
                      ? "Revisar comprobante"
                      : item.action === "CORRECTION_REQUIRED"
                        ? "Ver observación"
                        : "Ver comprobante"}
                  </Link>
                  {!item.read && (
                    <button
                      type="button"
                      className="secondary"
                      disabled={!!marking}
                      onClick={() => void markRead(item)}
                    >
                      <Check aria-hidden="true" size={16} />
                      {marking === item.id ? "Guardando…" : "Marcar como leído"}
                    </button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </FormSheet>
    </>
  );
}
