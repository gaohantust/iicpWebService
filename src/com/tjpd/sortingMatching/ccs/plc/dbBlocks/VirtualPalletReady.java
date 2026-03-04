package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;

/**
 * 链板线虚拟托盘就绪时，
 * 总线PLC向分拣小中控PLC子模块发送虚拟托盘就绪信号
 */
public class VirtualPalletReady {
    //状态 0：默认，1：接收方需处理。
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    //托盘位置编号
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 40)
    public String palletPositionNo;

}
