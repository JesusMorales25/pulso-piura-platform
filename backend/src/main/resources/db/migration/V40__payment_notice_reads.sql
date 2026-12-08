CREATE TABLE app.payment_notice_reads (
  user_id uuid NOT NULL REFERENCES app.users(id) ON DELETE CASCADE,
  event_id uuid NOT NULL REFERENCES app.external_payment_events(id) ON DELETE CASCADE,
  read_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, event_id)
);

CREATE INDEX idx_external_payment_notices
  ON app.external_payment_events (occurred_at DESC, id DESC)
  WHERE proof_id IS NOT NULL AND action IN
    ('PROOF_SUBMITTED', 'CONFIRMED', 'CORRECTION_REQUIRED', 'REJECTED', 'NEEDS_RESOLUTION');
