package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;
import lombok.Data;

/**
 * @创建人 hexj
 * @创建时间 2025/9/16
 * @描述
 */
@Data
public class ReturnPalletChangeRequestS7 {
    /**
     * 状态	status	Int
     * 托盘位置编号	palletPositionNo	String[20]
     * 二级分拣工位编号	stationNo2	String[20]
     * 异常码	errorCode	Int
     */
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 20)
    public String palletPositionNo;
    @S7Variable(byteOffset=24, type= S7Type.STRING,size = 20)
    public String stationNo2;
    @S7Variable(byteOffset=46, type= S7Type.WORD)
    public int errorCode;
}
