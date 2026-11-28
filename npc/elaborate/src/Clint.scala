package elaborate

import chisel3._
import chisel3.util._

object Clint {
  object State extends ChiselEnum {
    val sIdle, sReceiveAddr, sReply, sError = Value
  }
}

class Clint extends Module {
  import Clint.State._
  import RESP._

  val io = IO(new Bundle {
    val in = Flipped(new axi4)
  })

  val state = RegInit(sIdle)
  val addr = Reg(UInt(32.W))

  val mtime = RegInit(0.U(64.W))

  mtime := mtime + 1.U(64.W)

  io.in.AR.arReady := false.B
  io.in.R.rData := 0.U(32.W)
  io.in.R.rResp := DECERR
  io.in.R.rValid := false.B
  io.in.R.rLast := false.B
  io.in.R.rId   := 0.U(4.W)
  io.in.AW.awReady := false.B
  io.in.W.wReady := false.B
  io.in.B.bResp := DECERR
  io.in.B.bValid := false.B
  io.in.B.bId   := 0.U(4.W)

  when (io.in.AR.arValid && io.in.AR.arReady) {
    addr := io.in.AR.arAddr
  }

  when (state === sReceiveAddr) {
    io.in.AR.arReady := true.B
  }.elsewhen (state === sReply) {
    io.in.R.rValid := true.B
    io.in.R.rLast := true.B
    when (addr === MmioMap.Clint.base.U(32.W)) {
      io.in.R.rData := mtime(31,0)
    }.elsewhen (addr === (MmioMap.Clint.base.U(32.W) + 4.U(32.W))) {
      io.in.R.rData := mtime(63,32)
    }
    io.in.R.rResp := OKAY
  }.elsewhen (state === sError) {
    io.in.R.rValid := true.B
  }

  switch (state) {
    is (sIdle) {
      when (io.in.AR.arValid) {
        state := sReceiveAddr
      }
    }
    is (sReceiveAddr) {
      when (io.in.AR.arValid && io.in.AR.arReady) {
        state := Mux(io.in.AR.arAddr === MmioMap.Clint.base.U(32.W) || io.in.AR.arAddr === (MmioMap.Clint.base.U(32.W) + 4.U(32.W)), sReply, sError)
      }
    }
    is (sReply) {
      when (io.in.R.rValid && io.in.R.rReady) {
        state := sIdle
      }
    }
    is (sError) {
      when (io.in.R.rValid && io.in.R.rReady) {
        state := sIdle
      }
    }
  }
}