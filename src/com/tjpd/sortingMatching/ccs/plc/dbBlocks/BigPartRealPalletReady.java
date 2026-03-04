package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;

public class BigPartRealPalletReady {
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 40)
    public String palletPositionNo;
    @S7Variable(byteOffset=44, type= S7Type.STRING,size = 40)
    public String ccsPalletNo;
    @S7Variable(byteOffset=86, type= S7Type.WORD)
    public int palletStatus;
}
