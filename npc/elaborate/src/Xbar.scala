package elaborate
import chisel3._
import chisel3.util._
import elaborate.Xbar.StateR.sError1

object Xbar {
  object StateR extends ChiselEnum {
    val sNone, sError1, sError2, sAttachSoc, sAttachClint = Value
  }
  object StateW extends ChiselEnum {
    val sNone, sError1, sError2, sError3, sAttachSoc, sAttachClint = Value
  }
}

class Xbar extends Module {
  import Xbar._
  import MmioMap._
  import RESP._
  import BURST._

  val io = IO(new Bundle {
    val in = Flipped(new axi4)
    val soc = new axi4
    val clint = new axi4
  })
  io.in.AR.arReady := false.B
  io.in.R.rData := 0.U(32.W)
  io.in.R.rResp := DECERR
  io.in.R.rValid := false.B
  io.in.R.rId   := 0.U(4.W)
  io.in.R.rLast := false.B
  io.in.AW.awReady := false.B
  io.in.W.wReady := false.B
  io.in.B.bResp := DECERR
  io.in.B.bValid := false.B
  io.in.B.bId    := 0.U(4.W)
  
  for (port <- Seq(io.soc, io.clint)) {
    port.AR.arAddr := 0.U(32.W)
    port.AR.arValid := false.B
    port.AR.arId    := 0.U(4.W)
    port.AR.arLen   := 0.U(8.W)
    port.AR.arSize  := 2.U(3.W)
    port.AR.arBurst := INCR
    port.R.rReady := false.B
    port.AW.awAddr := 0.U(32.W)
    port.AW.awValid := false.B
    port.AW.awId    := 0.U(4.W)
    port.AW.awLen   := 0.U(8.W)
    port.AW.awSize  := 2.U(3.W)
    port.AW.awBurst := INCR
    port.W.wData := 0.U(32.W)
    port.W.wStrb := 0.U(4.W)
    port.W.wValid := false.B
    port.W.wLast  := false.B
    port.B.bReady := false.B
  }

  val stateR = RegInit(StateR.sNone)
  

  when (stateR === StateR.sError1) {
    io.in.AR.arReady := true.B
  }.elsewhen (stateR === StateR.sError2) {
    io.in.R.rValid := true.B
    io.in.R.rResp := DECERR
  }.elsewhen (stateR === StateR.sAttachSoc) {
    io.in.AR <> io.soc.AR
    io.in.R <> io.soc.R
  }.elsewhen (stateR === StateR.sAttachClint) {
    io.in.AR <> io.clint.AR
    io.in.R <> io.clint.R
  }

  switch (stateR) {
    is (StateR.sNone) {
      when (io.in.AR.arValid) {
        when (Ram.contains(io.in.AR.arAddr)) {
          stateR := StateR.sAttachSoc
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
    is (StateR.sAttachSoc) {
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
  }.elsewhen (stateW === StateW.sAttachSoc) {
    io.in.AW <> io.soc.AW
    io.in.W <> io.soc.W
    io.in.B <> io.soc.B
  }.elsewhen (stateW === StateW.sAttachClint) {
    io.in.AW <> io.clint.AW
    io.in.W <> io.clint.W
    io.in.B <> io.clint.B
  }

  switch (stateW) {
    is (StateW.sNone) {
      when (io.in.AW.awValid) {
        when (Ram.contains(io.in.AW.awAddr)) {
          stateW := StateW.sAttachSoc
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
    is (StateW.sAttachSoc) {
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