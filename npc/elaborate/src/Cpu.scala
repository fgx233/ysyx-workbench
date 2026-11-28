package elaborate
import chisel3._

class ysyx_26060187 extends Module {
  val io = IO(new Bundle {
    val interrupt = Input(Bool())

    val master_awready  = Input(Bool())
    val master_awvalid  = Output(Bool())
    val master_awaddr   = Output(UInt(32.W))
    val master_awid     = Output(UInt(4.W))
    val master_awlen    = Output(UInt(8.W))
    val master_awsize   = Output(UInt(3.W))
    val master_awburst  = Output(UInt(2.W))

    val master_wready	  = Input(Bool())
    val master_wvalid   = Output(Bool())
    val master_wdata    = Output(UInt(32.W))
    val master_wstrb    = Output(UInt(4.W))
    val master_wlast    = Output(Bool())

    val master_bready   = Output(Bool())
    val master_bvalid   = Input(Bool())
    val master_bresp    = Input(UInt(2.W))
    val master_bid      = Input(UInt(4.W))

    val master_arready  = Input(Bool())
    val master_arvalid  = Output(Bool())
    val master_araddr   = Output(UInt(32.W))
    val master_arid     = Output(UInt(4.W))
    val master_arlen    = Output(UInt(8.W))
    val master_arsize   = Output(UInt(3.W))
    val master_arburst  = Output(UInt(2.W))

    val master_rready   = Output(Bool())
    val master_rvalid   = Input(Bool())
    val master_rresp    = Input(UInt(2.W))
    val master_rdata    = Input(UInt(32.W))
    val master_rlast    = Input(Bool())
    val master_rid      = Input(UInt(4.W))

    val slave_awready  = Output(Bool())
    val slave_awvalid  = Input(Bool())
    val slave_awaddr   = Input(UInt(32.W))
    val slave_awid     = Input(UInt(4.W))
    val slave_awlen    = Input(UInt(8.W))
    val slave_awsize   = Input(UInt(3.W))
    val slave_awburst  = Input(UInt(2.W))

    val slave_wready	 = Output(Bool())
    val slave_wvalid   = Input(Bool())
    val slave_wdata    = Input(UInt(32.W))
    val slave_wstrb    = Input(UInt(4.W))
    val slave_wlast    = Input(Bool())

    val slave_bready   = Input(Bool())
    val slave_bvalid   = Output(Bool())
    val slave_bresp    = Output(UInt(2.W))
    val slave_bid      = Output(UInt(4.W))

    val slave_arready  = Output(Bool())
    val slave_arvalid  = Input(Bool())
    val slave_araddr   = Input(UInt(32.W))
    val slave_arid     = Input(UInt(4.W))
    val slave_arlen    = Input(UInt(8.W))
    val slave_arsize   = Input(UInt(3.W))
    val slave_arburst  = Input(UInt(2.W))

    val slave_rready   = Input(Bool())
    val slave_rvalid   = Output(Bool())
    val slave_rresp    = Output(UInt(2.W))
    val slave_rdata    = Output(UInt(32.W))
    val slave_rlast    = Output(Bool())
    val slave_rid      = Output(UInt(4.W))
  })

  val cpu = Module(new top)

  cpu.io.interrupt  := io.interrupt

  cpu.io.master.AW.awReady  := io.master_awready
  io.master_awvalid         := cpu.io.master.AW.awValid
  io.master_awaddr          := cpu.io.master.AW.awAddr
  io.master_awid            := cpu.io.master.AW.awId
  io.master_awlen           := cpu.io.master.AW.awLen
  io.master_awsize          := cpu.io.master.AW.awSize
  io.master_awburst         := cpu.io.master.AW.awBurst

  cpu.io.master.W.wReady    := io.master_wready
  io.master_wvalid          := cpu.io.master.W.wValid
  io.master_wdata           := cpu.io.master.W.wData
  io.master_wstrb           := cpu.io.master.W.wStrb
  io.master_wlast           := cpu.io.master.W.wLast

  io.master_bready          := cpu.io.master.B.bReady
  cpu.io.master.B.bValid    := io.master_bvalid
  cpu.io.master.B.bResp     := io.master_bresp
  cpu.io.master.B.bId       := io.master_bid

  cpu.io.master.AR.arReady  := io.master_arready
  io.master_arvalid         := cpu.io.master.AR.arValid
  io.master_araddr          := cpu.io.master.AR.arAddr
  io.master_arid            := cpu.io.master.AR.arId
  io.master_arlen           := cpu.io.master.AR.arLen
  io.master_arsize          := cpu.io.master.AR.arSize
  io.master_arburst         := cpu.io.master.AR.arBurst

  io.master_rready          := cpu.io.master.R.rReady
  cpu.io.master.R.rValid    := io.master_rvalid
  cpu.io.master.R.rResp     := io.master_rresp
  cpu.io.master.R.rData     := io.master_rdata
  cpu.io.master.R.rLast     := io.master_rlast
  cpu.io.master.R.rId       := io.master_rid

  
  
  io.slave_awready          := cpu.io.slave.AW.awReady   
  cpu.io.slave.AW.awValid   := io.slave_awvalid          
  cpu.io.slave.AW.awAddr    := io.slave_awaddr           
  cpu.io.slave.AW.awId      := io.slave_awid             
  cpu.io.slave.AW.awLen     := io.slave_awlen            
  cpu.io.slave.AW.awSize    := io.slave_awsize           
  cpu.io.slave.AW.awBurst   := io.slave_awburst          

  io.slave_wready           := cpu.io.slave.W.wReady     
  cpu.io.slave.W.wValid     := io.slave_wvalid           
  cpu.io.slave.W.wData      := io.slave_wdata            
  cpu.io.slave.W.wStrb      := io.slave_wstrb            
  cpu.io.slave.W.wLast      := io.slave_wlast            

  cpu.io.slave.B.bReady     := io.slave_bready           
  io.slave_bvalid           := cpu.io.slave.B.bValid     
  io.slave_bresp            := cpu.io.slave.B.bResp      
  io.slave_bid              := cpu.io.slave.B.bId        

  io.slave_arready          := cpu.io.slave.AR.arReady   
  cpu.io.slave.AR.arValid   := io.slave_arvalid          
  cpu.io.slave.AR.arAddr    := io.slave_araddr           
  cpu.io.slave.AR.arId      := io.slave_arid             
  cpu.io.slave.AR.arLen     := io.slave_arlen            
  cpu.io.slave.AR.arSize    := io.slave_arsize           
  cpu.io.slave.AR.arBurst   := io.slave_arburst          

  cpu.io.slave.R.rReady     := io.slave_rready           
  io.slave_rvalid           := cpu.io.slave.R.rValid     
  io.slave_rresp            := cpu.io.slave.R.rResp      
  io.slave_rdata            := cpu.io.slave.R.rData      
  io.slave_rlast            := cpu.io.slave.R.rLast      
  io.slave_rid              := cpu.io.slave.R.rId        

}