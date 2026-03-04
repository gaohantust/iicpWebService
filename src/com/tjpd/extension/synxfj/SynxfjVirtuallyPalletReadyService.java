package com.tjpd.extension.synxfj;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.palletReady.controller.PalletReadyController;
import com.tjpd.sortingMatching.ccs.plc.kepserverConnector.UtgardToKepserver;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Service
public class SynxfjVirtuallyPalletReadyService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(SynxfjPalletReadyService.class);
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;

    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletReadyController palletReadyController;
    @Autowired
    private PalletBasicService palletBasicService;

    /**
     * 接收虚拟托盘就绪
     * @param parameters
     * @return
     */
    public boolean palletReady(Map parameters ){
        String key = null;
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        //1)	获取key。从入参parameters中获取key值。
        for (Object obj : parameters.keySet()) {
            if (obj!=null){
                key= obj.toString();
            }
        }
        String stationNameL1 = "XTJK";
        //area_A_1_8_locked_STZ1110
        //2)	获取产线。从key中截取产线。
        String[] keyArray = key.split("_");
        if (keyArray.length<6){
            log.error(logService.formatMap(key+"不为托盘位置",stationNameL1,"",keyFieldsMap));
            return false;
        }
//        String line = key.substring(key.indexOf("_") + 1, key.indexOf("_") + 2);//产线
        String line = keyArray[1];
        //3)	获取托盘位置编号，从key中截取托盘位置编号。
//        String pallet_position_id = key.substring(key.lastIndexOf("_")+1);//托盘位置号
        String pallet_position_id = keyArray[5];
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_id);
        String parent_pallet_position_id = palletPosition.getParent_position_id();//父托盘位置id
        /*查询1级工位*/
        List<StationPalletRelation> stationPalletRelationList=null;
        if (parent_pallet_position_id==null||"".equals(parent_pallet_position_id)){//如果为空，说明该位置号无父托盘
            stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", pallet_position_id);
        }else {
            stationPalletRelationList = stationPalletRelationService.findListByField("parentPalletPositionId", parent_pallet_position_id);
        }
        int size = stationPalletRelationList.size();
        String[] stationValue = new String[size];
        for (int i = 0; i < size; i++) {
            String station3 = stationPalletRelationList.get(i).getStationId();
            Station station = stationService.getStationByNo(station3);
            String stationShortName = station.getStationShortName();//3级工位简称
            stationNameL1 = station.getStationNoL1();//一级工位
            String value = station3 + "," + stationShortName;
            stationValue[i] = value;
        }
//        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_id);
//        if (palletBasic!=null){
//
//            log.error(logService.formatMap("当前托盘位置无法就绪新托盘，请等待旧托盘更换完毕后就绪新的托盘",stationNameL1,"",keyFieldsMap));
//            return false;
//
//        }
//        String pallet_no = palletBasic.getPallet_no();//托盘编号
//        String ccs_pallet_no = palletBasic.getCcs_pallet_no();//中控托盘编号
        String pallet_short_name = palletPosition.getPallet_short_name();//托盘位置简称
        keyFieldsMap.put("STATION_NO3",stationValue);
        keyFieldsMap.put("PALLET_POSITION_NO",pallet_position_id+","+pallet_short_name);
//        keyFieldsMap.put("PALLET_NO",pallet_no);
//        keyFieldsMap.put("CCS_PALLET_NO",ccs_pallet_no);
        keyFieldsMap.put("DETAIL","托盘就绪前的状态[启用],托盘就绪前的就绪状态[已就绪]");
        //4)调用核心分拣系统托盘就绪。
        //①　组织报文。
        //a.	声明托盘列表。JSONArray pallets = new JSONArray()。
        JSONArray pallets = new JSONArray();
        //b.	声明报文内容对象。JSONObject obj = new JSONObject()
        JSONObject obj = new JSONObject();
        //c.	给obj添加key为“pallet_position_no”，值为第3）步中托盘位置编号。
        obj.put("pallet_position_no",pallet_position_id);
        //d.	给obj添加key为“pallet_no”，值为“”。
        obj.put("pallet_no","");
        //e.	给obj添加key为“pallet_status”，值为“0”。
        obj.put("pallet_status",0);
        //f.	给obj添加key为“pallet_size_type”，值为“20”。
        obj.put("pallet_size_type",Integer.valueOf(palletPosition.getPallet_type_id()));
        //g.	给obj添加key为“pallet_usage”，值为“0”。
        obj.put("pallet_usage",0);
        //h.	给obj添加key为“partlist”，值为空数组。
        obj.put("partlist",new JSONArray());
        pallets.add(obj);
        //i.	声明报文对象。IicpRequestBody data = new IicpRequestBody ()。
        IicpRequestBody data = new IicpRequestBody();
        //j.	给data添加“key”为“request_code”，值为UUID。
        data.setRequest_code(UUIDGenerator.getUUID());
        //k.	给data添加“key”为“request_name”，值为“接收虚拟托盘就绪”。
        data.setRequest_name("接收虚拟托盘就绪");
        //l.	给data添加“key”为“request_time”，值为当前系统时间。
        Date date = new Date();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat();
        String time = simpleDateFormat.format(date);
        data.setRequest_time(time);
        //m.	给data添加“key”为“request_data”，值为第a步中的“托盘列表（pallets）”。
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("pallets",pallets);
        data.setRequest_data(jsonObject);
        //②　调用“PalletReadyController”中“palletReady”方法。
        String jsonString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        //jsonString替换为----
        JSONObject object = new JSONObject();
        object.put("area_" + line + "_3_2_isReady_" + line + "PV01", 1);
        String toJSONString = JSON.toJSONString(object);
        try {
            IicpResponseBody iicpResponseBody = palletReadyController.palletReady(data);
            if ("0".equals(iicpResponseBody.getResponse_result())){
                //5)	给PLC点位复位。
                //③　声明map对象并赋值。key为“area_{产线}_3_2_isReady_{产线}PV01”，值为false。
                HashMap<String, Object> map = new HashMap<>();
                HashMap<String, Object> map2 = new HashMap<>();
                map.put("area_"+line+"_3_2_isReady_"+line+"PV01",0);
                map2.put("area_"+line+"_3_2_isReady_"+line+"PV01",1);
                keyFieldsMap.put("点位值",JSON.toJSONString(map2));
                keyFieldsMap.put("MODULE","托盘记录");
                //④　调用工具类的UtgardToKepserver.writeOPCServer（map），进行复位。
                UtgardToKepserver.writeOPCServer(map);
                log.info(logService.formatMap("【转换】从PLC系统接收【接收虚拟托盘就绪】接收成功",stationNameL1,toJSONString,keyFieldsMap));
                return true;
            }else {
                keyFieldsMap.put("ERROR",iicpResponseBody.getResponse_result());
                log.error(logService.formatMap("【转换】从PLC系统接收【接收虚拟托盘就绪】接收失败",stationNameL1,toJSONString,keyFieldsMap));
                return false;
            }
        }catch (Exception e){
            e.printStackTrace();
            keyFieldsMap.put("ERROR",e.getMessage());
            log.error(logService.formatMap("【转换】从PLC系统接收【接收虚拟托盘就绪】接收异常",stationNameL1,toJSONString,keyFieldsMap));
            return false;
        }
    }
}
