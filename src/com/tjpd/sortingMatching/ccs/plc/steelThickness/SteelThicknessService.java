package com.tjpd.sortingMatching.ccs.plc.steelThickness;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.SteelThickness;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SteelThicknessService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(SteelThicknessService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private PLCConfigMainService plcConfigMainService;
    @Autowired
    private ReceiveTaskService receiveTaskService;

    @Autowired
    private ReadWrite readWrite;

    /**
     * station_no 工位编号（二级工位）、thickness 钢板厚度、steel_material 钢板材质
     * @param station_no 工位编号（二级工位）
     * @param thickness 钢板厚度
     * @param steel_material 钢板材质
     * @return
     */
    public boolean sendSteelThickness(String station_no, double thickness, String steel_material) {
        //（1）组装map数据，状态为1、工位编号（二级工位）、厚度、钢板材质（可空），
        // 调用“写入PLC数据方法”向PLC写入数据。
        Station station2 = plcConfigMainService.getStationByNo(station_no);
        SteelThickness steelThicknessStruct = new SteelThickness();
        steelThicknessStruct.stationNo = station_no;
        steelThicknessStruct.status = 1;
        steelThicknessStruct.steelMaterial = steel_material;
        steelThicknessStruct.thickness = thickness;
        String toJSONString = JSON.toJSONString(steelThicknessStruct, SerializerFeature.WriteMapNullValue);
        Map<String, Object> map = JSON.parseObject(toJSONString, new TypeReference<Map<String, Object>>(){});
        Station stationByNo = plcConfigMainService.getStationByNo(station_no);
        boolean steelThickness = readWrite.writeS7PLC("steelThickness", map,station2.getStationNoL1());
        LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
        List<Tasks> byStationNoAndStatuss = receiveTaskService.findAll("from Tasks where station_no='"+station_no+"' and (task_status =-1 or task_status =1)");//可能会有多条数据但是只取其中一条，只有子任务编号不一致
        logMap.put("STATION_NO2",station2.getStationNo() + ", " + station2.getStationShortName());
        if (byStationNoAndStatuss.size()>0){
            logMap.put("TASK_NO",byStationNoAndStatuss.get(0).getTask_no());
            logMap.put("CASING_MODEL",byStationNoAndStatuss.get(0).getCasing_model());
        }

        logMap.put("DETAIL","厚度["+thickness+"]mm 材质["+steel_material+"]");
        String logStationNo = stationByNo.getStationNoL1();
        String logMsg = "";
        if (steelThickness){
            //（2）写入成功时，生成日志“内部中控系统向PLC发送【钢板厚度】成功”，返回true。
            logMsg = "内部中控系统向PLC发送【钢板厚度】成功";
            log.info(logService.formatMap(logMsg, logStationNo, toJSONString, logMap));
        }else {
            //（3）写入失败时，生成日志“内部中控系统向PLC发送【钢板厚度】失败”，返回false。
            logMap.put("ERROR",null);
            logMsg = "内部中控系统向PLC发送【钢板厚度】失败";
            log.error(logService.formatMap(logMsg, logStationNo, toJSONString, logMap));
        }
        return steelThickness;
    }
}
