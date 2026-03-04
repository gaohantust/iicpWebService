package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;

public class StopOrRecover {
    //状态	status	Int
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    //停线或恢复	stop_or_recover
    @S7Variable(byteOffset=2, type= S7Type.WORD)
    public int stopOrRecover;
    //范围	scope
    @S7Variable(byteOffset=4, type= S7Type.WORD)
    public Integer scope;    //停线或恢复	stop_or_recover
}
