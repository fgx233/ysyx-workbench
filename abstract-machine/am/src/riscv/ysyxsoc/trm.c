#include <am.h>
#include <klib.h>
#include <ysyxsoc.h>



extern char _heap_start;
int main(const char *args);

extern char _pmem_start;
#define PMEM_SIZE (128 * 1024 * 1024)
#define PMEM_END  ((uintptr_t)&_pmem_start + PMEM_SIZE)

Area heap = RANGE(&_heap_start, PMEM_END);
static const char mainargs[MAINARGS_MAX_LEN] = TOSTRING(MAINARGS_PLACEHOLDER); // defined in CFLAGS

void putch(char ch) {
  outb(SERIAL_PORT, ch);
}

void halt(int code) {
  nemu_trap(code);
  while (1);
}

#define csr_read(csr) ({ uint32_t __v; \
    asm volatile ("csrr %0, " #csr : "=r"(__v)); __v; })

void _trm_init() {
  // printf("mvendorid: %x\n", csr_read(mvendorid));
  // printf("marchid: %x\n", csr_read(marchid));
  int ret = main(mainargs);
  halt(ret);
}
