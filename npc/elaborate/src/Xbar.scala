package elaborate
import chisel3._
import chisel3.util._
import elaborate.Xbar.StateR.sError1

object Xbar {
  object StateR extends ChiselEnum {
    val sNone, sError1, sError2, sAttachRam, sAttachUart, sAttachClint = Value
  }
  object StateW extends ChiselEnum {
    val sNone, sError1, sError2, sError3, sAttachRam, sAttachUart, sAttachClint = Value
  }
}

class Xbar extends Module {
  import Xbar._
  import MmioMap._
  import RESP._

  val io = IO(new Bundle {
    val in = Flipped(new axi4Lite)
    val ram = new axi4Lite
    val uart = new axi4Lite
    val clint = new axi4Lite
  })
  io.in.AR.arReady := false.B
  io.in.R.rData := 0.U(32.W)
  io.in.R.rResp := DECERR
  io.in.R.rValid := false.B
  io.in.AW.awReady := false.B
  io.in.W.wReady := false.B
  io.in.B.bResp := DECERR
  io.in.B.bValid := false.B
  
  for (port <- Seq(io.ram, io.uart, io.clint)) {
    port.AR.arAddr := 0.U(32.W)
    port.AR.arValid := false.B
    port.R.rReady := false.B
    port.AW.awAddr := 0.U(32.W)
    port.AW.awValid := false.B
    port.W.wData := 0.U(32.W)
    port.W.wStrb := 0.U(4.W)
    port.W.wValid := false.B
    port.B.bReady := false.B
  }

  val stateR = RegInit(StateR.sNone)
  

  when (stateR === StateR.sError1) {
    io.in.AR.arReady := true.B
  }.elsewhen (stateR === StateR.sError2) {
    io.in.R.rValid := true.B
    io.in.R.rResp := DECERR
  }.elsewhen (stateR === StateR.sAttachRam) {
    io.in.AR <> io.ram.AR
    io.in.R <> io.ram.R
  }.elsewhen (stateR === StateR.sAttachUart) {
    io.in.AR <> io.uart.AR
    io.in.R <> io.uart.R
  }.elsewhen (stateR === StateR.sAttachClint) {
    io.in.AR <> io.clint.AR
    io.in.R <> io.clint.R
  }

  switch (stateR) {
    is (StateR.sNone) {
      when (io.in.AR.arValid) {
        when (Ram.contains(io.in.AR.arAddr)) {
          stateR := StateR.sAttachRam
        }.elsewhen (Uart.contains(io.in.AR.arAddr)) {
          stateR := StateR.sAttachRam
        }.elsewhen (Clint.contains(io.in.AR.arAddr)) {
          stateR := StateR.sAttachClint
        }.otherwise {
          stateR := StateR.sError1
        }
      }
    }
    is (StateR.sError1) {
      when (io.in.AR.arValid && io.in.AR.arReady) {
        stateR := StateR.sError2
      }
    }
    is (StateR.sError2) {
      when (io.in.R.rValid && io.in.R.rReady) {
        stateR := StateR.sNone
      }
    }
    is (StateR.sAttachRam) {
      when (io.in.R.rValid && io.in.R.rReady) {
        stateR := StateR.sNone
      }
    }
    is (StateR.sAttachUart) {
      when (io.in.R.rValid && io.in.R.rReady) {
        stateR := StateR.sNone
      }
    }
    is (StateR.sAttachClint) {
      when (io.in.R.rValid && io.in.R.rReady) {
        stateR := StateR.sNone
      }
    }
  }

  val stateW = RegInit(StateW.sNone)

  when (stateW === StateW.sError1) {
    io.in.AW.awReady := true.B
  }.elsewhen (stateW === StateW.sError2) {
    io.in.W.wReady := true.B
  }.elsewhen (stateW === StateW.sError3) {
    io.in.B.bValid := true.B
    io.in.B.bResp := DECERR
  }.elsewhen (stateW === StateW.sAttachRam) {
    io.in.AW <> io.ram.AW
    io.in.W <> io.ram.W
    io.in.B <> io.ram.B
  }.elsewhen (stateW === StateW.sAttachUart) {
    io.in.AW <> io.uart.AW
    io.in.W <> io.uart.W
    io.in.B <> io.uart.B
  }.elsewhen (stateW === StateW.sAttachClint) {
    io.in.AW <> io.clint.AW
    io.in.W <> io.clint.W
    io.in.B <> io.clint.B
  }

  switch (stateW) {
    is (StateW.sNone) {
      when (io.in.AW.awValid) {
        when (Ram.contains(io.in.AW.awAddr)) {
          stateW := StateW.sAttachRam
        }.elsewhen (Uart.contains(io.in.AW.awAddr)) {
          stateW := StateW.sAttachUart
        }.elsewhen (Clint.contains(io.in.AW.awAddr)) {
          stateW := StateW.sAttachClint
        }.otherwise {
          stateW := StateW.sError1
        }
      }
    }
    is (StateW.sError1) {
      when (io.in.AW.awValid && io.in.AW.awReady) {
        stateW := StateW.sError2
      }
    }
    is (StateW.sError2) {
      when (io.in.W.wValid && io.in.W.wReady) {
        stateW := StateW.sError3
      }
    }
    is (StateW.sError3) {
      when (io.in.B.bValid && io.in.B.bReady) {
        stateW := StateW.sNone
      }
    }
    is (StateW.sAttachRam) {
      when (io.in.B.bValid && io.in.B.bReady) {
        stateW := StateW.sNone
      }
    }
    is (StateW.sAttachUart) {
      when (io.in.B.bValid && io.in.B.bReady) {
        stateW := StateW.sNone
      }
    }
    is (StateW.sAttachClint) {
      when (io.in.B.bValid && io.in.B.bReady) {
        stateW := StateW.sNone
      }
    }
  }
}