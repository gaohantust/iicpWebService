package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;
import lombok.Data;

@Data
public class PalletReady {
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 40)
    public String palletPositionNo;
    @S7Variable(byteOffset=44, type= S7Type.STRING,size = 40)
    public String ccsPalletNo;
    @S7Variable(byteOffset=86, type= S7Type.WORD)
    public int palletStatus;
    //是否倒垛	isStacking	int
    @S7Variable(byteOffset=88, type= S7Type.WORD)
    public int isStacking;
}
