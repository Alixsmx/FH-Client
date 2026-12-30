// Pamięć i ustawienia Javy dobrane do komputera. Wspólne dla oficjalnego launchera i naszego silnika.
const os = require('os');
const sprzetTeraz = () => ({ ram: Math.floor(os.totalmem() / 2 ** 20), watki: os.cpus().length });
/** Ile pamięci dać grze, gdy gracz sam nie wybrał. Zostaje dość dla Windowsa, przeglądarki i Discorda. */
const domyslnyRam = mb => mb >= 30000 ? 8192 : mb >= 15000 ? 6144 : 4096;
/** Minecraft od 1.20.5 działa na Javie 21, a od 26.1 na Javie 25. */
const java = mc => { const [a, b = 0, c = 0] = String(mc).split('.').map(Number); return a >= 26 ? 25 : a === 1 && (b > 20 || b === 20 && c >= 5) ? 21 : 17; };
/** ZGC sprząta pamięć w tle i nie zatrzymuje obrazu, więc znikają przycięcia. Potrzebuje nowej Javy, zapasu pamięci i wolnych rdzeni, dlatego słabsze komputery zostają przy G1. */
const zgc = (ram, mc, s) => java(mc) >= 21 && ram >= 6144 && s.ram >= 15000 && s.watki >= 8;
/** Szybszy sinus w bibliotece, którą gra liczy obroty postaci. */
const SINUS = '-Djoml.fastmath=true';
function opcjeJavy(ram, mc, s = sprzetTeraz()) {
  if (zgc(ram, mc, s)) return ['-XX:+UseZGC', ...java(mc) < 24 ? ['-XX:+ZGenerational'] : [], '-XX:+DisableExplicitGC', '-XX:+PerfDisableSharedMem', SINUS];
  // Przy małej pamięci mniejsze regiony, bo duże się w niej nie mieszczą.
  return ['-XX:+UnlockExperimentalVMOptions', '-XX:+UseG1GC', '-XX:G1NewSizePercent=20', '-XX:G1ReservePercent=20', '-XX:MaxGCPauseMillis=50', `-XX:G1HeapRegionSize=${ram < 4096 ? 8 : 32}M`, '-XX:+ParallelRefProcEnabled', '-XX:+DisableExplicitGC', '-XX:+PerfDisableSharedMem', SINUS];
}
module.exports = { opcjeJavy, domyslnyRam, sprzetTeraz, java, zgc };
