package com.tjpd.sortingMatching.ccs.plc.virtualSteelSortComplete;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.ReturnVirtualSteelSortComplete;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.VirtualSteelSortComplete;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.plc.virtualPalletReady.VirtualPalletReadyController;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class VirtualSteelSortCompleteService {

    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(VirtualPalletReadyController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private ReadWrite readWrite;
    @Autowired
    private PLCConfigMainService plcConfigMainService;
    /**
     *1.8.向PLC发送虚拟钢板码盘完成
     * @param station_no 工位编号（二级工位）
     * @param sort_batch_no 分拣批次号
     */
    public  void  virtualSteelSortComplete(String station_no, String sort_batch_no) {
        Station station2 = plcConfigMainService.getStationByNo(station_no);
        ////（1）组装map数据，状态为1、工位编号（二级工位）、分拣批次号，调用“写入PLC数据方法”向PLC写入数据。
        VirtualSteelSortComplete virtualSteelSortComplete = new VirtualSteelSortComplete();
        virtualSteelSortComplete.status = 1;
        virtualSteelSortComplete.stationNo =station_no;
        virtualSteelSortComplete.sortBatchNo = sort_batch_no;

        String toJSONString = JSON.toJSONString(virtualSteelSortComplete, SerializerFeature.WriteMapNullValue);
        Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
        readWrite.writeS7PLC("virtualSteelSortComplete",map,station2.getStationNoL1());
    }

    /**
     *  @param station_no 工位编号（二级工位）
     * @param sort_batch_no 分拣批次号
     * @param error_code 异常码
     * @param interface_en_name
     */
    public  void  returnVirtualSteelSortComplete(String station_no, String sort_batch_no, int error_code, String interface_en_name) {

        //（1）根据入参作为关键字生成日志“从PLC【接收虚拟钢板码盘完成情况】成功”。
        //（2）组装map数据，状态为0、工位编号置空，分拣批次号置空。异常码置0，调用“写入PLC数据方法”向PLC写入数据。
        Station station2 = plcConfigMainService.getStationByNo(station_no);
        String logStationNo = "XTJK";
        if (station2!=null){
            logStationNo = station2.getStationNoL1();
        }

        ReturnVirtualSteelSortComplete returnVirtualSteelSortComplete = new ReturnVirtualSteelSortComplete();
        returnVirtualSteelSortComplete.status = 0;
        returnVirtualSteelSortComplete.stationNo =null;
        returnVirtualSteelSortComplete.sortBatchNo = null;
        returnVirtualSteelSortComplete.errorCode = 0;

        String toJSONString = JSON.toJSONString(returnVirtualSteelSortComplete, SerializerFeature.WriteMapNullValue);
        Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
        readWrite.writeS7PLC(interface_en_name,map,logStationNo);

        String logMsg = "从PLC【接收虚拟钢板码盘完成情况】成功";
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("station_no",station_no);
        linkedHashMap.put("sort_batch_no",sort_batch_no);
        linkedHashMap.put("error_code",error_code);

        LinkedHashMap<String, Object> key = new LinkedHashMap<>();
        key.put("station_no2",station_no);
        key.put("VIRTUAL_STEEL_NO",sort_batch_no);

        log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(linkedHashMap), key));

    }

}
