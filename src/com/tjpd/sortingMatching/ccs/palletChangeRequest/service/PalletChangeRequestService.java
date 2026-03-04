package com.tjpd.sortingMatching.ccs.palletChangeRequest.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.controller.StationController;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.palletReady.service.PalletReadyService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @创建人 hexj
 * @创建时间 2025/9/16
 * @描述
 */
@Service
@Transactional
public class PalletChangeRequestService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(PalletReadyService.class);
    private final LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StationService stationsService;//工位表
    @Autowired
    private StationController stationController;
    @Autowired
    private ChangePalletService changePalletService;

    public IicpResponseBody validate(JSONObject jsonObject, Map<String, Object> keyFieldsMap) throws Exception {
        String logStationNo = "XTJK";
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String requestDataStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        String request_code = jsonObject.getString("request_code");

        String msg = "";
        keyFieldsMap.put("REQUEST_ID", request_code);
        IicpResponseBody returnResponseBody = new IicpResponseBody();
        returnResponseBody.setRequest_code(request_code);
        returnResponseBody.setResponse_time(sdf.format(new Date()));
        returnResponseBody.setStationNo1(logStationNo);
        returnResponseBody.setResponse_result(0);

        //当输入参数是{}的时候，需要报空指针异常----add----20230830----start
        String request_date = jsonObject.getString("request_date");
        String request_name = jsonObject.getString("request_name");
        if (StringUtils.isEmpty(request_code) && StringUtils.isEmpty(request_date) && StringUtils.isEmpty(request_name)) {
            throw new NullPointerException();
        }
        //当输入参数是{}的时候，需要报空指针异常----add----20230830----end

        JSONObject requestData = jsonObject.getJSONObject("request_data");
        if (requestData == null || requestData.isEmpty()) {
            msg = "从中控系统接收【更换托盘请求信号】请求数据不能为空";
            returnResponseBody.setResponse_result(10);
            returnResponseBody.setResponse_data(msg);
            String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
            log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
            return returnResponseBody;
        }
        String palletPositionNo = requestData.getString("pallet_position_no");
        String stationNo2 = requestData.getString("station_no2");
        String requester = requestData.getString("requester");
        keyFieldsMap.put("STATION_NO2", stationNo2);
        keyFieldsMap.put("PALLET_POSITION_NO", palletPositionNo);
        if (StringUtils.isEmpty(stationNo2)) {
            if("PLC".equals(requester)){
                msg = "从PLC系统接收【更换托盘请求信号】二级工位编号（station_no2）不能为空";
            }else{
                msg = "从中控系统接收【更换托盘请求信号】二级工位编号（station_no2）不能为空";
            }
            returnResponseBody.setResponse_result(1);
            returnResponseBody.setResponse_data(msg);
            String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
            log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
            return returnResponseBody;
        }
        Station stationByNo = stationsService.getStationByNo(stationNo2);
        if(stationByNo==null){
            if("PLC".equals(requester)){
                msg = "从PLC系统接收【更换托盘请求信号】二级工位编号（station_no2）不存在";
            }else{
                msg = "从中控系统接收【更换托盘请求信号】二级工位编号（station_no2）不存在";
            }
            returnResponseBody.setResponse_result(2);
            returnResponseBody.setResponse_data(msg);
            String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
            log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
            return returnResponseBody;
        }else{
            logStationNo=stationByNo.getStationNoL1();
            returnResponseBody.setStationNo1(logStationNo);
            keyFieldsMap.put("station_no2",stationNo2 + "，" + stationByNo.getStationShortName());
            if(2 != stationByNo.getStationLevel()){
                if("PLC".equals(requester)){
                    msg = "从PLC系统接收【更换托盘请求信号】二级工位编号（station_no2）工位类型不是停靠位";
                }else{
                    msg = "从中控系统接收【更换托盘请求信号】二级工位编号（station_no2）工位类型不是停靠位";
                }
                returnResponseBody.setResponse_result(3);
                returnResponseBody.setResponse_data(msg);
                String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                return returnResponseBody;
            }
            if(0 == stationByNo.getStatus()){
                if("PLC".equals(requester)){
                    msg = "从PLC系统接收【更换托盘请求信号】二级工位编号（station_no2）已禁用";
                }else{
                    msg = "从中控系统接收【更换托盘请求信号】二级工位编号（station_no2）已禁用";
                }
                returnResponseBody.setResponse_result(4);
                returnResponseBody.setResponse_data(msg);
                String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                return returnResponseBody;
            }
        }
        if (StringUtils.isEmpty(palletPositionNo)) {
            if("PLC".equals(requester)){
                msg = "从PLC系统接收【更换托盘请求信号】托盘位置编号（pallet_position_no）不能为空";
            }else{
                msg = "从中控系统接收【更换托盘请求信号】托盘位置编号（pallet_position_no）不能为空";
            }
            returnResponseBody.setResponse_result(5);
            returnResponseBody.setResponse_data(msg);
            String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
            log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
            return returnResponseBody;
        }else{
            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no",palletPositionNo);
            if(palletPosition==null){
                if("PLC".equals(requester)){
                    msg = "从PLC系统接收【更换托盘请求信号】托盘位置编号（pallet_position_no）不存在";
                }else{
                    msg = "从中控系统接收【更换托盘请求信号】托盘位置编号（pallet_position_no）不存在";
                }
                returnResponseBody.setResponse_result(6);
                returnResponseBody.setResponse_data(msg);
                String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                return returnResponseBody;
            }
            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id",palletPosition.getId());
            if(palletBasic==null){
                if("PLC".equals(requester)){
                    msg = "从PLC系统接收【更换托盘请求信号】托盘位置编号（pallet_position_no）不存在托盘";
                }else{
                    msg = "从中控系统接收【更换托盘请求信号】托盘位置编号（pallet_position_no）不存在托盘";
                }
                returnResponseBody.setResponse_result(7);
                returnResponseBody.setResponse_data(msg);
                String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                return returnResponseBody;
            }else{
                if(palletBasic.getStatus() != 1){
                    if("PLC".equals(requester)){
                        msg = "从PLC系统接收【更换托盘请求信号】托盘不是已就绪状态";
                    }else{
                        msg = "从中控系统接收【更换托盘请求信号】托盘不是已就绪状态";
                    }
                    returnResponseBody.setResponse_result(20+palletBasic.getStatus());
                    returnResponseBody.setResponse_data(msg);
                    String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                    return returnResponseBody;
                }
            }
        }

        return returnResponseBody;
    }

    /**
     * 接收更换托盘请求处理
     * @param jsonObject
     * @param stationNo
     * @param keyFieldsMap
     * @return
     */
    public IicpResponseBody process(JSONObject jsonObject, String stationNo, Map<String, Object> keyFieldsMap) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String request_code = jsonObject.getString("request_code");
        Date returnDate = new Date();
        String returnDateStr = sdf.format(returnDate);
        String requestJSONString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        IicpResponseBody returnResponseBody = new IicpResponseBody();
        returnResponseBody.setRequest_code(request_code);
        returnResponseBody.setResponse_time(returnDateStr);
        returnResponseBody.setStationNo1(stationNo);
        returnResponseBody.setResponse_result(0);

        JSONObject requestData = jsonObject.getJSONObject("request_data");
        String palletPositionNo = requestData.getString("pallet_position_no");
        String stationNo2 = requestData.getString("station_no2");
        String requester = requestData.getString("requester");
        Station stationByNo = stationsService.getStationByNo(stationNo2);
        stationNo = stationByNo.getStationNoL1();
        String logMsg = "从中控系统接收【更换托盘请求】接收成功";
        if("PLC".equals(requester)){
            logMsg = "从PLC系统接收【更换托盘请求】接收成功";
        }
        returnResponseBody.setResponse_data(logMsg);
        returnResponseBody.setStationNo1(stationNo);
        keyFieldsMap.put("pallet_position_no",palletPositionNo);
        keyFieldsMap.put("station_no2",stationNo2 + "，" + stationByNo.getStationShortName());
        log.info(logService.formatMap(logMsg, stationNo, requestJSONString + JSON.toJSONString(returnResponseBody), keyFieldsMap));

        changePalletService.changePallet(palletPositionNo,6,null);

        return returnResponseBody;
    }
}
