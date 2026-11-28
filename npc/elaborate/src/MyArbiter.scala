package elaborate

import chisel3._
import chisel3.util._
import os.stat

object MyArbiter {
  object StateR extends ChiselEnum {
    val sAttach0, sAttach0Work, sAttach1, sAttach1Work = Value
  }
  object StateW extends ChiselEnum {
    val sAttach0, sAttach0Work, sAttach1, sAttach1Work = Value
  }
}

class MyArbiter extends Module {
  import MyArbiter._
  val io = IO(new Bundle {
    val in0 = Flipped(new axi4)
    val in1 = Flipped(new axi4)
    val out = new axi4
  })

  for (port <- Seq(io.in0, io.in1)) {
    port.AR.arReady := false.B
    port.R.rValid   := false.B
    port.R.rData    := 0.U
    port.R.rResp    := 0.U
    port.R.rLast    := false.B
    port.R.rId      := 0.U(4.W)
  
    port.AW.awReady := false.B
    port.W.wReady   := false.B
    port.B.bValid   := false.B
    port.B.bResp    := 0.U
    port.B.bId      := 0.U(4.W)
  } 

  val stateR = RegInit(StateR.sAttach0)

  
  when (stateR === StateR.sAttach0 || stateR === StateR.sAttach0Work) {
    io.out.AR <> io.in0.AR
  }.otherwise {
    io.out.AR <> io.in1.AR
  }
  when (stateR === StateR.sAttach0 || stateR === StateR.sAttach0Work) {
    io.out.R <> io.in0.R
  }.otherwise {
    io.out.R <> io.in1.R
  }

  switch (stateR) {
    is (StateR.sAttach0) {
      when (io.in0.AR.arValid) {
        stateR := StateR.sAttach0Work
      }.elsewhen (io.in1.AR.arValid) {
        stateR := StateR.sAttach1Work
      }
    }
    is (StateR.sAttach0Work) {
      when (io.in0.R.rValid && io.in0.R.rReady && io.in1.AR.arValid) {
        stateR := StateR.sAttach1Work
      }.elsewhen (io.in0.R.rValid && io.in0.R.rReady) {
        stateR := StateR.sAttach1
      }
    }
    is (StateR.sAttach1) {
      when (io.in1.AR.arValid) {
        stateR := StateR.sAttach1Work
      }.elsewhen (io.in0.AR.arValid) {
        stateR := StateR.sAttach0Work
      }
    }
    is (StateR.sAttach1Work) {
      when (io.in1.R.rValid && io.in1.R.rReady && io.in0.AR.arValid) {
        stateR := StateR.sAttach0Work
      }.elsewhen (io.in1.R.rValid && io.in1.R.rReady) {
        stateR := StateR.sAttach0
      }
    }
  }

  val stateW = RegInit(StateW.sAttach0)

  when (stateW === StateW.sAttach0 || stateW === StateW.sAttach0Work) {
    io.out.AW <> io.in0.AW
  }.otherwise {
    io.out.AW <> io.in1.AW
  }
  when (stateW === StateW.sAttach0 || stateW === StateW.sAttach0Work) {
    io.out.W <> io.in0.W
  }.otherwise {
    io.out.W <> io.in1.W
  }
  when (stateW === StateW.sAttach0 || stateW === StateW.sAttach0Work) {
    io.out.B <> io.in0.B
  }.otherwise {
    io.out.B <> io.in1.B
  }

  switch (stateW) {
    is (StateW.sAttach0) {
      when (io.in0.AW.awValid || io.in0.W.wValid) {
        stateW := StateW.sAttach0Work
      }.elsewhen (io.in1.AW.awValid || io.in1.W.wValid) {
        stateW := StateW.sAttach1Work
      }
    }
    is (StateW.sAttach0Work) {
      when (io.in0.B.bValid && io.in0.B.bReady && (io.in1.AW.awValid || io.in1.W.wValid)) {
        stateW := StateW.sAttach1Work
      }.elsewhen (io.in0.B.bValid && io.in0.B.bReady) {
        stateW := StateW.sAttach1
      }
    }
    is (StateW.sAttach1) {
      when (io.in1.AW.awValid || io.in1.W.wValid) {
        stateW := StateW.sAttach1Work
      }.elsewhen (io.in0.AW.awValid || io.in0.W.wValid) {
        stateW := StateW.sAttach0Work
      }
    }
    is (StateW.sAttach1Work) {
      when (io.in1.B.bValid && io.in1.B.bReady && (io.in0.AW.awValid || io.in0.W.wValid)) {
        stateW := StateW.sAttach0Work
      }.elsewhen (io.in1.B.bValid && io.in1.B.bReady) {
        stateW := StateW.sAttach0
      }
    }
  }
}