ENTRY(_start)
PHDRS { text PT_LOAD; data PT_LOAD; }

MEMORY {
  mrom : ORIGIN = 0x20000000, LENGTH = 4K
  sram : ORIGIN = 0x0f000000, LENGTH = 8K
}

SECTIONS {

  .text : {
    *(entry)
    *(.text*)
  } > mrom AT> mrom
  : text 
  .rodata : {
    *(.rodata*)
  } > mrom AT> mrom
  .data : {
    *(.data*)
  } > sram AT> mrom 
  : data 
  edata = .;
  _data = .;
  .bss : ALIGN(4) {
	_bss_start = .;
    *(.bss*)
    *(.sbss*)
    *(.scommon)
  } > sram AT> mrom

  _data_start = ADDR(.data);
  _data_size = SIZEOF(.data);
  _data_end = _data_start + _data_size;

  _data_load_start = LOADADDR(.data);

  _bss_start = ADDR(.bss);
  _bss_size = SIZEOF(.bss);
  _bss_end = _bss_start + _bss_size;

  _bss_load_start = LOADADDR(.bss);
}
