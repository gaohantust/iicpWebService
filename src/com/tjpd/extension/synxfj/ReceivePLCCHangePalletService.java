package com.tjpd.extension.synxfj;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.system.service.SelectService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.plc.kepserverConnector.UtgardToKepserver;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Service
public class ReceivePLCCHangePalletService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceivePLCCHangePalletService.class);
    private final LogService logService = new LogService();

    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private StationService stationService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private DictionaryService dictionaryService;

    /**
     * PLC通知更换托盘/呼叫托盘
     *
     * @param parameters
     * @return
     */
    public boolean receivePLCCHangePallet(Map parameters) {
        String redis_plcChangePallet = Global.redis_PLCChangePallet;
        String key = null;
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        keyFieldsMap.put("MODULE","托盘记录");
        //1)	获取key。从入参parameters中获取key值。
        for (Object obj : parameters.keySet()) {
            if (obj != null) {
                key = obj.toString();
            }
        }
        //2)	获取产线。从key中截取产线。
        String line = key.substring(key.indexOf("_") + 1, key.indexOf("_") + 2);//产线
        //3)	获取托盘位置编号，从key中截取托盘位置编号。
        String pallet_position_id = key.substring(key.lastIndexOf("_") + 1);//托盘位置号
        //4)	获取托盘位置是否存在托盘。根据托盘位置编号从“托盘基础信息表”获取数据，如果存在数据说明该托盘位置存在托盘，如果不存在数据则说明该托盘位置不存在托盘。
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_id);
        String parent_pallet_position_id = palletPosition.getParent_position_id();//父托盘位置id
        String stationNameL1 = "XTJK";
        List<StationPalletRelation> stationPalletRelationList = null;
        if (parent_pallet_position_id==null||"".equals(parent_pallet_position_id)) {//如果为空，说明该位置号无父托盘
            stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", pallet_position_id);
        } else {
            stationPalletRelationList = stationPalletRelationService.findListByField("parentPalletPositionId", parent_pallet_position_id);
        }
        StringBuilder stationValue = new StringBuilder();
        for (StationPalletRelation stationPalletRelation : stationPalletRelationList) {
            String station3 = stationPalletRelation.getStationId();//3级工位
            Station station = stationService.getStationByNo(station3);
            String stationShortName = station.getStationShortName();//3级工位简称
            stationNameL1 = station.getStationNoL1();//一级工位
            stationValue.append(station3 + "," + stationShortName + " ");
        }
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_id);
        keyFieldsMap.put("STATION_NO3", stationValue);
        keyFieldsMap.put("REQCODE", UUIDGenerator.getUUID());
        try {
            //7)	将PLC呼叫的托盘位置放到key为“iicpWeb:synxfj:PLCChangePallet”的redis中。
            //List<Map<String, Object>> mapArrayList = new ArrayList<>();
            //将设计中的第7步移到第五步之前
            Map<String, Object> mapValue = new HashMap<>();
            mapValue.put("pallet_position_id", pallet_position_id);
            //mapArrayList.add(mapValue);
            List originalData = (List) redisService.get(redis_plcChangePallet);
            if (originalData == null){
                originalData = new ArrayList();
            }
            originalData.add(mapValue);
            redisService.set(redis_plcChangePallet, originalData);
            //5)	如果第4）存在托盘，调用核心分拣系统的更换托盘逻辑。
            if (palletBasic != null) {
                Integer pallet_status = palletBasic.getStatus();
                Integer status = pallet_status;
                String pallet_state = dictionaryService.replace("pallet_state", String.valueOf(status));
                String pallet_no = palletBasic.getPallet_no();//托盘编号
                String ccs_pallet_no = palletBasic.getCcs_pallet_no();//中控托盘编号
                String pallet_short_name = palletPosition.getPallet_short_name();//托盘位置简称
                keyFieldsMap.put("DETAIL", "托盘就绪前状态为"+""+pallet_state+"");
                keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_id + "," + pallet_short_name);
                keyFieldsMap.put("PALLET_NO", pallet_no);
                keyFieldsMap.put("CCS_PALLET_NO", ccs_pallet_no);
                //调用“changePalletService”中的“changePallet”方法。入参为托盘位置编号和flag（默认为1）。
                if (pallet_status == 5 || pallet_status == 6){
                    keyFieldsMap.put("点位值",JSON.toJSONString(parameters));
                    log.info(logService.formatMap("【转换】从PLC系统接收【PLC通知更换托盘/呼叫托盘】接收成功",stationNameL1,JSON.toJSONString(parameters),keyFieldsMap));
                    return true;
                }
                log.info(logService.formatMap("【转换】PLC强制调用【更换托盘】",stationNameL1,JSON.toJSONString(parameters),keyFieldsMap));
                changePalletService.changePallet(pallet_position_id, 1,null);
            }else {
                //6)	如果第4）不存在托盘,调用核心分拣系统的呼叫空托盘逻辑。
                //调用“changePalletService”中的“changePalletReport”方法。入参为托盘位置编号。
                changePalletService.changePalletReport(pallet_position_id,"2");
            }
            //8)	给PLC点位复位。
            //①　声明map对象并赋值。key为第1）步中key，值为false。
            Map<String, Object> map = new HashMap<>();
            map.put(key, false);
            //②调用工具类的UtgardToKepserver.writeOPCServer（map），进行复位。
            Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
            keyFieldsMap.put("点位值",JSON.toJSONString(parameters));
            //String res = JSON.toJSONString(map);
            if (aBoolean){
                log.info(logService.formatMap("【转换】从PLC系统接收【PLC通知更换托盘/呼叫托盘】接收成功",stationNameL1,JSON.toJSONString(parameters),keyFieldsMap));
                //log.info(logService.formatMap("【转换】复位托盘",stationNameL1,res,keyFieldsMap));
            }else {
                log.error(logService.formatMap("【转换】从PLC系统接收【PLC通知更换托盘/呼叫托盘】接收异常",stationNameL1,JSON.toJSONString(parameters),keyFieldsMap));
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            keyFieldsMap.put("ERROR", e.getMessage());
            keyFieldsMap.put("DETAIL", "请配置中控接口地址");
            log.error(logService.formatMap("【转换】从PLC系统接收【PLC通知更换托盘/呼叫托盘】接收异常",stationNameL1,JSON.toJSONString(parameters),keyFieldsMap));
            return false;
        }
    }
}
