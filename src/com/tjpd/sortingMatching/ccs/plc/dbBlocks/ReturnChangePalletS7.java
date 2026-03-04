package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;
import lombok.Data;

@Data
public class ReturnChangePalletS7 {
    /**
     * 状态	status	Int
     * 托盘位置编号	palletPositionNo	String[20]
     * 中控托盘编号	ccsPalletNo	String[40]
     * 异常码	errorCode	Int
     */
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 20)
    public String palletPositionNo;
    @S7Variable(byteOffset=24, type= S7Type.STRING,size = 40)
    public String ccsPalletNo;
    @S7Variable(byteOffset=66, type= S7Type.WORD)
    public int errorCode;
//    @S7Variable(byteOffset=68, type= S7Type.BYTE,arraySize = 191)
//    public Byte[] other = new Byte[191];
}
