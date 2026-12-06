#include <am.h>
#include <klib.h>
#include <ysyxsoc.h>



extern char _heap_start;
int main(const char *args);

// extern char _pmem_start;
// #define PMEM_SIZE (128 * 1024 * 1024)
// #define PMEM_END  ((uintptr_t)&_pmem_start + PMEM_SIZE)

extern char _sram_start;
#define SRAM_SIZE (8 * 1024)
#define SRAM_END ((uintptr_t)&_sram_start + SRAM_SIZE)

Area heap = RANGE(&_heap_start, SRAM_END);
static const char mainargs[MAINARGS_MAX_LEN] = TOSTRING(MAINARGS_PLACEHOLDER); // defined in CFLAGS

void uart_init() {
  outb(LCR_ADDR, 0b10000011);
  outb(MSB_ADDR, 0);
  outb(LSB_ADDR, 1);
  
  outb(LCR_ADDR, 0b00000011);
  outb(FCR_ADDR, 0xC0);
  outb(IER_ADDR, 0x00);
}

void put_wait(char str, int *fifo) {
  
  putch(str);
  *fifo = *fifo + 1;
}

void putch(char ch) {
  static int buffer = 0;

  if (buffer >= 16) {
    while (1) {
      uint8_t lsr = *(volatile const uint8_t *)0x10000005;
      if ((lsr >> 5) & 1) {
        buffer = 0;
        break;
      }
    }
  }

  outb(SERIAL_PORT, ch);
  buffer += 1;
}

void halt(int code) {
  nemu_trap(code);
  while (1);
}

#define csr_read(csr) ({ uint32_t __v; \
    asm volatile ("csrr %0, " #csr : "=r"(__v)); __v; })

extern char _data_start, _data_size, _data_end, _data_load_start, _bss_start, _bss_size, _bss_end, _bss_load_start;

void boot_loader() {
  if ((uintptr_t)&_bss_end >= SRAM_END) {
    halt(1);
  }

  memcpy(&_data_start, &_data_load_start, (size_t)(&_bss_end - &_data_start));

  // memcpy(&_bss_start, &_bss_load_start, (size_t)&_bss_size);

}


void _trm_init() {
  // printf("mvendorid: %x\n", csr_read(mvendorid));
  // printf("marchid: %x\n", csr_read(marchid));

  uart_init();
  boot_loader();

  int ret = main(mainargs);
  halt(ret);
}
