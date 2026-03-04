package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;

/**
 *接收工件实时位置
 **/
public class PartDistance {
    //状态
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;

    //工件key值
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 40)
    public String part_key;

    //工件实时距离
    @S7Variable(byteOffset=44, type= S7Type.DINT)
    public long part_distance;

}
