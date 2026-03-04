package com.tjpd.extension.zlzkgqg;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.casingPart.controller.CasingPartController;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.palletReady.controller.PalletReadyController;
import com.tjpd.sortingMatching.ccs.palletReady.service.PalletReadyService;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 当中控系统调度AGV运送空托盘或半框托盘到达指定托盘位置时，中控通知分拣系统托盘就绪。
 * 接口内容请参考《分拣子系统数据接口（与中控系统).docx》接口文档中“接收托盘就绪”接口。
 */
@Controller
@RequestMapping("/extension/zlzkgqgfj")
public class ZlzkgqgfjPalletReadyCCSController {
    @Autowired
    private CasingPartController casingPartController;
    @Autowired
    private PalletReadyService palletReadyService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletReadyController palletReadyController;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PLCConfigMainService plcConfigMainService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private IicpLock iicpLock;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StationService stationService;
    @Autowired
    private DictionaryService dictionaryService;


    private final static org.slf4j.Logger log = LoggerFactory.getLogger(BaseController.class);//新增
    private final LogService logService = new LogService();

    //调用URL:palletReadyCCS.do
    //方法名称：palletReadyCCS(@RequestBody String data)
    //入参：data 托盘就绪信号数据
    //返回值：JSONObect
    @RequestMapping("/palletReadyCCS.do")
    @ResponseBody
    public IicpResponseBody palletReadyCCS(@RequestBody String data) {
        //（2）数据正确性验证方法名：
        //调用“PalletReadyService”类的“validate”方法，进行数据验证。


        JSONObject jsonObjectData = new JSONObject();
        JSONObject jsonObjectData1 = new JSONObject();
        IicpResponseBody returnResponseBody = new IicpResponseBody();
        returnResponseBody.setResponse_time(DateUtils.getDate2());
        String msg = "";
        AtomicReference<String> logStationNo = new AtomicReference<>();
        logStationNo.set("XTJK");
        Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
        JSONArray errorPalletJsonArray = new JSONArray();//错误托盘信息数组
        Map<String, LinkedHashMap<String, Object>> logMap = new HashMap<String, LinkedHashMap<String, Object>>();
        String data1 = "";
        try {
            jsonObjectData = JSON.parseObject(data);
            jsonObjectData1 = JSON.parseObject(data);
            String interfaceUrl = "http://127.0.0.1/extension/zlzkgqgfj/palletReadyCCS.do";
            jsonObjectData.put("RESEND_URL",interfaceUrl);
            jsonObjectData.put("resend_status",1);

            jsonObjectData1.put("RESEND_URL",interfaceUrl);
            jsonObjectData1.put("resend_status",1);

            data1 = JSON.toJSONString(jsonObjectData, SerializerFeature.WriteMapNullValue);
            returnResponseBody.setRequest_code(jsonObjectData.getString("request_code")==null?"":jsonObjectData.getString("request_code"));
        } catch (Exception e) {
            msg = "从中控子系统接收【托盘就绪信号】报文内容错误";
            returnResponseBody.setResponse_result(1);
            returnResponseBody.setResponse_data(msg);

            casingPartController.logException(logStationNo.get(), e, msg,30, keyMap, data, returnResponseBody);
        }
        try {
            JSONObject request_data = jsonObjectData.getJSONObject("request_data");
            JSONArray palletsArray =request_data.getJSONArray("pallets");
            LinkedHashMap<String, Object> keyFieldsMap2 = new LinkedHashMap<String, Object>();
            keyFieldsMap2.put("REQUEST_ID", "接收托盘就绪");
            if (null == request_data || request_data.isEmpty()) {
                msg = "从中控子系统接收【托盘就绪信号】请求数据不能为空";
                returnResponseBody.setResponse_result(10);
                returnResponseBody.setResponse_data(msg);
                String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(msg, logStationNo.get(), data1 + responseDataStr, keyFieldsMap2));
                return returnResponseBody;
            }
            String logStation = "XTJK";

            keyFieldsMap2.put("MODULE", "托盘记录");
            for (int i = 0; i < palletsArray.size(); i++) {
                JSONObject palletsArrayJSONObject = palletsArray.getJSONObject(i);
                String palletStatus = palletsArrayJSONObject.getString("pallet_status");
                String pallet_position_no = palletsArrayJSONObject.getString("pallet_position_no");
                String pallet_no = palletsArrayJSONObject.getString("pallet_no");
                if (StringUtils.isNotEmpty(palletStatus)) {

                    if (!("1".equals(palletStatus) || "2".equals(palletStatus))) {
                        msg = "从中控子系统接收【托盘就绪信号】半托标识（pallet_status）错误，必须是1（空托）或2（半托）";
                        returnResponseBody.setResponse_result(7);
                        returnResponseBody.setResponse_data(msg);//JSON.toJSONString(errorPalletJsonArrayForLog));
                        String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);

                        //填充关键字
                        List<String> stationNo3List = new ArrayList<>();
                        String palletPositionNoForKeyMap = "";
                        String detailForKeyMap = "";
                        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
                        if (palletPosition != null) {
                            palletPositionNoForKeyMap = palletPosition.getPallet_position_no() + ", " + palletPosition.getPallet_short_name();
                            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
                            int pallet_state = palletPosition.getPallet_state();
                            String standard_status = dictionaryService.replace("standard_status", pallet_state + "");
                            if (palletBasic != null) {
                                palletStatus = dictionaryService.replace("pallet_state", palletBasic.getStatus() + "");
                                detailForKeyMap = "托盘就绪前的状态[" + standard_status + "],托盘就绪前的就绪状态[" + palletStatus + "]";
                            } else {
                                detailForKeyMap = "托盘就绪前的状态[" + standard_status + "],托盘就绪前的就绪状态[未就绪]";
                            }
                            List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", palletPosition.getId());
                            if (stationPalletRelationList != null && stationPalletRelationList.size() > 0) {
                                for (StationPalletRelation spr : stationPalletRelationList) {
                                    String thirdLayerStationNo = spr.getStationId();
                                    if (StringUtils.isNotEmpty(thirdLayerStationNo)) {
                                        Station thirdLayerStation = palletBasicService.getStationByNo(thirdLayerStationNo);
                                        if (thirdLayerStation != null) {
                                            logStation = thirdLayerStation.getStationNoL1();
                                            String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                                            stationNo3List.add(stationNo3ForKeyMap);

                                        }
                                    }
                                }
                            }
                        }
                        keyFieldsMap2.put("STATION_NO3", stationNo3List.toArray(new String[stationNo3List.size()]));
                        keyFieldsMap2.put("PALLET_POSITION_NO", palletPositionNoForKeyMap);
                        keyFieldsMap2.put("CCS_PALLET_NO", pallet_no);
                        keyFieldsMap2.put("DETAIL", detailForKeyMap);

                        log.error(logService.formatMap(msg, logStation, data1 + responseDataStr, keyFieldsMap2));
                        return returnResponseBody;
                    }
                    palletStatus = palletStatus.equals("1") ? "0" : palletStatus.equals("2") ? "1" : palletStatus;
                }
                palletsArrayJSONObject.put("pallet_status",palletStatus);
            }
            request_data.put("pallets",palletsArray);
            jsonObjectData.put("request_data",request_data);

            JSONObject request_data1 = jsonObjectData1.getJSONObject("request_data");
            JSONArray palletsArray1 =request_data1.getJSONArray("pallets");
            for (int i = 0; i < palletsArray1.size(); i++) {
                JSONObject palletsArrayJSONObject = palletsArray1.getJSONObject(i);
                String palletStatus = palletsArrayJSONObject.getString("pallet_status");
                if (StringUtils.isNotEmpty(palletStatus)) {
                    palletStatus = palletStatus.equals("1") ? "0" : palletStatus.equals("2") ? "1" : palletStatus;
                }
                palletsArrayJSONObject.put("pallet_status",palletStatus);
            }
            request_data1.put("pallets",palletsArray);
            jsonObjectData1.put("request_data",request_data);


            returnResponseBody = palletReadyService.validate(jsonObjectData, logMap, errorPalletJsonArray);
            String responseResult = returnResponseBody.getResponse_result();
            if ("0".equals(responseResult)){
                //业务处理
                returnResponseBody =  process(jsonObjectData1,logStationNo);
            }else {
                Set<Map.Entry<String, LinkedHashMap<String, Object>>> entries = logMap.entrySet();
                for (Map.Entry<String, LinkedHashMap<String, Object>> entry : entries) {
                    LinkedHashMap<String, Object> value = entry.getValue();
                    Object responseData = returnResponseBody.getResponse_data();
                    if (responseData != null){
                        if (responseData instanceof JSONArray){
                            JSONArray jsonArray = (JSONArray) responseData;
                            String msg1 = jsonArray.getJSONObject(0).getString("msg");
                            value.remove("logStationNo");
                            returnResponseBody.setResponse_data(msg1);
//                            log.error(logService.formatMap("【转换】"+msg1, logStationNo.get(), data1+JSON.toJSONString(returnResponseBody), value));
                            return returnResponseBody;
                        }
                    }
                }
                if (entries.size()==0){
                    Object responseData = returnResponseBody.getResponse_data();
                    if (responseData != null){
                        if (responseData instanceof JSONArray){
                            JSONArray jsonArray = (JSONArray) responseData;
                            String msg1 = jsonArray.getJSONObject(0).getString("msg");
                            returnResponseBody.setResponse_data(msg1);
//                            log.error(logService.formatMap("【转换】"+msg1, logStationNo.get(), data1+JSON.toJSONString(returnResponseBody), null));
                            return returnResponseBody;
                        }else  {
                            return returnResponseBody;
                        }
                    }
                }
            }
            String responseResult1 = returnResponseBody.getResponse_result();
            if ("0".equals(responseResult1)){
                Set<Map.Entry<String, LinkedHashMap<String, Object>>> entries = logMap.entrySet();
                String logMsg = "【转换】"+returnResponseBody.getResponse_data();
                for (Map.Entry<String, LinkedHashMap<String, Object>> entry : entries) {
                    LinkedHashMap<String, Object> value = entry.getValue();
                    value.remove("logStationNo");
                    value.put("MODULE","托盘记录");
                    String palletPositionNo = StringUtils.getStringValue(value.get("PALLET_POSITION_NO"));
                    //截取第一个逗号之前的
                    palletPositionNo = palletPositionNo.substring(0,palletPositionNo.indexOf(","));
                    PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id",palletPositionNo);
                    if (palletBasic!=null){
                        value.put("pallet_no",palletBasic.getPallet_no());
                    }
                    log.info(logService.formatMap(logMsg, logStationNo.get(), data1+JSON.toJSONString(returnResponseBody), value));
                }
                if (entries.isEmpty()){
                    log.info(logService.formatMap(logMsg, logStationNo.get(), data1+JSON.toJSONString(returnResponseBody), null));
                }
            }else {
                Set<Map.Entry<String, LinkedHashMap<String, Object>>> entries = logMap.entrySet();
                String logMsg = "【转换】"+returnResponseBody.getResponse_data();
                for (Map.Entry<String, LinkedHashMap<String, Object>> entry : entries) {
                    LinkedHashMap<String, Object> value = entry.getValue();
                    value.remove("logStationNo");
                    value.put("MODULE","托盘记录");
                    log.error(logService.formatMap(logMsg, logStationNo.get(), data1+JSON.toJSONString(returnResponseBody), value));
                }
                if (entries.isEmpty()){
                    log.error(logService.formatMap(logMsg, logStationNo.get(), data1+JSON.toJSONString(returnResponseBody), null));
                }
            }

        } catch (Exception e) {
            msg ="从中控子系统接收【托盘就绪信号】处理异常";
            returnResponseBody.setResponse_result(30);// 0成功  1 失败
            palletReadyController.logException(logStationNo.get(), e, msg,30, keyMap, data1, returnResponseBody);
            LinkedHashMap<String, Object> logErrorMap = new LinkedHashMap<>();
            keyMap.put("异常信息",StringUtils.getExceptionInfo(e));
            log.debug(logService.formatMap(msg, logStationNo.get(), JSON.toJSONString(logErrorMap), keyMap));
        }

        return returnResponseBody;
    }
    //（3）业务处理方法名：
    //process(JSONObject jsonObject)
    //入参：JSONObject 主方法RequestBody转换后的对象
    //返回值：ResponseBod
    public IicpResponseBody process(JSONObject jsonObject, AtomicReference<String> logStationNo) {
        IicpResponseBody returnResponseBody = new IicpResponseBody();
        returnResponseBody.setResponse_time(DateUtils.getDate2());
        returnResponseBody.setRequest_code(jsonObject.getString("request_code"));
        logStationNo.set("XTJK");
        Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
        String jsonString = JSON.toJSONString(jsonObject);

        try {
            //(1)获取托盘位置信息、可放置工件尺寸类型、是否虚拟托盘、码盘策略、放置工件方式、端拾器固定释放高度和端拾器动态最大释放高度。
            // 根据托盘位置编号通过“托盘位置配置表”和“托盘类型配置表”联表查询，
            // 获取托盘位置相关信息、可放置工件尺寸类型、是否虚拟托盘、码盘策略、放置工件方式、端拾器固定释放高度和端拾器动态最大释放高度。
            JSONArray palletsArray = jsonObject.getJSONObject("request_data").getJSONArray("pallets");

            IicpRequestBody iicpRequestBody0 = new IicpRequestBody();
//            IicpRequestBody iicpRequestBody1 = new IicpRequestBody();
            JSONArray jsonArray0 = new JSONArray();
//            JSONArray jsonArray1 = new JSONArray();
            iicpRequestBody0.setRequest_code(jsonObject.getString("request_code"));
            iicpRequestBody0.setRequest_name("palletReady");
            iicpRequestBody0.setRequest_time(DateUtils.getDate2());
//            iicpRequestBody1.setRequest_code(jsonObject.getString("request_code"));
//            iicpRequestBody1.setRequest_name("palletReady");
//            iicpRequestBody1.setRequest_time(DateUtils.getDate2());
            for (int i = 0; i < palletsArray.size(); i++) {
                JSONObject palletsArrayJSONObject = palletsArray.getJSONObject(i);
                String palletPositionNo = palletsArrayJSONObject.getString("pallet_position_no");
                String pallet_no = palletsArrayJSONObject.getString("pallet_no");
                PalletPosition palletPosition = palletPositionService.findByID(palletPositionNo);
                String palletTypeId = palletPosition.getPallet_type_id();
                PalletType palletType = palletTypeService.findByID(palletTypeId);
                //(2)如果入参的“托盘标识”字段为“0（空托）”，则组织数据调用核心的托盘就绪信号。
                //调用“PalletReadyController”类的“palletReady”方法，结束处理。 pallet_status 料框标识 0-空托 1-半托 2-满托
                String palletStatus = palletsArrayJSONObject.getString("pallet_status");

                StationPalletRelation palletRelation = stationPalletRelationService.findByField("palletPositionId", palletPositionNo);
                String stationId = palletRelation.getStationId();
                Station stationByNo = stationPalletRelationService.getStationByNo(stationId);
                logStationNo.set(stationByNo.getStationNoL1());
                if ("0".equals(palletStatus)) {
                    jsonArray0.add(palletsArrayJSONObject);
                    continue;
                }
                //(3)如果“托盘位置信息”中的“是否虚拟托盘”为“1（是）”，退出处理。
                if (palletType.getIs_virtual()==1) {
                    continue;
                }
                //(4)如果入参的“托盘标识”字段为“1（半托）”，
                if ("1".equals(palletStatus)) {
                    // 向分拣小中控发送“发送小件码盘工位实物托盘就绪”或“发送大件码盘工位实物托盘就绪”。
                        //①　获取三级工位实体信息。根据入参“托盘位置编号”从“工位托盘关系表”中获取第一个“三级工位id”。
                        // 根据“三级工位id”调用“BaseService”类中的“getStationByNo”方法，获取三级工位实体信息。

                        //②　如果“三级工位实体信息”中的“是否机器人小件输送线工位”为“true”，
                        // 则根据PLC接口英文名称“smallPartRealPalletReady”从“PLC数据接口配置表”获取状态为“启用”的数据，如果数据为空，退出处理。
                    boolean isRobotLineType = stationByNo.getIsRobotLineType();
                    List<Map<String, Object>> plcConfigInfo = plcConfigMainService.getPLCConfigInfo(1);
                    if (isRobotLineType) {
                        AtomicBoolean isEnable = new AtomicBoolean(false);
                        plcConfigInfo.forEach(map -> {
                            String interface_en_name = StringUtils.getStringValue(map.get("interface_en_name")); // 接口英文名称
                            if ("smallPartRealPalletReady".equals(interface_en_name)) {
                                isEnable.set(true);
                            }
                        });
                        if (!isEnable.get()){
                            break;
                        }


                    }
                        //③　如果“三级工位实体信息”中的“是否桁架中大件输送线”为“true”，
                        // 则根据PLC接口英文名称“bigPartRealPalletReady”从“PLC数据接口配置表”获取状态为“启用”的数据，如果数据为空，退出处理。
                    boolean isTrussLineType = stationByNo.getIsTrussLineType();
                    if (isTrussLineType) {
                        AtomicBoolean isEnable = new AtomicBoolean(false);
                        plcConfigInfo.forEach(map -> {
                            String interface_en_name = StringUtils.getStringValue(map.get("interface_en_name")); // 接口英文名称
                            if ("bigPartRealPalletReady".equals(interface_en_name)) {
                                isEnable.set(true);
                            }
                        });
                        if (!isEnable.get()){
                            break;
                        }
                    }
                        //④　启动子线程异步处理以下步骤。
                    Thread thread = new Thread(() -> {
                        //⑤　声明“托盘就绪写锁redisKey”。如果“三级工位实体信息”中的“是否机器人小件输送线工位”为“true”，
                        // 设置“托盘就绪写锁redisKey”为“iicpWeb:robotStation:readyPalletLock”。
                        // 如果“三级工位实体信息”中的“是否桁架中大件输送线”为“true”，
                        // 设置“托盘就绪写锁redisKey”为“iicpWeb:trussStation:readyPalletLock”。
                        String readyPalletLockRedisKey = "";
                        if (isRobotLineType) {
                            readyPalletLockRedisKey = "iicpWeb:robotStation:readyPalletLock";
                        }
                        if (isTrussLineType) {
                            readyPalletLockRedisKey = "iicpWeb:trussStation:readyPalletLock";
                        }
                        //⑥　声明“托盘就绪列表redisKey”。
                        // 如果“三级工位实体信息”中的“是否机器人小件输送线工位”为“true”，
                        // 设置“托盘就绪列表redisKey”为“iicpWeb:robotStation:readyPalletList”。
                        // 如果“三级工位实体信息”中的“是否桁架中大件输送线”为“true”，
                        // 设置“托盘就绪列表redisKey”为“iicpWeb:trussStation:readyPalletList”。
                        String readyPalletListRedisKey = "";
                        if (isRobotLineType) {
                            readyPalletListRedisKey = "iicpWeb:robotStation:readyPalletList";
                        }
                        if (isTrussLineType) {
                            readyPalletListRedisKey = "iicpWeb:trussStation:readyPalletList";
                        }
                        //⑦　组织数据，写入redis中。
                            //a.获取redis中key为“托盘就绪写锁redisKey”的写锁，如果未获得持续等待。
                        iicpLock.lock(readyPalletLockRedisKey);
                            //b.声明“当前位置托盘数据”Map。给Map添加key为“palletPositionNo”，值为入参的托盘位置编号，添加key为“ccsPalletNo”，值为如拆开的中控托盘编号，添加key为“pallet_status”，值为入参的料框标识，添加key为“create_time”，值为当前时间。
                        Map<String, Object> currentPalletData = new HashMap<>();
                        currentPalletData.put("palletPositionNo", palletPositionNo);
                        currentPalletData.put("ccsPalletNo", pallet_no);
                        currentPalletData.put("pallet_status", palletStatus);
                        currentPalletData.put("create_time", StringUtils.getDateTimeString());
                            //c.给redis缓存中key为“托盘就绪列表redisKey”的列表追加“当前位置托盘数据”。
                        redisService.lSet(readyPalletListRedisKey, currentPalletData);
                            //d.释放redis中key为“托盘就绪写锁redisKey”的写锁。
                        iicpLock.unLock(readyPalletLockRedisKey);
                    });
                    thread.start();

                }
            }
            if (jsonArray0.size() > 0){
                JSONObject requestData = new JSONObject();
                requestData.put("pallets",jsonArray0);
                iicpRequestBody0.setRequest_data(requestData);
                iicpRequestBody0.setResend_status(1);
                returnResponseBody= palletReadyController.palletReady(iicpRequestBody0);
            }else {
                returnResponseBody.setResponse_result(0);
                returnResponseBody.setResponse_data("从中控子系统接收【托盘就绪信号】成功");
            }

        } catch (Exception e) {
            String msg = "从中控子系统接收【托盘就绪信号】业务处理异常";
            returnResponseBody.setResponse_result(1);
            returnResponseBody.setResponse_data("从中控子系统接收【托盘就绪信号】处理异常");
            casingPartController.logException(logStationNo.get(), e, msg,30, keyMap, jsonString, returnResponseBody);
        } finally {

        }
        return returnResponseBody;
    }

}
