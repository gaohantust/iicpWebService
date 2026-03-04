package com.tjpd.sortingMatching.vision.recognition;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SteelPartPositionService {
    private final static Logger logger = LoggerFactory.getLogger(SteelPartPositionService.class);
    private LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    /**
     * 8.2.19.接收钢板工件实际位置信息
     * 方法名称：
     * （1）SteelPartPositionService中业务处理方法名：
     * 方法名称：steelPartPosition(JSONObject jsonObject)
     * 入参：jsonObject  钢板工件实际位置信息对象
     */
    public Map<String,Object> steelPartPosition(JSONObject jsonObject){
        Map<String,Object> returnMap = new HashMap<>();
        /**
         * 组织报文，
         * 调用图纸解析模块的“接收钢板工件实际位置信息”接口，动态配置同时抓取多次码放的端拾器。
         * 接口地址为：“监控中心网址前缀”+“/iicp/multiPart/onceGrabMultiPut/configSucker”。
         */
        String monitorCenterUrl = stationService.getParam("monitor_center_url");
        String postUrl = monitorCenterUrl + "/iicp/multiPart/onceGrabMultiPut/configSucker";
        /**
         * 请求参数
         * 参数名称	参数说明	是否必须	数据类型
         * task_group_no	任务组编号	是	string
         * station_no	一级工位编号	是	string
         * request_data_type	请求数据类型 1：返回新的端拾器抓取码放工件信息，2：返回该联抓编号的端拾器抓取码放工件信息	是	int32
         * joint_grab_no	联抓编号 如果“请求数据类型”为1时，“联抓编号”为空则返回第一个联抓编号的数据，否则返回下一个联抓编号的数据。如果“请求数据类型”为2时，“联抓编号”不能为空。	否	string
         */
        String stationNo = jsonObject.getString("station_no");
        Station stationByNo = stationService.getStationByNo(stationNo);
        String logStation = "XTJK";
        if (stationByNo != null){
            logStation = stationByNo.getStationNoL1();
        }
        Map<String,Object> keyFieldsMap = new HashMap<>();
        keyFieldsMap.put("STATION_NO2", stationByNo.getStationNo() + ", " + stationByNo.getStationShortName());
        List<Station> station3List = stationService.getStation3sByParentId(stationByNo.getId());
        if(station3List!=null && station3List.size()>0){
            keyFieldsMap.put("STATION_NO3", station3List.get(0).getStationNo() + ", " + station3List.get(0).getStationShortName());
        }
        try {
            JSONArray partsArray = jsonObject.getJSONArray("parts");
            if(!partsArray.isEmpty()){
                String taskNo = partsArray.getJSONObject(0).getString("task_no");
                String casing_model = partsArray.getJSONObject(0).getString("casing_model");
                keyFieldsMap.put("TASK_NO",taskNo);
                keyFieldsMap.put("CASING_MODEL", casing_model);
            }
            logger.info(logService.formatMap("从视觉子系统接收【接收钢板工件实际位置信息】接收成功", logStation, JSON.toJSONString(jsonObject),keyFieldsMap));

            Map<String,Object> returnMapNew = PostUtil.sendPost("",postUrl, JSON.toJSONString( jsonObject));
            JSONObject respnseObject = JSONObject.parseObject(returnMapNew.get("response").toString());
            String code = respnseObject.getString("code");
            if(!"0".equals(code)){
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+ respnseObject.getString("message"));
                logger.error(logService.formatMap("调用【接收钢板工件实际位置信息】数据接口出现问题", logStation, JSON.toJSONString(jsonObject)+JSON.toJSONString(respnseObject),keyFieldsMap));
                returnMap.put("response_result","3");
                returnMap.put("response_data","从视觉子系统接收【接收钢板工件实际位置信息】,调用【接收钢板工件实际位置信息】数据接口出现问题");
            }else{
                returnMap.put("response_result","0");
                returnMap.put("response_data","从视觉子系统接收【接收钢板工件实际位置信息】接收成功");
            }
            return returnMap;
        } catch (Exception e) {
//            throw new RuntimeException(e);
            returnMap.put("response_result","3");
            returnMap.put("response_data",e.getMessage());
            return returnMap;
        }


    }
}
