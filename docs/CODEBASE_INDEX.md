# Indice operativo del codigo

> Generado automaticamente. No editar a mano.
> Actualizar: powershell -ExecutionPolicy Bypass -File scripts/update-codebase-index.ps1

- Huella del inventario: 7e232c837e984a08
- Archivos indexados: 742
- Excluye .env, node_modules, .next, target, build, Git y artefactos temporales.

## Uso

1. Leer este archivo antes de explorar el repositorio.
2. Ir al area indicada en la tabla de enrutamiento.
3. Usar rg solo dentro del alcance relacionado con la tarea.
4. Leer los documentos obligatorios y ADR aplicables; este indice no los reemplaza.
5. Regenerarlo tras cambiar rutas, modulos, controladores, migraciones o scripts.

## Busqueda de bajo consumo

- `docs/code-index/FILES.tsv`: inventario completo por area, extension, tamano y ruta.
- `docs/code-index/SYMBOLS.tsv`: clases Java y exports TypeScript/TSX con su archivo.
- `docs/code-index/DOCUMENTATION.tsv`: documentos y su titulo principal.
- Consultar con `rg -i "termino" docs/code-index` y abrir solo los resultados necesarios.
- Evitar `rg --files` o lecturas recursivas al iniciar una tarea; usar primero estos catalogos.

## Arquitectura estable

- SaaS multicomplejo y web responsive mobile-first.
- Frontend Next.js, React y TypeScript.
- Backend Java 21 y Spring Boot como monolito modular.
- Proveedor OIDC configurable; Google sera una conexion federada.
- PostgreSQL y Flyway; no editar migraciones aplicadas.
- Dinero en unidad minima; UTC en datos y America/Lima en presentacion.
- Reservas y pagos: transaccion, idempotencia, auditoria y control de concurrencia.
- Organizaciones: validar actor, pertenencia, permiso y tenant en backend.

## Enrutamiento por tarea

| Area | Frontend | Backend | Documentacion inicial |
|---|---|---|---|
| Inicio y navegacion | frontend/features/home, frontend/features/navigation | - | DESIGN.md, docs/product/24_flujos_ux.md |
| Sesion y perfil | frontend/features/auth, frontend/app/perfil | identity, profiles | docs/product/10_autenticacion_autorizacion.md, docs/product/16_inicio_sesion_google.md |
| Organizaciones | frontend/features/organizations, frontend/app/admin | organizations | docs/product/11_matriz_roles_permisos.md |
| Complejos y canchas | frontend/features/venues | venues | docs/product/27_panel_complejos.md, docs/ITERATION_3_VENUES_PLAN.md |
| Reservas | frontend/features/reservations, PublicVenueCatalog.tsx | reservations | docs/product/25_reglas_reservas.md, docs/RESERVATIONS_PAYMENTS.md |
| Pagos | frontend/features/payments, ReservationCheckout.tsx | payments, ExternalMatchPaymentService | docs/EXTERNAL_PAYMENTS.md, docs/openapi-external-payments.yaml, docs/adr/ADR-007-pagos-externos-comprobantes-privados.md |
| Partidos | frontend/features/matches, frontend/app/partidos | matches | docs/product/26_reglas_partidos.md |
| Infraestructura | frontend/lib | foundation, shared | docs/SUPABASE_MIGRATION.md, deploy/supabase, deploy/vps, docs/IDENTITY_LOCAL_SETUP.md |

## Frontend

### Rutas

- /actividad -> frontend/app/actividad/page.tsx
- /admin/[orgId] -> frontend/app/admin/[orgId]/page.tsx
- /auth/callback -> frontend/app/auth/callback/page.tsx
- /canchas -> frontend/app/canchas/page.tsx
- /comprobantes/[id] -> frontend/app/comprobantes/[id]/page.tsx
- /crear -> frontend/app/crear/page.tsx
- /informacion/[section] -> frontend/app/informacion/[section]/page.tsx
- /invitaciones/[invitationId] -> frontend/app/invitaciones/[invitationId]/page.tsx
- /organizaciones -> frontend/app/organizaciones/page.tsx
- /organizador -> frontend/app/organizador/page.tsx
- / -> frontend/app/page.tsx
- /partidos/[publicSlug] -> frontend/app/partidos/[publicSlug]/page.tsx
- /partidos/demo-futbol-7 -> frontend/app/partidos/demo-futbol-7/page.tsx
- /partidos/demo-voley -> frontend/app/partidos/demo-voley/page.tsx
- /partidos/invitaciones/[invitationId] -> frontend/app/partidos/invitaciones/[invitationId]/page.tsx
- /partidos -> frontend/app/partidos/page.tsx
- /perfil -> frontend/app/perfil/page.tsx
- /plataforma/imagenes -> frontend/app/plataforma/imagenes/page.tsx
- /plataforma/negocios -> frontend/app/plataforma/negocios/page.tsx
- /plataforma/organizaciones -> frontend/app/plataforma/organizaciones/page.tsx
- /plataforma -> frontend/app/plataforma/page.tsx
- /plataforma/solicitudes -> frontend/app/plataforma/solicitudes/page.tsx
- /reservas-cancha -> frontend/app/reservas-cancha/page.tsx
- /tercer-tiempo -> frontend/app/tercer-tiempo/page.tsx

### Features y archivos

- access (2): capabilities.ts, useUserCapabilities.ts
- activity (3): ActivityDashboard.tsx, ActivitySignInPrompt.module.css, ActivitySignInPrompt.tsx
- auth (2): AuthButton.tsx, AuthProvider.tsx
- feedback (1): CardSkeletons.tsx
- home (15): FeaturedMatchCard.module.css, FeaturedMatchCard.tsx, FeaturedMatchCardV2.module.css, FeaturedMatchCardV2.tsx, HomeDashboard.tsx, HomeModeSwitch.tsx, HomeVenuePreview.tsx, MatchDiscoveryPanel.tsx, NextMatchCard.module.css, NextMatchCard.tsx, ThirdTimeHero.module.css, ThirdTimeHero.tsx, ThirdTimeSection.module.css, ThirdTimeSection.tsx, VenueAgendaPanel.tsx
- matches (19): DemoMatchBuilder.tsx, DemoMatchDetail.tsx, draft.ts, MatchBuilder.tsx, MatchCatalog.tsx, MatchCheckInScanner.tsx, MatchCreationWorkspace.tsx, MatchDetail.tsx, MatchInvitationAcceptance.tsx, MatchOrganizerDashboard.module.css, MatchOrganizerDashboard.tsx, MatchQrPass.tsx, mobile-checkout.ts, MobileMatchCheckout.tsx, MyMatchParticipations.module.css, MyMatchParticipations.tsx, organizer-summary.ts, presentation.ts, types.ts
- navigation (3): AppNavigation.tsx, LocationProvider.tsx, LocationSelector.tsx
- notifications (2): PaymentNotices.module.css, PaymentNotices.tsx
- organizations (9): EnabledCourts.tsx, InvitationAcceptance.tsx, OrganizationAdmin.tsx, OrganizationWorkspace.tsx, PlatformRequestsDashboard.module.css, PlatformRequestsDashboard.tsx, PlatformUserDirectory.module.css, PlatformUserDirectory.tsx, user-directory.ts
- payments (5): ExternalPaymentPanel.module.css, ExternalPaymentPanel.tsx, proof-validation.ts, ProofDetail.module.css, ProofDetail.tsx
- reservations (23): MyReservations.tsx, OrganizationReservations.module.css, OrganizationReservations.tsx, OrganizationSchedule.tsx, payment-options.ts, PlayerReservationOverview.module.css, PlayerReservationOverview.tsx, presentation.ts, ReservationCheckInScanner.tsx, ReservationCheckout.module.css, ReservationCheckout.tsx, ReservationCourtPhoto.tsx, ReservationDetail.module.css, ReservationDetailParts.tsx, ReservationDrilldown.module.css, ReservationHistory.module.css, ReservationHistory.tsx, ReservationListCard.module.css, ReservationListCard.tsx, ReservationQrPass.tsx, types.ts, useReservationDashboard.ts, VenueOwnerReservationsDashboard.tsx
- venues (9): AvailabilityAdmin.tsx, CourtPhotos.module.css, CourtPhotos.tsx, PublicVenueCatalog.tsx, VenueAdmin.tsx, VenueBookingCard.module.css, VenueBookingCard.tsx, VenueScheduleDialog.module.css, VenueScheduleDialog.tsx

### Compartido

- frontend/lib/api.ts: cliente HTTP y errores.
- frontend/lib/oidc.ts: cliente OIDC.
- frontend/lib/auth-session.ts: sesion.
- frontend/app/styles.css: estilos globales y responsive.
- frontend/AGENTS.md: reglas de la version instalada de Next.js.

## Backend

### Modulos

- audit: 7 clases, 0 pruebas.
- foundation: 8 clases, 4 pruebas.
- identity: 13 clases, 5 pruebas.
- matches: 43 clases, 14 pruebas.
- media: 5 clases, 1 pruebas.
- organizations: 22 clases, 7 pruebas.
- partners: 2 clases, 2 pruebas.
- payments: 28 clases, 10 pruebas.
- profiles: 7 clases, 1 pruebas.
- reservations: 49 clases, 14 pruebas.
- shared: 7 clases, 3 pruebas.
- venues: 48 clases, 13 pruebas.

### Controladores y endpoints declarados

- /api/v1 | backend/src/main/java/com/pulsopiura/platform/foundation/web/HealthController.java | GET /health
- /api/v1/me | backend/src/main/java/com/pulsopiura/platform/identity/api/MeController.java | GET; GET /profile; PATCH /profile; GET /capability-requests; POST /capability-requests
- /api/v1/platform | backend/src/main/java/com/pulsopiura/platform/identity/api/PlatformAdminController.java | GET /summary; GET /users; GET /capability-requests; POST /capability-requests/{requestId}/review; POST /capability-requests/{requestId}/revoke
- /api/v1/matches | backend/src/main/java/com/pulsopiura/platform/matches/api/MatchController.java | GET; GET /{publicSlug:[a-z0-9-]+}; GET /mine; GET /{matchId:[0-9a-fA-F-]{36}}/participants; DELETE /{matchId:[0-9a-fA-F-]{36}}/participants/{userId:[0-9a-fA-F-]{36}}; POST /{matchId:[0-9a-fA-F-]{36}}/manual-participants; DELETE; PATCH; GET /participations/me; POST /{publicSlug:[a-z0-9-]+}/check-in-pass; POST /{matchId:[0-9a-fA-F-]{36}}/check-in/preview; POST /{matchId:[0-9a-fA-F-]{36}}/check-in; GET /{publicSlug:[a-z0-9-]+}/participants/me; GET /join-orders/capabilities; GET /{publicSlug:[a-z0-9-]+}/join-orders/me; POST /{publicSlug:[a-z0-9-]+}/join-orders; POST /join-orders/{orderId:[0-9a-fA-F-]{36}}/simulate; POST; POST /{matchId:[0-9a-fA-F-]{36}}/publish; GET /{matchId:[0-9a-fA-F-]{36}}/invitations; POST /{matchId:[0-9a-fA-F-]{36}}/invitations; DELETE /{matchId:[0-9a-fA-F-]{36}}/invitations/{invitationId:[0-9a-fA-F-]{36}}; POST /invitations/{invitationId:[0-9a-fA-F-]{36}}/accept; POST /{publicSlug:[a-z0-9-]+}/participants/me; DELETE /{publicSlug:[a-z0-9-]+}/participants/me
- /api/v1 | backend/src/main/java/com/pulsopiura/platform/media/api/VisualAssetController.java | GET /public/visual-assets; GET /public/visual-assets/{slot}/image; GET /platform/visual-assets; PUT; DELETE /platform/visual-assets/{slot}
- /api/v1/organizations | backend/src/main/java/com/pulsopiura/platform/organizations/api/OrganizationController.java | POST; GET; GET /{organizationId}; POST /{organizationId}/invitations; POST /invitations/{invitationId}/accept; GET /{organizationId}/members; DELETE /{organizationId}/members/{userId}
- /api/v1/organizations/{organizationId} | backend/src/main/java/com/pulsopiura/platform/organizations/api/OrganizationOperationsController.java | GET /overview; GET /staff; GET /schedule
- /api/v1/platform/organizations | backend/src/main/java/com/pulsopiura/platform/organizations/api/PlatformOrganizationAdminController.java | GET; POST /{organizationId}/owners; DELETE /{organizationId}/owners/{userId}
- sin prefijo | backend/src/main/java/com/pulsopiura/platform/partners/api/PartnerBusinessController.java | GET /api/v1/businesses; GET /api/v1/businesses/{businessId}/image; GET /api/v1/platform/businesses; GET /api/v1/platform/businesses/{businessId}/image; POST /api/v1/platform/businesses; PUT /api/v1/platform/businesses/{businessId}; PUT
- /api/v1/external-payments | backend/src/main/java/com/pulsopiura/platform/payments/api/ExternalPaymentController.java | GET /capabilities; GET /destination; GET /preparation; POST /prepare; PUT /destination; GET /history; GET; POST; POST; POST /{proofId}/decision; GET
- /api/v1/organizations/{organizationId}/external-payment-destination | backend/src/main/java/com/pulsopiura/platform/payments/api/OrganizationExternalPaymentController.java | GET; PUT
- /api/v1/me/payment-notices | backend/src/main/java/com/pulsopiura/platform/payments/api/PaymentNoticeController.java | GET; PUT /{id}/read
- /api/v1/payment-orders | backend/src/main/java/com/pulsopiura/platform/payments/api/PaymentOrderController.java | GET /capabilities; GET; GET /{orderId}; POST; POST /{orderId}/simulate
- /api/v1/spaces/{spaceId}/bookable-slots | backend/src/main/java/com/pulsopiura/platform/reservations/api/BookableAvailabilityController.java | GET
- /api/v1/me/reservations | backend/src/main/java/com/pulsopiura/platform/reservations/api/MyReservationController.java | GET
- /api/v1/organizations/{organizationId}/reservations | backend/src/main/java/com/pulsopiura/platform/reservations/api/OrganizationReservationController.java | POST /{reservationId}/cancel; GET /summary; GET
- /api/v1 | backend/src/main/java/com/pulsopiura/platform/reservations/api/ReservationCheckInController.java | POST /reservations/{reservationId}/check-in-pass; POST /organizations/{organizationId}/reservations/check-in/preview; POST /organizations/{organizationId}/reservations/check-in
- /api/v1/reservations | backend/src/main/java/com/pulsopiura/platform/reservations/api/ReservationController.java | GET /{reservationId}/history; GET /{reservationId}; POST /{reservationId}/confirm; POST /{reservationId}/cancel; POST
- sin prefijo | backend/src/main/java/com/pulsopiura/platform/reservations/api/ReservationDashboardController.java | GET /api/v1/me/reservations/dashboard; GET /api/v1/organizations/{organizationId}/reservations/dashboard
- /api/v1/organizations/{organizationId}/spaces/{spaceId} | backend/src/main/java/com/pulsopiura/platform/venues/api/AvailabilityController.java | POST /availability-rules; PUT /availability-rules/{ruleId}; GET /availability-rules; POST /availability-rules/{ruleId}/activate; DELETE /availability-rules/{ruleId}; POST /exceptions; GET /exceptions; DELETE /exceptions/{exceptionId}
- /api/v1 | backend/src/main/java/com/pulsopiura/platform/venues/api/PublicVenueController.java | GET /venues/districts; GET /venues; GET /venues/{publicSlug}; GET /venues/{publicSlug}/spaces; GET /spaces/{spaceId}/availability
- /api/v1 | backend/src/main/java/com/pulsopiura/platform/venues/api/SpacePhotoController.java | GET /organizations/{organizationId}/spaces/{spaceId}/photos; POST; PUT /organizations/{organizationId}/spaces/{spaceId}/photos/{photoId}/cover; DELETE /organizations/{organizationId}/spaces/{spaceId}/photos/{photoId}; GET /organizations/{organizationId}/spaces/{spaceId}/photos/{photoId}/image; GET /public/spaces/{spaceId}/photos; GET /public/spaces/{spaceId}/photos/{photoId}/image
- /api/v1/organizations/{organizationId}/spaces | backend/src/main/java/com/pulsopiura/platform/venues/api/SportSpaceController.java | PUT /{spaceId}; POST /{spaceId}/publish; DELETE /{spaceId}
- /api/v1/venue-catalogs | backend/src/main/java/com/pulsopiura/platform/venues/api/VenueCatalogController.java | GET; GET /districts
- /api/v1/organizations/{organizationId}/venues | backend/src/main/java/com/pulsopiura/platform/venues/api/VenueController.java | POST; GET; PUT /{venueId}; POST /{venueId}/publish; DELETE /{venueId}; POST /{venueId}/spaces; GET /{venueId}/spaces

### Migraciones Flyway

- backend/src/main/resources/db/migration/V1__initialize_app_schema.sql
- backend/src/main/resources/db/migration/V2__create_identity_and_profiles.sql
- backend/src/main/resources/db/migration/V3__create_identity_audit.sql
- backend/src/main/resources/db/migration/V4__create_organizations_and_memberships.sql
- backend/src/main/resources/db/migration/V5__create_organization_invitations.sql
- backend/src/main/resources/db/migration/V6__create_venues_and_sport_spaces.sql
- backend/src/main/resources/db/migration/V7__create_availability_rules_and_exceptions.sql
- backend/src/main/resources/db/migration/V8__create_venue_catalogs_and_amenities.sql
- backend/src/main/resources/db/migration/V9__add_public_venue_slug.sql
- backend/src/main/resources/db/migration/V10__create_reservations.sql
- backend/src/main/resources/db/migration/V11__normalize_currency_columns.sql
- backend/src/main/resources/db/migration/V12__align_jpa_column_types.sql
- backend/src/main/resources/db/migration/V13__create_sports_matches.sql
- backend/src/main/resources/db/migration/V14__normalize_match_currency.sql
- backend/src/main/resources/db/migration/V15__create_match_participants.sql
- backend/src/main/resources/db/migration/V16__create_capability_requests.sql
- backend/src/main/resources/db/migration/V17__create_payment_orders.sql
- backend/src/main/resources/db/migration/V18__normalize_payment_currency.sql
- backend/src/main/resources/db/migration/V19__allow_payment_pending_expiration.sql
- backend/src/main/resources/db/migration/V20__payment_installments_and_audit.sql
- backend/src/main/resources/db/migration/V21__create_match_join_orders.sql
- backend/src/main/resources/db/migration/V22__normalize_match_join_order_currency.sql
- backend/src/main/resources/db/migration/V23__add_player_identity_and_partner_businesses.sql
- backend/src/main/resources/db/migration/V24__create_reservation_check_in_passes.sql
- backend/src/main/resources/db/migration/V25__add_partner_business_contact_and_location.sql
- backend/src/main/resources/db/migration/V26__allow_address_based_partner_locations.sql
- backend/src/main/resources/db/migration/V27__add_partner_business_maps_url.sql
- backend/src/main/resources/db/migration/V28__create_match_invitations.sql
- backend/src/main/resources/db/migration/V29__create_match_check_in_passes.sql
- backend/src/main/resources/db/migration/V30__store_partner_business_images.sql
- backend/src/main/resources/db/migration/V31__create_manual_match_participants.sql
- backend/src/main/resources/db/migration/V32__add_admin_venue_rating.sql
- backend/src/main/resources/db/migration/V33__organization_location_identity.sql
- backend/src/main/resources/db/migration/V34__canonical_piura_districts.sql
- backend/src/main/resources/db/migration/V35__shared_write_rate_limits.sql
- backend/src/main/resources/db/migration/V36__external_manual_payments.sql
- backend/src/main/resources/db/migration/V37__reservation_payment_confirmation_state.sql
- backend/src/main/resources/db/migration/V38__external_payment_recovery.sql
- backend/src/main/resources/db/migration/V39__court_photos_and_visual_assets.sql
- backend/src/main/resources/db/migration/V40__payment_notice_reads.sql
- backend/src/main/resources/db/migration/V41__external_payment_corrections.sql
- backend/src/main/resources/db/migration/V42__public_venue_catalog_district_index.sql

## Operacion y validacion

- Inicio: powershell -ExecutionPolicy Bypass -File scripts/start-local.ps1
- Parada: powershell -ExecutionPolicy Bypass -File scripts/stop-local.ps1
- Datos demo: powershell -ExecutionPolicy Bypass -File scripts/seed-demo-data.ps1
- Validacion: powershell -ExecutionPolicy Bypass -File scripts/validate-iteration-3.ps1
- Validacion: powershell -ExecutionPolicy Bypass -File scripts/validate-iteration-4.ps1
- Validacion: powershell -ExecutionPolicy Bypass -File scripts/validate-reservation-concurrency.ps1
- Frontend: npm run typecheck, npm run lint, npm run build.
- Backend: mvn test.

## Fuentes de verdad

1. Solicitud actual del responsable del producto.
2. docs/product/09_registro_decisiones.md.
3. docs/product/00_contexto_maestro_desarrollo_ia.md.
4. Requisitos del modulo y ADR aplicables.
5. Codigo y pruebas actuales.
