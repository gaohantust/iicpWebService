package com.tjpd.sortingMatching.ccs.partDistance.service;

import com.alibaba.fastjson.JSON;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.PartDistance;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 接收读取编码器值信号处理类
 **/
@Service
public class PartDistanceService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(PartDistanceService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private ReadWrite readWrite;

    public long dataProcessing() {
        return receivePartRealtimePosition();
    }

    public long receivePartRealtimePosition() {
        //根据接口的英文名查询plc配置信息
        long partRealtimePosition = 0L;
        try {
            Map<String, Object> map = readWrite.readS7PLC("partDistance","XTJK");
            PartDistance partDistance = JSON.parseObject(JSON.toJSONString(map.get("partDistance")), PartDistance.class);
            partRealtimePosition = partDistance.part_distance;
        } catch (Exception e) {
            Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
            keyMap.put("ERROR",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("接收读取编码器值信号异常", "XTJK","", keyMap));
        }

        return partRealtimePosition;
    }

    public long receivePartRealtimePosition(long start_position) {
        //根据接口的英文名查询plc配置信息
        long partRealtimePosition = 0L;
        try {
            Map<String, Object> map = readWrite.readS7PLC("partDistance","XTJK");
            PartDistance partDistance = JSON.parseObject(JSON.toJSONString(map.get("partDistance")), PartDistance.class);
            partRealtimePosition = partDistance.part_distance;
        } catch (Exception e) {
            //如果读取报错使用上一个工件的实时编码器值
            partRealtimePosition = start_position;
            Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
            keyMap.put("ERROR",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("接收读取编码器值信号异常", "XTJK","", keyMap));
        }

        return partRealtimePosition;
    }
}
