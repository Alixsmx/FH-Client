// Nagrywa grę do pamięci: zakodowane klatki z ostatnich sekund czekają w kolejce, a starsze wypadają. Zapis to złożenie tej kolejki w plik MP4.
let V = [], A = [], sek = 30, pauza = false, opisV = null, opisA = null, rozmiar = null, kodekA = 'aac', blad = false;
const teraz = () => performance.now() * 1000; // mikrosekundy, wspólny zegar obrazu i dźwięku
const zle = t => { if (blad) return; blad = true; fhk.powiedz('blad', t); };
/** Wypada wszystko sprzed ostatniej pełnej klatki, od której da się zacząć klip. */
function sprzatnij() { const od = teraz() - sek * 1e6; let i = -1; for (let n = 0; n < V.length && V[n].timestamp <= od; n++) if (V[n].type === 'key') i = n; if (i > 0) V.splice(0, i); const p = V.length ? Math.min(V[0].timestamp, od) : od; let j = 0; while (j < A.length && A[j].timestamp < p) j++; if (j) A.splice(0, j); }

async function kodekObrazu(w, h, fps, bitrate) {
  for (const codec of ['avc1.64002A', 'avc1.4D402A', 'avc1.42402A']) for (const hardwareAcceleration of ['prefer-hardware', 'no-preference']) {
    const c = { codec, width: w, height: h, framerate: fps, bitrate, hardwareAcceleration, latencyMode: 'realtime', avc: { format: 'avc' } }; try { if ((await VideoEncoder.isConfigSupported(c)).supported) return c; } catch {}
  } return null;
}
async function nagrywaj(o) {
  sek = o.sek; const niska = o.jakosc === 'niska', H = niska ? 720 : 1080, W = niska ? 1280 : 1920, fps = niska ? 30 : 60; let s;
  try { s = await navigator.mediaDevices.getDisplayMedia({ video: { width: { max: W }, height: { max: H }, frameRate: { ideal: fps, max: fps } }, audio: o.dzwiek ? { echoCancellation: false, noiseSuppression: false, autoGainControl: false } : false }); }
  catch { try { s = await navigator.mediaDevices.getDisplayMedia({ video: { width: { max: W }, height: { max: H }, frameRate: { ideal: fps, max: fps } } }); } catch { return zle('Nie widzę okna Minecrafta'); } }
  const [v] = s.getVideoTracks(), [a] = s.getAudioTracks(); v.onended = () => zle('Obraz gry zniknął'); obraz(v, fps, niska ? 5e6 : 16e6).catch(e => zle('Obraz: ' + e.message)); if (a) dzwiek(a).catch(() => {});
}
async function obraz(tor, fps, bitrate) {
  const r = new MediaStreamTrackProcessor({ track: tor, maxBufferSize: 2 }).readable.getReader(); let e = null, klucz = 0, ost = 0, zgloszone = false;
  for (;;) {
    const { value: k, done } = await r.read(); if (done) return zle('Obraz gry zniknął'); const t = teraz(), w = k.displayWidth & ~1, h = k.displayHeight & ~1;
    if (pauza || w < 64 || h < 64 || t - ost < 1e6 / fps * .6 || (e && e.encodeQueueSize > 4)) { k.close(); continue; }
    if (!e || rozmiar.w !== w || rozmiar.h !== h) { // inny rozmiar okna: poprzednich klatek nie da się z nim skleić
      if (e) try { e.close(); } catch {} V = []; opisV = null; rozmiar = { w, h }; const c = await kodekObrazu(w, h, fps, bitrate); if (!c) { k.close(); return zle('Ta karta graficzna nie umie nagrywać H.264'); }
      e = new VideoEncoder({ output: (x, m) => { if (m?.decoderConfig) opisV = m; const b = new Uint8Array(x.byteLength); x.copyTo(b); V.push({ dane: b, type: x.type, timestamp: x.timestamp }); sprzatnij(); if (!zgloszone) { zgloszone = true; fhk.powiedz('dziala', { sprzet: c.hardwareAcceleration === 'prefer-hardware' }); } }, error: x => zle('Koder obrazu: ' + x.message) }); e.configure(c); klucz = 0;
    }
    const f = new VideoFrame(k, { timestamp: Math.round(t), visibleRect: { x: k.visibleRect.x, y: k.visibleRect.y, width: k.visibleRect.width & ~1, height: k.visibleRect.height & ~1 } }), pelna = t - klucz > 1e6; if (pelna) klucz = t; ost = t; e.encode(f, { keyFrame: pelna }); f.close(); k.close();
  }
}
async function dzwiek(tor) {
  const r = new MediaStreamTrackProcessor({ track: tor }).readable.getReader(); let e = null, nast = 0;
  for (;;) {
    const { value: d, done } = await r.read(); if (done) return; if (pauza) { d.close(); nast = 0; continue; }
    if (!e) {
      const baza = { sampleRate: d.sampleRate, numberOfChannels: Math.min(2, d.numberOfChannels), bitrate: 160000 }; let c = { codec: 'mp4a.40.2', ...baza }; if (!(await AudioEncoder.isConfigSupported(c)).supported) { c = { codec: 'opus', ...baza }; kodekA = 'opus'; }
      if (d.numberOfChannels > 2) { d.close(); return; }
      e = new AudioEncoder({ output: (x, m) => { if (m?.decoderConfig) opisA = m; const b = new Uint8Array(x.byteLength); x.copyTo(b); A.push({ dane: b, type: 'key', timestamp: x.timestamp, duration: x.duration }); }, error: () => { e = null; } }); e.configure(c);
    }
    const dl = d.numberOfFrames / d.sampleRate * 1e6, t = teraz() - dl; if (Math.abs(t - nast) > 250000) nast = t; // dźwięk idzie równo, a poprawiamy go dopiero przy dużej różnicy
    const n = d.numberOfFrames * d.numberOfChannels, f = new Float32Array(n), planar = d.numberOfFrames; for (let k = 0; k < d.numberOfChannels; k++) d.copyTo(f.subarray(k * planar, (k + 1) * planar), { planeIndex: k, format: 'f32-planar' });
    const x = new AudioData({ format: 'f32-planar', sampleRate: d.sampleRate, numberOfFrames: d.numberOfFrames, numberOfChannels: d.numberOfChannels, timestamp: Math.round(nast), data: f }); nast += dl; d.close(); e.encode(x); x.close();
  }
}
function zapisz() {
  sprzatnij(); const i = V.findIndex(x => x.type === 'key'); if (i < 0 || !opisV) return; const v = V.slice(i), t0 = v[0].timestamp, koniec = v[v.length - 1].timestamp, a = opisA ? A.filter(x => x.timestamp >= t0 && x.timestamp <= koniec) : [];
  const cel = new Mp4Muxer.ArrayBufferTarget(), m = new Mp4Muxer.Muxer({ target: cel, fastStart: 'in-memory', firstTimestampBehavior: 'offset', video: { codec: 'avc', width: rozmiar.w, height: rozmiar.h }, ...(a.length ? { audio: { codec: kodekA, sampleRate: opisA.decoderConfig.sampleRate, numberOfChannels: opisA.decoderConfig.numberOfChannels } } : {}) });
  v.forEach((x, n) => m.addVideoChunkRaw(x.dane, x.type, x.timestamp - t0, (v[n + 1]?.timestamp ?? x.timestamp + 16667) - x.timestamp, n ? undefined : opisV)); a.forEach((x, n) => m.addAudioChunkRaw(x.dane, 'key', x.timestamp - t0, x.duration, n ? undefined : opisA));
  m.finalize(); fhk.powiedz('plik', { dane: cel.buffer, sek: (koniec - t0) / 1e6 });
}
fhk.na(d => { if (d.co === 'zapisz') try { zapisz(); } catch (e) { zle('Zapis: ' + e.message); } else if (d.co === 'sek') sek = d.sek; else if (d.co === 'pauza') pauza = d.wl; });
