#ifndef __PADDR_H__
#define __PADDR_H__
#include "common.hpp"

#define PMEM_LEFT  ((paddr_t)CONFIG_MBASE)
#define PMEM_RIGHT ((paddr_t)CONFIG_MBASE + CONFIG_MSIZE - 1)
#define RESET_VECTOR 0x20000000

void init_mem();

word_t paddr_read(paddr_t addr, int len);

void paddr_write(paddr_t addr, int len, word_t data);

static inline word_t host_read(void *addr, int len) {
  switch (len) {
    case 1: return *(uint8_t  *)addr;
    case 2: return *(uint16_t *)addr;
    case 4: return *(uint32_t *)addr;
    default: return 0;
  }
}

static inline void host_write(void *addr, int len, word_t data) {
  switch (len) {
    case 1: *(uint8_t  *)addr = data; return;
    case 2: *(uint16_t *)addr = data; return;
    case 4: *(uint32_t *)addr = data; return;
  }
}

static inline bool in_pmem(paddr_t addr) {
  return addr - CONFIG_MBASE < CONFIG_MSIZE;
}

static inline bool in_mrom(paddr_t addr) {
  return addr - CONFIG_MROM_BASE < CONFIG_MROM_SIZE;
}

static inline bool in_sram(paddr_t addr) {
  return addr - CONFIG_MBASE < CONFIG_MSIZE;
}

static inline bool in_uart(paddr_t addr) {
  return addr - CONFIG_SERIAL_MMIO < CONFIG_UART_RANGE;
}

static inline bool in_flash(paddr_t addr) {
  return addr - CONFIG_FLASH_BASE < CONFIG_FLASH_SIZE;
}

static inline bool in_device(paddr_t addr) {
  return in_uart(addr);
}

static inline bool in_defined_range(paddr_t addr) {
  return in_pmem(addr) || in_mrom(addr) || in_sram(addr) || in_flash(addr);
}

// 把物理地址转换为指向pmem大数组的指针
uint8_t* guest_to_host(paddr_t paddr);
// 把指向大数组的指针转换为物理地址
paddr_t host_to_guest(uint8_t *haddr);

#endif