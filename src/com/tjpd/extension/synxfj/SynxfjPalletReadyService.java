package com.tjpd.extension.synxfj;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.SynxCallPalletTemp.domain.SynxCallPalletTemp;
import com.tjpd.SynxCallPalletTemp.service.SynxCallPalletTempService;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.BoundListOperations;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class SynxfjPalletReadyService {

    private final static org.slf4j.Logger log = LoggerFactory.getLogger(SynxfjPalletReadyService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private SynxCallPalletTempService synxCallPalletTempService;;
    @Autowired
    private RedisService redisService;
    @Autowired
    private DictionaryService dictionaryService;
    /**
     * RFID接收托盘就绪
     * @param pallet_position
     * @param ccs_pallet_no
     */
    public JSONObject rfidPalletReady(String pallet_position, String ccs_pallet_no){
        JSONObject jsonObject = new JSONObject();
        //1)获取托盘数据。根据托盘位置编号从“托盘基础信息表”获取托盘数据。
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position);
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logStationNo = "";
        String station3sByPositionNo = stationPalletRelationService.getStation3sByPositionNo(pallet_position);
        Station station = stationService.getStationByNo(station3sByPositionNo);
        keyFieldsMap.put("STATION_NO3", station.getStationNo());
        if (palletBasic != null) {
            keyFieldsMap.put("PALLET_NO", palletBasic.getPallet_no());
            keyFieldsMap.put("CCS_PALLET_NO", palletBasic.getCcs_pallet_no());
        }
        logStationNo = station.getStationNoL1();
        //2)如果第1）步获取的托盘数据不为空并且第1）步获取的中控托盘编号为空并且入参的中控托盘编号不为空，根据第1）步的id修改“托盘基础信息表”的“中控托盘编号”为入参的中控托盘编号。
        if (palletBasic!=null&&palletBasic.getCcs_pallet_no()==null&&ccs_pallet_no!=null){
            palletBasic.setCcs_pallet_no(ccs_pallet_no);
            palletBasicService.update(palletBasic);
            jsonObject.put("code",0);
            jsonObject.put("message","更新中控托盘编号成功！");
            log.info(logService.formatMap("【转换】【RFID接收托盘就绪】更新中控托盘编号成功", logStationNo, "", keyFieldsMap));
            return jsonObject;
        }
        //3)如果第1）步获取的托盘数据不为空，结束处理。
        if (palletBasic!=null){
            jsonObject.put("code",1);
            jsonObject.put("message","已存在RFID！");
            //根据托盘位置编号，更新“呼叫托盘临时表”的“RFID最后时间”为当前系统时间。
//            log.debug(logService.formatMap("【转换】【RFID接收托盘就绪】已存在RFID", logStationNo, "", keyFieldsMap));
            return jsonObject;
        }
        SynxCallPalletTemp palletPositionNo = synxCallPalletTempService.findByField("pallet_position_no", pallet_position);
        if (palletPositionNo!=null){
            palletPositionNo.setCreate_time(new Date());
            synxCallPalletTempService.save(palletPositionNo);
            jsonObject.put("code",1);
            jsonObject.put("message","当前托盘在分拣系统中已经被拉走物理托盘等待拉走中...！");
            log.info(logService.formatMap("【转换】【RFID接收托盘就绪】当前托盘在分拣系统中已经被拉走物理托盘等待拉走中...！", logStationNo, "", keyFieldsMap));
            return jsonObject;
        }
        //4)如果第1）步获取的托盘数据为空，则执行一下逻辑:
        //5)调用核心托盘就绪。
        //①　组织报文。

        PalletPosition palletPosition = palletPositionService.findByID(pallet_position);

        JSONArray pallets = new JSONArray();//声明托盘列表
        JSONObject obj = new JSONObject();//声明报文内容对象。
        obj.put("pallet_position_no",pallet_position);
        obj.put("pallet_no",ccs_pallet_no);
        obj.put("pallet_status",0);
        obj.put("pallet_size_type",Integer.valueOf(palletPosition.getPallet_type_id()));
        obj.put("pallet_usage",0);
        obj.put("partList",null);
        pallets.add(obj);
        JSONObject object = new JSONObject();
        object.put("pallets",pallets);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpRequestBody data = new IicpRequestBody();
        String request_code = UUID.randomUUID().toString();
        data.setRequest_code(request_code);
        data.setRequest_name("接收托盘就绪");
        data.setRequest_time(sdf.format(new Date()));
        //data.setRequest_data(obj);
        data.setRequest_data(object);
        data.setResend_status(1);
        String url = casingService.getInterfaceUrl("1107");
        IicpResponseBody iicpResponseBody = casingService.sendMESReportPost(url, data, "1107");
        String response_result = iicpResponseBody.getResponse_result();
        if ("0".equals(response_result)){
            jsonObject.put("code",0);
//            log.info(logService.formatMap("【转换】【RFID接收托盘就绪】已成功接收托盘编号", logStationNo, "", keyFieldsMap));
            jsonObject.put("message","已成功接收托盘编号");
        }else{
            jsonObject.put("code",2);
            jsonObject.put("message",StringUtils.getLogErrorKey(iicpResponseBody,url));
//            log.error(logService.formatMap("【转换】【RFID接收托盘就绪】托盘编号不存在", logStationNo, "", keyFieldsMap));
        }
        return jsonObject;
    }

    public void noRfidInfoCallPallet() {
        //②　获取“需要呼叫空托盘的数据列表”。从“呼叫托盘临时表”中获取“RFID最后时间”大于系统时间30s以上的数据。
        List<Map<String, Object>> list = synxCallPalletTempService.findListBySql("select id,pallet_position_no,pending_url,pending_content from synx_call_pallet_temp where create_time < DATE_SUB(NOW(),INTERVAL 30 SECOND)", null);
        //③　如果“需要呼叫空托盘的数据列表”不为空，遍历该列表中每条数据，执行以下逻辑：
        if (list != null && list.size() > 0) {
            for (Map<String, Object> map : list) {
                //a.从当前记录中获取AGV“发送地址”和“待发送内容”，向AGV“发送地址”发送“待发送内容”。
                String pending_url = map.get("pending_url").toString();
                String back_pallet_position_no = map.get("pallet_position_no").toString();
                String pending_content = map.get("pending_content").toString();
                JSONObject pending_content_object = JSONObject.parseObject(pending_content);
                String id = map.get("id").toString();
                JSONObject respnseObject = new JSONObject();
                Map<String, Object> returnMap = null;
                boolean result = false;
                LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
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
                    keyFieldsMap.put("PALLET_NO",palletBasic.getPallet_no());
                }else {
                    keyFieldsMap.put("DETAIL","托盘就绪前的状态["+standardStatus+"],托盘就绪前的就绪状态[未就绪]。");
                }
                keyFieldsMap.put("PALLET_POSITION_NO",palletPositionNoForKeyMap);
                keyFieldsMap.put("MODULE","托盘记录");
                keyFieldsMap.put("reqCode",pending_content_object.get("reqCode"));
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
                try {
                    returnMap = PostUtil.sendPost("",pending_url, pending_content);
                } catch (Exception ignored) {
                }
                respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
                String code = StringUtils.getStringValue(respnseObject.getString("code"));
                if ("0".equals(code)){
                    result = true;
                    String logMsg = "【转换】向物流系统发送【通知更换/呼叫托盘】空托盘拉回发送成功";
                    String message = pending_content + JSON.toJSONString(respnseObject);
                    log.info(logService.formatMap(logMsg, logStationNo, message, keyFieldsMap));
                }else {
                    result = false;
                    String logMsg = "【转换】向物流系统发送【通知更换/呼叫托盘】空托盘拉回发送失败";
                    String message = pending_content + JSON.toJSONString(respnseObject);
                    log.error(logService.formatMap(logMsg, logStationNo, message, keyFieldsMap));
                }
                if (result){
                    //b.如果给AGV发送成功：
                    //从redis中获取key为“iicpWeb:synxfj:palletReady”的map值，修改该map中key为“flag”的值为true（呼叫空托盘成功），更新到redis中。
                    BoundListOperations boundListOperationsByKey = redisService.getBoundListOperationsByKey("iicpWeb:synxfj:palletReady");
                    List range = boundListOperationsByKey.range(0, -1);//获取所有列表值
                    // Map<String,Object> redisMap = new HashMap<>();
                    //        redisMap.put("flag",true);
                    //        redisMap.put("pallet_position_no",back_pallet_position_no);
                    //        redisMap.put("reqCode",reqCode);
                    for (Object object:range){
                        JSONObject jsonObject = JSONObject.parseObject(object.toString());

                        String palletPositionNo = jsonObject.get("pallet_position_no").toString();
                        if (palletPositionNo.equals(back_pallet_position_no)){
                            //更新到redis缓存中
                            boundListOperationsByKey.remove(1,object);
                            jsonObject.put("flag",true);
                            boundListOperationsByKey.rightPush(JSON.toJSONString(jsonObject));
                            break;
                        }
                    }

                    //从“呼叫托盘临时表”删除当前数据记录。
                    synxCallPalletTempService.delete(id);

                }



            }
        }




    }
}
