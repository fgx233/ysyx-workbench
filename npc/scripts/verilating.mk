TOPNAME = ysyxSoCFull

VERILATOR_DIR = /home/fgx/App/oss-cad-suite-linux-x64-20260612

VERILATOR_PATH = $(VERILATOR_DIR)/oss-cad-suite/share/verilator/include
VERILATOR_INCS = $(YSYXSOC_HOME)/perip/uart16550/rtl $(YSYXSOC_HOME)/perip/spi/rtl
VERILATOR_FLAGS = --cc --build -O3 --x-assign fast --x-initial fast  --trace-fst $(addprefix -I, $(VERILATOR_INCS)) --no-timing --timescale "1ns/1ns"
ifndef CONFIG_Assert
VERILATOR_FLAGS += --noassert
endif

ifdef CONFIG_Autoflush
VERILATOR_FLAGS += --autoflush
endif



RTLS = $(shell find elaborate/src -name "*.scala")
VSRC_DIR = vsrc
VSRCS = $(shell find $(VSRC_DIR) -name "*.sv") $(shell find $(YSYXSOC_HOME)/perip -name "*.v") $(YSYXSOC_HOME)/build/ysyxSoCFull.v
FILELIST = $(VSRC_DIR)/filelist.f

$(FILELIST): $(RTLS)
	$(call git_commit, "generate verilog")
	rm -rf $(VSRC_DIR)
	mkdir -p $(VSRC_DIR)
	./mill -i elaborate.run --target-dir $(VSRC_DIR)

verilog: $(FILELIST)

MODEL_DIR = $(BUILD_DIR)/obj_dir
RTL_MODLE_ARCHIVES = $(wildcard $(MODEL_DIR)/*.a)
ONE_OF_LIBS = build/obj_dir/libverilated.a
$(ONE_OF_LIBS): $(FILELIST)
	rm -rf $(MODEL_DIR)
	mkdir -p $(MODEL_DIR)
	verilator $(VERILATOR_FLAGS) $(VSRCS) --top-module ysyxSoCFull --Mdir $(MODEL_DIR)

model: $(ONE_OF_LIBS)

help-chisel:
	./mill -i elaborate.run --help

reformat:
	./mill -i __.reformat

checkformat:
	./mill -i __.checkFormat

bsp:
	./mill -i mill.bsp.BSP/install