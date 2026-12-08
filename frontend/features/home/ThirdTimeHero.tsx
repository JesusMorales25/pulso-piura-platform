"use client";
import Image from "next/image";
import { useState } from "react";
import {
  CaretRight,
  Info,
  MapPin,
  Ticket,
  UsersThree,
} from "@phosphor-icons/react";
import { FormSheet } from "@/components/forms/FormSheet";
import styles from "./ThirdTimeHero.module.css";
const facts = [
  {
    title: "Ubicaciones verificables",
    icon: MapPin,
    description:
      "Consulta en Google Maps la ubicación publicada por cada local. Revisa sus datos antes de desplazarte.",
  },
  {
    title: "Planes para el equipo",
    icon: UsersThree,
    description:
      "Encuentra un lugar para reunirte después del partido. Contacta directamente al establecimiento para consultar aforo, disponibilidad y atención para tu grupo.",
  },
  {
    title: "Beneficios próximamente",
    icon: Ticket,
    description:
      "Los beneficios y promociones para equipos aún no están activos. Cuando estén disponibles, verás aquí sus condiciones y vigencia.",
  },
];
export function ThirdTimeHero() {
  const [open, setOpen] = useState(false);
  return (
    <>
      <section className={styles.hero} aria-labelledby="third-time-hero-title">
        <Image
          src="/images/demo-court-night.png"
          alt=""
          fill
          priority
          sizes="(max-width: 760px) 100vw, 1200px"
          className={styles.photo}
        />
        <div className={styles.copy}>
          <p className="eyebrow">DESPUÉS DEL PARTIDO</p>
          <h1 id="third-time-hero-title">
            El tercer tiempo <em>también se juega</em>
          </h1>
          <p className={styles.lead}>
            Encuentra locales cerca de la cancha para reunirte con tu equipo.
          </p>
        </div>
        <div className={styles.facts}>
          <button
            type="button"
            aria-haspopup="dialog"
            onClick={() => setOpen(true)}
          >
            <span>
              <Info size={24} aria-hidden="true" weight="duotone" />
            </span>
            <strong>Sobre Tercer tiempo</strong>
            <CaretRight size={20} aria-hidden="true" />
          </button>
        </div>
      </section>
      <FormSheet
        open={open}
        title="Sobre Tercer tiempo"
        onClose={() => setOpen(false)}
      >
        <div className={styles.factsDetail}>
          {facts.map(({ title, icon: Icon, description }) => (
            <section key={title}>
              <h3>
                <Icon aria-hidden="true" size={19} /> {title}
              </h3>
              <p>{description}</p>
            </section>
          ))}
        </div>
      </FormSheet>
    </>
  );
}
