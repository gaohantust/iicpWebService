package com.tjpd.sortingMatching.ccs.stopOrRecoverLine.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.plc.stopOrRecover.StopOrRecoverService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class StopOrRecoverLineService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(StopOrRecoverLineService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private StopOrRecoverService stopOrRecoverService;

    public IicpResponseBody process(IicpRequestBody data) throws Exception {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);

        String s = JSONObject.toJSONString(data.getRequest_data(), SerializerFeature.WriteMapNullValue);
        JSONObject jsonObject = JSON.parseObject(s);

        Integer command = jsonObject.getInteger("command");
        Integer scope = jsonObject.getInteger("scope");
        //caller 调用方（1中控调用，2PLC分拣小中控调用）
        Integer caller = jsonObject.getInteger("caller");

       /* IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(UUIDGenerator.getUUID());
        sanyRequestBody.setRequest_name("向PLC发送停线或恢复信号");
        sanyRequestBody.setRequest_time(sdf.format(new Date()));
        Map<String, Object> dataMap = new HashMap<>();*/
        if (scope == null) {
            //(2)如果入参调用方为空或是1中控调用时调用内部中控“向PLC发送停线或恢复信号”接口。
            if (caller==null||1==caller){
                stopOrRecoverService.stopOrRecover(command,null);
              /*  dataMap.put("stop_or_recover", command);
                sanyRequestBody.setRequest_data(dataMap);
                String interfaceUrl = stationService.getInterfaceUrl("5110");
                if (StringUtils.isNotEmpty(interfaceUrl)){
                    PostUtil.sendPost(interfaceUrl, JSONUtil.getJson(sanyRequestBody));
                }*/
            }

            //(3)调用“启用或停用工位公共方法”。
            enableOrDisableStations(command, 1, 1);
        } else {
            enableOrDisableStations(command, scope, 2);
        }
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("向PLC发送停线或恢复信号成功");
        return responseBody;
    }

    public IicpResponseBody validate(IicpRequestBody data, String logStationNo, Map<String, Object> keyFieldsMap) {
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(StringUtils.getDateTimeString());
        responseBody.setRequest_code(data.getRequest_code());

        String s = JSONObject.toJSONString(data.getRequest_data(), SerializerFeature.WriteMapNullValue);
        JSONObject jsonObject = JSON.parseObject(s);

        Integer command = jsonObject.getInteger("command");
        Integer scope = jsonObject.getInteger("scope");
        String scopeStr = dictionaryService.replace("scope", scope + "");
        String stopOrRecover = dictionaryService.replace("stopOrRecover", command + "");
        String request_id = jsonObject.getString("request_id");
        keyFieldsMap.put("REQUEST_ID", data.getRequest_code());
        keyFieldsMap.put("MODULE", "异常停线");
        String detail = "指令[" + stopOrRecover + "], " + "范围[" + scopeStr + "]";
        keyFieldsMap.put("DETAIL", detail);
        String logMsg = null;
        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        if (command == null) {
            responseBody.setResponse_result(1);
            logMsg = "从中控子系统接收【接收停线/恢复信号】指令（command）不能为空";
            responseBody.setResponse_data(logMsg);
            keyFieldsMap.put("ERROR", detail);
            log.error(logService.formatMap(logMsg, logStationNo,
                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
            return responseBody;
        }
       /* if (scope == null) {
            responseBody.setResponse_result(1);
            logMsg = "从中控子系统接收【接收停线/恢复信号】范围（scope）不能为空";
            responseBody.setResponse_data(logMsg);
            keyFieldsMap.put("ERROR", detail);
            log.error(logService.formatMap(logMsg, logStationNo,
                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
            return responseBody;
        }*/

        if (command != 1 && command != 2) {
            responseBody.setResponse_result(1);
            keyFieldsMap.put("ERROR", detail);
            logMsg = "从中控子系统接收【接收停线/恢复信号】指令（command）不存在，只能为1（暂停）或2（恢复）";
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo,
                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
            return responseBody;
        }
       /* if (!(scope == 1 || scope == 2 || scope == 3)) {
            responseBody.setResponse_result(1);
            keyFieldsMap.put("ERROR", detail);
            logMsg = "从中控子系统接收【接收停线/恢复信号】范围（scope）不存在，只能为1（整线）、2（机器人小件输送线）或3（桁架中大件输送线）";
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo,
                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
            return responseBody;
        }*/
        responseBody.setResponse_result(0);
        return responseBody;
    }

    /*
     * 启用或停用工位公共方法
     * @param：  stop_or_recover 1停线或2恢复、
     *          scope范围（1整线；2：机器人小件输送线；3：桁架中大件输送线；），
     *          invoke_party 调用方（1.总控PLC,2.中控，3.分拣,4.视觉（机器人/桁架））
     * */
    public boolean enableOrDisableStations(int stop_or_recover, int scope, int invoke_party) {
//        //声明变量List<String> stationList,存入工位号。
//        List<String> stationList = new ArrayList<>();

        //①　如果是停线status为0，如果是恢复status为1。
        int status = stop_or_recover == 1 ? 0 : 1;
        String stationNo;

        //②　如果范围为1,如果是停线，更新“工位表”中所有启用的工位类型为1101（机器人分拣到运动传送带）、
        // 1102（机器人分拣到托盘）、1201（桁架分拣到静止链板线）、1202（桁架分拣到运动链板线）、
        // 1203（桁架分拣到托盘）一级工位状态为禁用。将一级工位存入stationList中。
        // 如果是恢复，将上面类型的禁用的一级工位更新为启用。
        List<Integer> stationTypeList = new ArrayList<>();
        if (scope == 1) {
            Integer[] stationTypes = {1101, 1102, 1201, 1202, 1203};
            stationTypeList = Arrays.asList(stationTypes);

        } else if (scope == 2) {
            Integer[] stationTypes = {1101, 1102};
            stationTypeList = Arrays.asList(stationTypes);
        } else if (scope == 3) {
            Integer[] stationTypes = {1201, 1202, 1203};
            stationTypeList = Arrays.asList(stationTypes);
        }
//        //根据工位类型集合查询工位信息
//        List<Map<String, Object>> findStations = stationService.findByStationTypes(stationTypeList);
//
//        //将工位号存入工位号集合
//        for (Map<String, Object> findStation : findStations) {
//            stationNo = StringUtils.getStringValue(findStation.get("stationNo"));
//            stationList.add(stationNo);
//        }
        if (stop_or_recover == 1) {//停线
            stationService.updateStatusByStationTypes(stationTypeList, 0);
        } else {//恢复
            stationService.updateStatusByStationTypes(stationTypeList, 1);
        }

        //调用启用或停用工位接口。遍历stationList，调用调取缓存数据通用方法中“”接口，启用或停用工位。
        Map<String, Object> map = new HashMap<>();
        map.put("invoker", invoke_party);
        map.put("status", status);
        map.put("scope", scope);

        String monitorCenterUrl = stationService.getParam("monitor_center_url");
        String url = monitorCenterUrl + "/iicp/params/enableOrDisableStations";
        try {
            PostUtil.sendPost("",url, JSON.toJSONString(map));
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }

    }

}
