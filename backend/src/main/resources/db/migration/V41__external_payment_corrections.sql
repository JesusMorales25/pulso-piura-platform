ALTER TABLE app.external_payment_proofs
ADD COLUMN observation_count smallint NOT NULL DEFAULT 0
CHECK (observation_count BETWEEN 0 AND 3);

-- Carry forward the observation count for receipts created before this migration.
WITH RECURSIVE revisions AS (
  SELECT id, CASE WHEN status = 'CORRECTION_REQUIRED' THEN 1 ELSE 0 END AS observations
  FROM app.external_payment_proofs WHERE supersedes_proof_id IS NULL
  UNION ALL
  SELECT p.id, least(3, r.observations + CASE WHEN p.status = 'CORRECTION_REQUIRED' THEN 1 ELSE 0 END)
  FROM app.external_payment_proofs p JOIN revisions r ON r.id = p.supersedes_proof_id
)
UPDATE app.external_payment_proofs p SET observation_count = r.observations
FROM revisions r WHERE p.id = r.id AND r.observations > 0;

CREATE INDEX idx_external_proofs_supersedes
ON app.external_payment_proofs(supersedes_proof_id) WHERE supersedes_proof_id IS NOT NULL;

CREATE INDEX idx_external_proofs_review_deadline
ON app.external_payment_proofs(review_expires_at, id)
WHERE status IN ('PENDING_REVIEW', 'CORRECTION_REQUIRED');
