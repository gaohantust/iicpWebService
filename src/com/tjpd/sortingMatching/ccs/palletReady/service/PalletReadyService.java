package com.tjpd.sortingMatching.ccs.palletReady.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.extension.plugin.sortingStrategy.SortingStrategy;
import com.tjpd.extension.plugin.sortingStrategy.SortingStrategy8;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryCacheService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletDelivered.service.PalletDeliveredService;
import com.tjpd.sortingMatching.palletHalfBasic.domain.PalletHalfBasic;
import com.tjpd.sortingMatching.palletHalfBasic.service.PalletHalfBasicService;
import com.tjpd.sortingMatching.palletHalfPostStackPart.domain.PalletHalfPostStackPart;
import com.tjpd.sortingMatching.palletHalfPostStackPart.service.PalletHalfPostStackPartService;
import com.tjpd.sortingMatching.palletHalfPreStackPart.domain.PalletHalfPreStackPart;
import com.tjpd.sortingMatching.palletHalfPreStackPart.service.PalletHalfPreStackPartService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.palletToBeChanged.service.PalletToBeChangedService;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.*;

@Service
@Transactional
public class PalletReadyService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(PalletReadyService.class);
    private final LogService logService = new LogService();
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletHalfBasicService palletHalfBasicService;
    @Autowired
    private PalletHalfPostStackPartService palletHalfPostStackPartService;
    @Autowired
    private PalletHalfPreStackPartService palletHalfPreStackPartService;
    @Autowired
    private StationService stationService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private SortingStrategy sortingStrategyService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private PalletToBeChangedService palletToBeChangedService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private PalletDeliveredService palletDeliveredService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private SortingStrategy8 sortingStrategy8;

    public IicpResponseBody validate(JSONObject jsonObject, Map<String, LinkedHashMap<String, Object>> logMap, JSONArray errorPalletJsonArray) throws Exception {
        String logStationNo = "XTJK";
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
         String requestDataStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        String request_code = jsonObject.getString("request_code");

        Date returnDate = new Date();
        String returnDateStr = sdf.format(returnDate);
        String msg = "";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        keyFieldsMap.put("REQUEST_ID", request_code);
        IicpResponseBody returnResponseBody = new IicpResponseBody(request_code, returnDateStr, 0, logStationNo, msg);
        returnResponseBody.setResponse_result(0);

        //当输入参数是{}的时候，需要报空指针异常----add----20230830----start
        String request_date = jsonObject.getString("request_date");
        String request_name = jsonObject.getString("request_name");
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    if (StringUtils.isEmpty(request_code) && StringUtils.isEmpty(request_date) && StringUtils.isEmpty(request_name)) {
//            msg = "从中控子系统接收【托盘就绪信号】请求数据不能为空";
//            returnResponseBody.setResponse_result(30);
//            returnResponseBody.setResponse_data(msg);
//            returnResponseBody.setRequest_code("");
//            String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
//            log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
//            return returnResponseBody;
            throw new NullPointerException();
        }
        //当输入参数是{}的时候，需要报空指针异常----add----20230830----end

        JSONObject requestData = jsonObject.getJSONObject("request_data");
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           if (requestData == null || requestData.isEmpty()) {
            msg = "从中控子系统接收【托盘就绪信号】请求数据不能为空";
            returnResponseBody.setResponse_result(10);
            returnResponseBody.setResponse_data(msg);
            String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
            log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
            return returnResponseBody;
        }
        JSONArray palletJsonArray = requestData.getJSONArray("pallets");
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          if (palletJsonArray.isEmpty()) {
            msg = "从中控子系统接收【托盘就绪信号】已就绪的托盘列表（pallets）不能为空";
            returnResponseBody.setResponse_result(20);
            returnResponseBody.setResponse_data(msg);
            String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
            log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
            return returnResponseBody;
        }

        //验证成功的pallet信息
        JSONArray successPalletJsonArray = new JSONArray();

        Set<String> pallet_position_noSet = new HashSet<>();
        Set<String> pallet_noSet = new HashSet<>();

        for (int i = 0; i < palletJsonArray.size(); i++) {
            logStationNo = "XTJK";
            JSONObject palletJsonObject = palletJsonArray.getJSONObject(i);
            String pallet_position_no = palletJsonObject.getString("pallet_position_no");
            String pallet_no = palletJsonObject.getString("pallet_no");

            //监控中心日志----start
            JSONArray errorPalletJsonArrayForLog = new JSONArray();
            LinkedHashMap<String, Object> keyFieldsMap2 = new LinkedHashMap<String, Object>();
            keyFieldsMap2.put("REQUEST_ID", request_code);

            keyFieldsMap2.put("MODULE", "");
            keyFieldsMap2.put("STATION_NO3", "");
            keyFieldsMap2.put("PALLET_POSITION_NO", pallet_position_no);
            keyFieldsMap2.put("PALLET_NO", "");
            keyFieldsMap2.put("CCS_PALLET_NO", pallet_no);
            keyFieldsMap2.put("DETAIL", "");
            keyFieldsMap2.put("ERROR", "");

            if (StringUtils.isEmpty(pallet_position_no)) {
                // msg = "从中控子系统接收【托盘就绪信号】托盘位置编号（pallet_position_no）不能为空";
                // palletJsonObject.put("msg", msg);
                // errorPalletJsonArrayForLog.add(palletJsonObject);
                // errorPalletJsonArray.add(palletJsonObject);
                // returnResponseBody.setResponse_result(1);
                // returnResponseBody.setResponse_data(JSONObject.toJSONString(errorPalletJsonArrayForLog, SerializerFeature.WriteMapNullValue));
                // String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                // log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                continue;
            } else {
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
                        String palletStatus = dictionaryService.replace("pallet_state", palletBasic.getStatus() + "");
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
                                    logStationNo = thirdLayerStation.getStationNoL1();
                                    String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                                    stationNo3List.add(stationNo3ForKeyMap);

                                }
                            }
                        }
                    }
                }
                keyFieldsMap2.put("STATION_NO3", stationNo3List.toArray(new String[stationNo3List.size()]));
                keyFieldsMap2.put("PALLET_POSITION_NO", palletPositionNoForKeyMap);
                keyFieldsMap2.put("DETAIL", detailForKeyMap);


            }
            palletJsonObject.put("keyFieldsMap2", keyFieldsMap2);
            palletJsonObject.put("logStationNo", logStationNo);
            returnResponseBody.setStationNo1(logStationNo);
        }

        String palletPositionArr = "";
        String palletNoArr = "";
        for (int i = 0; i < palletJsonArray.size(); i++) {
            JSONObject palletJsonObject = palletJsonArray.getJSONObject(i);
            String pallet_position_no = palletJsonObject.getString("pallet_position_no");
            String pallet_no = palletJsonObject.getString("pallet_no");
            if (StringUtils.isEmpty(pallet_no) || StringUtils.isEmpty(pallet_position_no)) {
                continue;
            }
            for (int j = 0; j < palletJsonArray.size(); j++) {
                if (i == j) {
                    continue;
                }
                JSONObject jsonObject1 = palletJsonArray.getJSONObject(j);
                String pallet_no1 = jsonObject1.getString("pallet_no");
                String pallet_position_no1 = jsonObject1.getString("pallet_position_no");

                if (pallet_position_no.equals(pallet_position_no1)) {
                    palletPositionArr += i + "," + j + ",";
                }
                if (pallet_no.equals(pallet_no1)) {
                    palletNoArr += i + "," + j + ",";
                }

            }

        }

        HashSet<Integer> palletPositionSet = new HashSet<>();
        if (!StringUtils.isEmpty(palletPositionArr)) {
            String[] palletPositionSplit = palletPositionArr.split(",");


            if (palletPositionSplit.length > 0) {
                for (int i = 0; i < palletPositionSplit.length; i++) {
                    palletPositionSet.add(Integer.parseInt(palletPositionSplit[i]));
                }
            }
            for (Integer integer : palletPositionSet) {
                for (int j = 0; j < palletJsonArray.size(); j++) {
                    JSONObject palletJsonObject = palletJsonArray.getJSONObject(j);
                    Boolean is_force_ready = !palletJsonObject.containsKey("is_force_ready") ? false : palletJsonObject.getBoolean("is_force_ready");//是否强制就绪
                    if (j == integer && !is_force_ready) {
                        JSONObject jsonObject2 = new JSONObject();
                        // JSONArray errorPalletJsonArrayForLog1 = new JSONArray();
                        LinkedHashMap<String, Object> keyFieldsMapNow = new LinkedHashMap<String, Object>();
                        JSONObject jsonObject1 = palletJsonArray.getJSONObject(j);
                        jsonObject2 = JSON.parseObject(JSON.toJSONString(jsonObject1.clone()));
                        keyFieldsMapNow = (LinkedHashMap<String, Object>) jsonObject1.get("keyFieldsMap2");
                        String logStationNo1 = jsonObject1.getString("logStationNo");
                        logStationNo = StringUtils.isEmpty(logStationNo1) ? "XTJK" : logStationNo1;
                        jsonObject2.remove("keyFieldsMap2");
                        jsonObject2.remove("logStationNo");
                        msg = "从中控子系统接收【托盘就绪信号】托盘位置编号（pallet_position_no）重复";
                        jsonObject1.put("msg", msg);
                        jsonObject2.put("msg", msg);
                        //  errorPalletJsonArrayForLog1.add(jsonObject2);
                        errorPalletJsonArray.add(jsonObject2);
                        returnResponseBody.setResponse_result(4);
                        returnResponseBody.setResponse_data(msg); //JSON.toJSONString(errorPalletJsonArrayForLog1)
                        String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                        log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMapNow));
                    }
                }
            }
        }
        HashSet<Integer> palletNoSet = new HashSet<>();
        if (!StringUtils.isEmpty(palletNoArr)) {
            String[] palletNoArrSplit = palletNoArr.split(",");

            if (palletNoArrSplit.length > 0) {
                for (int i = 0; i < palletNoArrSplit.length; i++) {
                    palletNoSet.add(Integer.parseInt(palletNoArrSplit[i]));
                }
            }

            for (Integer integer : palletNoSet) {
                for (int j = 0; j < palletJsonArray.size(); j++) {
                    if (j == integer) {
                        JSONObject jsonObject2 = new JSONObject();
                        //  JSONArray errorPalletJsonArrayForLog1 = new JSONArray();
                        LinkedHashMap<String, Object> keyFieldsMapNow = new LinkedHashMap<String, Object>();
                        JSONObject jsonObject1 = palletJsonArray.getJSONObject(j);
                        jsonObject2 = JSON.parseObject(JSON.toJSONString(jsonObject1.clone()));
                        keyFieldsMapNow = (LinkedHashMap<String, Object>) jsonObject1.get("keyFieldsMap2");
                        String logStationNo1 = jsonObject1.getString("logStationNo");
                        logStationNo = StringUtils.isEmpty(logStationNo1) ? "XTJK" : logStationNo1;
                        jsonObject2.remove("keyFieldsMap2");
                        jsonObject2.remove("logStationNo");
                        msg = "从中控子系统接收【托盘就绪信号】托盘编号（pallet_no）重复";
                        jsonObject1.put("msg", msg);
                        jsonObject2.put("msg", msg);
                        //    errorPalletJsonArrayForLog1.add(jsonObject2);
                        errorPalletJsonArray.add(jsonObject2);
                        returnResponseBody.setResponse_result(5);
                        returnResponseBody.setResponse_data(msg); //JSON.toJSONString(errorPalletJsonArrayForLog1)
                        String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                        log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMapNow));
                    }
                }
            }
        }
        palletNoSet.addAll(palletPositionSet);
        List<Integer> integers = new ArrayList<>();
        for (Integer integer : palletNoSet) {
            integers.add(integer);
        }
        for (int i = integers.size() - 1; i >= 0; i--) {
            int index = integers.get(i);
            if (index >= 0 && index < palletJsonArray.size()) {
                palletJsonArray.remove(index);  // 删除指定索引位置的元素
            }
        }

        pallet_noSet = new HashSet<>();
        pallet_position_noSet = new HashSet<>();
        logStationNo = "XTJK";
        for (int i = 0; i < palletJsonArray.size(); i++) {
            keyFieldsMap = new LinkedHashMap<String, Object>();
            keyFieldsMap.put("REQUEST_ID", request_code);
            JSONObject palletJsonObject = palletJsonArray.getJSONObject(i);
            Boolean is_force_ready = !palletJsonObject.containsKey("is_force_ready") ? false : palletJsonObject.getBoolean("is_force_ready");//是否强制就绪
            if (is_force_ready) {
                is_force_ready = false;
            }
            palletJsonObject.remove("keyFieldsMap2");
            palletJsonObject.remove("logStationNo");
            String pallet_position_no = palletJsonObject.getString("pallet_position_no");
            String pallet_no = palletJsonObject.getString("pallet_no");
            String palletStatusStr = palletJsonObject.getString("pallet_status");
            String pallet_size_type = palletJsonObject.getString("pallet_size_type");

            //监控中心日志----start
            //  JSONArray errorPalletJsonArrayForLog = new JSONArray();


            // LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
            // keyFieldsMap.put("REQUEST_ID", request_code);
            keyFieldsMap.put("MODULE", "");
            keyFieldsMap.put("STATION_NO3", "");
            keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no);
            keyFieldsMap.put("PALLET_NO", "");
            keyFieldsMap.put("CCS_PALLET_NO", pallet_no);
            keyFieldsMap.put("DETAIL", "");
            keyFieldsMap.put("ERROR", "");

            if (StringUtils.isEmpty(pallet_position_no)) {
                msg = "从中控子系统接收【托盘就绪信号】托盘位置编号（pallet_position_no）不能为空";
                palletJsonObject.put("msg", msg);
                //   errorPalletJsonArrayForLog.add(palletJsonObject);
                errorPalletJsonArray.add(palletJsonObject);
                returnResponseBody.setResponse_result(1);
                returnResponseBody.setResponse_data(msg); //JSON.toJSONString(errorPalletJsonArrayForLog)
                String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                continue;
            } else {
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
                        String palletStatus = dictionaryService.replace("pallet_state", palletBasic.getStatus() + "");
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
                                    logStationNo = thirdLayerStation.getStationNoL1();
                                    String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                                    stationNo3List.add(stationNo3ForKeyMap);

                                }
                            }
                        }
                    }
                }
                keyFieldsMap.put("STATION_NO3", stationNo3List.toArray(new String[stationNo3List.size()]));
                keyFieldsMap.put("PALLET_POSITION_NO", StringUtils.isEmpty(palletPositionNoForKeyMap) ? pallet_position_no : palletPositionNoForKeyMap);
                keyFieldsMap.put("DETAIL", detailForKeyMap);

            }


            if (StringUtils.isEmpty(palletStatusStr) && !is_force_ready) {
                msg = "从中控子系统接收【托盘就绪信号】半托标识（pallet_status）不能为空";
                palletJsonObject.put("msg", msg);
                // errorPalletJsonArrayForLog.add(palletJsonObject);
                errorPalletJsonArray.add(palletJsonObject);
                returnResponseBody.setResponse_result(6);
                returnResponseBody.setResponse_data(msg); //JSON.toJSONString(errorPalletJsonArrayForLog)
                String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                continue;
            }

            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
            if (palletPosition == null) {
                msg = "从中控子系统接收【托盘就绪信号】托盘位置编号（pallet_position_no）不存在";
                palletJsonObject.put("msg", msg);
                // errorPalletJsonArrayForLog.add(palletJsonObject);
                errorPalletJsonArray.add(palletJsonObject);
                returnResponseBody.setResponse_result(2);
                returnResponseBody.setResponse_data(msg);//JSON.toJSONString(errorPalletJsonArrayForLog)
                String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                continue;
            }

            if (StringUtils.isNotEmpty(pallet_size_type)) {
                PalletType palletType = palletTypeService.findByID(pallet_size_type);
                if (palletType == null) {
                    msg = "从中控子系统接收【接收托盘就绪】托盘类型（pallet_size_type）不存在";
                    palletJsonObject.put("msg", msg);
                    errorPalletJsonArray.add(palletJsonObject);
                    returnResponseBody.setResponse_result(9);
                    returnResponseBody.setResponse_data(msg);//JSON.toJSONString(errorPalletJsonArrayForLog)
                    String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                    continue;
                }

                String pallet_type_id = palletPosition.getPallet_type_id();
                if (!pallet_type_id.equals(pallet_size_type)) {
                    msg = "从中控子系统接收【接收托盘就绪】托盘类型（pallet_size_type）与托盘位置不匹配";
                    palletJsonObject.put("msg", msg);
                    errorPalletJsonArray.add(palletJsonObject);
                    returnResponseBody.setResponse_result(10);
                    returnResponseBody.setResponse_data(msg);//JSON.toJSONString(errorPalletJsonArrayForLog)
                    String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                    continue;
                }
            }

            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPosition.getId());
            if (palletBasic != null && palletBasic.getStatus() != 9 && !is_force_ready) {
                msg = "从中控子系统接收【托盘就绪信号】托盘位置编号（pallet_position_no）已存在托盘";
                palletJsonObject.put("msg", msg);
                //  errorPalletJsonArrayForLog.add(palletJsonObject);
                errorPalletJsonArray.add(palletJsonObject);
                returnResponseBody.setResponse_result(3);
                returnResponseBody.setResponse_data(msg);//JSON.toJSONString(errorPalletJsonArrayForLog));
                String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                continue;
            }
            if (StringUtils.isNotEmpty(pallet_no)) {
                palletBasic = palletBasicService.findByField("ccs_pallet_no", pallet_no);
                if (palletBasic != null) {
                    msg = "从中控子系统接收【托盘就绪信号】托盘编号（pallet_no）已就绪";
                    palletJsonObject.put("msg", msg);
                    //errorPalletJsonArrayForLog.add(palletJsonObject);
                    errorPalletJsonArray.add(palletJsonObject);
                    returnResponseBody.setResponse_result(8);
                    returnResponseBody.setResponse_data(msg);//JSON.toJSONString(errorPalletJsonArrayForLog));
                    String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                    continue;
                }
            }

            String systemCode = stationService.getParam("sys_code");
//            int pallet_status = StringUtils.getIntegerValue(palletStatusStr);
//            if (!(pallet_status == 0 || pallet_status == 1)) {
            //bug6186 修改，当pallet_status录入：1.1时，打印日志不准确
            if (!("0".equals(palletStatusStr) || "1".equals(palletStatusStr)) && !is_force_ready) {
                msg = "从中控子系统接收【托盘就绪信号】半托标识（pallet_status）错误，必须是0（空托）或1（半托）";
                if ("zlzkgqg_fj".equals(systemCode)) {
                    msg = "从中控子系统接收【托盘就绪信号】半托标识（pallet_status）错误，必须是1（空托）或2（半托）";
                }
                palletJsonObject.put("msg", msg);
                //  errorPalletJsonArrayForLog.add(palletJsonObject);
                errorPalletJsonArray.add(palletJsonObject);
                returnResponseBody.setResponse_result(7);
                returnResponseBody.setResponse_data(msg);//JSON.toJSONString(errorPalletJsonArrayForLog));
                String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                continue;
            }

            if ("1".equals(palletStatusStr) && StringUtils.isEmpty(pallet_no) && !is_force_ready) {
                msg = "从中控子系统接收【接收托盘就绪】半托标识为1（半托），则托盘编号不能为空";
                if ("zlzkgqg_fj".equals(systemCode)) {
                    msg = "从中控子系统接收【接收托盘就绪】半托标识为2（半托），则托盘编号不能为空";
                }
                palletJsonObject.put("msg", msg);
                // errorPalletJsonArrayForLog.add(palletJsonObject);
                errorPalletJsonArray.add(palletJsonObject);
                returnResponseBody.setResponse_result(7);
                returnResponseBody.setResponse_data(msg);//JSON.toJSONString(errorPalletJsonArrayForLog));
                String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                continue;
            }

            if ("1".equals(palletStatusStr) && StringUtils.isNotEmpty(pallet_no) && !is_force_ready) {
                PalletHalfBasic palletHalfBasic = palletHalfBasicService.findByField("ccs_pallet_no", pallet_no);
                if (palletHalfBasic == null) {
                    msg = "从中控子系统接收【托盘就绪信号】托盘编号（pallet_no）在半托缓存区不存在";
                    palletJsonObject.put("msg", msg);
                    // errorPalletJsonArrayForLog.add(palletJsonObject);
                    errorPalletJsonArray.add(palletJsonObject);
                    returnResponseBody.setResponse_result(7);
                    returnResponseBody.setResponse_data(msg);//JSON.toJSONString(errorPalletJsonArrayForLog));
                    String responseDataStr = JSON.toJSONString(returnResponseBody, SerializerFeature.WriteMapNullValue);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr + responseDataStr, keyFieldsMap));
                    continue;
                }
            }
            keyFieldsMap.put("logStationNo", logStationNo);
            logMap.put(pallet_position_no, keyFieldsMap);
            //监控中心日志----end
            msg = "从中控子系统接收【托盘就绪信号】接收成功";
            palletJsonObject.put("msg", msg);
            successPalletJsonArray.add(palletJsonObject);
        }
        if (successPalletJsonArray.size() == 0) {
            msg = "全部验证失败";
            // returnResponseBody.setResponse_result(1);
            requestData.put("pallets", successPalletJsonArray);
            returnResponseBody.setResponse_data(errorPalletJsonArray);
        } else {
            // returnResponseBody.setResponse_result(0);
            requestData.put("pallets", successPalletJsonArray);
            jsonObject.put("request_data", requestData);
        }
        return returnResponseBody;
    }

    /**
     *
     * @param jsonObject
     * @param logMap
     * @param logStationNo
     * @param palletFlag     托盘就绪类型   1更换托盘触发，2呼叫托盘触发，3接收托盘就绪触发
     * @return
     */
    public IicpResponseBody process(JSONObject jsonObject, Map<String, LinkedHashMap<String, Object>> logMap, String logStationNo,String palletFlag) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");

        String request_code = jsonObject.getString("request_code");
        Date returnDate = new Date();
        String returnDateStr = sdf.format(returnDate);
        String msg = "成功接收托盘就绪";

        IicpResponseBody returnResponseBody = new IicpResponseBody(request_code, returnDateStr, 0, "", msg);
        returnResponseBody.setResponse_time(returnDateStr);
        returnResponseBody.setStationNo1(logStationNo);
        returnResponseBody.setResponse_result(0);
        JSONObject requestData = jsonObject.getJSONObject("request_data");
        Map<String, Object> logHashMap = new HashMap<>();
        logHashMap.put("requestData", requestData.toJSONString());

        JSONArray palletJsonArray = requestData.getJSONArray("pallets");
        String pallet_position_no1 = palletJsonArray.getJSONObject(0).getString("pallet_position_no");
        String parentId = "";
        int sortingStrategyId = 0;
        List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", pallet_position_no1);
        if (!stationPalletRelationList.isEmpty()) {
            String stationId = stationPalletRelationList.get(0).getStationId();
            Station station = stationService.getStationByNo(stationId);
            parentId = station.getParentId();
            logStationNo = station.getStationNoL1();
            sortingStrategyId = station.getSortingStrategyOfSortingType();
        }
        log.debug(logService.formatMap("接收空托盘就绪----开始", logStationNo, null, null));

        List<Map<String, Object>> list = new ArrayList<>();
        long time = System.currentTimeMillis();
        log.debug(logService.formatMap("接收空托盘就绪----遍历托盘开始", logStationNo, null, logHashMap));
		String pallet_position_no = "";
        String pallet_no = "";
        String ccs_pallet_no = "";
        String pallet_state = "";
        String statusMsg = "未就绪";
        //(12)声明“二级工位编号”变量。
        String secondStationNo = "";
        for (int i = 0; i < palletJsonArray.size(); i++) {
            time++;
            JSONObject palletJsonObject = palletJsonArray.getJSONObject(i);
            pallet_position_no = palletJsonObject.getString("pallet_position_no");
            //①　获取“三级工位编号”。根据“托盘位置编号”从“工位托盘关系表”获取“三级工位编号”。
            StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_position_no);
            String threeStationNo = stationPalletRelation.getStationId();

            //②　获取“三级工位实体”。根据“三级工位编号”调用“BaseService”类中的“getStationByNo”方法获取工位信息
            Station station = stationService.getStationByNo(threeStationNo);

            //③　将“三级工位实体”的“上级工位编号”赋值给“二级工位编号”变量。
            secondStationNo = station.getParentId();
            /**2024.1.6 新增逻辑
             * 获取托盘列表中当前托盘的“是否强制就绪”的值是否为“true”，如果是“true”，首先需要数据预处理，在执行原先逻辑，否则不进行数据预处理。
             * (1)	数据预处理。
             * 删除托盘更换异常重发。从“发送失败报文记录表”获取“业务主键”为空，
             * “待发送内容”模糊搜索“"pallet_position_no":"{托盘位置编号}"”字符串的数据列表，进行遍历删除对于数据。
             * 迁移托盘数据。调用“处理托盘数据公共方法”。
             * 2024/1/8  取消此逻辑
             */
            /*Boolean is_force_ready = palletJsonObject.getBoolean("is_force_ready");//是否强制就绪
            if (is_force_ready){
                sendFailureMessagesService.deleteByBusinessKeyAndPendingContent(pallet_position_no);
                palletToBeChanged.handlePalletToBeChangedData(pallet_position_no);
            }*/
            //获取托盘位置信息
            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
		    pallet_state = palletPosition.getPallet_state()==0?"已禁用":"已启用";
            //获取托盘类型信息
            PalletType palletType = palletTypeService.findByID(palletPosition.getPallet_type_id());

            ccs_pallet_no = palletJsonObject.getString("pallet_no");
            int pallet_status = StringUtils.getIntegerValue(palletJsonObject.get("pallet_status"));

            String systemCode = stationService.getParam("sys_code");


            String partTypes = palletType.getPart_types();//可放置工件尺寸类型
            Integer isVirtual = palletType.getIs_virtual();//是否虚拟托盘
            Integer palletStrategy = palletPosition.getPallet_strategy();//码盘策略
            Integer put_part_type = palletPosition.getPut_part_type();//放置工件方式 1：凌空固定高度放置工件，2：凌空计算最小高度放置工件，3：按当前垛高度放置工件
            double suckerFixedHeight = palletPosition.getSucker_fixed_height();//端拾器固定释放高度
            double suckerMaxHeight = palletPosition.getSucker_max_height();//端拾器动态最大释放高度
            Integer is_mixed = palletPosition.getIs_mixed();//是否混码

            //如果是虚拟托盘并且托盘所属2级工位不是空，那么根据二级工位从“虚拟托盘基础信息表”中查询状态是1进行中的数据按时间正序，如果数据大于一条，那么将时间早的那几条全部删除只留最后一条
            if (isVirtual == 1 && StringUtils.isNotEmpty(parentId)) {
                virtualPalletsService.updateStatusByStationNoAndStatus(parentId, 1);
                // if (!virNos.isEmpty()) {
                //     for (int j = 0; j < virNos.size(); j++) {
                //         Map<String, Object> map = virNos.get(j);
                //         String id = StringUtils.getStringValue(map.get("id"));
                //         virtualPalletsService.updateStatusById(id, 2);
                //
                //     }
                // }
            }

            //(3)删除“托盘待更换表”中“拉走托盘位置ID”是对应托盘位置编号的数据。
            palletToBeChangedService.deleteByTakeAwayPalletPositionId(pallet_position_no);


            if (pallet_status == 0) {
                log.debug(logService.formatMap("接收空托盘就绪----空托", logStationNo, null, logHashMap));
                //空托
                //清除垃圾数据
                PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPosition.getId());
				if(palletBasic!=null){
                    statusMsg = DictionaryCacheService.getDicName("pallet_state",palletBasic.getStatus()+"");
                }
                if (palletBasic != null) {
                    //②　如果托盘基础表信息中的状态为“9（步进中）”，
                    // 则修改该托盘“托盘基础信息表”对应状态为1（已就绪），给中控返回就绪成功并结束处理。
                    if (palletBasic.getStatus() == 9) {
                        log.debug(logService.formatMap("接收空托盘就绪----如果托盘基础表信息中的状态为“9（步进中），将托盘基础信息表状态变成1已就绪，结束逻辑", logStationNo, null, logHashMap));
                        palletBasic.setStatus(1);
                        palletBasic.setIs_first_use(1);
                        palletBasicService.save(palletBasic);
                        returnResponseBody.setResponse_data("就绪成功");
                        return returnResponseBody;
                    }
                    log.debug(logService.formatMap("接收空托盘就绪----如果托盘基础表信息中的状态为“9（步进中），将托盘基础信息表状态变成1已就绪，结束逻辑", logStationNo, null, logHashMap));
                    //从“托盘预码放工件信息表”、“托盘已码放工件信息表”、“托盘基础信息表”中清除数据
                    log.debug(logService.formatMap("接收空托盘就绪----删除“托盘预码放工件信息表”、“托盘已码放工件信息表”、“托盘基础信息表”数据", logStationNo, null, logHashMap));
                    palletPreStackPartService.deleteByPalletBasicId(palletBasic.getId());
                    palletPostStackPartService.deleteByPalletBasicId(palletBasic.getId());
                    palletBasicService.deleteByPalletNo(palletBasic.getId());
                }


                log.debug(logService.formatMap("接收空托盘就绪----插入托盘基础表信息", logStationNo, null, logHashMap));
                //插入托盘基础表信息
                String partIntervalStr = palletPreStackPartService.getParam("part_interval");
                String vpIntervalMultiple = stationService.getParam("vp_interval_multiple");
                int partInterval = Integer.parseInt(partIntervalStr);
                double palletLength = palletType.getLength();
                double palletWidth = palletType.getWidth();
//                Double rowsd = Math.floor(palletWidth / partInterval);
//                Double columnsd = Math.floor(palletLength / partInterval);
                Double rowsd = Math.ceil(palletWidth / partInterval);
                Double columnsd = Math.ceil(palletLength / partInterval);
                if (isVirtual == 1) {//虚拟托盘
                    partInterval = partInterval * Integer.parseInt(vpIntervalMultiple);
                }
                PalletBasic savePalletBasic = new PalletBasic();
                if (isVirtual == 1) {//虚拟托盘
                    pallet_no = "PV" + sdfsss.format(new Date(time));
                } else {//实际托盘
                    pallet_no = "PA" + sdfsss.format(new Date(time));
                }
                //填充关键字----start
//                logMap.get(palletPosition.getId()).put("PALLET_NO", pallet_no);
                //填充关键字----end
                savePalletBasic.setId(pallet_no);
                savePalletBasic.setPallet_no(pallet_no);
                savePalletBasic.setCcs_pallet_no(ccs_pallet_no);
                savePalletBasic.setPallet_position_id(palletPosition.getId());
                savePalletBasic.setPallet_type_id(palletType.getId());
                savePalletBasic.setPalletized_weight(0);
                savePalletBasic.setPalletized_qty(0);
                savePalletBasic.setIs_pre_palletized(0);
                savePalletBasic.setPre_qty(0);
                savePalletBasic.setStatus(1);
                if (StringUtils.isEmpty(partTypes)) {
                    List<Map<String, Object>> stationByPallePositionId = stationPalletRelationService.findStationByPallePositionId(palletPosition.getId());
                    for (int j = 0; j < stationByPallePositionId.size(); j++) {
                        Map<String, Object> map = stationByPallePositionId.get(i);
                        String station_id = map.get("station_id").toString();
                        Station stationByNo = palletPositionService.getStationByNo(station_id);
                        String[] split = stationByNo.getPartSizeTypeNos().split(",");
                        for (int k = 0; k < split.length; k++) {
                            String s = split[k];
                            if (!partTypes.contains(s)) {
                                partTypes += s + ",";
                            }
                        }

                    }
                    if (!StringUtils.isEmpty(partTypes)) {
                        partTypes = partTypes.substring(0, partTypes.length() - 1);
                    }
                }

                savePalletBasic.setPart_types(partTypes);
                savePalletBasic.setPart_flow(palletPosition.getPart_flow());
                savePalletBasic.setIs_mixed(is_mixed);
                savePalletBasic.setPart_interval(partInterval);
                savePalletBasic.setIs_full(0);
                savePalletBasic.setPallet_strategy(palletPosition.getPallet_strategy());
                savePalletBasic.setPut_part_type(palletPosition.getPut_part_type());
                savePalletBasic.setSucker_fixed_height(palletPosition.getSucker_fixed_height());
                savePalletBasic.setPallet_usage(0);
                savePalletBasic.setIs_first_use(0);
                savePalletBasic.setSucker_max_height(palletPosition.getSucker_max_height());

                savePalletBasic.setPallet_grid_rows(rowsd.intValue());
                savePalletBasic.setPallet_grid_columns(columnsd.intValue());
                savePalletBasic.setEmpty_grid_rate(1);
                savePalletBasic.setIs_first_use(1);
                palletBasicService.save(savePalletBasic);

                //获取当前托盘下所有子托盘数据
                List<PalletPosition> palletPositions = palletPositionService.findListByField("parent_position_id", palletPosition.getId());
                if (!palletPositions.isEmpty()) {
                    log.debug(logService.formatMap("接收空托盘就绪----如果有子托盘向托盘基础信息表插入所有子托盘数据", logStationNo, null, logHashMap));
                    time++;
                    for (PalletPosition position : palletPositions) {
                        time++;
                        PalletType sonPalletType = palletTypeService.findByID(position.getPallet_type_id());
                        String son_pallet_no = "";
                        if (isVirtual == 1) {//虚拟托盘
                            son_pallet_no = "PV" + sdfsss.format(new Date(time));
                        } else {//实际托盘
                            son_pallet_no = "PA" + sdfsss.format(new Date(time));
                        }
                        PalletBasic sonPalletBasic = new PalletBasic();
                        sonPalletBasic.setId(son_pallet_no);
                        sonPalletBasic.setPallet_no(son_pallet_no);
                        sonPalletBasic.setPallet_position_id(position.getId());
                        sonPalletBasic.setPallet_type_id(sonPalletType.getId());
                        sonPalletBasic.setPart_types(sonPalletType.getPart_types());
                        sonPalletBasic.setStatus(1);
                        sonPalletBasic.setIs_first_use(1);
                        palletBasicService.save(sonPalletBasic);
                    }
                }

                //虚拟托盘调用返回第一个可分拣工件的信息
                if (isVirtual == 1) {
                    log.debug(logService.formatMap("接收空托盘就绪----虚拟托盘调用返回第一个可分拣工件的信息", logStationNo, null, logHashMap));
                    returnFirstSortingPartInfo(palletPosition);
                }
                /**
                 * ⑥　如果“三级工位实体”的“分拣策略”为“8：考虑托盘偏载的分拣码盘”，则异步调用“钢板就位时：考虑托盘偏载的分拣码盘”。
                 * 入参：三级工位编号为空字符串，托盘基础表信息（托盘基础信息实体），任务编号为空字符串。
                 */
                IicpResponseBody iicpResponseBody = new IicpResponseBody();
                if (station.getSortingStrategy() == 8) {
                    new Thread(() ->{
                        try {
                            Thread.sleep(1000);
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }
                        sortingStrategy8.planPartIntoNewPallet(savePalletBasic, null, "", iicpResponseBody);
                    }).start();
                }
            } else {//半托
                log.debug(logService.formatMap("接收空托盘就绪----半托", logStationNo, null, null));
                //  Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                //  keyFieldsMap.put("PALLET_PART", palletPositionService.getPalletPart(palletPosition.getId(),"","",0));
                //清除垃圾数据
                PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPosition.getId());
				if (palletBasic != null) {
					statusMsg = DictionaryCacheService.getDicName("pallet_state",palletBasic.getStatus()+"");
                    //    keyFieldsMap.put("PALLET_NO", palletBasic.getPallet_no());
                    //从“托盘预码放工件信息表”、“托盘已码放工件信息表”、“托盘基础信息表”中清除数据
                    palletPreStackPartService.deleteByPalletBasicId(palletBasic.getId());
                    palletPostStackPartService.deleteByPalletBasicId(palletBasic.getId());
                    palletBasicService.delete(palletBasic.getId());
                }
                //获取半托的历史位置id
                PalletHalfBasic palletHalfBasic = palletHalfBasicService.findByField("ccs_pallet_no", ccs_pallet_no);
                //从历史表中，将该托盘的信息迁移到当前就绪托盘中
                //插入“托盘基础信息表”
                PalletBasic savePalletBasic = new PalletBasic();
                if (palletHalfBasic != null) {
                    double partInterval = Double.parseDouble(palletPreStackPartService.getParam("part_interval"));
                    //获取托盘长宽
                    List<Map<String, Object>> pallets = palletPositionService.findPalletById(palletPosition.getId());
                    Double length = StringUtils.getDoubleValue(pallets.get(0).get("length"));
                    Double width = StringUtils.getDoubleValue(pallets.get(0).get("width"));
                    double row = Math.ceil(width / partInterval);
                    double col = Math.ceil(length / partInterval);
                    // BigDecimal bigDecimal = new BigDecimal(row);
                    // row = bigDecimal.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();
                    // BigDecimal bigDecima2 = new BigDecimal(col);
                    // col = bigDecima2.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();
                    //填充关键字----start
//                    logMap.get(palletPosition.getId()).put("PALLET_NO", palletHalfBasic.getPallet_no());
                    //填充关键字----end

					pallet_no = palletHalfBasic.getPallet_no();
                    ccs_pallet_no = palletHalfBasic.getCcs_pallet_no();
                    savePalletBasic.setId(palletHalfBasic.getId());
                    savePalletBasic.setPallet_no(palletHalfBasic.getPallet_no());
                    savePalletBasic.setStart_time(palletHalfBasic.getStart_time());
                    savePalletBasic.setEnd_time(palletHalfBasic.getEnd_time());
                    savePalletBasic.setCcs_pallet_no(palletHalfBasic.getCcs_pallet_no());
                    savePalletBasic.setPallet_position_id(palletPosition.getId());
                    savePalletBasic.setPallet_type_id(palletHalfBasic.getPallet_type_id());
                    savePalletBasic.setPre_qty(palletHalfBasic.getPre_qty());
                    savePalletBasic.setPre_weight(palletHalfBasic.getPre_weight());
                    savePalletBasic.setEmpty_grid_rate(palletHalfBasic.getEmpty_grid_rate());
                    savePalletBasic.setPalletized_weight(palletHalfBasic.getPalletized_weight());
                    savePalletBasic.setPalletized_qty(palletHalfBasic.getPalletized_qty());
                    savePalletBasic.setIs_pre_palletized(palletHalfBasic.getIs_pre_palletized());
                    savePalletBasic.setStatus(1); //将就绪状态改为“已就绪（1）”
                    savePalletBasic.setPart_types(palletHalfBasic.getPart_types());
                    savePalletBasic.setPart_flow(palletHalfBasic.getPart_flow());
//                    savePalletBasic.setGrid_data_id(palletHalfBasic.getGrid_data_id());
                    savePalletBasic.setIs_mixed(palletHalfBasic.getIs_mixed());
                    /**
                     * 2023/12/16新修改逻辑：虚拟托盘工件安全距离为：安全距离×虚拟托盘工件间安全距离倍数
                     */
                    if (isVirtual == 1) {//虚拟托盘
                        String vpIntervalMultiple = stationService.getParam("vp_interval_multiple");
                        savePalletBasic.setPart_interval(palletHalfBasic.getPart_interval() * Integer.parseInt(vpIntervalMultiple));
                    } else {//实物托盘
                        savePalletBasic.setPart_interval(palletHalfBasic.getPart_interval());
                    }
                    savePalletBasic.setPallet_grid_rows((int) row);
                    savePalletBasic.setPallet_grid_columns((int) col);
                    savePalletBasic.setIs_full(0);
                    savePalletBasic.setPallet_strategy(palletHalfBasic.getPallet_strategy());
                    savePalletBasic.setPut_part_type(palletHalfBasic.getPut_part_type());
                    savePalletBasic.setSucker_fixed_height(palletHalfBasic.getSucker_fixed_height());
                    savePalletBasic.setIs_first_use(1);
                    savePalletBasic.setPallet_usage(palletHalfBasic.getPallet_usage());
                    savePalletBasic.setSucker_max_height(palletHalfBasic.getSucker_max_height());

                    palletBasicService.save(savePalletBasic);
                    palletHalfBasicService.delete(palletHalfBasic.getId());

                    //获取当前托盘下所有子托盘数据
                    List<PalletPosition> palletPositions = palletPositionService.findListByField("parent_position_id", palletPosition.getId());
                    if (!palletPositions.isEmpty()) {
                        time++;
                        for (PalletPosition position : palletPositions) {
                            time++;
                            long newTime = System.currentTimeMillis();
                            PalletType sonPalletType = palletTypeService.findByID(position.getPallet_type_id());
                            String son_pallet_no = "";
                            if (isVirtual == 1) {//虚拟托盘
                                son_pallet_no = "PV" + sdfsss.format(new Date(time));
                            } else {//实际托盘
                                son_pallet_no = "PA" + sdfsss.format(new Date(time));
                            }
                            PalletBasic sonPalletBasic = new PalletBasic();
                            sonPalletBasic.setId(son_pallet_no);
                            sonPalletBasic.setPallet_no(son_pallet_no);
                            sonPalletBasic.setPallet_position_id(position.getId());
                            sonPalletBasic.setPallet_type_id(sonPalletType.getId());
                            sonPalletBasic.setPart_types(sonPalletType.getPart_types());
                            sonPalletBasic.setStatus(1);
                            sonPalletBasic.setIs_first_use(1);
                            palletBasicService.save(sonPalletBasic);
                        }
                    }
                }
                String part_model = "";
                // PalletBasic newPalletBasic = palletBasicService.findByField("pallet_position_id",
                //         palletPosition.getId());
                PalletBasic newPalletBasic = savePalletBasic;
                //插入“托盘已码放工件信息表”
                List<PalletHalfPostStackPart> palletHalfPostStackPartsList =
                        palletHalfPostStackPartService.findListByField("pallet_basic_id", palletHalfBasic.getId());
                if (palletHalfPostStackPartsList != null && palletHalfPostStackPartsList.size() > 0) {
                    for (PalletHalfPostStackPart phpsp : palletHalfPostStackPartsList) {
                        PalletPostStackPart savePalletPostStackPart = new PalletPostStackPart();
                        savePalletPostStackPart.setId(phpsp.getId());
                        savePalletPostStackPart.setPallet_basic_id(newPalletBasic.getId());
                        savePalletPostStackPart.setArea_no(phpsp.getArea_no());
                        savePalletPostStackPart.setPart_position_no(phpsp.getPart_position_no());
                        savePalletPostStackPart.setFirst_grid_column(phpsp.getFirst_grid_column());
                        savePalletPostStackPart.setFirst_grid_row(phpsp.getFirst_grid_row());
                        savePalletPostStackPart.setPart_model(phpsp.getPart_model());
                        savePalletPostStackPart.setPlace_angle(phpsp.getPlace_angle());
                        savePalletPostStackPart.setPalletized_qty(phpsp.getPalletized_qty());
                        savePalletPostStackPart.setPalletized_height(phpsp.getPalletized_height());
                        savePalletPostStackPart.setPre_palletized_height(phpsp.getPre_palletized_height());
                        savePalletPostStackPart.setPre_palletized_qty(phpsp.getPre_palletized_qty());
                        savePalletPostStackPart.setThickness(phpsp.getThickness());
                        savePalletPostStackPart.setWeight(phpsp.getWeight());
                        savePalletPostStackPart.setStatus(phpsp.getStatus());
                        savePalletPostStackPart.setIs_full(phpsp.getIs_full());
                        savePalletPostStackPart.setIs_pre_full(phpsp.getIs_pre_full());
                        savePalletPostStackPart.setPre_start_time(phpsp.getPre_start_time());
                        savePalletPostStackPart.setPre_end_time(phpsp.getPre_end_time());
                        savePalletPostStackPart.setPalletized_start_time(phpsp.getPalletized_start_time());
                        savePalletPostStackPart.setPalletized_end_time(phpsp.getPalletized_end_time());
                        palletPostStackPartService.save(savePalletPostStackPart);
                        palletHalfPostStackPartService.delete(phpsp.getId());
                    }
                }
/*                keyFieldsMap.put("PART_MODEL", part_model);
                log.info(logService.formatMap("从中控子系统接收【托盘就绪信号】就绪托盘已有工件", logStationNo, "", keyFieldsMap));*/
                //插入“托盘预码放工件信息表”
                List<PalletHalfPreStackPart> palletHalfPreStackPartList =
                        palletHalfPreStackPartService.findListByField("pallet_basic_id", palletHalfBasic.getId());
                if (palletHalfPreStackPartList != null && palletHalfPreStackPartList.size() > 0) {
                    for (PalletHalfPreStackPart phpsp : palletHalfPreStackPartList) {
                        PalletPreStackPart savePalletPreStackPart = new PalletPreStackPart();
                        savePalletPreStackPart.setId(phpsp.getId());
                        savePalletPreStackPart.setPallet_basic_id(newPalletBasic.getId());
                        savePalletPreStackPart.setArea_no(phpsp.getArea_no());
                        savePalletPreStackPart.setPart_position_no(phpsp.getPart_position_no());
                        savePalletPreStackPart.setFirst_grid_row(phpsp.getFirst_grid_row());
                        savePalletPreStackPart.setFirst_grid_column(phpsp.getFirst_grid_column());
                        savePalletPreStackPart.setPart_model(phpsp.getPart_model());
                        savePalletPreStackPart.setPlace_angle(phpsp.getPlace_angle());
                        savePalletPreStackPart.setPallet_length(phpsp.getPallet_length());
                        savePalletPreStackPart.setPallet_width(phpsp.getPallet_width());
                        savePalletPreStackPart.setArea_rows(phpsp.getArea_rows());
                        savePalletPreStackPart.setArea_cols(phpsp.getArea_cols());
                        savePalletPreStackPart.setIs_over_row(phpsp.getIs_over_row());
                        savePalletPreStackPart.setIs_over_col(phpsp.getIs_over_col());
                        savePalletPreStackPart.setLeft_top_x(phpsp.getLeft_top_x());
                        savePalletPreStackPart.setLeft_top_y(phpsp.getLeft_top_y());
                        savePalletPreStackPart.setFirst_grid_x(phpsp.getFirst_grid_x());
                        savePalletPreStackPart.setFirst_grid_y(phpsp.getFirst_grid_y());
                        savePalletPreStackPart.setPut_x(phpsp.getPut_x());
                        savePalletPreStackPart.setPut_y(phpsp.getPut_y());
                        savePalletPreStackPart.setPut_height(phpsp.getPut_height());
                        savePalletPreStackPart.setPut_rotation_angle(phpsp.getPut_rotation_angle());
                        savePalletPreStackPart.setPut_rotation_angle2(phpsp.getPut_rotation_angle2());
                        savePalletPreStackPart.setPut_x2(phpsp.getPut_x2());
                        savePalletPreStackPart.setPut_y2(phpsp.getPut_y2());
                        palletPreStackPartService.save(savePalletPreStackPart);
                        palletHalfPreStackPartService.delete(phpsp.getId());
                    }
                }
            }
            //调用“托盘就位时按需规划分拣”公共方法
            if (isVirtual == 1) {//虚拟托盘
                log.debug(logService.formatMap("接收空托盘就绪----虚拟托盘调用“托盘就位时按需规划分拣”公共方法", logStationNo, null, logHashMap));
                PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPosition.getId());
                onDemandPlaningSorting(palletPosition, palletBasic, palletType);
            } else {
                if (sortingStrategyId >= 50) {
                    log.debug(logService.formatMap("接收空托盘就绪----实际托盘调用“托盘就位时按需规划分拣”公共方法", logStationNo, null, logHashMap));
                    palletBasicService.flush();
                    PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPosition.getId());
                    onDemandPlaningSorting(palletPosition, palletBasic, palletType);
                }
            }

            //    就绪成功删除“发送失败报文记录表”中对应托盘数据
            // if (isVirtual != 1) {//实际托盘
            List<SendFailureMessages> sendFailureMessagesList = sendFailureMessagesService.findListByField("interface_id", "1108");
            if (!sendFailureMessagesList.isEmpty()) {
                log.debug(logService.formatMap("接收空托盘就绪----删除异常重发表", logStationNo, null, logHashMap));
                for (SendFailureMessages sendFailureMessages : sendFailureMessagesList) {
                    String pending_content = sendFailureMessages.getPending_content();
                    JSONObject json = JSON.parseObject(pending_content);
                    JSONObject request_data1 = json.getJSONObject("request_data");
                    JSONArray take_away_pallets1 = request_data1.getJSONArray("take_away_pallets");
                    boolean flag = false;
                    for (int j = 0; j < take_away_pallets1.size(); j++) {
                        JSONObject object = take_away_pallets1.getJSONObject(j);
                        String palletPositionNo = object.getString("pallet_position_no");
                        if (palletPositionNo.equals(pallet_position_no)) {
                            sendFailureMessagesService.delete(sendFailureMessages.getId());
                            flag = true;
                            break;
                        }

                    }
                    if (flag) continue;
                    JSONArray back_pallets = request_data1.getJSONArray("back_pallets");
                    for (int j = 0; j < back_pallets.size(); j++) {
                        JSONObject object = back_pallets.getJSONObject(j);
                        String palletPositionNo = object.getString("back_pallet_position_no");
                        if (palletPositionNo.equals(pallet_position_no)) {
                            sendFailureMessagesService.delete(sendFailureMessages.getId());
                            break;
                        }

                    }

                }
            }

            // }

            /**
             * (8)处理“托盘已呼叫表”数据。如果上面获取的托盘位置中的“柔性托盘位置组”属性不为空，则执行一下逻辑：
             */
            String flexible_position_group = palletPosition.getFlexible_position_group();
            if (StringUtils.isNotEmpty(flexible_position_group)) {
                //①　获取“当前就绪托盘的柔性点位情况”。将“柔性托盘位置组”属性值，根据“:”拆分，获取“:”之前的柔性点位组和“:”之后的柔性点位占位情况。
                String[] split = flexible_position_group.split(":");
                String position_group = split[0];//柔性托盘位置
                String occupy = split[1];//柔性点位占位情况
                //②　获取“柔性已呼叫托盘列表”。根据“柔性托盘位置组”从“托盘已呼叫表”获取相关数据。
                List<Map<String, Object>> likePalletDelivered = palletDeliveredService.findLikePalletDelivered(position_group);
                /**
                 * ③　遍历“柔性已呼叫托盘列表”执行以下逻辑：
                 * 获取“已呼叫柔性托盘占位情况”。将当前托盘“柔性托盘位置组”属性值，根据“:”拆分，获取“:”之前的柔性点位组和“:”之后的柔性点位占位情况。
                 *
                 * 根据“当前就绪托盘的柔性点位情况”和当前托盘的“已呼叫柔性托盘占位情况”做“与”关系，如果结果不为0，则根据主键从”托盘已呼叫表”中删除相关数据。
                 */
                for (Map<String, Object> map : likePalletDelivered) {
                    String flexiblePositionGroup = StringUtils.getStringValue(map.get("flexible_position_group"));
                    String[] strings = flexiblePositionGroup.split(":");
                    String occupied = strings[1];
                    long valueFlexiblePositionGroupSuffixL = Long.parseLong(occupy, 2);
                    long flexiblePositionGroupSuffixL = Long.parseLong(occupied, 2);
                    if ((valueFlexiblePositionGroupSuffixL & flexiblePositionGroupSuffixL) != 0) {
                        String id = StringUtils.getStringValue(map.get("id"));
                        palletDeliveredService.delete(id);
                    }
                }
            }

            //清理托盘位置对应三级工位returnPart的redis数据
            for(StationPalletRelation spr:stationPalletRelationList){
                if(pallet_position_no.equals(spr.getPalletPositionId())){
                    //清理返回工件信息的redis，key为“iicpWeb:{“二级工位编号”变量}:returnPartInfo:{“三级工位实体”的“工位编号”}*”
                    redisService.delPrefix("iicpWeb:"+secondStationNo+":returnPartInfo:"+spr.getStationId()+":*");
                }
            }
        }

        Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
        keyMap.put("MODULE", "托盘记录");
        keyMap.put("PALLET_POSITION_NO", pallet_position_no);
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
        if (palletPosition != null) {
            String palletPositionNoForKeyMap = palletPosition.getPallet_position_no() + ", " + palletPosition.getPallet_short_name();
            keyMap.put("PALLET_POSITION_NO", palletPositionNoForKeyMap);
        }
        keyMap.put("PALLET_NO", pallet_no);
        keyMap.put("CCS_PALLET_NO", ccs_pallet_no);
        String palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_no,keyMap,"托盘就绪前的状态["+pallet_state+"],托盘就绪前的就绪状态["+statusMsg+"]");
        keyMap.put("PALLET_DETAIL", palletDetailStr);
        keyMap.put("ACTION_VIEW_PALLET_PART",1);
        String changePalletType = palletBasicService.getParam("change_pallet_type");
        if ("1".equals(changePalletType)){
            if (palletFlag.equals("1")){
                msg = "人工点击【更换托盘】按钮，不调用接口，系统内模拟托盘就绪信号";
            }else {
                msg = "人工点击【呼叫托盘】按钮，不调用接口，系统内模拟托盘就绪信号";
            }
            log.info(logService.formatMap(msg, logStationNo, null, keyMap));
        }



        //(13)设置redis中key为：“iicpWeb:{“二级工位编号”变量}:jointGrab:2:newReadyPalletNo”，值为：托盘位置编号。
        redisService.set(Global.redis_stationPallet+secondStationNo+":jointGrab:2:newReadyPalletNo",pallet_position_no,0);

        return returnResponseBody;
    }

    private Map<String, String> returnFirstSortingPartInfo(PalletPosition palletPosition) {
        Map<String, String> returnMap = new HashMap<>();
        returnMap.put("code", "0");
        returnMap.put("msg", "成功");

        List<Map<String, Object>> stationsList = palletPositionService.getStationByPalletPositionId(palletPosition.getId());
        if (stationsList == null || stationsList.size() == 0) {
            returnMap.put("code", "1");
            returnMap.put("msg", "未获取到工位信息");
            return returnMap;
        }
        int layerOneStationType = StringUtils.getIntegerValue(stationsList.get(0).get("station_type"));
        String layerTwoStationNo = StringUtils.getStringValue(stationsList.get(0).get("station_no"));
        if (Global.stationType_1201 != layerOneStationType) {
            returnMap.put("code", "2");
            returnMap.put("msg", "一级工位不是1201，直接退出");
            return returnMap;
        }
        List<Map<String, Object>> tasks = receiveTaskService.getTaskByStationNoAndTaskStatus(layerTwoStationNo, 1);
        if (tasks == null || tasks.size() == 0) {
            returnMap.put("code", "3");
            returnMap.put("msg", "二级工位[" + layerTwoStationNo + "]没有执行中的任务，直接退出");
            return returnMap;
        }
        Station secondLayerStation = receiveTaskService.getStationByNo(layerTwoStationNo);
        String casingModel = StringUtils.getStringValue(tasks.get(0).get("casing_model"));
        returnPartService.invokeReturnPart(secondLayerStation, null, null, palletPosition.getPallet_position_no(), casingModel,null);

        return returnMap;
    }

    public static void main(String[] args) {
        int a = -7;// -110  -111   111111001
        int b = 2; //10
        System.out.println(a & b);
    }

    public Map<String, String> onDemandPlaningSorting(PalletPosition palletPosition, PalletBasic palletBasic,
                                                      PalletType palletType) {
        Map<String, String> returnMap = new HashMap<>();
        returnMap.put("code", "0");
        returnMap.put("msg", "成功");
        if (palletPosition == null) {
            returnMap.put("code", "1");
            returnMap.put("msg", "托盘位置信息不能为空");
            return returnMap;
        }
        if (palletBasic == null) {
            returnMap.put("code", "2");
            returnMap.put("msg", "托盘基础信息不能为空");
            return returnMap;
        }
        //获取托盘类型信息
        if (palletType == null) {
            returnMap.put("code", "3");
            returnMap.put("msg", "托盘类型信息不能为空");
            return returnMap;
        }
//        int isVirtual = palletType.getIs_virtual();
//        if (isVirtual != 1) {
//            returnMap.put("code", "4");
//            returnMap.put("msg", "不是虚拟托盘");
//            return returnMap;
//        }
        //获取码盘工位的一级工位
        List<Map<String, Object>> stationsList = palletPositionService.getStationByPalletPositionId(palletPosition.getId());
        if (stationsList == null || stationsList.size() == 0) {
            returnMap.put("code", "5");
            returnMap.put("msg", "未获取到码盘一级工位");
            return returnMap;
        }
        String palletStationNo = StringUtils.getStringValue(stationsList.get(0).get("layer_one_no"));
        Station layerThreeSortingStation = stationService.findByField("stackStationNo", palletStationNo);
        if (layerThreeSortingStation == null) {
            returnMap.put("code", "6");
            returnMap.put("msg", "未获取到分拣三级工位");
            return returnMap;
        }
        Station useStation = stationService.getStationByNo(layerThreeSortingStation.getStationNo());
        if (useStation == null) {
            returnMap.put("code", "7");
            returnMap.put("msg", "调取缓存数据通用方法，获取一级工位对于的分拣策略失败");
            return returnMap;
        }
        int sortingStrategy = useStation.getSortingStrategy();
        if (sortingStrategy < 50) {
            returnMap.put("code", "8");
            returnMap.put("msg", "不是按需分拣");
            return returnMap;
        }
        String layerTwoStationNo = useStation.getParentId();
        List<Map<String, Object>> tasks = receiveTaskService.getTaskByStationNoAndTaskStatus(layerTwoStationNo, 1);
        if (tasks == null || tasks.size() == 0) {
            returnMap.put("code", "9");
            returnMap.put("msg", "二级工位[" + layerTwoStationNo + "]没有执行中的任务，直接退出");
            return returnMap;
        }
//        String palletPositionNo = palletPosition.getPallet_position_no();
//        String palletNo = palletBasic.getPallet_no();
//        String casingModel = StringUtils.getStringValue(tasks.get(0).get("casing_model"));
//        String taskNo = StringUtils.getStringValue(tasks.get(0).get("task_no"));
        sortingStrategyService.execute("", palletBasic.getPallet_no(), "");
        return returnMap;
    }


}
