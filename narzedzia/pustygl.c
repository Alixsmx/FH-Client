// Nakładka do pomiaru FPS: płoty (sync) zawsze gotowe, bo sterownik NOOP ich nie obsługuje. PUSTE=1 pomija też samo rysowanie.
#include <GL/glx.h>
#include <dlfcn.h>
#include <stdlib.h>
#include <string.h>
typedef void (*F)(void);
static void *plot(unsigned a, unsigned b) { return (void *)8; }
static unsigned czekaj(void *s, unsigned f, unsigned long long t) { return 0x911A; }
static void nic(void) {}
static unsigned char tak(void *s) { return 1; }
static void stan(void *s, unsigned p, int n, int *l, int *v) { if (l) *l = 1; if (v) *v = 0x9119; }
static F szukaj(const char *n) {
  static F (*g)(const unsigned char *); if (!g) g = (F (*)(const unsigned char *))dlsym(dlopen("libGL.so.1", RTLD_NOW | RTLD_GLOBAL), "glXGetProcAddressARB");
  if (!strcmp(n, "glFenceSync")) return (F)plot; if (!strcmp(n, "glClientWaitSync")) return (F)czekaj; if (!strcmp(n, "glWaitSync") || !strcmp(n, "glDeleteSync")) return nic; if (!strcmp(n, "glIsSync")) return (F)tak; if (!strcmp(n, "glGetSynciv")) return (F)stan;
  if (getenv("PUSTE") && (!strncmp(n, "glDraw", 6) || !strncmp(n, "glMultiDraw", 11) || !strncmp(n, "glClearBuffer", 13) || !strcmp(n, "glClear") || !strncmp(n, "glBlit", 6)) && strncmp(n, "glDrawBuffer", 12)) return nic;
  return g((const unsigned char *)n);
}
__attribute__((visibility("default"))) F glXGetProcAddress(const unsigned char *n) { return szukaj((const char *)n); }
__attribute__((visibility("default"))) F glXGetProcAddressARB(const unsigned char *n) { return szukaj((const char *)n); }
