import { notFound } from "next/navigation";
import { ProofDetail } from "@/features/payments/ProofDetail";

const uuid = /^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;

export default async function ProofPage({
  params,
  searchParams,
}: {
  params: Promise<{ id: string }>;
  searchParams: Promise<{ tipo?: string; objetivo?: string }>;
}) {
  const [{ id }, { tipo, objetivo }] = await Promise.all([
    params,
    searchParams,
  ]);
  if (
    !uuid.test(id) ||
    typeof objetivo !== "string" ||
    !uuid.test(objetivo) ||
    (tipo !== "MATCH" && tipo !== "RESERVATION")
  )
    notFound();
  return <ProofDetail id={id} targetType={tipo} targetId={objetivo} />;
}
