package com.tjpd.support.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.setting.param.system.service.ParamsService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.support.util.ReturnPartUtil;
import com.tjpd.support.util.SupportFileUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReceiveDataService {
    private final static Logger log = LoggerFactory.getLogger(ReceiveDataService.class);
    private LogService logService = new LogService();
    @Autowired
    private RobotPalletService robotPalletService;
    @Autowired
    private SortingService sortingService;
    @Autowired
    private StationService stationsService;
    @Autowired
    private ParamsService paramsService;

    public void getPart(String fileName, JSONObject data){
        String robotStation = data.getString("robot_station");
        String steelStation = data.getString("station");
        String sortNo = data.getString("sort_no");
        boolean is_needed_code = data.getBoolean("is_needed_code");

        String logStation = is_needed_code?("HJDM01"):getLogStationNoByStation(robotStation);
        String msg = "【调试支持】向视觉子系统成功发送【工件信息】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();
        requestFileNameList.add(fileName);


        int result = 0;
        try {
            result = sortingService.getPart( (is_needed_code?robotStation:steelStation),sortNo,requestFileNameList,responseFileNameList);
        } catch (Exception e) {
//            log.error("【调试支持】向视觉子系统发送【工件信息】"+logService.formatMap(e.getMessage(), logStation,null, keyFieldsMap));
            msg = "【调试支持】向视觉子系统发送【工件信息】写入文件异常";
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap(msg, logStation,null, keyFieldsMap));
            return;
        }

        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray);

        if(0 == result){
            log.info(logService.formatMap(msg, logStation, keyFieldsMap));
        }else if(1 == result){
            msg = "【调试支持】向视觉子系统发送【工件信息】未找到文件";
            log.error(logService.formatMap(msg, logStation,null, keyFieldsMap));
        }else if(2 == result){
            msg = "【调试支持】向视觉子系统发送【工件信息】下发失败";
            log.error(logService.formatMap(msg, logStation,null, keyFieldsMap));
        }else{
            msg = "【调试支持】向视觉子系统发送【工件信息】未知原因失败";
            log.error(logService.formatMap(msg, logStation,null, keyFieldsMap));
        }

    }

    public void getPartForGQG(String stationNo,String robotStationNo,String sortNo){


        String logStation = getLogStationNoByStation(robotStationNo);
        String msg = "【调试支持】向视觉子系统成功发送【工件信息】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();

        int result = 0;
        try {
            result = sortingService.getPart(stationNo,sortNo,requestFileNameList,responseFileNameList);
        } catch (Exception e) {
            log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】"+ e.getLocalizedMessage(), logStation, keyFieldsMap));
            return;
        }

        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray);

        if(0 == result){
            log.info(logService.formatMap(msg, logStation, keyFieldsMap));
        }else if(1 == result){
            msg = "【调试支持】向视觉子系统发送【工件信息】未找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
        }else if(2 == result){
            msg = "【调试支持】向视觉子系统发送【工件信息】下发失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
        }else if(3 == result){
            msg = "【调试支持】向视觉子系统发送【工件信息】没有找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
        }else{
            msg = "【调试支持】向视觉子系统发送【工件信息】未知原因失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
        }

    }

    public String getLogStationNoByStation(String robotStation) {
        String logStationNo = "A11000";
        if(StringUtils.isNotEmpty(robotStation)){
            logStationNo = robotStation.substring(0,3)+"000";
        }
        return logStationNo;
    }

    public void getPallet(String fileName, JSONObject data){
//        String logStation = "JQRMP01";
        String msg = "【调试支持】向视觉子系统成功发送【工件信息】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();
        requestFileNameList.add(fileName);

        String robot_station = data.getString("station");
        String partModel = data.getString("part_model");
        String logStation = getLogStationNoByStation(robot_station);
        int result = 0;
        try {
            result = robotPalletService.getPallet(robot_station,partModel,"A31A00",requestFileNameList,
                    responseFileNameList);
        } catch (Exception e) {
            log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】"+e.getMessage(), logStation, keyFieldsMap));
            return;
        }

        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray);

        if(0 == result){
            log.info(logService.formatMap(msg, logStation, keyFieldsMap));
        }else if(1 == result){
            msg = "【调试支持】向视觉子系统发送【工件信息】未找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
        }else if(2 == result){
            msg = "【调试支持】向视觉子系统发送【工件信息】下发失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
        }else if(3 == result){
            msg = "【调试支持】向视觉子系统发送【工件信息】没有找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
        }
    }

    public void saveDetectionResult(String fileName, JSONObject data){
        String robotStation = data.getString("station");
        String steelStation = data.getString("steel_station");
        String logStation = getLogStationNoByStation(robotStation);
        String msg = "【调试支持】从视觉子系统成功接收【工件分拣或码盘结果】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();
        requestFileNameList.add(fileName);
        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray);
        log.info(logService.formatMap(msg, logStation,  JSON.toJSONString(data),keyFieldsMap));
        //TODO 如果是机器人分拣、桁架分拣或者桁架码盘需要调用下方的方法
        if(robotStation.startsWith("A11") || robotStation.startsWith("A21") || robotStation.startsWith("A41")){
            int sortNo = data.getInteger("sort_no");
            //根据工件发送方式（1视觉请求工件;2分拣主动发送工件）发送工件return----start
            Map<String,String> returnPartSortNoMap = ReturnPartUtil.getReturnPartSortNo(steelStation,robotStation,sortNo);
            String code = returnPartSortNoMap.get("code");
            if("0".equals(code)){
                for(Map.Entry<String,String> entry : returnPartSortNoMap.entrySet()){
                    String key = entry.getKey();
                    String value = entry.getValue();
                    if("code".equals(key) || "msg".equals(key)){
                        continue;
                    }
                    getPartForGQG(steelStation,key,value);
                }
            }else if ("999".equals(code)){
                msg = "等待视觉get请求";
            }else if ("4".equals(code)){
                String returnMsg =  returnPartSortNoMap.get("msg");
                msg = "【调试支持】向视觉子系统发送【工件信息】" + returnMsg;
                log.info(logService.formatMap(msg, logStation, keyFieldsMap));
            }else{
                if(returnPartSortNoMap.containsKey("msg")){
                    String returnMsg =  returnPartSortNoMap.get("msg");
                    msg = "【调试支持】向视觉子系统发送【工件信息】" + returnMsg;
                    log.error(logService.formatMap(msg, logStation, keyFieldsMap));
                }else{
                    msg = "【调试支持】向视觉子系统发送【工件信息】未知原因异常";
                    log.error(logService.formatMap(msg, logStation, keyFieldsMap));
                }
            }
            //根据工件发送方式（1视觉请求工件;2分拣主动发送工件）发送工件return----end
        }
    }

    public void saveCodeResult(String fileName, JSONObject data){
        String logStation = "A52000";
        String station_no = data.getString("station");
        Station sanyStation = stationsService.findByField("stationNo", station_no);
        int station_type = sanyStation.getStationType();
        String msg = "【调试支持】从视觉子系统成功接收【小件打码结果】";
        if (station_type == 5) {
            logStation = "HJDM01";
            msg = "从视觉子系统接收【中大件打码结果】成功";
        }

        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();
        requestFileNameList.add(fileName);
        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray);
        log.info(logService.formatMap(msg, logStation, JSON.toJSONString(data),keyFieldsMap));
    }

    public void deviceSecurity(String fileName, JSONObject data){
        String logStation = "JQRFJ01";
        String station_no = data.getJSONObject("data").getString("station_no");
        logStation = getLogStationNoByStation(station_no);
        Station sanyStations = stationsService.findByField("stationNo", station_no);
        int station_type = sanyStations.getStationType();//工位类型
     /*   Integer steel_part_type = sanyStations.getSteel_part_type();//钢板工件分拣类型
        Integer use_type = sanyStations.getUse_type();//钢板工位用途
        if (station_type.equals("3")) {//实际钢板工位
            if (steel_part_type == 34) {//桁架分拣
                logStation = production_line + "HJFJ01";
            }else {//机器人分拣
                logStation = production_line + "JQRFJ01";
            }
        }else if (station_type.equals("7")) {//虚拟钢板工位
            if (use_type == 1) {//打码工位
                logStation = production_line + "HJDM01";
            }else {//桁架码盘工位
                logStation = production_line + "HJMP01";
            }
        }*/
        String msg = "";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        List<String> requestFileNameList = new ArrayList<>();
        requestFileNameList.add(fileName);
        List<String> responseFileNameList = new ArrayList<>();
        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        msg = "【调试支持】从视觉子系统成功接收【安全标志信号】";
        log.info(logService.formatMap(msg, logStation, JSON.toJSONString(data),keyFieldsMap));


        keyFieldsMap.put("file",responseFileNameArray);
        keyFieldsMap.put("steel_station",station_no);

        String sortingCompleteReportFile = SysConfig.getString("sortingCompleteReportFile");
        JSONObject dataJsonObject = SupportFileUtil.getFileByFileName(station_no,sortingCompleteReportFile);
        if(dataJsonObject == null || dataJsonObject.isEmpty()){
            msg = "【调试支持】向中控子系统发送【分拣完成信号】未找到上报JSON文件:"+sortingCompleteReportFile;
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(dataJsonObject.getString("request_code"));
        sanyRequestBody.setRequest_name(dataJsonObject.getString("request_name"));
        sanyRequestBody.setRequest_time(dataJsonObject.getString("request_time"));
        sanyRequestBody.setRequest_data(dataJsonObject.getJSONObject("request_data"));

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        String portUrl =  paramsService.getInterfaceUrl("1105");
        iicpResponseBody = stationsService.sendMESReportPost(portUrl, sanyRequestBody, "1105");

        if (iicpResponseBody.getResponse_result().equals("0")) {
            msg = "【调试支持】向中控子系统成功发送【分拣完成信号】";
            log.info(logService.formatMap(msg, logStation,JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody.getResponse_data()), keyFieldsMap));
        } else {
            keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
            msg = "【调试支持】向中控子系统发送【分拣完成信号】通信失败";
            log.error(logService.formatMap(msg, logStation,JSON.toJSONString(sanyRequestBody)+ ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }

    }

    public  String getPathByStation(String stationNo,String robotStationNo){
        String path = null;
        Station station = paramsService.getStationByNo(robotStationNo);
        if(station != null){
            String vision_share_folder = station.getVisionShareFolder();
            String station_short_name = station.getStationShortName();
            if(StringUtils.isNotEmpty(vision_share_folder) && StringUtils.isNotEmpty(station_short_name)){
                path = vision_share_folder + File.separator + stationNo + File.separator + station_short_name;
            }
        }
        return path;
    }
}
