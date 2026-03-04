package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;

public class SmallPartRealPalletReady {
    //状态	status	Int	1210.0
    //托盘位置编号	palletPositionNo	String[40]	1212.0
    //中控托盘编号	ccsPalletNo	String[40]	1252.0
    //料框标识 	palletStatus	int	1292.0
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 40)
    public String palletPositionNo;
    @S7Variable(byteOffset=44, type= S7Type.STRING,size = 40)
    public String ccsPalletNo;
    @S7Variable(byteOffset=86, type= S7Type.WORD)
    public int palletStatus;

}
