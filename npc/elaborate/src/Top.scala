package elaborate
import chisel3._
import chisel3.util._

class top extends Module {
  val pc            = Module(new Pc)
  val regs          = Module(new Regs)
  val csrs          = Module(new Csrs)
  val ram           = Module(new Ram)
  val myArbiter     = Module(new MyArbiter)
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

  myArbiter.io.out  <> ram.io
}