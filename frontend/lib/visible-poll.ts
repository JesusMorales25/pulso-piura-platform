/** Avoid background traffic and reconcile immediately when the user returns. */
export function pollWhileVisible(refresh: () => void, intervalMs: number) {
  const tick = () => {
    if (!document.hidden) refresh();
  };
  document.addEventListener("visibilitychange", tick);
  const timer = window.setInterval(tick, intervalMs);
  tick();
  return () => {
    window.clearInterval(timer);
    document.removeEventListener("visibilitychange", tick);
  };
}
