package com.tjpd.sortingMatching.ccs.receiveTask.service;

import com.alibaba.fastjson.JSON;
import com.serotonin.modbus4j.exception.ErrorResponseException;
import com.serotonin.modbus4j.exception.ModbusInitException;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.pulish.PartPolishTemplate.service.PartPolishTemplateService;
import com.tjpd.pulish.polisher.domain.Polisher;
import com.tjpd.pulish.polisher.service.PolisherService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sorting.stationPartTemplateRealtimes.damain.StationPartTemplateRealtimes;
import com.tjpd.sorting.stationPartTemplateRealtimes.service.StationPartTemplateRealtimesService;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class StartToPolishFromPLCService extends CommonMethod {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(StartToPolishFromPLCService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private ReadWrite readWrite;
    @Autowired
    private PolisherService polisherService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private PartPolishTemplateService partPolishTemplateService;
    @Autowired
    private StationPartTemplateRealtimesService stationPartTemplateRealtimesService;
    /**
     *方法名称：process(String stationNo)
     * 入参：stationNo 工位编号
     * 返回值：true/false
     */
    public boolean process(String stationNo){
        //（1）验证工位编号是否为空。如果入参的工位编号为空，
        // 则首先记录错误日志“从PLC【接收开始打磨信号】的工位编号为空。”，其次调用“反馈开始打磨验证结果信号”，入参为：状态为2，工位编号为空。
        String logMsg = "";
        Map<String,Object> keyFieldsMap = new HashMap<>();
        keyFieldsMap.put("STATION_NO1", stationNo);
        if(StringUtils.isEmpty(stationNo)){
            logMsg = "从PLC【接收开始打磨信号】的工位编号为空。";
            log.error(logService.formatMap(logMsg, "XTJK", null, keyFieldsMap));
            process(2, stationNo);
            return false;
        }
        //（2）验证工位编号是否正确。
        // 根据工位编号，调用“”类的“”方法，获取三级工位实体，
        // 如果三级工位实体为空，则首先记录错误日志“从PLC【接收开始打磨信号】的工位编号不正确。”，
        // 其次调用“反馈开始打磨验证结果信号”，入参为：状态为3，工位编号为入参的工位编号。
        Station station =getStationByNo(stationNo);
        if(station == null){
            logMsg = "从PLC【接收开始打磨信号】的工位编号不正确。";
            log.error(logService.formatMap(logMsg, "XTJK", null, keyFieldsMap));
            process(3, stationNo);
            return false;
        }
        //（3）获取“模具配置信息”。
        // 如果工位编号是“P01000”或“P02000”，
        // 则从“磨具配置参数表”获取“磨具类型”为“1 锥形”的数据，否则从“磨具配置参数表”获取“磨具类型”为“2 砂纸”的数据。
        List<Polisher> polisherList = new ArrayList<>();
        if(stationNo.equals("P01000") || stationNo.equals("P02000")){
            polisherList = polisherService.getByTypeAndStatus(1, 1);
        }else{
            polisherList = polisherService.getByTypeAndStatus(2, 1);
        }
        //（3）如果工位编号是“P01000”或“P02000”则验证是否发送模板。
        // 根据入参的工位编号，从“工位工件模板实时表”查询数据。
        // 如果数据为空，则首先记录错误日志“从PLC【接收开始打磨信号】边缘打磨为推送模板，请在系统页面推送模板。”，
        // 其次调用“反馈开始打磨验证结果信号”，入参为：状态为7，工位编号为入参的工位编号。
        if(stationNo.equals("P01000") || stationNo.equals("P02000")){
            List<StationPartTemplateRealtimes> list = stationPartTemplateRealtimesService.findListByField("station_id", stationNo);
            if(list==null||list.isEmpty()){
                logMsg = "从PLC【接收开始打磨信号】边缘打磨未推送模板，请在系统页面推送模板。";
                log.error(logService.formatMap(logMsg, station.getStationNoL1(), null, keyFieldsMap));
                process(7, stationNo);
                return false;
            }
        }
        //（4）验证模具配置信息是否为空。
        // 如果上一步的“模具配置信息”为空，
        // 则首先记录错误日志“从PLC【接收开始打磨信号】的工位编号磨具不存在或没有启用的磨具，
        // 请检查磨具。”，其次调用“反馈开始打磨验证结果信号”，入参为：状态为4，工位编号为入参的工位编号。
        if(polisherList.size() == 0){
            logMsg = "从PLC【接收开始打磨信号】的工位编号磨具不存在或没有启用的磨具，请检查磨具。";
            log.error(logService.formatMap(logMsg, station.getStationNoL1(), null, keyFieldsMap));
            process(4, stationNo);
            return false;
        }
        //（5）获取“视觉工控机报文目录”。
        // 从“模具配置信息”中获取“视觉工控机报文目录”。
        //一种磨具类型启用的只有一个 也就是说polisherList只有一条数据
        Polisher polisher = polisherList.get(0);
        String visionDirs = polisher.getVision_dirs();
        //（6）验证“视觉工控机报文目录”是否为空。
        // 如果“视觉工控机报文目录”为空，
        // 则首先记录错误日志“从PLC【接收开始打磨信号】XX工位编号对应的视觉工控机报文目录为空，请人工在磨具管理中维护。”，
        // 其次调用“反馈开始打磨验证结果信号”，入参为：状态为6，工位编号为入参的工位编号。
        if(StringUtils.isEmpty(visionDirs)){
            logMsg = "从PLC【接收开始打磨信号】"+station.getStationNoL1()+"工位编号对应的视觉工控机报文目录为空，请人工在磨具管理中维护。";
            log.error(logService.formatMap(logMsg, station.getStationNoL1(), null, keyFieldsMap));
            process(6, stationNo);
            return false;
        }
        //（7）获取工件厚度。
        // 从redis缓存中，获取key为“iicpWeb:polish:thickness:polisherNo:”+“当前工位”的值。
        String partThickness = StringUtils.getStringValue(redisService.get(Global.redis_polishThicknessPolisherNo +stationNo));
        //（8）如果工位编号是“P11000”，
        // 则验证工件厚度是否存在。如果上面获取的“工件厚度”为空，
        // 则首先记录错误日志“从PLC【接收开始打磨信号】的XX上表面打磨工位对应的工件厚度人工未维护，请人工在系统页面维护。”，
        // 其次调用“反馈开始打磨验证结果信号”，入参为：状态为5，工位编号为入参的工位编号。
        if(stationNo.equals("P11000")){
            if(partThickness==null||StringUtils.isEmpty(partThickness)){
                logMsg = "从PLC【接收开始打磨信号】"+station.getStationNoL1()+"上表面打磨工位对应的工件厚度人工未维护，请人工在系统页面维护。";
                log.error(logService.formatMap(logMsg, station.getStationNoL1(), null, keyFieldsMap));
                process(5, stationNo);
                return false;
            }
        }
        //逗号分隔visionDirs
        String[] visionDirsArr = visionDirs.split(",");
        //取visionDirsArr 中包含 的stationNo
        String visionDir = Arrays.stream(visionDirsArr).filter(s -> s.contains(stationNo)).findFirst().orElse(null);

        String polisherNo = polisher.getPolisher_no();
        String polisherNo2 = "";

        Object o = redisService.get(Global.redis_polishPolisherNo + station.getStationNo());
        String polishPolisherNo = "";
        if (o != null) {
            polishPolisherNo = o.toString();
            if (polishPolisherNo.contains(",")){
                String[] split = polishPolisherNo.split(",");
                polisherNo = split[0];
                if (split.length>1) {
                    polisherNo2 = split[1];
                }
            }
        }



        //（9）调用“PartPolishTemplateService”类的“startPolish”方法。入参为：
        //stationNo1：入参的工位编号。
        //polisherNo：“模具配置信息”对应的打磨工具编号。
        //visionDir：上面获取的“视觉工控机报文目录”。
        //partThickness：上面的“工件厚度”。
        //polisherLength：“模具配置信息”对应的打磨工具长度。
        //polisherWidth：“模具配置信息”对应的打磨工具宽度。
        Map<String, Object> startPolish = partPolishTemplateService.startPolish(stationNo, polisherNo,polisherNo2, visionDir, partThickness==null?null:Double.parseDouble(partThickness), polisher.getPolisher_length(), polisher.getPolisher_width());
        //（10）根据调用的返回值，处理逻辑：
        //如果返回值“code”为“0”，
        // 则首先记录info日志“从PLC【接收开始打磨信号】的XX工位的验证通过。”，其次调用“反馈开始打磨验证结果信号”，入参为：状态为0，工位编号为入参的工位编号。
        String code = StringUtils.getStringValue(startPolish.get("code"));
        if(code.equals("0")){
            logMsg = "从PLC【接收开始打磨信号】"+station.getStationNoL1()+"工位的验证通过。";
            log.info(logService.formatMap(logMsg, station.getStationNoL1(), null, keyFieldsMap));
            process(1, stationNo);
            return true;
        }
        //如果返回值“code”为“3”，
        // 则首先记录错误日志“从PLC【接收开始打磨信号】的XX工位已经存在执行中的任务，不能重复下发。”，
        // 其次调用“反馈开始打磨验证结果信号”，入参为：状态为3，工位编号为入参的工位编号。
        if(code.equals("3")){
            logMsg = "从PLC【接收开始打磨信号】"+station.getStationNoL1()+"工位已经存在执行中的任务，不能重复下发。";
            log.error(logService.formatMap(logMsg, station.getStationNoL1(), null, keyFieldsMap));
            process(3, stationNo);
            return false;
        }
        //如果返回值“code”为其他，
        // 则首先记录错误日志“从PLC【接收开始打磨信号】的XX工位处理异常。”，
        // 其次调用“反馈开始打磨验证结果信号”，入参为：状态为返回值“code”，工位编号为入参的工位编号。
        logMsg = "从PLC【接收开始打磨信号】"+station.getStationNoL1()+"工位处理异常。";
        log.error(logService.formatMap(logMsg, station.getStationNoL1(), null, keyFieldsMap));
        process(Integer.parseInt(code), stationNo);
        return false;
    }

    /**
     * （1）StartToPolishFromPLCService中业务处理方法名：
     * 方法名称：process(int status,String stationNo)
     * 入参：status 状态,stationNo 工位编号
     * 返回值：true/false
     */
    public boolean process(int status,String stationNo){
        //通过入参的状态和工位编号，组织数据，通过“反馈开始打磨验证结果信号”接口写入到PLC中。记录info日志“向PLC发送“反馈开始打磨验证结果信号”处理成功”。
        Station stationByNo = getStationByNo(stationNo);
        Map<String,Object> data = new HashMap<>();
        data.put("status",status);
        data.put("stationNo",stationNo);
        String logMsg = "向PLC发送【反馈开始打磨验证结果信号】处理成功";
        Map<String,Object> keyFieldsMap = new HashMap<>();
        keyFieldsMap.put("status",status);
        keyFieldsMap.put("STATION_NO1", stationNo);
        String log_station = "";
        try {

            if (stationByNo==null){
                log_station = "XTJK";
            }else {
                log_station = stationByNo.getStationNoL1();
            }
            readWrite.writeModbusPLC("returnPolishTaskResult",data,log_station);
            log.info(logService.formatMap(logMsg, log_station, JSON.toJSONString(data), keyFieldsMap));
        } catch (ModbusInitException | ErrorResponseException | ModbusTransportException e) {
            logMsg = "向PLC发送【反馈开始打磨验证结果信号】处理异常";
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap(logMsg, log_station,
                    JSON.toJSONString(data), keyFieldsMap));
            return false;
        }
        return true;
    }
}
