// Nakładka na OpenGL do profilowania: liczy wywołania każdej funkcji. PUSTE=1 pomija samo rysowanie, więc widać czystą pracę procesora.
// Co sekundę dopisuje do GL_PLIK wiersz: czas w ms i nazwa=liczba dla wszystkich funkcji.
#define _GNU_SOURCE
#include <GL/glx.h>
#include <dlfcn.h>
#include <pthread.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/mman.h>
#include <sys/time.h>
#include <unistd.h>
typedef void (*F)(void);
static struct { char n[96]; unsigned long long ile; F stub; } T[4096]; static int N; static unsigned char *kod; static pthread_mutex_t M = PTHREAD_MUTEX_INITIALIZER;
static void *plot(unsigned a, unsigned b) { return (void *)8; }
static unsigned czekaj(void *s, unsigned f, unsigned long long t) { return 0x911A; }
static void nic(void) {}
static unsigned char tak(void *s) { return 1; }
static void stan(void *s, unsigned p, int n, int *l, int *v) { if (l) *l = 1; if (v) *v = 0x9119; }
static void *pisz(void *x) {
  const char *p = getenv("GL_PLIK"); if (!p) return 0; FILE *f = fopen(p, "w"); if (!f) return 0; static unsigned long long byl[4096];
  for (;;) { usleep(500000); struct timeval t; gettimeofday(&t, 0); fprintf(f, "%lld", (long long)t.tv_sec * 1000 + t.tv_usec / 1000); int n = N; for (int i = 0; i < n; i++) { unsigned long long v = T[i].ile; if (v != byl[i]) { fprintf(f, " %s=%llu", T[i].n, v - byl[i]); byl[i] = v; } } fputc('\n', f); fflush(f); }
}
static F licz(const char *n, F c) {
  if (!c) return c; pthread_mutex_lock(&M);
  if (!kod) { kod = mmap(0, 4096 * 32, PROT_READ | PROT_WRITE | PROT_EXEC, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0); pthread_t w; pthread_create(&w, 0, pisz, 0); }
  for (int i = 0; i < N; i++) if (!strcmp(T[i].n, n)) { F s = T[i].stub; pthread_mutex_unlock(&M); return s; }
  if (N >= 4096 || kod == MAP_FAILED) { pthread_mutex_unlock(&M); return c; }
  int i = N; strncpy(T[i].n, n, 95); unsigned char *s = kod + i * 32; unsigned long long a = (unsigned long long)&T[i].ile, b = (unsigned long long)c;
  s[0] = 0x49; s[1] = 0xBB; memcpy(s + 2, &a, 8); s[10] = 0x49; s[11] = 0xFF; s[12] = 0x03; s[13] = 0x49; s[14] = 0xBB; memcpy(s + 15, &b, 8); s[23] = 0x41; s[24] = 0xFF; s[25] = 0xE3;
  T[i].stub = (F)s; N++; pthread_mutex_unlock(&M); return (F)s;
}
static F wez(const char *n) {
  static F (*g)(const unsigned char *); if (!g) g = (F (*)(const unsigned char *))dlsym(dlopen("libGL.so.1", RTLD_NOW | RTLD_GLOBAL), "glXGetProcAddressARB");
  if (!strcmp(n, "glFenceSync")) return (F)plot; if (!strcmp(n, "glClientWaitSync")) return (F)czekaj; if (!strcmp(n, "glWaitSync") || !strcmp(n, "glDeleteSync")) return nic; if (!strcmp(n, "glIsSync")) return (F)tak; if (!strcmp(n, "glGetSynciv")) return (F)stan;
  if (getenv("PUSTE") && (!strncmp(n, "glDraw", 6) || !strncmp(n, "glMultiDraw", 11) || !strncmp(n, "glClearBuffer", 13) || !strcmp(n, "glClear") || !strncmp(n, "glBlit", 6)) && strncmp(n, "glDrawBuffer", 12)) return nic;
  return g((const unsigned char *)n);
}
static F szukaj(const char *n) { F c = wez(n); return getenv("GL_PLIK") ? licz(n, c) : c; }
__attribute__((visibility("default"))) F glXGetProcAddress(const unsigned char *n) { return szukaj((const char *)n); }
__attribute__((visibility("default"))) F glXGetProcAddressARB(const unsigned char *n) { return szukaj((const char *)n); }
