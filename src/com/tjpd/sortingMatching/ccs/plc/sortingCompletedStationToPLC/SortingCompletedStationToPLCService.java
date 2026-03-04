package com.tjpd.sortingMatching.ccs.plc.sortingCompletedStationToPLC;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.serotonin.modbus4j.exception.ErrorResponseException;
import com.serotonin.modbus4j.exception.ModbusInitException;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.plc.bean.CompleteSorting;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.CompleteSortingS7;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.damain.PLCConfigMain;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.plc.task.ModbusTCPJob;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 送分拣工位钢板分拣完成信号（森峰）
 */
@Service
public class SortingCompletedStationToPLCService extends BaseService<BusinessEntity> {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ModbusTCPJob.class);
    private final LogService logService = new LogService();


    @Autowired
    private ReadWrite readWrite;
    @Autowired
    private CasingService casingService;
    @Autowired
    private PLCConfigMainService plcConfigMainService;
    @Override
    public BaseDao<BusinessEntity> getDao() {
        return null;
    }

    /**
     * 业务处理
     * @param data 请求数据
     */
    public void process(IicpRequestBody data) throws ErrorResponseException, ModbusTransportException, ModbusInitException {
        List<PLCConfigMain> plcConfigMainServiceAll = plcConfigMainService.findAll();
        int plcType = -1;
        for (PLCConfigMain plcConfigMain : plcConfigMainServiceAll) {
            int status = plcConfigMain.getStatus();
            if (status == 1){
                plcType = plcConfigMain.getPlc_type();
            }
        }
        //(1)从入参中获取任务编号、套料图型号、分拣工位号（停靠位）。
        JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(data.getRequest_data(), SerializerFeature.WriteMapNullValue));
        //(2)组织报文调用工具类“写入PLC数据方法”，通过“发送分拣工位钢板分拣完成信号”接口向PLC写入数据。
        String taskNo = jsonObject.getString("task_no");
        String casingModel = jsonObject.getString("casing_model");
        String station2 = jsonObject.getString("station_no");
        Integer end_form = jsonObject.getInteger("end_form");
        if (plcType == 1){
            CompleteSortingS7 completeSorting = new CompleteSortingS7();
            completeSorting.setStatus(end_form==2?2:1);
            completeSorting.setCasingModel(casingModel);
            completeSorting.setTaskNo(taskNo);
            completeSorting.setStationNo2(station2);
            Map<String, Object> map = JSON.parseObject(JSON.toJSONString(completeSorting), new TypeReference<Map<String, Object>>(){});
            Station stationByNo = casingService.getStationByNo(station2);
            readWrite.writeS7PLC("completeSorting",map,stationByNo.getStationNoL1());
            LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
            logMap.put("STATUS",end_form==2?"2_强制结束":"1_分拣完成"); //1_分拣完成 2_强制结束
            logMap.put("STATION_NO2",station2+stationByNo.getStationShortName());
            logMap.put("TASK_NO",taskNo);
            logMap.put("CASING_MODEL",casingModel);
            log.debug(logService.formatMap("【转换】向总线PLC发送【发送分拣工位钢板分拣完成信号】发送成功", stationByNo.getStationNoL1(),
                    JSON.toJSONString(completeSorting), logMap));
        }


        if (plcType == 3||plcType==4){

            CompleteSorting completeSorting = new CompleteSorting();
            completeSorting.setStatus(end_form==2?2:1);
            completeSorting.setCasingModel(casingModel);
            completeSorting.setTaskNo(taskNo);
            completeSorting.setStationNo2(station2);
            Map<String, Object> map = JSON.parseObject(JSON.toJSONString(completeSorting), new TypeReference<Map<String, Object>>(){});
            Station stationByNo = casingService.getStationByNo(station2);
            readWrite.writeModbusAdsPLC("completeSorting",map,stationByNo.getStationNoL1());
            LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
            logMap.put("STATUS",end_form==2?"2_强制结束":"1_分拣完成"); //1_分拣完成 2_强制结束
            logMap.put("STATION_NO2",station2+stationByNo.getStationShortName());
            logMap.put("TASK_NO",taskNo);
            logMap.put("CASING_MODEL",casingModel);

            log.debug(logService.formatMap("【转换】向总线PLC发送【发送分拣工位钢板分拣完成信号】发送成功", stationByNo.getStationNoL1(),
                    JSON.toJSONString(completeSorting), logMap));
        }

    }
}
