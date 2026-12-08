"use client";

import { PlatformHeroImage } from "@/components/PlatformHeroImage";
import { useState } from "react";
import { PlusCircle } from "@phosphor-icons/react";
import { FormSheet } from "@/components/forms/FormSheet";
import { MatchBuilder } from "./MatchBuilder";
import { MatchOrganizerDashboard } from "./MatchOrganizerDashboard";

export function MatchCreationWorkspace() {
  const [open, setOpen] = useState(false);
  const [generation, setGeneration] = useState(0);
  return (
    <main className="section matchCreationWorkspace">
      <header className="hybridHome complexPanelHero">
        <section className="hybridHero">
          <div className="hybridHeroCarousel" aria-hidden="true">
            <PlatformHeroImage
              slot="create"
              src="/images/demo-court-night.png"
              alt=""
              fill
              sizes="(max-width: 760px) 100vw, 1120px"
              className="hybridHeroImage active"
              priority
            />
          </div>
          <div className="hybridHeroShade" />
          <div className="hybridHeroContent">
            <h1>Mis partidos</h1>
            <div
              className="homeModeSwitch complexPanelSwitch"
              role="group"
              aria-label="Gestionar partidos"
            >
              <button
                type="button"
                className="active"
                aria-haspopup="dialog"
                onClick={() => setOpen(true)}
              >
                <PlusCircle size={20} aria-hidden="true" />
                Crear partido
              </button>
            </div>
          </div>
        </section>
      </header>
      <MatchOrganizerDashboard key={generation} embedded />
      <FormSheet
        open={open}
        title="Crear partido"
        onClose={() => setOpen(false)}
      >
        <MatchBuilder
          key={generation}
          onPublished={() => {
            setOpen(false);
            setGeneration((current) => current + 1);
          }}
        />
      </FormSheet>
    </main>
  );
}
