AM_SRCS := riscv/ysyxsoc/start.S \
           riscv/ysyxsoc/trm.c

CFLAGS    += -fdata-sections -ffunction-sections
CFLAGS    += -I$(AM_HOME)/am/src/riscv/ysyxsoc/include
LDSCRIPTS += $(AM_HOME)/scripts/ysyxsocLinker.ld
LDFLAGS   += --defsym=_mrom_start=0x20000000 --defsym=_entry_offset=0x0 --defsym=_stack_pointer=0xf002000 --defsym=_heap_start=0xf000000 \
						 --defsym=_sram_start=0xf000000
LDFLAGS   += --gc-sections -e _start
LDFLAGS 	+= -Map=$(IMAGE).map
NPCFLAGS += -l $(shell dirname $(IMAGE).elf)/nemu-log.txt --wave=$(shell dirname $(IMAGE).elf)/wave.fst

MAINARGS_MAX_LEN = 64
MAINARGS_PLACEHOLDER = the_insert-arg_rule_in_Makefile_will_insert_mainargs_here
CFLAGS += -DMAINARGS_MAX_LEN=$(MAINARGS_MAX_LEN) -DMAINARGS_PLACEHOLDER=$(MAINARGS_PLACEHOLDER)

insert-arg: image
	@python3 $(AM_HOME)/tools/insert-arg.py $(IMAGE).bin $(MAINARGS_MAX_LEN) $(MAINARGS_PLACEHOLDER) "$(mainargs)"

image: image-dep
	@$(OBJDUMP) -d $(IMAGE).elf > $(IMAGE).txt
	@echo + OBJCOPY "->" $(IMAGE_REL).bin
	@$(OBJCOPY) -S --set-section-flags .bss=alloc,contents -O binary $(IMAGE).elf $(IMAGE).bin

run: insert-arg
	$(MAKE) -C $(NPC_HOME) run ARGS="$(NPCFLAGS) -b" IMG=$(IMAGE).bin

wave:
	surfer $(shell dirname $(IMAGE).elf)/wave.fst

.PHONY: insert-arg
