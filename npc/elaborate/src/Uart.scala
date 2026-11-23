package elaborate

import chisel3._
import chisel3.util._

object Uart {
  object State extends ChiselEnum {
    val sIdle, sReceiveAddrAndData, sReceiveAddr, sReceiveData, sSend, sReply = Value
  }
}

class Uart extends Module {
  import Uart.State._
  import RESP._

  val io = IO(new Bundle {
    val in = Flipped(new axi4Lite)
  })

  val state = RegInit(sIdle)
  val data = Reg(UInt(32.W))

  io.in.AR.arReady := false.B
  io.in.R.rData := 0.U(32.W)
  io.in.R.rResp := DECERR
  io.in.R.rValid := false.B

  io.in.AW.awReady := false.B
  io.in.W.wReady := false.B
  io.in.B.bResp := DECERR
  io.in.B.bValid := false.B

  when (state === sReceiveAddrAndData) {
    io.in.AW.awReady := true.B
    io.in.W.wReady := true.B
  }.elsewhen (state === sReceiveAddr) {
    io.in.AW.awReady := true.B
  }.elsewhen (state === sReceiveData) {
    io.in.W.wReady := true.B
  }.elsewhen (state === sReply) {
    io.in.B.bResp := OKAY
    io.in.B.bValid := true.B
  }

  when (io.in.W.wValid && io.in.W.wReady) {
    data := io.in.W.wData
  }

  when (state === sSend) {
    printf("%c", data(7,0))
  }


  switch(state) {
    is (sIdle) {
      when (io.in.AW.awValid && io.in.W.wValid) {
        state := sReceiveAddrAndData
      }
    }
    is (sReceiveAddrAndData) {
      when (io.in.AW.awValid && io.in.AW.awReady && io.in.W.wValid && io.in.W.wReady) {
        state := sSend
      }.elsewhen (io.in.AW.awValid && io.in.AW.awReady) {
        state := sReceiveData
      }.elsewhen (io.in.W.wValid && io.in.W.wReady) {
        state := sReceiveAddr
      }
    }
    is (sReceiveData) {
      when (io.in.W.wValid && io.in.W.wReady) {
        state := sSend
      }
    }
    is (sReceiveAddr) {
      when (io.in.AW.awValid && io.in.AW.awReady) {
        state := sSend
      }
    }
    is (sSend) {
      state := sReply
    }
    is (sReply) {
      when (io.in.B.bValid && io.in.B.bReady) {
        state := sIdle
      }
    }
  }
}