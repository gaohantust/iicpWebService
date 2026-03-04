package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;
import lombok.Data;

@Data
public class ReturnStartSortTaskS7 {
    /**
     * 状态	status	Int
     * 任务编号	taskNo	String[40]
     * 套料图型号	casingModel	String[40]
     * 二级分拣工位编号	stationNo2	String[20]
     * 异常码	errorCode	Int
     * 0：默认；1:任务编号或任务号已存在，不能重复下发；2：二级分拣工位编号不正确；3：套料图型号不存在；4：套料图解析中；5：套料图解析失败；7：任务编号为空；8：套聊图型号为空；9：二级分拣工位编号为空：10：生产任务不存在；44工件磁吸配置失败；45存在未配置局部识别特征点的工件；59已存在正在进行的任务(打码中或分拣中)
     */
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 40)
    public String taskNo;
    @S7Variable(byteOffset=44, type= S7Type.STRING,size = 40)
    public String casingModel;
    @S7Variable(byteOffset=86, type= S7Type.STRING,size = 20)
    public String stationNo2;
    @S7Variable(byteOffset=108, type= S7Type.WORD)
    public int errorCode;
//    @S7Variable(byteOffset=110, type= S7Type.BYTE,arraySize = 199)
//    public Byte[] other = new Byte[199];


}
