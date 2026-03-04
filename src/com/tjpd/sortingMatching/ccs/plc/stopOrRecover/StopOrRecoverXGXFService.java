package com.tjpd.sortingMatching.ccs.plc.stopOrRecover;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.Global;
import com.tjpd.setting.station.controller.StationController;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.PlcStopOrRecover;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.stopOrRecoverLine.service.StopOrRecoverLineService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;


@Service("stopOrRecoverXGXFService")
public class StopOrRecoverXGXFService implements StopOrRecover {
    private final static Logger log = LoggerFactory.getLogger(StopOrRecoverXGXFService.class);
    private LogService logService = new LogService();
    @Autowired
    private StopOrRecoverLineService stopOrRecoverLineService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private StationController stationController;
    @Autowired
    private StationService stationService;
    @Autowired
    private ReadWrite readWrite;
    @Autowired
    private DictionaryService dictionaryService;


    /**
     * 从PLC接收停线或恢复信号(徐工消防)
     * stop_or_recover 1停线或2恢复、scope范围（1整线；2：机器人小件输送线；3：桁架中大件输送线；）
     * @param status
     * @param stop_or_recover 1停线或2恢复
     * @param scope  范围（1整线；2：机器人小件输送线；3：桁架中大件输送线；）
     * @param interface_en_name
     */
    @Override
    public void process(int status, int stop_or_recover, int scope, String interface_en_name) {
        if (1==1){
            return;
        }
        //A.接收到PLC发送的“停线”信号，首先调用强制结束功能。
//        Station stationByNo = stationService.getStationByNo("A23A00");
//        if (stop_or_recover == 1){
//            //a.设置redis缓存中“iicpWeb:trussSortingStation1:existException”为true。
//
//            redisService.set(Global.redis_existException,true);
//            //b.调用强制结束功能。调用“StationController”类中的“stopsorting”方法（入参二级停靠位为“A23A00”，结束方式为“2”）进行强制结束。
//            stationController.stopSorting("A23A00",2);
//            log.debug(logService.formatMap("【转换】向中控子系统发送【从PLC接收停线或恢复信号】设置"+Global.redis_existException+"的值为true",stationByNo.getStationNoL1(),null,null));
//            redisService.set("iicpWeb:trussSortingStation1:notExistException",false);
//
//        }else {//B.接收到PLC发送的“恢复”信号，设置redis缓存。
//            stationByNo = stationService.getStationByNo("A25A00");
//            //a.设置redis缓存中“iicpWeb:trussSortingStation1:existException”为false。
//            log.debug(logService.formatMap("【转换】向中控子系统发送【从PLC接收停线或恢复信号】设置"+Global.redis_existException+"的值为true",stationByNo.getStationNoL1(),null,null));
//            redisService.set(Global.redis_existException,false);
//            //b.调用强制结束功能。如果二级停靠位为“A25A00”，则调用“StationController”类中的“stopsorting”方法（入参二级停靠位为“A25A00”，结束方式为“2”）进行强制结束。
//            stationController.stopSorting("A25A00",2);
//            log.debug(logService.formatMap("【转换】向中控子系统发送【从PLC接收停线或恢复信号】设置iicpWeb:trussSortingStation1:existException的值为false",stationByNo.getStationNoL1(),null,null));
//
//            //a.设置redis缓存中“iicpWeb:trussSortingStation1:notExistException”为“true”。
//            redisService.set("iicpWeb:trussSortingStation1:notExistException",true);
//            log.debug(logService.formatMap("【转换】向中控子系统发送【从PLC接收停线或恢复信号】设置iicpWeb:trussSortingStation1:notExistException的值为true",stationByNo.getStationNoL1(),null,null));
//
//        }


//        Map<String,Object> keyFieldsMap = new LinkedHashMap<>();
//        String stopOrRecover = dictionaryService.replace("stopOrRecover", stop_or_recover + "");
//        String scopeStr = dictionaryService.replace("scope", scope + "");
//        keyFieldsMap.put("status",status);
//        keyFieldsMap.put("STOPORRECOVER",stop_or_recover+"_"+stopOrRecover);
//        keyFieldsMap.put("scope",scope+"_"+scopeStr);
//        keyFieldsMap.put("DETAIL","总线PLC向分拣小中控PLC子模块发送停线或恢复信号，例如当砂光机出现故障时");


//        PlcStopOrRecover plcStopOrRecover = new PlcStopOrRecover();
//        plcStopOrRecover.status = 0;
//        plcStopOrRecover.stopOrRecover = stop_or_recover;
//        plcStopOrRecover.scope = scope;

//        String toJSONString = JSON.toJSONString(plcStopOrRecover, SerializerFeature.WriteMapNullValue);
//        Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
//        readWrite.writeS7PLC(interface_en_name,map,stationByNo.getStationNoL1());
//        log.debug(logService.formatMap("获取"+Global.redis_existException+"的值为："+redisService.get(Global.redis_existException),stationByNo.getStationNoL1(),null,null));
//        plcStopOrRecover.status = status;
//        log.info(logService.formatMap("【转换】向中控子系统发送【从PLC接收停线或恢复信号】发送成功",stationByNo.getStationNoL1(),JSON.toJSONString(plcStopOrRecover),keyFieldsMap));



    }
}
