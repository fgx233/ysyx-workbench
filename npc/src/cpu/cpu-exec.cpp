#include <VysyxSoCFull.h>
#include <verilated_fst_c.h>
#include "VysyxSoCFull___024root.h"

#include "common.hpp"
#include "paddr.hpp"
#include "utils.hpp"  
#include "cpu.hpp"
#include "sdb.hpp"

#define MAX_INST_TO_PRINT 10

uint64_t g_nr_guest_inst = 0;
static uint64_t g_timer = 0; // unit: us
static bool g_print_step = false;


// 仿真上下文对象指针
VerilatedContext* contextp = nullptr;
// 波形对象指针
VerilatedFstC *tfp = nullptr;
// 电路对象指针
VysyxSoCFull* top = nullptr;

// WBU提交标志
static bool commit = false;
static bool stop = false;

void set_commit() {
  commit = true;
}

void set_stop() {
  stop = true;
}

// 时钟从低电平翻到高电平，再从高电平翻到低电平
void tick() {
  top->clock = 0; top->eval(); tfp->dump(contextp->time()); contextp->timeInc(1);
  top->clock = 1; top->eval(); tfp->dump(contextp->time()); contextp->timeInc(1);
}

void tick_until_commit() {
  while (!(stop || commit)) {
    tick();
  }
  stop = false;
  commit = false;
}

// 复位拉高，将时钟滴答十次，再将复位拉低
void reset(int i) {
  top->reset = 1;
  while (i-- > 0)
  {
    tick();
  }
  top->reset = 0;
}

void init_context(const char *wave_file, int argc, char *argv[]) {
  // 创建仿真上下文对象
  contextp = new VerilatedContext;
  // 接收仿真上下文参数
  contextp->commandArgs(argc, argv);
  // 打开波形开关
  contextp->traceEverOn(true);
  // 创建FST波形对象
  tfp = new VerilatedFstC;
  // 创建电路对象
  top = new VysyxSoCFull{contextp};
  // 设置波形追踪深度
  top->trace(tfp, 99);
  // 打开波形文件
  tfp->open(wave_file);
}

void close_context() {
  // 收尾：结束仿真并释放资源
  top->final();
  tfp->close();
  delete top;
  delete contextp;
}

// npc寄存器数据
riscv32e_NPC_state npc = {};
#ifdef CONFIG_DIFFTEST
riscv32e_NPC_state npc_pre = {};

static void npc_pre_update() {
  for (int i = 0; i < 16; i ++) {
    npc_pre.gpr[i] = npc.gpr[i];
  }
}

#define LB_KEY    0x00000003u
#define LB_MASK   0x0000707Fu

#define LBU_KEY   0x00004003u
#define LBU_MASK  0x0000707Fu

#define LH_KEY    0x00001003u
#define LH_MASK   0x0000707Fu

#define LHU_KEY   0x00005003u
#define LHU_MASK  0x0000707Fu

#define LW_KEY    0x00002003u
#define LW_MASK   0x0000707Fu

#define SB_KEY    0x00000023u
#define SB_MASK   0x0000707Fu

#define SH_KEY    0x00001023u
#define SH_MASK   0x0000707Fu

#define SW_KEY    0x00002023u
#define SW_MASK   0x0000707Fu

#define CSRRW_KEY   0x00001073u
#define CSRRW_MASK  0x0000707Fu

#define CSRRS_KEY   0x00002073u
#define CSRRS_MASK  0x0000707Fu

#define INST_MATCH(inst, name) \
    (((inst) & name##_MASK) == name##_KEY)

static void jump_diff(uint32_t inst) {
  bool is_load = (INST_MATCH(inst, LB) || INST_MATCH(inst, LBU) ||
                  INST_MATCH(inst, LH) || INST_MATCH(inst, LHU) ||
                  INST_MATCH(inst, LW));
  bool is_stroe= (INST_MATCH(inst, SB) || INST_MATCH(inst, SH) ||
                  INST_MATCH(inst, SW));

  bool is_csr  = (INST_MATCH(inst, CSRRW) || INST_MATCH(inst, CSRRS));

  if (!(is_load || is_stroe || is_csr)) {
    return;
  }

  if (is_load) {
    word_t immI = SEXT(BITS(inst, 31, 20), 12);
    int rs1 = BITS(inst, 19, 15);
    word_t src1 = npc_pre.gpr[rs1];
    word_t addr = src1 + immI;
    if (addr - CONFIG_RTC_MMIO < 8) {
      difftest_skip_ref();
    }
    return;
  }

  if (is_stroe) {
    word_t immS = (SEXT(BITS(inst, 31, 25), 7) << 5) | BITS(inst, 11, 7);
    int rs1 = BITS(inst, 19, 15);
    word_t src1 = npc_pre.gpr[rs1];
    word_t addr = src1 + immS;
    if (addr == CONFIG_SERIAL_MMIO) {
      difftest_skip_ref();
    }
    return;
  }

  if (is_csr) {
    word_t immI = BITS(inst, 31, 20);
    switch (immI)
    {
    case 0xB00:
    case 0xB80:
    case 0xF11:
    case 0xF12: difftest_skip_ref(); break;
    default: break;
    }
  }
}
#endif

static void statistic() {
  IFNDEF(CONFIG_TARGET_AM, setlocale(LC_NUMERIC, ""));
#define NUMBERIC_FMT MUXDEF(CONFIG_TARGET_AM, "%", "%'") PRIu64
  Log("host time spent = " NUMBERIC_FMT " us", g_timer);
  Log("total guest instructions = " NUMBERIC_FMT, g_nr_guest_inst);
  if (g_timer > 0) Log("simulation frequency = " NUMBERIC_FMT " inst/s", g_nr_guest_inst * 1000000 / g_timer);
  else Log("Finish running in less than 1 us and can not calculate the simulation frequency");
}

void assert_fail_msg() {
  isa_reg_display();
  IFDEF(CONFIG_IRINGBUF, iringbuf_print());
  statistic();
}

// 将npc中的寄存器数据提取出来
void npc_sync() {
  auto *r = top->rootp;
  npc.pc = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__pc__DOT__pcReg;
  npc.mepc = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__csrs__DOT__mepc;
  npc.mstatus = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__csrs__DOT__mstatus;
  npc.mcause = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__csrs__DOT__mcause;
  npc.mtvec = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__csrs__DOT__mtvec;

  npc.gpr[0] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_0;
  npc.gpr[1] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_1;
  npc.gpr[2] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_2;
  npc.gpr[3] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_3;
  npc.gpr[4] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_4;
  npc.gpr[5] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_5;
  npc.gpr[6] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_6;
  npc.gpr[7] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_7;
  npc.gpr[8] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_8;
  npc.gpr[9] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_9;
  npc.gpr[10] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_10;
  npc.gpr[11] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_11;
  npc.gpr[12] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_12;
  npc.gpr[13] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_13;
  npc.gpr[14] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_14;
  npc.gpr[15] = r->ysyxSoCFull__DOT__asic__DOT__cpu__DOT__cpu__DOT__cpu__DOT__regs__DOT__regs_15;
}

static void trace_and_difftest(Decode *_this) {
#ifdef CONFIG_ITRACE_COND
  if (ITRACE_COND) { log_write("%s\n", _this->logbuf); }
#endif
  if (g_print_step) { IFDEF(CONFIG_ITRACE, puts(_this->logbuf)); }
  IFDEF(CONFIG_IRINGBUF, iringbuf_insert(_this->logbuf));

#ifdef CONFIG_DIFFTEST
  if (npc_state.state == NPC_RUNNING) {
    jump_diff(_this->isa.inst);
    difftest_step(_this->pc);
  }
  
#endif
  IFDEF(CONFIG_WATCH_POINT, check_wp());
}

// 执行一次npc
static void exec_once(Decode *s, vaddr_t pc) {
  s->pc = pc;
  s->snpc = pc + 4;

  IFDEF(CONFIG_ITRACE, s->isa.inst = paddr_read(pc & ~(0b11), 4));

  tick_until_commit();
  npc_sync();

  s->dnpc = npc.pc;

  IFDEF(CONFIG_FTRACE, ftrace_check(s));

#ifdef CONFIG_ITRACE
  char *p = s->logbuf;
  p += snprintf(p, sizeof(s->logbuf), FMT_WORD ":", s->pc);
  int ilen = s->snpc - s->pc;
  int i;
  uint8_t *inst = (uint8_t *)&s->isa.inst;

  for (i = ilen - 1; i >= 0; i --) {
    p += snprintf(p, 4, " %02x", inst[i]);
  }
  int ilen_max = 4;
  int space_len = ilen_max - ilen;
  if (space_len < 0) space_len = 0;
  space_len = space_len * 3 + 1;
  memset(p, ' ', space_len);
  p += space_len;

  void disassemble(char *str, int size, uint64_t pc, uint8_t *code, int nbyte);
  disassemble(p, s->logbuf + sizeof(s->logbuf) - p, s->pc, (uint8_t *)&s->isa.inst, ilen);
#endif
}

// 执行n次npc
static void execute(uint64_t n) {
  Decode s;
  for (;n > 0; n --) {
    IFDEF(CONFIG_DIFFTEST, npc_pre_update());
    exec_once(&s, npc.pc);
    g_nr_guest_inst ++;
    trace_and_difftest(&s);
    if (npc_state.state != NPC_RUNNING) break;
  }
}

// 驱动整个npc的接口
void cpu_exec(uint64_t n) {
  g_print_step = (n < MAX_INST_TO_PRINT);
  switch (npc_state.state) {
    case NPC_END: case NPC_ABORT: case NPC_QUIT:
      printf("Program execution has ended. To restart the program, exit NEMU and run again.\n");
      return;
    default: npc_state.state = NPC_RUNNING;
  }

  uint64_t timer_start = get_time();

  execute(n);

  uint64_t timer_end = get_time();
  g_timer += timer_end - timer_start;

  switch (npc_state.state) {
    case NPC_RUNNING: npc_state.state = NPC_STOP; break;

    case NPC_END: case NPC_ABORT:
      Log("npc: %s at pc = " FMT_WORD,
          (npc_state.state == NPC_ABORT ? ANSI_FMT("ABORT", ANSI_FG_RED) :
           (npc_state.halt_ret == 0 ? ANSI_FMT("HIT GOOD TRAP", ANSI_FG_GREEN) :
            ANSI_FMT("HIT BAD TRAP", ANSI_FG_RED))),
          npc_state.halt_pc);
      // fall through
    case NPC_QUIT: statistic();
  }
}