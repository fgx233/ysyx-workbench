package elaborate
import chisel3._
import chisel3.util._

class top extends Module {
  import RESP._

  val io = IO(new Bundle {
    val master = new axi4
    val slave  = Flipped(new axi4)
    val interrupt = Input(Bool())
  })

  val pc            = Module(new Pc)
  val regs          = Module(new Regs)
  val csrs          = Module(new Csrs)
  val myArbiter     = Module(new MyArbiter)
  val xbar          = Module(new Xbar)
  val clint         = Module(new Clint)
  val ifu           = Module(new Ifu)
  val idu           = Module(new Idu)
  val exu           = Module(new Exu)
  val lsu           = Module(new Lsu)
  val wbu           = Module(new Wbu)

  ifu.io.pc         := pc.io.pc
  ifu.io.ifetch     <> myArbiter.io.in0
  ifu.io.in         <> wbu.io.out
  ifu.io.out        <> idu.io.in

  idu.io.pc         := pc.io.pc
  idu.io.regs       <> regs.io.out
  idu.io.csrs       <> csrs.io.out
  idu.io.out        <> exu.io.in

  exu.io.out        <> lsu.io.in

  lsu.io.out        <> wbu.io.in
  lsu.io.ram        <> myArbiter.io.in1

  wbu.io.pc         <> pc.io.in
  wbu.io.regs       <> regs.io.in
  wbu.io.csrs       <> csrs.io.in

  myArbiter.io.out  <> xbar.io.in

  xbar.io.soc       <> io.master
  xbar.io.clint     <> clint.io.in

  io.slave.AR.arReady := false.B
  io.slave.R.rData    := 0.U(32.W)
  io.slave.R.rResp    := OKAY
  io.slave.R.rValid   := false.B
  io.slave.R.rLast    := false.B
  io.slave.R.rId      := 0.U(4.W)
  io.slave.AW.awReady := false.B
  io.slave.W.wReady   := false.B
  io.slave.B.bResp    := OKAY
  io.slave.B.bValid   := false.B
  io.slave.B.bId      := 0.U(4.W)
}