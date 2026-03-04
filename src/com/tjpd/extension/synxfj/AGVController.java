package com.tjpd.extension.synxfj;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.SynxCallPalletTemp.domain.SynxCallPalletTemp;
import com.tjpd.SynxCallPalletTemp.service.SynxCallPalletTempService;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.*;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.plc.kepserverConnector.UtgardToKepserver;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.BoundListOperations;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Controller
@RequestMapping("")
public class AGVController {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(AGVController.class);
    private final LogService logService = new LogService();
    @Autowired
    private RedisService redisService;
    @Autowired
    private SteelPlatesFeedingService steelPlatesFeedingService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private PrintPalletContentService printPalletContentService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private SynxCallPalletTempService syanxCallPalletTempService;


    public static void main(String[] args) {
        String process_route=  "分拣打磨-123入库";
        int indexOf = process_route.indexOf("分拣打磨")+4;
        String substring = process_route.substring(indexOf);
        String s3 = substring.replaceAll("[^\u4e00-\u9fa5]", "");
        System.out.println(s3);
    }

    @RequestMapping("/redisTest.do")
    @ResponseBody
    public void test(){
        BoundListOperations test = redisService.getBoundListOperationsByKey("test");
        LinkedHashMap<Object, Object> hashMap = new LinkedHashMap<>();
        hashMap.put("test",2);
        hashMap.put("test2",2);
        hashMap.put("test3",2);
//        test.rightPush(hashMap);
        //
        List range = test.range(0, -1);
//        range.forEach(v -> System.out.println("获取绑定的键中的值" + v));
        ///**
        //		 * count > 0 : 从表头开始向表尾搜索，移除与 VALUE 相等的元素，数量为 COUNT 。
        //		 * count < 0 : 从表尾开始向表头搜索，移除与 VALUE 相等的元素，数量为 COUNT 的绝对值。
        //		 * count = 0 : 移除表中所有与 VALUE 相等的值。
        //		 */
        int count = 1;
        test.remove(count, hashMap);//count/value
    }
    /**
     * AGV接收托盘就绪
     * @param data
     * @return
     */
    @RequestMapping("/agvPalletReady.do")
    @ResponseBody
    public JSONObject agvPalletReady(@RequestBody String data){
        String logMsg = "";
        String logStationNo = "XTJK";
        LinkedHashMap<String, Object> keyMap = new LinkedHashMap<>();
        keyMap.put("MODULE","托盘记录");
        keyMap.put("STATION_NO3",null);
        keyMap.put("PALLET_POSITION_NO",null);
        keyMap.put("PALLET_NO",null);
        keyMap.put("CCS_PALLET_NO",null);
        keyMap.put("REQCODE",null);
        keyMap.put("DETAIL",null);
        keyMap.put("ERROR",null);

        data = data.replaceAll("\\s*|\r|\n|\t", "");
        JSONObject dataJson = JSONObject.parseObject(data);
        //-------------------------------------------------------------------------------------------
        //正则把他的空格去掉了 2019-04-0310：08：06 ====  》》》2019-04-03 10：08：06
        String reqTimeString = dataJson.getString("reqTime");
        String reqTimeSub = reqTimeString.substring(0, 10) + " " + reqTimeString.substring(10);
        dataJson.put("reqTime", reqTimeSub);

        String interfaceUrl = "http://127.0.0.1/agvPalletReady.do";
        dataJson.put("RESEND_URL", interfaceUrl);
        String jsonString = JSON.toJSONString(dataJson);
        //-------------------------------------------------------------------------------------------
        //2)获取请求code。从入参的data种获取“reqCode”对应的数据。
        String reqCode = dataJson.getString("reqCode");
        keyMap.put("REQCODE",reqCode);
        log.debug(logService.formatMap(logMsg, "【转换】从物流系统接收【AGV接收托盘就绪】请求成功",
                jsonString, null));
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("code",0);
        jsonObject.put("data",UUIDGenerator.getUUID());
        jsonObject.put("message","");
        jsonObject.put("reqCode",reqCode);
        //1)从redis中通过“iicpWeb:synxfj:palletReady”获取数据，
        // 检查超过3小时的托盘还未就绪，则需要从redis中清除。
        BoundListOperations boundListOperations = redisService.getBoundListOperationsByKey("iicpWeb:synxfj:palletReady");
        List range = boundListOperations.range(0, -1);//获取所有列表值
        log.debug(logService.formatMap("【转换】从物流系统接收【AGV接收托盘就绪】读取redis缓存中需要就绪的托盘列表", logStationNo,
                JSON.toJSONString(range), null));
        long time = new Date().getTime();
        //3)获取托盘位置编号。通过请求任务id，
        // 从key为“iicpWeb:synxfj:palletReady”的redis缓存中获取获取任务编号对应的托盘位置编号。
        String pallet_position ="";
        for (Object o : range) {
            JSONObject map = JSONObject.parseObject(o.toString());
            String code = map.get("reqCode").toString();
            String reqTime = map.get("reqTime").toString();
            Date date = DateUtils.formatDateStr(reqTime);
            long dateTime = date.getTime();
            long diff = time - dateTime;
            long diffHours = diff / (60 * 60 * 1000) % 24;
            if (diffHours >= 3) {
                boundListOperations.remove(1, o);
                log.debug(logService.formatMap("【转换】从物流系统接收【AGV接收托盘就绪】清除redis缓存中超过3小时为就绪的托盘", logStationNo,
                        JSON.toJSONString(range), null));
            }
            if (reqCode.equals(code)){
                String value = map.get("pallet_no").toString();
                pallet_position = value;
                break;
            }
        }
        if (StringUtils.isEmpty(pallet_position)){
            log.error(logService.formatMap("【转换】从物流系统接收【AGV接收托盘就绪】未找到托盘位置编号", logStationNo,
                    JSON.toJSONString(range), null));
            jsonObject.put("code",2);
            jsonObject.put("message","未找到托盘位置编号");
            log.error(logService.formatMap("【转换】从物流系统接收【AGV接收托盘就绪】返回失败", logStationNo,
                    JSON.toJSONString(jsonObject), null));
            return jsonObject;
        }

        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position);
        String palletPositionNoForKeyMap = palletPosition.getPallet_position_no() + ", " + palletPosition.getPallet_short_name();
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position);
        int palletState = palletPosition.getPallet_state();
        String standardStatus = dictionaryService.replace("standard_status", palletState + "");
        if (palletBasic!=null){
            String pallet_state_str = dictionaryService.replace("pallet_state", palletBasic.getStatus()+"");
            String detailForKeyMap = "托盘就绪前的状态["+standardStatus+"]"+",托盘就绪前的就绪状态[" + pallet_state_str + "], ";
            keyMap.put("DETAIL",detailForKeyMap);
            if (detailForKeyMap.endsWith(",")){
                int index = detailForKeyMap.lastIndexOf(",");
                detailForKeyMap = detailForKeyMap.substring(0,index)+"。";
            }
            keyMap.put("DETAIL",detailForKeyMap);
        }else {
            keyMap.put("DETAIL","托盘就绪前的状态["+standardStatus+"],托盘就绪前的就绪状态[未就绪]。");
        }
        keyMap.put("PALLET_POSITION_NO",palletPositionNoForKeyMap);
//        keyMap.put("PALLET_NO",reqCode);
        ArrayList<Object> stationNo3List = new ArrayList<>();
        List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId",pallet_position);
        if (stationPalletRelationList != null && stationPalletRelationList.size() > 0) {
            for (StationPalletRelation spr : stationPalletRelationList) {
                String thirdLayerStationNo = spr.getStationId();
                Station thirdLayerStation = palletBasicService.getStationByNo(thirdLayerStationNo);
                logStationNo = thirdLayerStation.getStationNoL1();
                String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                stationNo3List.add(stationNo3ForKeyMap);
            }
        }
        keyMap.put("STATION_NO3", stationNo3List.toArray(new String[stationNo3List.size()]));

        //调用“SteelPlatesFeedingService”类中“agvPalletReady”方法。
        jsonObject = steelPlatesFeedingService.agvPalletReady(pallet_position);
        int code = jsonObject.getIntValue("code");
        String message = jsonObject.getString("message");
        if (code == 0){
            jsonObject.put("code",0);
            jsonObject.put("data",UUIDGenerator.getUUID());
            jsonObject.put("message",message);
            jsonObject.put("reqCode",reqCode);
            log.info(logService.formatMap("【转换】从物流系统接收【AGV接收托盘就绪】接收成功", logStationNo,
                    jsonString+JSON.toJSONString(jsonObject), keyMap));
        }else {
            keyMap.put("error",message);
            jsonObject.put("code",code);
            jsonObject.put("data",UUIDGenerator.getUUID());
            jsonObject.put("message",message);
            jsonObject.put("reqCode",reqCode);
            log.error(logService.formatMap("【转换】从物流系统接收【AGV接收托盘就绪】接收失败，原因："+message, logStationNo,
                    jsonString+JSON.toJSONString(jsonObject), keyMap));
        }
        return jsonObject;
    }

    /**
     * 3.4.2.通知更换/呼叫托盘
     * @param data
     * @return
     */
    @RequestMapping("synxfjChangePallet.do")
    @ResponseBody
    public IicpResponseBody changePallet(@RequestBody IicpRequestBody data){
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        //1)获取报文内容。获取入参中“request_data”数据。
        Object request_data = data.getRequest_data();
        //2)获取拉走托盘列表。获取第1）步中的“take_away_pallets”列表对象。
        //3)回去拉回托盘列表。获取第1）步中的“back_pallets”列表对象。
        JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(request_data));
        JSONArray take_away_pallets = jsonObject.getJSONArray("take_away_pallets");
        JSONArray back_pallets = jsonObject.getJSONArray("back_pallets");
        //4)组织拉走有料托盘报文并发送。如果拉走有料托盘列表不为空执行子步骤逻辑：
        Map<String, Object> returnMap = new LinkedHashMap<>();
        if (take_away_pallets.size() != 0){
            //遍历拉走有料托盘列表。
            for (int i = 0; i < take_away_pallets.size(); i++) {
                //a.调用“2.6.1.1满托盘更换呼叫”。入参为当前拉走托盘。
                JSONObject takeAwayPalletsJSONObject = take_away_pallets.getJSONObject(i);
                returnMap =  palletFullCall(takeAwayPalletsJSONObject,data);
                String logStationNo = StringUtils.getStringValue(returnMap.get("stationL1"));
                log.debug(logService.formatMap("【转换】向物流系统发送【通知更换/呼叫托盘】发送成功--满托盘拉走", logStationNo,
                        JSON.toJSONString(returnMap), null));

            }
        }
        //5)组织拉回空托盘报文并发送。如果拉回空托盘列表不为空执行子步骤逻辑：
        //遍历拉回空托盘列表。
        if (back_pallets.size()!=0){
//            new Thread(new Runnable() {
//                @Override
//                public void run() {
//                    for (int i = 0; i < back_pallets.size(); i++) {
//                        JSONObject backPalletsJSONObject = back_pallets.getJSONObject(i);
//                        //a.调用“2.6.1.2空托盘呼叫”。入参为当前拉回托盘。
//                        Map<String, Object> returnMap =  emptyPalletCall(backPalletsJSONObject);
//                        String logStationNo = StringUtils.getStringValue(returnMap.get("stationL1"));
//                        log.debug(logService.formatMap("【转换】向物流系统发送【通知更换/呼叫托盘】--空托盘拉回", logStationNo,
//                                JSON.toJSONString(returnMap), null));
//                        log.info(logService.formatMap("【转换】向物流系统发送【通知更换/呼叫托盘】发送成功--空托盘拉回", logStationNo,
//                                JSON.toJSONString(returnMap), null));
//                    }
//                }
//            }).start();
            for (int i = 0; i < back_pallets.size(); i++) {
                JSONObject backPalletsJSONObject = back_pallets.getJSONObject(i);
                //a.调用“2.6.1.2空托盘呼叫”。入参为当前拉回托盘。
                returnMap =  emptyPalletCall(backPalletsJSONObject);
                String logStationNo = StringUtils.getStringValue(returnMap.get("stationL1"));
                log.debug(logService.formatMap("【转换】向物流系统发送【通知更换/呼叫托盘】发送成功--空托盘拉回", logStationNo,
                        JSON.toJSONString(returnMap), null));
            }
        }

        //6)当PLC呼叫的更换托盘，需要复位PLC点位。如果当前托盘位置编号，
        // 在key为“iicpWeb:synxfj:PLCChangePallet”的redis中，则执行一下逻辑。
        String back_pallet_position_no = StringUtils.getStringValue(returnMap.get("pallet"));
        String logStationNo = StringUtils.getStringValue(returnMap.get("stationL1"));

        Object o = redisService.get("iicpWeb:synxfj:PLCChangePallet");
        log.debug(logService.formatMap("【转换】向物流系统发送【通知更换/呼叫托盘】--读取iicpWeb:synxfj:PLCChangePallet数据", logStationNo,
                JSON.toJSONString(returnMap)+JSON.toJSONString(o), null));
        if (o!=null){
            List<Map<String,Object>> mapList = (List<Map<String, Object>>) o;
            AtomicBoolean mark = new AtomicBoolean(false);
            mapList.forEach(stringObjectMap -> {
                String palletPositionId = StringUtils.getStringValue(stringObjectMap.get("pallet_position_id"));
                if (back_pallet_position_no.equals(palletPositionId)){
                    mark.set(true);
                }
            });

            if (mark.get()){
                //TODO
                //①　声明map对象并赋值。
                //如果位置编号包含“_PAL22”，则key为“area_B_3_2_isReset_{托盘位置编号}”，值为true。
                //如果位置编号不包含“_PAL22”，则key为“area_A_3_2_isReset_{托盘位置编号}”，值为true。
                //②　调用工具类的UtgardToKepserver.writeOPCServer（map），进行复位。
                LinkedHashMap<String,Object> linkedHashMap = new LinkedHashMap();
                if (back_pallet_position_no.contains("PAL22")){
                    linkedHashMap.put("area_B_3_2_isReset_"+back_pallet_position_no,true);
                }else {
                    linkedHashMap.put("area_A_3_2_isReset_"+back_pallet_position_no,true);
                }
                Boolean aBoolean = UtgardToKepserver.writeOPCServer(linkedHashMap);
                log.debug(logService.formatMap("【转换】向物流系统发送【通知更换/呼叫托盘】--调用UtgardToKepserver写入--"+aBoolean, logStationNo,
                        JSON.toJSONString(linkedHashMap), null));

                Map<String,Object> keyMap = (Map<String, Object>) returnMap.get("keyMap");
                keyMap.put("点位值",JSON.toJSONString(linkedHashMap));
                log.info(logService.formatMap("【转换】向PLC发送【通知更换/呼叫托盘】复位托盘", logStationNo,
                        JSON.toJSONString(linkedHashMap), keyMap));
            }
        }

        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_time(DateUtils.getDate2());
        iicpResponseBody.setRequest_code(data.getRequest_code());
        iicpResponseBody.setResponse_data("【转换】向物流系统发送【通知更换/呼叫托盘】发送成功");
        return iicpResponseBody;
    }

    /**
     * 满托盘更换呼叫
     * @param data
     * @return
     */
    public Map<String, Object> palletFullCall(JSONObject data,IicpRequestBody requestBody){
        Map<String, Object> returnDataMap = new LinkedHashMap<>();
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("REQUEST_ID",null);
        keyFieldsMap.put("MODULE","托盘记录");
        keyFieldsMap.put("STATION_NO3",null);
        keyFieldsMap.put("PALLET_POSITION_NO",null);
        keyFieldsMap.put("PALLET_NO",null);
        keyFieldsMap.put("CCS_PALLET_NO",null);
        keyFieldsMap.put("ERROR",null);
        keyFieldsMap.put("DETAIL",null);
        boolean result = false;
        //①　获取工艺路线。从当前对象中获取“palletized_parts”列中第一条数据的“process_route”
        JSONArray palletized_parts = data.getJSONArray("palletized_parts");
        String process_route = "";
        if (palletized_parts!=null&&!palletized_parts.isEmpty()){
            JSONObject partsJSONObject = palletized_parts.getJSONObject(0);
            process_route = partsJSONObject.getString("process_route");
        }
        String pallet_position_no = data.getString("pallet_position_no");
        Date date = new Date();
        //④　给对托盘对象pallet添加key为“reqCode”，值为当前托盘位置号+当前时间（yyyymmddhhMMsss）。
        String reqCode = pallet_position_no + DateUtils.getCurrentYYYYMMDDHHMMSSSSS(date);
        keyFieldsMap.put("reqCode",reqCode);
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
        String palletPositionNoForKeyMap = palletPosition.getPallet_position_no() + ", " + palletPosition.getPallet_short_name();
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
        int palletState = palletPosition.getPallet_state();
        String standardStatus = dictionaryService.replace("standard_status", palletState + "");
        if (palletBasic!=null){

            String pallet_state_str = dictionaryService.replace("pallet_state", palletBasic.getStatus()+"");
            String detailForKeyMap = "托盘就绪前的状态["+standardStatus+"]"+",托盘就绪前的就绪状态[" + pallet_state_str + "],";
            if (detailForKeyMap.endsWith(",")){
                int index = detailForKeyMap.lastIndexOf(",");
                detailForKeyMap = detailForKeyMap.substring(0,index)+"。";
            }
            keyFieldsMap.put("DETAIL",detailForKeyMap);
        }else {
            keyFieldsMap.put("DETAIL","托盘就绪前的状态["+standardStatus+"],托盘就绪前的就绪状态[未就绪]。");
        }
        keyFieldsMap.put("PALLET_POSITION_NO",palletPositionNoForKeyMap);
//        keyFieldsMap.put("PALLET_NO",reqCode);
        String logStationNo="XTJK";
        ArrayList<Object> stationNo3List = new ArrayList<>();
        List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId",pallet_position_no);
        if (stationPalletRelationList != null && stationPalletRelationList.size() > 0) {
            for (StationPalletRelation spr : stationPalletRelationList) {
                String thirdLayerStationNo = spr.getStationId();
                Station thirdLayerStation = palletBasicService.getStationByNo(thirdLayerStationNo);
                logStationNo = thirdLayerStation.getStationNoL1();
                String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                stationNo3List.add(stationNo3ForKeyMap);
            }
        }
        keyFieldsMap.put("STATION_NO3", stationNo3List.toArray(new String[stationNo3List.size()]));

        //②　声明位置路径并赋值。JSONAarray positionCodePath = new JSONAarray ()。
        LinkedList<LinkedHashMap<String, Object>> positionCodePath = new LinkedList<>();
        //A.组装AGV拉走的起点数据。
        //a.组装起点数据。JSONObject startingPoint= new JSONObject()。
        LinkedHashMap<String, Object> startingPoint= new LinkedHashMap<>();
        //b.startingPoint添加key为“positionCode”，值为调用“获取托盘位置对应的AGV点位”。
        startingPoint.put("positionCode",getPalletPoint(pallet_position_no));
        //c.startingPoint添加key为“type”，值为“00”。
        startingPoint.put("type","00");
        //d.给positionCodePath添加起点数据startingPoint。
        positionCodePath.add(startingPoint);

        //B.组装AGV拉走的终点数据。
        //a.组装终点数据。JSONObject endPoint= new JSONObject()。
        LinkedHashMap<String, Object> endPoint= new LinkedHashMap<>();
        //b.	endPoint添加key为“positionCode”，值为：
        //	如果“托盘位置编号”为“PAL2290”，则值为7。
        //	如果“托盘位置编号”为“PAL1290”，则值为8。
        //	如果“托盘位置编号”为“PAL1390”，则值为9。
        //	如果“托盘位置编号”不为“PAL2290”或“PAL1290”或“PAL1390”，则执行以下逻辑：
        //	如果工艺路线为“多道序”，则值为字符串“5（表示小件小件线多道序储位）”。
        //	如果工艺路线为“多道序”，则值为字符串“1（表示小件大件线多道序储位）”。
        //	如果工艺路线为“单道序”，则值为字符串“4（表示小件单道序储位）”。
        String productionLine = SysConfig.getString("production_line");
        endPoint.put("positionCode",null);
        if (pallet_position_no.equals("PAL2290")){
            endPoint.put("positionCode","7");
        }else if (pallet_position_no.equals("PAL1290")){
            endPoint.put("positionCode","8");
        }else if (pallet_position_no.equals("PAL1390")){
            endPoint.put("positionCode","9");
        } else {
            if (process_route.equals("多道序")){
                if("A".equals(productionLine)){
                    endPoint.put("positionCode","5");
                }else {
                    endPoint.put("positionCode","1");
                }

            }else if (process_route.equals("单道序")){
                //“3”表示大件线单道序储位，“4”表示小件线单道序储位
//                if("A".equals(productionLine)){
//                    endPoint.put("positionCode","4");
//                }else {
//                    endPoint.put("positionCode","3");
//                }
                endPoint.put("positionCode","3");

            }
        }
        //c.endPoint添加key为“type”，值为字符串“04”。
        endPoint.put("type","04");
        //d.给positionCodePath添加终点数据endPoint。
        positionCodePath.add(endPoint);
        //③　声明托盘对象。JSONObject pallet = new JSONObject()。
//        JSONObject pallet = new JSONObject();
        LinkedHashMap<String, Object> pallet = new LinkedHashMap<>();

        pallet.put("reqCode", reqCode);
        //⑤　给对托盘对象pallet添加key为“reqTime”，值为当前系统时间（yyyymmddhhMMsss）。
        pallet.put("reqTime",DateUtils.getCurrentYYYYMMDDHHMMSS(date));
        //⑥　给对托盘对象pallet添加key为“clientCode”，值为空字符串。
        pallet.put("clientCode","");
        //⑦　给对托盘对象pallet添加key为“tokenCode”，值为空字符串。
        pallet.put("tokenCode","");
        //⑧　给对托盘对象pallet添加key为“interfaceName”，值为空字符串。
        pallet.put("interfaceName","");
        //11　给对托盘对象pallet添加key为“taskTyp”，值为：
        //	如果第③步的产线为A，并且“托盘位置编号”为“PAL1290”或“PAL1390”，则值为“xM”。
        //	如果第③步的产线为A，并且第②步的工位路线为“单道序”，值为“xMOVEdan”。
        //	如果第③步的产线为A，并且第②步的工位路线为“多道序”，值为“xMOVEduo”。
        //	如果第③步的产线为B，并且“托盘位置编号”为“PAL2290”，值为“dM”。
        //	如果第③步的产线为B，并且第②步的工位路线为“单道序”，值为“dMOVEdan”。
        //	如果第③步的产线为B，并且第②步的工位路线为“多道序”，值为“dMOVEduo”。

        if ("A".equals(productionLine)){
            if (pallet_position_no.equals("PAL1290") || pallet_position_no.equals("PAL1390")){
                pallet.put("taskTyp", "xM");
            }else {
                if (process_route.equals("单道序")){
                    pallet.put("taskTyp", "xMOVEdan");
                }else if (process_route.equals("多道序")){
                    pallet.put("taskTyp", "xMOVEduo");
                }else {
                    pallet.put("taskTyp", "");
                }
            }

        }
        if ("B".equals(productionLine)){
            if (pallet_position_no.equals("PAL2290")){
                pallet.put("taskTyp", "dM");
            }else {
                if (process_route.equals("单道序")){
                    pallet.put("taskTyp", "dMOVEdan");
                }else if (process_route.equals("多道序")){
                    pallet.put("taskTyp", "dMOVEduo");
                }else {
                    pallet.put("taskTyp", "");
                }
            }

        }
        pallet.put("wbCode", "");
        //⑩　给对托盘对象pallet添加key为“positionCodePath”，值为positionCodePath。
        pallet.put("positionCodePath",positionCodePath);
        //⑪　给对托盘对象pallet添加key为“podCode”，值为空字符串。
        pallet.put("podCode","");
        //⑫　给对托盘对象pallet添加key为“podDir”，值为空字符串。
        pallet.put("podDir","");
        //⑬　给对托盘对象pallet添加key为“podTyp”，值为空字符串。
        pallet.put("podTyp","");
        //⑭　给对托盘对象pallet添加key为“materialLot”，值为空字符串
        pallet.put("materialLot","");
        //⑮　给对托盘对象pallet添加key为“priority”，值为字符串5。
        pallet.put("priority","1");
        //⑰　给对托盘对象pallet添加key为“agvCode”，值为空字符串。
        pallet.put("agvCode", "");
        //⑯　给对托盘对象pallet添加key为“taskCode”，值为UUID。
        pallet.put("taskCode", UUIDGenerator.getUUID());
        //⑱　给对托盘对象pallet添加key为“data”，值为空字符串。
        pallet.put("data", "");
        //⑲　调用AGV接口发送托盘更换请求。
        //a.获取发送URL、数据接口名称、分组编号、重试周期和重试次数。
        // 传入“1108”接口id，调用“调取缓存数据通用方法”获取URL、数据接口名称、分组编号、重试周期和重试次数。
        // 如果没有接口URL地址无需发送，不在执行下面逻辑。
        String interfaceUrl = casingService.getExtendInterfaceUrl("1108");
        //b.根据a步获取的URL和“pallet”报文，发送给AGV。
        JSONObject respnseObject = new JSONObject();
        String jsonString = JSON.toJSONString(pallet, SerializerFeature.WriteMapNullValue);
        if (!StringUtils.isEmpty(interfaceUrl)){
            try {
                //TODO
                Map<String, Object> returnMap = PostUtil.sendPost("1108",interfaceUrl, jsonString);
                respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
                String code = StringUtils.getStringValue(respnseObject.getString("code"));
                if ("0".equals(code)){
                    result = true;
                }else {
                    result = false;
                }
            } catch (Exception e) {
                result = false;
//                e.printStackTrace();
//                SendFailureMessages sendFailureMessages = new SendFailureMessages();
//                sendFailureMessages.setSend_to_system(21);
//                sendFailureMessages.setInterface_id("1108");
//                sendFailureMessages.setBusiness_key(reqCode);
//                sendFailureMessages.setPending_content(JSON.toJSONString(pallet));
//                sendFailureMessages.setPending_url(interfaceUrl);
//                sendFailureMessages.setNeed_send(1);
//                sendFailureMessagesService.save(sendFailureMessages);
                String logMsg = "【转换】向物流系统发送【通知更换/呼叫托盘】发送失败";
                keyFieldsMap.put("ERROR", e.getMessage());
                log.error(logService.formatMap(logMsg, logStationNo,
                        jsonString + JSON.toJSONString(respnseObject), keyFieldsMap));
            }
        }else {
            result = false;
//            SendFailureMessages sendFailureMessages = new SendFailureMessages();
//            sendFailureMessages.setSend_to_system(21);
//            sendFailureMessages.setInterface_id("1108");
//            sendFailureMessages.setBusiness_key(reqCode);
//            sendFailureMessages.setPending_content(JSON.toJSONString(pallet));
//            sendFailureMessages.setPending_url(interfaceUrl);
//            sendFailureMessages.setNeed_send(1);
//            sendFailureMessagesService.save(sendFailureMessages);
            keyFieldsMap.put("DETAIL", "请配置中控接口地址");
            keyFieldsMap.put("ERROR", "中控接口地址配置为空");
            log.error(logService.formatMap("【转换】向物流系统发送【通知更换/呼叫托盘】由于未配置中控接口地址，无法发送", logStationNo, null, keyFieldsMap));

        }
        //c.如果给AGV发送失败，将报文内容、URL等信息都发送插入“发送失败报文记录表”
        //d.如果给AGV发送成功，调用“PrintPalletContentService”类中的“printPalletContent”方法。入参为托盘编号。
        if (result){
            new Thread(new Runnable() {
                @Override
                public void run() {
//                    try {
//                        Thread.sleep(5000);
//                    } catch (InterruptedException e) {
//                        throw new RuntimeException(e);
//                    }
                    JSONObject jsonObject = printPalletContentService.printPalletContent(palletBasic.getPallet_no());
                }
            }).start();
            String logMsg = "【转换】向物流系统发送【通知更换/呼叫托盘】满托盘拉走发送成功";
            log.info(logService.formatMap(logMsg, logStationNo,
                    jsonString + JSON.toJSONString(respnseObject), keyFieldsMap));
        }

        String finalLogStationNo = logStationNo;
        new Thread(new Runnable() {
            @Override
            public void run() {
                String production_line = SysConfig.getString("production_line");
                String ip = "";
                if (production_line.equals("A")){
                    ip = "";
                }else {
                    ip = "";
                }
                //TODO:ip端口号还没确定
                String interfaceUrl = "http://10.16.5.33:8085/likusystem/parstlist";
                if (StringUtils.isNotEmpty(interfaceUrl)) {
                    JSONObject respnseObject = null;
                    String respJsonString = "";
                    try {
                        Map<String, Object> returnMap = PostUtil.sendPost("",interfaceUrl, JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue));
                        String status = returnMap.get("status").toString();
                        String response = "";
                        if ("200".equals(status)) {
                            response = StringUtils.getStringValue(returnMap.get("response"));
                        }
                        if (StringUtils.isNotEmpty(response)) {
                            JSONObject responseJson = JSONObject.parseObject(response);
                            respJsonString = JSON.toJSONString(responseJson);
                            int response_result = StringUtils.getIntegerValue(responseJson.get("response_result"));
                            if (0 != response_result) {
                                String logMsg = "【转换】向立库发送【通知更换/呼叫托盘】发送失败";
                                log.error(logService.formatMap(logMsg, finalLogStationNo,
                                        JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue) + respJsonString, keyFieldsMap));
                            }else{
                                String logMsg = "【转换】向立库发送【通知更换/呼叫托盘】发送成功";
                                log.info(logService.formatMap(logMsg, finalLogStationNo,
                                        JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue) + respJsonString, keyFieldsMap));
                            }
                        }
                    } catch (Exception e) {
                        keyFieldsMap.put("INTERFACE_URL",interfaceUrl);
                        keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
                        String logMsg = "【转换】向立库发送【通知更换/呼叫托盘】发送异常";
                        log.error(logService.formatMap(logMsg, finalLogStationNo,
                                JSON.toJSONString(pallet) + respJsonString, keyFieldsMap));
                    }
                }
            }
        }).start();

        //TODO
        returnDataMap.put("result",result);
        returnDataMap.put("pallet",pallet_position_no);
        returnDataMap.put("stationL1",logStationNo);
        returnDataMap.put("keyMap",keyFieldsMap);
        returnDataMap.put("data",pallet);
        return returnDataMap;
    }

    /**
     * 空托盘呼叫
     * @param data
     * @return
     */
    public Map<String, Object> emptyPalletCall(JSONObject data){
//        try {
//            Thread.sleep(1*60*1000);
//        } catch (InterruptedException e) {
//        }

        Map<String, Object> returnDataMap = new LinkedHashMap<>();
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("REQUEST_ID",null);
        keyFieldsMap.put("MODULE","托盘记录");
        keyFieldsMap.put("STATION_NO3",null);
        keyFieldsMap.put("PALLET_POSITION_NO",null);
        keyFieldsMap.put("PALLET_NO",null);
        keyFieldsMap.put("CCS_PALLET_NO",null);
        keyFieldsMap.put("ERROR",null);
        keyFieldsMap.put("DETAIL",null);
        boolean result = false;
        Date date = new Date();
        String back_pallet_position_no = data.getString("back_pallet_position_no");
        String reqCode = back_pallet_position_no + DateUtils.getCurrentYYYYMMDDHHMMSSSSS(date);
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", back_pallet_position_no);
        String palletPositionNoForKeyMap = palletPosition.getPallet_position_no() + ", " + palletPosition.getPallet_short_name();
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", back_pallet_position_no);
        int palletState = palletPosition.getPallet_state();
        String standardStatus = dictionaryService.replace("standard_status", palletState + "");
        if (palletBasic!=null){

            String pallet_state_str = dictionaryService.replace("pallet_state", palletBasic.getStatus()+"");
            String detailForKeyMap = "托盘就绪前的状态["+standardStatus+"]"+",托盘就绪前的就绪状态[" + pallet_state_str + "],";
            if (detailForKeyMap.endsWith(",")){
                int index = detailForKeyMap.lastIndexOf(",");
                detailForKeyMap = detailForKeyMap.substring(0,index)+"。";
            }
            keyFieldsMap.put("DETAIL",detailForKeyMap);
        }else {
            keyFieldsMap.put("DETAIL","托盘就绪前的状态["+standardStatus+"],托盘就绪前的就绪状态[未就绪]。");
        }
        keyFieldsMap.put("PALLET_POSITION_NO",palletPositionNoForKeyMap);
//        keyFieldsMap.put("PALLET_NO",reqCode);
//        keyFieldsMap.put("PALLET_NO",back_pallet_position_no);
        String logStationNo="XTJK";
        ArrayList<Object> stationNo3List = new ArrayList<>();
        List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId",back_pallet_position_no);
        if (stationPalletRelationList != null && stationPalletRelationList.size() > 0) {
            for (StationPalletRelation spr : stationPalletRelationList) {
                String thirdLayerStationNo = spr.getStationId();
                Station thirdLayerStation = palletBasicService.getStationByNo(thirdLayerStationNo);
                logStationNo = thirdLayerStation.getStationNoL1();
                String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                stationNo3List.add(stationNo3ForKeyMap);
            }
        }
        keyFieldsMap.put("STATION_NO3", stationNo3List.toArray(new String[stationNo3List.size()]));
        keyFieldsMap.put("reqCode",reqCode);

        //①　声明位置路径并赋值。JSONAarray positionCodePath = new JSONAarray ()。
        LinkedList positionCodePath = new LinkedList<>();
        //A.组装AGV拉走的起点数据。
        //a.组装起点数据。JSONObject startingPoint= new JSONObject()。
        LinkedHashMap startingPoint = new LinkedHashMap<>();
        //	如果“托盘位置编号”为“PAL2290”，则startingPoint添加key为“positionCode”，值为10。
        //	如果“托盘位置编号”为“PAL1290”，则startingPoint添加key为“positionCode”，值为11。
        //	如果“托盘位置编号”为“PAL1390”，则startingPoint添加key为“positionCode”，值为12。
        //	如果“托盘位置编号”不为“PAL2290”或“PAL1290”或“PAL1390”，则执行以下逻辑：
        if (back_pallet_position_no.equals("PAL2290")){
            startingPoint.put("positionCode","10");
        }else if (back_pallet_position_no.equals("PAL1290")){
            startingPoint.put("positionCode","11");
        } else if (back_pallet_position_no.equals("PAL1390")){
            startingPoint.put("positionCode","12");
        }else {
            String productionLine = SysConfig.getString("production_line");
            //“2”表示小件线空货架补充，“6”表示大件线空货架补充
            //startingPoint添加key为“positionCode”，值为“2”。

            if ("A".equals(productionLine)){
                startingPoint.put("positionCode","2");
            }else {
                startingPoint.put("positionCode","6");
            }


        }
        startingPoint.put("type","04");
        //d.给positionCodePath添加起点数据startingPoint。
        positionCodePath.add(startingPoint);


        //
        //B.组装AGV拉走的终点数据。
        //a.组装终点数据。JSONObject endPoint= new JSONObject()。
        LinkedHashMap endPoint = new LinkedHashMap<>();
        //b.endPoint添加key为“positionCode”，值为调用“获取托盘位置对应的AGV点位”获取。
        endPoint.put("positionCode",getPalletPoint(back_pallet_position_no));
        //c.endPoint添加key为“type”，值为“00”。
        endPoint.put("type","00");
        //d.给positionCodePath添加终点数据endPoint。
        positionCodePath.add(endPoint);
        //②　声明托盘对象。JSONObject pallet = new JSONObject()。
        LinkedHashMap pallet = new LinkedHashMap<>();
        //③　给对托盘对象pallet添加key为“reqCode”，值为当前托盘位置号+当前时间（yyyymmddhhMMsss）。


        pallet.put("reqCode", reqCode);
        //④　给对托盘对象pallet添加key为“reqTime”，值为当前系统时间（yyyymmddhhMMsss）。
        String reqTime = DateUtils.getCurrentYYYYMMDDHHMMSS(date);
        pallet.put("reqTime", reqTime);
        //⑤　给对托盘对象pallet添加key为“clientCode”，值为空字符串。
        pallet.put("clientCode","");
        //⑥　给对托盘对象pallet添加key为“tokenCode”，值为空字符串。
        pallet.put("tokenCode","");
        //⑦　给对托盘对象pallet添加key为“interfaceName”，值为空字符串。
        pallet.put("interfaceName","");

        //⑧　给对托盘对象pallet添加key为“taskTyp”，值为“MOVE”。
        //大件自动呼叫用dMOVE
        //小件自动呼叫用xMOVE
        String productionLine = SysConfig.getString("production_line");
        if ("A".equals(productionLine)){
            //并且（“托盘位置编号”为“PAL1290”或“PAL1390”），值为“xMOVE”，否则值为“xMk”
            if (back_pallet_position_no.equals("PAL1290") || back_pallet_position_no.equals("PAL1390")){
                pallet.put("taskTyp","xMk");
            }else {
                pallet.put("taskTyp","xMOVE");

            }
        }
        if ("B".equals(productionLine)){
            //并且“托盘位置编号”为“PAL2290”，值为“dMk”，否则值为“dMOVE”
            if (back_pallet_position_no.equals("PAL2290")){
                pallet.put("taskTyp","dMk");
            }else {
                pallet.put("taskTyp","dMOVE");
            }
        }
        pallet.put("wbCode","");
//        pallet.put("taskTyp","MOVE");
        //⑨　给对托盘对象pallet添加key为“positionCodePath”，值为positionCodePath。
        pallet.put("positionCodePath",positionCodePath);
        //⑩　给对托盘对象pallet添加key为“podCode”，值为空字符串。
        pallet.put("podCode","");
        //⑪　给对托盘对象pallet添加key为“podDir”，值为空字符串。
        pallet.put("podDir","");
        //⑫　给对托盘对象pallet添加key为“podTyp”，值为空字符串。
        pallet.put("podTyp","");
        //⑬　给对托盘对象pallet添加key为“materialLot”，值为空字符串
        pallet.put("materialLot","");
        //⑭　给对托盘对象pallet添加key为“priority”，值为字符串5。
        pallet.put("priority","1");
        //⑮　给对托盘对象pallet添加key为“taskCode”，值为UUID。
        String taskCode = UUIDGenerator.getUUID();
        //⑯　给对托盘对象pallet添加key为“agvCode”，值为空字符串。
        pallet.put("agvCode","");
        pallet.put("taskCode", taskCode);
        //⑰　给对托盘对象pallet添加key为“data”，值为空字符串。
        pallet.put("data","");

        //⑱　调用AGV接口发送托盘更换请求。
        //a.获取发送URL、数据接口名称、分组编号、重试周期和重试次数。
        // 传入“1108”接口id，调用“调取缓存数据通用方法”获取URL、数据接口名称、分组编号、重试周期和重试次数。
        // 如果没有接口URL地址无需发送，不在执行下面逻辑。
        String interfaceUrl = casingService.getExtendInterfaceUrl("1108");
        //b.向“呼叫托盘临时表”插入数据。主键为uuid，托盘位置编号为入参数据中的”托盘位置编号“，发送到地址为上面获取的URL，待发送内容为上面组织完成的报文。
        SynxCallPalletTemp synxCallPalletTemp = new SynxCallPalletTemp();

        synxCallPalletTemp.setPallet_position_no(back_pallet_position_no);
        synxCallPalletTemp.setPending_url(interfaceUrl);
        synxCallPalletTemp.setPending_content(JSON.toJSONString(pallet));
        synxCallPalletTemp.setCreate_time(new Date());
        syanxCallPalletTempService.save(synxCallPalletTemp);
        //21　将reqCode、taskCode和托盘位置存储到key为“iicpWeb:synxfj:palletReady”的redis中。
        // 给Map增加key为“flag”，值为true；给Map增加key为“pallet_position_no”，值为托盘位置编号。
        Map<String,Object> redisMap = new HashMap<>();
        redisMap.put("flag",false);
        redisMap.put("pallet_position_no",back_pallet_position_no);
        redisMap.put("reqCode",reqCode);
        redisMap.put("taskCode",taskCode);
        redisMap.put("reqTime",reqTime);
        redisMap.put("pallet_no",back_pallet_position_no);
        redisService.getBoundListOperationsByKey("iicpWeb:synxfj:palletReady").rightPush(JSON.toJSONString(redisMap));


        returnDataMap.put("result",result);
        returnDataMap.put("pallet",back_pallet_position_no);
        returnDataMap.put("stationL1",logStationNo);
        returnDataMap.put("keyMap",keyFieldsMap);
        returnDataMap.put("data",pallet);
        return returnDataMap;
    }

    /**
     * 获取托盘位置对应的AGV点位
     * @param palletPosition
     * @return
     */
    public String getPalletPoint(String palletPosition){
        String palletPoint="";
        switch (palletPosition){
            //如果入参的托盘位置号为“PAL1211”，则“返回点位变量”赋值为“D1”。
            case "PAL1211":
                palletPoint="D1";
                break;
            //如果入参的托盘位置号为“PAL1212”，则“返回点位变量”赋值为“D2”。
            case "PAL1212":
                palletPoint="D2";
                break;
            //如果入参的托盘位置号为“PAL1213”，则“返回点位变量”赋值为“D3”。
            case "PAL1213":
                palletPoint="D3";
                break;
            //如果入参的托盘位置号为“PAL1221”，则“返回点位变量”赋值为“D4”。
            case "PAL1221":
                palletPoint="D4";
                break;
            //如果入参的托盘位置号为“PAL1222”，则“返回点位变量”赋值为“D5”。
            case "PAL1222":
                palletPoint="D5";
                break;
            //如果入参的托盘位置号为“PAL1223”，则“返回点位变量”赋值为“D6”。
            case "PAL1223":
                palletPoint="D6";
                break;
            //如果入参的托盘位置号为“PAL1231”，则“返回点位变量”赋值为“D7”。
            case "PAL1231":
                palletPoint="D7";
                break;
            //如果入参的托盘位置号为“PAL1232”，则“返回点位变量”赋值为“D8”。
            case "PAL1232":
                palletPoint="D8";
                break;
            //如果入参的托盘位置号为“PAL1233”，则“返回点位变量”赋值为“D9”。
            case "PAL1233":
                palletPoint="D9";
                break;
            //如果入参的托盘位置号为“PAL1241”，则“返回点位变量”赋值为“D10”。
            case "PAL1241":
                palletPoint="D10";
                break;
            //如果入参的托盘位置号为“PAL1242”，则“返回点位变量”赋值为“D11”。
            case "PAL1242":
                palletPoint="D11";
                break;
            //如果入参的托盘位置号为“PAL1243”，则“返回点位变量”赋值为“D12”。
            case "PAL1243":
                palletPoint="D12";
                break;
            //如果入参的托盘位置号为“PAL1251”，则“返回点位变量”赋值为“D22”。
            case "PAL1251":
                palletPoint="D22";
                break;
            //如果入参的托盘位置号为“PAL1252”，则“返回点位变量”赋值为“D23”。
            case "PAL1252":
                palletPoint="D23";
                break;
            //如果入参的托盘位置号为“PAL1253”，则“返回点位变量”赋值为“D24”。
            case "PAL1253":
                palletPoint="D24";
                break;
            //	如果入参的托盘位置号为“PAL1290”，则“返回点位变量”赋值为“D25”。
            case "PAL1290":
                palletPoint="D25";
                break;
            //③　如果入参的托盘位置号中存在“PAL13”，则为小件线中件码盘区；
            //如果入参的托盘位置号为“PAL1311”，则“返回点位变量”赋值为“E1”。
            case "PAL1311":
                palletPoint="E1";
                break;
            //如果入参的托盘位置号为“PAL1312”，则“返回点位变量”赋值为“E2”。
            case "PAL1312":
                palletPoint="E2";
                break;
            //如果入参的托盘位置号为“PAL1313”，则“返回点位变量”赋值为“E3”。
            case "PAL1313":
                palletPoint="E3";
                break;
            //如果入参的托盘位置号为“PAL1321”，则“返回点位变量”赋值为“E4”。
            case "PAL1321":
                palletPoint="E4";
                break;
            //如果入参的托盘位置号为“PAL1322”，则“返回点位变量”赋值为“E5”。
            case "PAL1322":
                palletPoint="E5";
                break;
            //如果入参的托盘位置号为“PAL1323”，则“返回点位变量”赋值为“E6”。
            case "PAL1323":
                palletPoint="E6";
                break;

            //如果入参的托盘位置号为“PAL1331”，则“返回点位变量”赋值为“E7”。
            case "PAL1331":
                palletPoint="E7";
                break;
            //如果入参的托盘位置号为“PAL1332”，则“返回点位变量”赋值为“E8”。
            case "PAL1332":
                palletPoint="E8";
                break;
            //如果入参的托盘位置号为“PAL1333”，则“返回点位变量”赋值为“E9”。
            case "PAL1333":
                palletPoint="E9";
                break;
            //如果入参的托盘位置号为“PAL1341”，则“返回点位变量”赋值为“E10”。
            case "PAL1341":
                palletPoint="E10";
                break;
            //如果入参的托盘位置号为“PAL1342”，则“返回点位变量”赋值为“E11”。
            case "PAL1342":
                palletPoint="E11";
                break;
            //如果入参的托盘位置号为“PAL1343”，则“返回点位变量”赋值为“E12”。
            case "PAL1343":
                palletPoint="E12";
                break;
            //如果入参的托盘位置号为“PAL1351”，则“返回点位变量”赋值为“E13”。
            case "PAL1351":
                palletPoint="E13";
                break;
            //如果入参的托盘位置号为“PAL1352”，则“返回点位变量”赋值为“E14”。
            case "PAL1352":
                palletPoint="E14";
                break;
            //如果入参的托盘位置号为“PAL1353”，则“返回点位变量”赋值为“E15”。
            case "PAL1353":
                palletPoint="E15";
                break;
            //	如果入参的托盘位置号为“PAL1390”，则“返回点位变量”赋值为“E16”。
            case "PAL1390":
                palletPoint="E16";
                break;
            //④　如果入参的托盘位置号中存在“PAL13”，则为小件线中件码盘区；
            //如果入参的托盘位置号为“PAL2211”，则“返回点位变量”赋值为“B1”。
            case "PAL2211":
                palletPoint="B1";
                break;
            //如果入参的托盘位置号为“PAL2212”，则“返回点位变量”赋值为“B2”。
            case "PAL2212":
                palletPoint="B2";
                break;
            //如果入参的托盘位置号为“PAL2213”，则“返回点位变量”赋值为“B3”。
            case "PAL2213":
                palletPoint="B3";
                break;
            //如果入参的托盘位置号为“PAL2221”，则“返回点位变量”赋值为“B4”。
            case "PAL2221":
                palletPoint="B4";
                break;
            //如果入参的托盘位置号为“PAL2222”，则“返回点位变量”赋值为“B5”。
            case "PAL2222":
                palletPoint="B5";
                break;
            //如果入参的托盘位置号为“PAL2223”，则“返回点位变量”赋值为“B6”。
            case "PAL2223":
                palletPoint="B6";
                break;
            //如果入参的托盘位置号为“PAL2231”，则“返回点位变量”赋值为“B7”。
            case "PAL2231":
                palletPoint="B7";
                break;
            //如果入参的托盘位置号为“PAL2232”，则“返回点位变量”赋值为“B8”。
            case "PAL2232":
                palletPoint="B8";
                break;
            //如果入参的托盘位置号为“PAL2233”，则“返回点位变量”赋值为“B9”。
            case "PAL2233":
                palletPoint="B9";
                break;
            //如果入参的托盘位置号为“PAL2241”，则“返回点位变量”赋值为“B10”。
            case "PAL2241":
                palletPoint="B10";
                break;
            //如果入参的托盘位置号为“PAL2242”，则“返回点位变量”赋值为“B11”。
            case "PAL2242":
                palletPoint="B11";
                break;
            //如果入参的托盘位置号为“PAL2243”，则“返回点位变量”赋值为“B12”
            case "PAL2243":
                palletPoint="B12";
                break;
            //	如果入参的托盘位置号为“PAL2290”，则“返回点位变量”赋值为“B13”。
            case "PAL2290":
                palletPoint="B13";
                break;
        }
        return palletPoint;
    }
}
