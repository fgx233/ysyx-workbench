package elaborate
import chisel3._
import chisel3.util._

object DEBUG {
  val debug: Boolean = true
  val simulator: Boolean = true
}

object RESP {
  val OKAY    = "b00".U(2.W)
  val EXOKAY  = "b01".U(2.W)
  val SLVERR  = "b10".U(2.W)
  val DECERR  = "b11".U(2.W)
}

object BURST {
  val FIXED   = 0.U(2.W)
  val INCR    = 1.U(2.W)
  val WRAP    = 2.U(2.W)
  val RESV    = 3.U(2.W)
}

case class Mmio(base: BigInt, size: BigInt) {
  require(base >= 0 && size > 0)

  val end: BigInt = base + size
  
  def contains(addr: UInt): Bool =
    (addr >= base.U) && (addr < end.U)
}

object MmioMap {
  val Uart = Mmio(BigInt("10000000", 16), BigInt("1000", 16))
  val Clint = Mmio(BigInt("200BFF8", 16), BigInt("8", 16))
  val Mrom = Mmio(BigInt("20000000", 16), BigInt("1000", 16))
  val Sram = Mmio(BigInt("f000000", 16), BigInt("2000", 16))
  val Flash = Mmio(BigInt("30000000", 16), BigInt("fffffff", 16))

  val deviceInSoc = Seq(Uart, Mrom, Sram, Flash)
  def inSoc(addr: UInt): Bool =
    deviceInSoc.map(_.contains(addr)).reduce(_ || _)
}

class axi4 extends Bundle {
  val AR         = new Bundle {
    val arAddr   = Output(UInt(32.W))
    val arValid  = Output(Bool())
    val arReady  = Input(Bool())

    val arId     = Output(UInt(4.W))
    val arLen    = Output(UInt(8.W))
    val arSize   = Output(UInt(3.W))
    val arBurst  = Output(UInt(2.W))
  }
  val R          = new Bundle {
    val rData    = Input(UInt(32.W))
    val rResp    = Input(UInt(2.W))
    val rValid   = Input(Bool())
    val rReady   = Output(Bool())

    val rLast    = Input(Bool())
    val rId      = Input(UInt(4.W))
  }
  val AW         = new Bundle {
    val awAddr   = Output(UInt(32.W))
    val awValid  = Output(Bool())
    val awReady  = Input(Bool())

    val awId     = Output(UInt(4.W))
    val awLen    = Output(UInt(8.W))
    val awSize   = Output(UInt(3.W))
    val awBurst  = Output(UInt(2.W))
  }
  val W          = new Bundle {
    val wData    = Output(UInt(32.W))
    val wStrb    = Output(UInt(4.W))
    val wValid   = Output(Bool())
    val wReady   = Input(Bool())

    val wLast    = Output(Bool())
  }
  val B          = new Bundle {
    val bResp    = Input(UInt(2.W))
    val bValid   = Input(Bool())
    val bReady   = Output(Bool())

    val bId      = Input(UInt(4.W))
  }
}

class axi4Lite extends Bundle {
  val AR         = new Bundle {
    val arAddr   = Output(UInt(32.W))
    val arValid  = Output(Bool())
    val arReady  = Input(Bool())
  }
  val R          = new Bundle {
    val rData    = Input(UInt(32.W))
    val rResp    = Input(UInt(2.W))
    val rValid   = Input(Bool())
    val rReady   = Output(Bool())
  }
  val AW         = new Bundle {
    val awAddr   = Output(UInt(32.W))
    val awValid  = Output(Bool())
    val awReady  = Input(Bool())
  }
  val W          = new Bundle {
    val wData    = Output(UInt(32.W))
    val wStrb    = Output(UInt(4.W))
    val wValid   = Output(Bool())
    val wReady   = Input(Bool())
  }
  val B          = new Bundle {
    val bResp    = Input(UInt(2.W))
    val bValid   = Input(Bool())
    val bReady   = Output(Bool())
  }
}

class simpleBus extends Bundle {
  val reqValid   = Output(Bool())
  val reqReady   = Input(Bool())
  val addr       = Output(UInt(32.W))
  val wEn        = Output(Bool())
  val wData      = Output(UInt(32.W))
  val wMask      = Output(UInt(4.W))
  val respValid  = Input(Bool())
  val respReady  = Output(Bool())
  val rData      = Input(UInt(32.W))
}

class IfuToIduPort extends Bundle {
  val inst          = Output(UInt(32.W))
}

class IduToMonitorPort extends Bundle {
  val pc            = Output(UInt(32.W))
  val isEbreak      = Output(Bool())
  val isInvalid     = Output(Bool())
}

class IduToExuPort extends ExuToLsuPort {
  val exuAction     = Output(ExuAction())
  val aluOption     = Output(AluOption())
  val aluOprand1    = Output(UInt(32.W))
  val aluOprand2    = Output(UInt(32.W))
  val pcOprand1     = Output(UInt(32.W))
  val pcOprand2     = Output(UInt(32.W))
}

class ExuToLsuPort extends LsuToWbuPort {
  val memAddr       = Output(UInt(32.W))
  val memRdEn       = Output(Bool())
  val memWrEn       = Output(Bool())
  val memWrData     = Output(UInt(32.W))
  val memLen        = Output(UInt(2.W))
  val memSign       = Output(Bool())  
}

class LsuToWbuPort extends Bundle {
  val regsWaddr     = Output(UInt(4.W))
  val regsWdata     = Output(UInt(32.W))
  val regsWen       = Output(Bool())

  val pcWdata       = Output(UInt(32.W))
  val pcWen         = Output(Bool())

  val csrWaddr      = Output(UInt(12.W))
  val csrWdata      = Output(UInt(32.W))
  val csrWen        = Output(Bool())

  val isEcall       = Output(Bool())
  val isMret        = Output(Bool())
}


class WbuToIfuPort extends Bundle {
}

class WbuToPcPort extends Bundle {
  val wData         = Output(UInt(32.W))
  val wEn           = Output(Bool())
}

class WbuToRegsPort extends Bundle {
  val wData         = Output(UInt(32.W))
  val wAddr         = Output(UInt(4.W))
  val wEn           = Output(Bool())
}

class WbuToCsrsPort extends Bundle {
  val wData         = Output(UInt(32.W))
  val wAddr         = Output(UInt(12.W))
  val wEn           = Output(Bool())
  val isEcall       = Output(Bool())
  val isMret        = Output(Bool())  
}

class RegsToIduPort extends Bundle {
  val rAddr1        = Input(UInt(4.W))
  val rAddr2        = Input(UInt(4.W))
  val src1          = Output(UInt(32.W))
  val src2          = Output(UInt(32.W))
}

class CsrsToIduPort extends Bundle {
  val mtvec         = Output(UInt(32.W))
  val mepc          = Output(UInt(32.W))
  val rAddr         = Input(UInt(12.W))
  val rData         = Output(UInt(32.W))
}

object LsuByteLen {
  val one = 0.U(2.W)
  val two = 1.U(2.W)
  val four= 2.U(2.W)
}

object LsuSign {
  val unsigned = false.B
  val signed   = true.B
}