"use client";

import { ArrowLeft, Receipt, SignIn } from "@phosphor-icons/react";
import Link from "next/link";
import styles from "./ProofDetail.module.css";
import { useAuth } from "@/features/auth/AuthProvider";
import { ExternalPaymentPanel } from "./ExternalPaymentPanel";

export function ProofDetail({
  id,
  targetType,
  targetId,
}: {
  id: string;
  targetType: "MATCH" | "RESERVATION";
  targetId: string;
}) {
  const { accessToken, loading, login } = useAuth();

  return (
    <main className={`section ${styles.page}`}>
      <header className={styles.header}>
        <Link
          className="secondary"
          href="/actividad"
          aria-label="Ir a mi actividad"
          title="Ir a mi actividad"
        >
          <ArrowLeft size={18} aria-hidden="true" />{" "}
          <span>Ir a mi actividad</span>
        </Link>
        <p className="eyebrow">COMPROBANTE</p>
        <h1>
          <Receipt size={28} weight="duotone" aria-hidden="true" />
          {targetType === "MATCH" ? "Pago del partido" : "Pago de la reserva"}
        </h1>
      </header>
      {accessToken ? (
        <ExternalPaymentPanel
          accessToken={accessToken}
          targetType={targetType}
          targetId={targetId}
          focusedProofId={id}
          allowUpload={false}
        />
      ) : loading ? (
        <p role="status">Cargando sesión…</p>
      ) : (
        <button
          className="primary"
          type="button"
          onClick={() =>
            void login(false, window.location.pathname + window.location.search)
          }
        >
          <SignIn size={18} aria-hidden="true" /> Inicia sesión para ver el
          comprobante
        </button>
      )}
    </main>
  );
}
