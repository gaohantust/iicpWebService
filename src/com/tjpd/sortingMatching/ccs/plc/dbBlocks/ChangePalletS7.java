package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;
import lombok.Data;

@Data
public class ChangePalletS7 {
    /**
     * 状态	status	Int
     * 托盘位置编号	palletPositionNo	String[20]
     * 中控托盘编号	ccsPalletNo	String[40]
     * 物料型号列表长度 partModelLength
     * 物料型号列表   partModels  Array[0..9] of String[38]
     * 物料型号数量列表  partModelQtys  Array[0..9] of int
     */
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 20)
    public String palletPositionNo;
    @S7Variable(byteOffset=24, type= S7Type.STRING,size = 40)
    public String ccsPalletNo;

    @S7Variable(byteOffset=66, type= S7Type.WORD)
    public int partModelLength;
//    @S7Variable(byteOffset=68, type= S7Type.STRING,arraySize = 10,size=38)
    public String[] partModels = new String[10];
//    @S7Variable(byteOffset=468, type= S7Type.WORD,arraySize = 10)
    public int[] partModelQtys = new int[10];
}
