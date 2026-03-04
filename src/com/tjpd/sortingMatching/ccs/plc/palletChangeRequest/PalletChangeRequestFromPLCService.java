package com.tjpd.sortingMatching.ccs.plc.palletChangeRequest;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.serotonin.modbus4j.exception.ErrorResponseException;
import com.serotonin.modbus4j.exception.ModbusInitException;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.palletChangeRequest.controller.PalletChangeRequestController;
import com.tjpd.sortingMatching.ccs.plc.bean.ReturnPalletChangeRequest;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.ReturnPalletChangeRequestS7;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.plc.startSortTaskFromPLC.StartSortTaskFromPLCService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * @创建人 hexj
 * @创建时间 2025/9/16
 * @描述
 */
@Service
public class PalletChangeRequestFromPLCService {
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletChangeRequestController palletToBeChangedController;
    @Autowired
    private ReadWrite readWrite;
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(StartSortTaskFromPLCService.class);
    private final LogService logService = new LogService();

    public boolean validate(String palletPositionNo,String stationNo2, String log_station,int plcType) throws ErrorResponseException, ModbusTransportException, ModbusInitException {
        return true;
    }
    public boolean process(String palletPositionNo,String stationNo2, String log_station,int plcType)throws Exception {
        Station station = receiveTaskService.getStationByNo(stationNo2);
        String stationShortName = "";
        if (station != null) stationShortName = station.getStationShortName();
        //组织数据，调用核心钢板就绪
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_name("接收更换托盘请求");
        sanyRequestBody.setRequest_time(DateUtils.getDate());
        sanyRequestBody.setRequest_code(UUID.randomUUID().toString());
        JSONObject request_data = new JSONObject();
        request_data.put("pallet_position_no",palletPositionNo);
        request_data.put("station_no2",stationNo2);
        request_data.put("requester","PLC");
        sanyRequestBody.setRequest_data(request_data);
        log.debug(logService.formatMap("从PLC接收强制结束工位分拣信号-组织数据调用强制结束工位分拣--托盘位置编号："+palletPositionNo, log_station, JSON.toJSONString(sanyRequestBody), null));
        IicpResponseBody validate = palletToBeChangedController.palletToBeChanged(sanyRequestBody);
        LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
        logMap.put("STATUS","1_正常");
        logMap.put("STATION_NO2",stationNo2+stationShortName);
        logMap.put("PALLET_POSITION_NO",palletPositionNo);
        log.debug(logService.formatMap("【转换】从PLC接收【接收更换托盘请求】发送成功", log_station, JSON.toJSONString(sanyRequestBody), logMap));
        String response_result = validate.getResponse_result();
        if (!"0".equals(response_result)){
            // 则根据返回信息调用“写入PLC数据方法”，
            // 通过“反馈钢板到达分拣工位情况”接口向PLC写入数据，执行下一步。
            if (plcType==3){
                ReturnPalletChangeRequest returnPalletToBeChanged = new ReturnPalletChangeRequest();
                returnPalletToBeChanged.setPalletPositionNo(palletPositionNo);
                returnPalletToBeChanged.setStationNo2(stationNo2);
                returnPalletToBeChanged.setStatus(2);
                returnPalletToBeChanged.setErrorCode(Integer.valueOf(response_result));
                Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnPalletToBeChanged), new TypeReference<Map<String, Object>>(){});
                log.debug(logService.formatMap("从PLC接收强制结束工位分拣信号-向PLC写入【反馈PLC更换托盘请求】开始--托盘位置编号："+palletPositionNo, log_station, JSON.toJSONString(sanyRequestBody), null));
                readWrite.writeModbusAdsPLC("returnPalletChangeRequest",map,log_station);
                log.debug(logService.formatMap("从PLC接收强制结束工位分拣信号-向PLC写入【反馈PLC更换托盘请求】结束--托盘位置编号："+palletPositionNo, log_station, JSON.toJSONString(sanyRequestBody), null));
            }
            if (plcType == 1){
                ReturnPalletChangeRequestS7 returnPalletChangeRequestS7 = new ReturnPalletChangeRequestS7();
                returnPalletChangeRequestS7.setPalletPositionNo(palletPositionNo);
                returnPalletChangeRequestS7.setStationNo2(stationNo2);
                returnPalletChangeRequestS7.setStatus(2);
                returnPalletChangeRequestS7.setErrorCode(Integer.valueOf(response_result));
                String toJSONString = JSON.toJSONString(returnPalletChangeRequestS7, SerializerFeature.WriteMapNullValue);
                Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
                log.debug(logService.formatMap("从PLC接收强制结束工位分拣信号-向PLC写入【反馈PLC更换托盘请求】开始--托盘位置编号："+palletPositionNo, log_station, JSON.toJSONString(sanyRequestBody), null));
                readWrite.writeS7PLC("returnPalletChangeRequest",map,log_station);
                log.debug(logService.formatMap("从PLC接收强制结束工位分拣信号-向PLC写入【反馈PLC更换托盘请求】结束--托盘位置编号："+palletPositionNo, log_station, JSON.toJSONString(sanyRequestBody), null));
            }

        }else {
            // 则根据返回信息调用“写入PLC数据方法”，
            // 通过“反馈钢板到达分拣工位情况”接口向PLC写入数据，执行下一步。
            if (plcType==3){
                ReturnPalletChangeRequest returnPalletToBeChanged = new ReturnPalletChangeRequest();
                returnPalletToBeChanged.setPalletPositionNo(palletPositionNo);
                returnPalletToBeChanged.setStationNo2(stationNo2);
                returnPalletToBeChanged.setStatus(1);
                returnPalletToBeChanged.setErrorCode(Integer.valueOf(response_result));
                Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnPalletToBeChanged), new TypeReference<Map<String, Object>>(){});
                log.debug(logService.formatMap("从PLC接收强制结束工位分拣信号-向PLC写入【反馈PLC更换托盘请求】开始--托盘位置编号："+palletPositionNo, log_station, JSON.toJSONString(sanyRequestBody), null));
                readWrite.writeModbusAdsPLC("returnPalletChangeRequest",map,log_station);
                log.debug(logService.formatMap("从PLC接收强制结束工位分拣信号-向PLC写入【反馈PLC更换托盘请求】结束--托盘位置编号："+palletPositionNo, log_station, JSON.toJSONString(sanyRequestBody), null));
            }

            if (plcType == 1){
                ReturnPalletChangeRequestS7 returnPalletToBeChangedS7 = new ReturnPalletChangeRequestS7();
                returnPalletToBeChangedS7.setPalletPositionNo(palletPositionNo);
                returnPalletToBeChangedS7.setStationNo2(stationNo2);
                returnPalletToBeChangedS7.setStatus(1);
                returnPalletToBeChangedS7.setErrorCode(Integer.valueOf(response_result));
                String toJSONString = JSON.toJSONString(returnPalletToBeChangedS7, SerializerFeature.WriteMapNullValue);
                Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
                log.debug(logService.formatMap("从PLC接收强制结束工位分拣信号-向PLC写入【反馈PLC更换托盘请求】开始--托盘位置编号："+palletPositionNo, log_station, JSON.toJSONString(sanyRequestBody), null));
                readWrite.writeS7PLC("returnPalletChangeRequest",map,log_station);
                log.debug(logService.formatMap("从PLC接收强制结束工位分拣信号-向PLC写入【反馈PLC更换托盘请求】结束--托盘位置编号："+palletPositionNo, log_station, JSON.toJSONString(sanyRequestBody), null));
            }

        }
        return true;
    }
}
