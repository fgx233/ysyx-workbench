#ifndef NPC_H__
#define NPC_H__

#include <klib-macros.h>

#include ISA_H // the macro `ISA_H` is defined in CFLAGS
               // it will be expanded as "x86/x86.h", "mips/mips32.h", ...


#define nemu_trap(code) asm volatile("mv a0, %0; ebreak" : :"r"(code))


#define RTC_ADDR 0xa0000048

#define SERIAL_PORT 0x10000000
#define LSB_ADDR (SERIAL_PORT + 0)
#define MSB_ADDR (SERIAL_PORT + 1)
#define IER_ADDR (SERIAL_PORT + 1)
#define IIR_ADDR (SERIAL_PORT + 2)
#define FCR_ADDR (SERIAL_PORT + 2)
#define LCR_ADDR (SERIAL_PORT + 3)
#define MCR_ADDR (SERIAL_PORT + 4)
#define LSR_ADDR (SERIAL_PORT + 5)
#define MSR_ADDR (SERIAL_PORT + 6)

extern char _pmem_start;
#define PMEM_SIZE (128 * 1024 * 1024)
#define PMEM_END  ((uintptr_t)&_pmem_start + PMEM_SIZE)
#define NEMU_PADDR_SPACE \
  RANGE(&_pmem_start, PMEM_END), \
  RANGE(FB_ADDR, FB_ADDR + 0x200000), \
  RANGE(MMIO_BASE, MMIO_BASE + 0x1000) /* serial, rtc, screen, keyboard */

typedef uintptr_t PTE;

#define PGSIZE    4096

#endif