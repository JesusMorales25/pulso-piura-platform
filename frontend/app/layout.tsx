import type { Metadata, Viewport } from "next";
import Link from "next/link";
import { Pulse } from "@phosphor-icons/react/dist/ssr";
import { LocationProvider } from "@/features/navigation/LocationProvider";
import { LocationSelector } from "@/features/navigation/LocationSelector";
import { AuthProvider } from "@/features/auth/AuthProvider";
import { AuthButton } from "@/features/auth/AuthButton";
import { PaymentNotices } from "@/features/notifications/PaymentNotices";
import { AppNavigation } from "@/features/navigation/AppNavigation";
import { LegalLinks } from "@/components/LegalLinks";
import { AccessibleDialogs } from "@/components/AccessibleDialogs";
import "@fontsource-variable/manrope";
import "./styles.css";
import "./responsive.css";
import "./desktop.css";

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  viewportFit: "cover",
};

export const metadata: Metadata = {
  title: "Pulso Piura",
  description: "Encuentra partidos y completa tu equipo en Piura.",
};

export default function RootLayout({
  children,
}: Readonly<{ children: React.ReactNode }>) {
  return (
    <html data-scroll-behavior="smooth" lang="es">
      <body suppressHydrationWarning>
        <a className="skipLink" href="#main-content">
          Saltar al contenido
        </a>
        <AuthProvider>
          <LocationProvider>
            <header className="topbar">
              <Link className="brand" href="/">
                <Pulse
                  aria-hidden="true"
                  className="brandPulse"
                  weight="bold"
                />
                <span className="brandWords">
                  <strong>PULSO</strong>
                  <small>PIURA</small>
                </span>
              </Link>
              <LocationSelector />
              <div className="topbarAccount">
                <PaymentNotices />
                <AuthButton />
              </div>
            </header>
            <div id="main-content" tabIndex={-1}>
              {children}
            </div>
            <LegalLinks />
            <AccessibleDialogs />
            <AppNavigation />
          </LocationProvider>
        </AuthProvider>
      </body>
    </html>
  );
}
