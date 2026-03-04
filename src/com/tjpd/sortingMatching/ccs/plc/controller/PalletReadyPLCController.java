package com.tjpd.sortingMatching.ccs.plc.controller;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.BigPartRealPalletReady;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.ReturnVirtualPalletStep;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.SmallPartRealPalletReady;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.plc.virtualPalletReady.VirtualPalletReadyService;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.support.WebApplicationObjectSupport;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class PalletReadyPLCController extends WebApplicationObjectSupport implements Job {
    private static boolean isRunning = false;
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(BaseController.class);//新增
    private final LogService logService = new LogService();

    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        //(1)每1000ms轮询一次，如果当前处理没有处理完成，不处理下次轮询。
        if (isRunning){
            return;
        }
        isRunning = true;
        try {
            smallPartRealPalletReadyPLC();
            bigPartRealPalletReadyPLC();
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            isRunning = false;
        }

    }

    public void smallPartRealPalletReadyPLC() {
        StationPalletRelationService  stationPalletRelationService = BeanUtil.getBean(StationPalletRelationService.class);
        //(2)获取redis中“iicpWeb:robotStation:readyPalletLock”的写锁。
        IicpLock iicpLock= BeanUtil.getBean(IicpLock.class);
        ReadWrite readWrite= BeanUtil.getBean(ReadWrite.class);
        RedisService redisService= BeanUtil.getBean(RedisService.class);
        String lockkey = "iicpWeb:robotStation:readyPalletLock";
        iicpLock.lock(lockkey);
        //(3)读取PLC“发送小件码盘工位实物托盘就绪”的状态。
        String interface_en_name = "smallPartRealPalletReady";
        Map<String, Object> map = readWrite.readS7PLC(interface_en_name, "XTJK");
        SmallPartRealPalletReady smallPartRealPalletReady = JSON.parseObject(JSON.toJSONString(map.get(interface_en_name)), SmallPartRealPalletReady.class);
        //(4)发送“发送小件码盘工位实物托盘就绪”信息。
        //①　如果“状态”为1（接收方需处理），说明接收方还读取数据，执行以下清理逻辑：
        String key = "iicpWeb:robotStation:readyPalletList";
        if (smallPartRealPalletReady.status == 1){
            //从redis的key为“iicpWeb:robotStation:readyPalletList”的列表中获取第一个托盘信息。
            // 如果托盘信息的“创建时间”早与当前时间5s,则从redis列表中删除当前托盘信息。
            if (redisService.lGetListSize(key) > 0){
                Object lGetIndex = redisService.lGetIndex(key, 0);
                if (lGetIndex != null){
                    Map readyMap = JSON.parseObject(JSON.toJSONString(lGetIndex), Map.class);
                    String createTime = readyMap.get("create_time").toString();
                    Date date = DateUtils.formatDateStr(createTime);
                    if (System.currentTimeMillis() - date.getTime() > 5000){
                        redisService.lRemove(key, 1, readyMap);
                    }
                }
            }
        }
        //②　如果“状态”为0（默认），说明接收方已处理，执行以下清理逻辑：
        //从redis中“iicpWeb:robotStation:readyPalletList”获取第一个托盘信息，
        // 组织“smallPartRealPalletReady”结构体，向PLC发送信息。
        //释放redis中“iicpWeb:robotStation:readyPalletLock”的写锁。
        if (smallPartRealPalletReady.status == 0){
            if (redisService.lGetListSize(key) > 0){
                Object lGetIndex = redisService.lGetIndex(key, 0);
                if (lGetIndex != null){
                    Map readyMap = JSON.parseObject(JSON.toJSONString(lGetIndex), Map.class);
                    SmallPartRealPalletReady smallPartRealPalletReadyToWrite = new SmallPartRealPalletReady();
                    smallPartRealPalletReadyToWrite.status = 1;
                    smallPartRealPalletReadyToWrite.palletPositionNo = readyMap.get("palletPositionNo").toString();
                    smallPartRealPalletReadyToWrite.ccsPalletNo = readyMap.get("ccsPalletNo").toString();
                    smallPartRealPalletReadyToWrite.palletStatus = Integer.parseInt(readyMap.get("pallet_status").toString());
                    String toJSONString = JSON.toJSONString(smallPartRealPalletReadyToWrite, SerializerFeature.WriteMapNullValue);
                    Map<String,Object> writeMap = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
                    StationPalletRelation palletRelation = stationPalletRelationService.findByField("palletPositionId", smallPartRealPalletReadyToWrite.palletPositionNo);
                    String stationId = palletRelation.getStationId();
                    Station stationByNo = stationPalletRelationService.getStationByNo(stationId);
                    readWrite.writeS7PLC(interface_en_name,writeMap, stationByNo.getStationNoL1());
                    Map<String, Object> keyMap = new HashMap<>();
                    keyMap.put("PALLET_POSITION_NO", smallPartRealPalletReadyToWrite.palletPositionNo);
                    keyMap.put("CCS_PALLET_NO", smallPartRealPalletReadyToWrite.ccsPalletNo);
                    keyMap.put("STATION_NO3",stationByNo.getStationNo() + ", " + stationByNo.getStationShortName());
                    log.info(logService.formatMap("向PLC发送【发送小件码盘工位实物托盘就绪】发送成功", stationByNo.getStationNoL1(),JSON.toJSONString(smallPartRealPalletReadyToWrite), keyMap));

                    redisService.lRemove(key, 1, lGetIndex);
                }
            }
        }
        iicpLock.unLock(lockkey);
    }

    public void bigPartRealPalletReadyPLC() {
        StationPalletRelationService  stationPalletRelationService = BeanUtil.getBean(StationPalletRelationService.class);

        //(2)获取redis中“iicpWeb:trussStation:readyPalletLock”的写锁。。
        IicpLock iicpLock= BeanUtil.getBean(IicpLock.class);
        ReadWrite readWrite= BeanUtil.getBean(ReadWrite.class);
        RedisService redisService= BeanUtil.getBean(RedisService.class);
        String lockKey = "iicpWeb:trussStation:readyPalletLock";
        iicpLock.lock(lockKey);
        //(3)读取PLC“发送小件码盘工位实物托盘就绪”的状态。
        String interface_en_name = "bigPartRealPalletReady";
        Map<String, Object> map = readWrite.readS7PLC(interface_en_name, "XTJK");
        BigPartRealPalletReady bigPartRealPalletReady = JSON.parseObject(JSON.toJSONString(map.get(interface_en_name)), BigPartRealPalletReady.class);
        //(4)发送“发送大件码盘工位实物托盘就绪”信息。
        //①　如果“状态”为1（接收方需处理），说明接收方还读取数据，执行以下清理逻辑：
        String key = "iicpWeb:trussStation:readyPalletList";
        if (bigPartRealPalletReady.status == 1){
            //从redis的key为“iicpWeb:trussStation:readyPalletList”的列表中获取第一个托盘信息。
            // 如果托盘信息的“创建时间”早与当前时间5s,则从redis列表中删除当前托盘信息。
            if (redisService.lGetListSize(key) > 0){
                Object lGetIndex = redisService.lGetIndex(key, 0);
                if (lGetIndex != null){
                    Map readyMap = JSON.parseObject(JSON.toJSONString(lGetIndex), Map.class);
                    String createTime = readyMap.get("create_time").toString();
                    Date date = DateUtils.formatDateStr(createTime);
                    if (System.currentTimeMillis() - date.getTime() > 5000){
                        redisService.lRemove(key, 1, readyMap);
                    }
                }
            }
        }
        //②　如果“状态”为0（默认），说明接收方已处理，执行以下清理逻辑：
        //从redis中“iicpWeb:trussStation:readyPalletList”获取第一个托盘信息，
        // 组织“bigPartRealPalletReady”结构体，向PLC发送信息。
        //释放redis中“iicpWeb:trussStation:readyPalletLock”的写锁。
        if (bigPartRealPalletReady.status == 0){
            if (redisService.lGetListSize(key) > 0){
                Object lGetIndex = redisService.lGetIndex(key, 0);
                if (lGetIndex != null){
                    Map readyMap = JSON.parseObject(JSON.toJSONString(lGetIndex), Map.class);
                    BigPartRealPalletReady bigPartRealPalletReadyToWrite = new BigPartRealPalletReady();
                    bigPartRealPalletReadyToWrite.status = 1;
                    bigPartRealPalletReadyToWrite.palletPositionNo = readyMap.get("palletPositionNo").toString();
                    bigPartRealPalletReadyToWrite.ccsPalletNo = readyMap.get("ccsPalletNo").toString();
                    bigPartRealPalletReadyToWrite.palletStatus = Integer.parseInt(readyMap.get("pallet_status").toString());
                    String toJSONString = JSON.toJSONString(bigPartRealPalletReadyToWrite, SerializerFeature.WriteMapNullValue);
                    Map<String,Object> writeMap = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
                    StationPalletRelation palletRelation = stationPalletRelationService.findByField("palletPositionId", bigPartRealPalletReadyToWrite.palletPositionNo);
                    String stationId = palletRelation.getStationId();
                    Station stationByNo = stationPalletRelationService.getStationByNo(stationId);
                    readWrite.writeS7PLC(interface_en_name,writeMap, stationByNo.getStationNoL1());
                    Map<String, Object> keyMap = new HashMap<>();
                    keyMap.put("PALLET_POSITION_NO", bigPartRealPalletReadyToWrite.palletPositionNo);
                    keyMap.put("CCS_PALLET_NO", bigPartRealPalletReadyToWrite.ccsPalletNo);
                    keyMap.put("STATION_NO3",stationByNo.getStationNo() + ", " + stationByNo.getStationShortName());
                    log.info(logService.formatMap("向PLC发送【发送大件码盘工位实物托盘就绪】发送成功", stationByNo.getStationNoL1(),JSON.toJSONString(bigPartRealPalletReadyToWrite), keyMap));

                    redisService.lRemove(key, 1, lGetIndex);
                }
            }
        }
        iicpLock.unLock(lockKey);
    }
}
