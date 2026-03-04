package com.tjpd.sortingMatching.ccs.plc.task;

import com.alibaba.fastjson.JSON;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.exception.AdsException;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.plc.AdsUtils;
import com.tjpd.sortingMatching.ccs.plc.bean.*;
import com.tjpd.sortingMatching.ccs.plc.forceFinishSorting.ForceFinishSortingFromPLCService;
import com.tjpd.sortingMatching.ccs.plc.palletReadyFromPLCService.PalletReadyFromPLCService;
import com.tjpd.sortingMatching.ccs.plc.palletChangeRequest.PalletChangeRequestFromPLCService;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.plc.startSortTaskFromPLC.StartSortTaskFromPLCService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.StartToPolishFromPLCService;
import de.beckhoff.jni.tcads.AdsCallDllFunction;
import de.beckhoff.jni.tcads.AmsAddr;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.LoggerFactory;
import org.springframework.web.context.support.WebApplicationObjectSupport;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 定时读取PLC数据（ModbusTCP、ADS协议）
 */
public class ModbusTCPJob extends WebApplicationObjectSupport implements Job {
    private static boolean isRunning = false;
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ModbusTCPJob.class);
    private final LogService logService = new LogService();
    private static Integer palletReadyStatus = 0;
    private static Integer startSortTaskStatus = 0;
    private static Integer forceFinishSortingStatus=0;
    private static Integer palletToBeChangedStatus=0;

    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {

        ReadWrite readWrite = BeanUtil.getBean(ReadWrite.class);
        if (isRunning){
            return;
        }
        PalletReadyFromPLCService palletReadyFromPLCService=BeanUtil.getBean(PalletReadyFromPLCService.class);
        StartSortTaskFromPLCService startSortTaskFromPLCService=BeanUtil.getBean(StartSortTaskFromPLCService.class);
        StationService stationService=BeanUtil.getBean(StationService.class);
        StationPalletRelationService palletRelationService=BeanUtil.getBean(StationPalletRelationService.class);
        PalletPositionService palletPositionService = BeanUtil.getBean(PalletPositionService.class);
        PLCConfigMainService plcConfigMainService = BeanUtil.getBean(PLCConfigMainService.class);
        ForceFinishSortingFromPLCService forceFinishSortingFromPLCService = BeanUtil.getBean(ForceFinishSortingFromPLCService.class);
        PalletChangeRequestFromPLCService palletToBeChangedFromPLCService = BeanUtil.getBean(PalletChangeRequestFromPLCService.class);
        long l = 0; //ads连接句柄
        String log_station = "XTJK";
        try {
            isRunning = true;
            Map<String, Object> startSortTaskMap = new HashMap<>();
            Map<String, Object> palletReadyMap = new HashMap<>();
            Map<String, Object> returnChangePalletMap = new HashMap<>();
            Map<String, Object> startToPolishTask = new HashMap<>();//接收开始打磨信号
            Map<String, Object> forceFinishSortingMap = new HashMap<>();
            Map<String, Object> palletToBeChangedMap = new HashMap<>();
            switch (PLCConfigMainService.plc_type_valid){ //启用的PLC类型，默认1。 1:S7,2:Keepserver,3:ModbusTCP,4:Ads
                case 3:
                    startSortTaskMap = readWrite.readModbusPLC("startSortTask",true);
                    palletReadyMap = readWrite.readModbusPLC("palletReady",true);
                    returnChangePalletMap = readWrite.readModbusPLC("returnChangePallet",true);
                    startToPolishTask = readWrite.readModbusPLC("startToPolishTask",true);
                    forceFinishSortingMap = readWrite.readModbusPLC("forceFinishStationSorting",true);
                    palletToBeChangedMap = readWrite.readModbusPLC("palletToBeChanged",true);
                    break;
                case 4:
                    List<Map<String, Object>> plcConfigInfos = plcConfigMainService.getPLCConfigInfo(4);
                    Map<String, Object> plcConfigInfo = plcConfigInfos.get(0);
                    String ip = StringUtils.getStringValue(plcConfigInfo.get("plc_ip")); // 控制器的ADS地址
                    Integer port = StringUtils.getIntegerValue(plcConfigInfo.get("plc_post")); //PLC端口，默认端口号801

                    //打开端口连接
                    AmsAddr addr = AdsUtils.getAmsAddr(ip,port);
                    l = AdsCallDllFunction.adsPortOpenEx();

                    //读取PLC中的数据 [接收钢板到达分拣工位信号]
                    startSortTaskMap = readWrite.readAdsPLC(l,addr,"startSortTask",plcConfigInfos,true);
                    //读取PLC中的数据[托盘就绪信号]
                    palletReadyMap = readWrite.readAdsPLC(l,addr,"palletReady",plcConfigInfos,true);
                    //读取PLC中的数据[反馈PLC更换/呼叫托盘]
                    returnChangePalletMap = readWrite.readAdsPLC(l,addr,"returnChangePallet",plcConfigInfos,true);
                    break;
            }

            StartSortTask startSortTask = null;
            if (!startSortTaskMap.isEmpty()){
                startSortTask = JSON.parseObject(JSON.toJSONString(startSortTaskMap),StartSortTask.class);
                String stationNo2 = startSortTask.getStationNo2();
                Station station2 = stationService.getStationByNo(stationNo2);
                if (station2!=null){
                    log_station = station2.getStationNoL1();
                }
                log.info(logService.formatMap("从PLC成功接收钢板到达分拣工位信号", log_station,JSON.toJSONString(startSortTask), null));
                //定时检测“startSortTask”接口中的状态，如果状态从0变为1，
                if (startSortTask.getStatus()==1 && startSortTaskStatus==0){
                    //如果入参的“套料图型号”包含“.ncex”，则截取“.ncex”之前的内容从新给入参的套料图型号赋值。
                    String casingModel = startSortTask.getCasingModel();
                    if(StringUtils.isNotEmpty(casingModel) && casingModel.endsWith(".ncex") && casingModel.length() > 5){
                        casingModel = casingModel.substring(0,casingModel.length()-5);
                        casingModel = casingModel.trim();
                        startSortTask.setCasingModel(casingModel);
                    }
                    // 需要读取接口名称为“startSortTask”接口非“状态”的其他字段。
                    // 通过接口列表中的“起始地址”与“数量”属性，读取PLC写入的地址信息。组织数据，调用“钢板就位开始分拣（森峰）”。
                    boolean validate = startSortTaskFromPLCService.validate(startSortTask.getTaskNo(), startSortTask.getCasingModel(), startSortTask.getStationNo2(),
                            startSortTask.getSteel_x_offset(),startSortTask.getSteel_y_offset(),startSortTask.getSteel_angle_offset(),startSortTask.getCenterReachLeft(),startSortTask.getCenterReachRight(),log_station,3);
                    if (validate){
                        startSortTaskFromPLCService.process(startSortTask.getTaskNo(), startSortTask.getCasingModel(), startSortTask.getStationNo2(),
                                startSortTask.getSteel_x_offset(),startSortTask.getSteel_y_offset(),startSortTask.getSteel_angle_offset(),startSortTask.getCenterReachLeft(),startSortTask.getCenterReachRight(),log_station,3);
                    }
                }
                startSortTaskStatus = 0;
            }

            if (!startToPolishTask.isEmpty()){
                StartToPolishFromPLCService bean = BeanUtil.getBean(StartToPolishFromPLCService.class);
                String startToPolishStationNo = StringUtils.getStringValue(startToPolishTask.get("stationNo"));
                bean.process(startToPolishStationNo);
            }

            PalletReady palletReady = null;
            if (!palletReadyMap.isEmpty()){
                palletReady = JSON.parseObject(JSON.toJSONString(palletReadyMap),PalletReady.class);
                String[] strings = new String[0];
                LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
                logMap.put("MODULE","托盘记录");
                logMap.put("STATUS","1_托盘已就绪");
                if(palletReady.getStatus() == 2){
                    logMap.put("STATUS","2_托盘就绪异常");
                }
                String palletPositionNo = palletReady.getPalletPositionNo();
                String[] palletPositionNos = palletPositionNo.split(":");
                strings = new String[palletPositionNos.length];
                for (int i = 0; i < palletPositionNos.length; i++) {
                    String positionNo = palletPositionNos[i];
                    PalletPosition palletPosition = palletPositionService.findByID(positionNo);
                    if(palletPosition!=null){
                        String pallet_short_name = palletPosition.getPallet_short_name();
                        strings[i] = positionNo+","+pallet_short_name;
                    }
                    StationPalletRelation palletRelation = palletRelationService.findByField("palletPositionId", positionNo);
                    if (palletRelation != null) {
                        String stationId = palletRelation.getStationId();
                        Station stationByNo = stationService.getStationByNo(stationId);
                        log_station = stationByNo.getStationNoL1();
                    }
                }
                logMap.put("PALLET_POSITION_NO",strings);
                log.debug(logService.formatMap("【转换】从总线PLC接收【托盘就绪信号】接收成功", log_station,
                        JSON.toJSONString(palletReady), logMap));


                //定时检测“palletReady”接口中的状态，如果状态从0变为1，
                // 需要读取接口名称为“palletReady”接口非“状态”的其他字段。
                // 通过接口列表中的“起始地址”与“数量”属性，读取PLC写入的地址信息。组织数据，调用“托盘就绪（森峰）”。
                if (palletReady!=null){
                    if (palletReady.getStatus() == 1 && palletReadyStatus == 0){
                        palletReadyFromPLCService.process(palletReady.getPalletPositionNo(),palletReady.getCcsPalletNo(),3);
                    }
                    palletReadyStatus = 0;
                }
            }

            //定时检测“returnChangePallet”接口中的状态，如果状态为2，需要读取接口名称为“returnChangePallet”接口非“状态”的其他字段。记录日志。
            ReturnChangePallet returnChangePallet = null;
            if (!returnChangePalletMap.isEmpty()){
                returnChangePallet = JSON.parseObject(JSON.toJSONString(returnChangePalletMap), ReturnChangePallet.class);
                Integer status = returnChangePallet.getStatus();
                String palletPositionNo = returnChangePallet.getPalletPositionNo();
                String[] palletPositionNos = palletPositionNo.split(";");

                String[] strings = new String[palletPositionNos.length];
                for (int i = 0; i < palletPositionNos.length; i++) {
                    String positionNo = palletPositionNos[i];
                    PalletPosition palletPosition = palletPositionService.findByID(positionNo);
                    if(palletPosition!=null){
                        String pallet_short_name = palletPosition.getPallet_short_name();
                        strings[i] = positionNo+","+pallet_short_name;
                    }
                    StationPalletRelation palletRelation = palletRelationService.findByField("palletPositionId", positionNo);
                    if (palletRelation != null ) {
                        String stationId = palletRelation.getStationId();
                        Station stationByNo = stationService.getStationByNo(stationId);
                        log_station = stationByNo.getStationNoL1();
                    }
                }
                LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
                logMap.put("MODULE","托盘记录");
                logMap.put("STATUS","1_正常");
                logMap.put("PALLET_POSITION_NO",strings);
                if (status == 2){
                    logMap.put("STATUS","2_异常");
                }
                log.debug(logService.formatMap("【转换】从总线PLC接收【反馈PLC更换/呼叫托盘】接收成功", log_station,
                        JSON.toJSONString(returnChangePallet), logMap));
            }

            ForceFinishSorting forceFinishSorting = null;
            if (!forceFinishSortingMap.isEmpty()){
                forceFinishSorting = JSON.parseObject(JSON.toJSONString(forceFinishSortingMap),ForceFinishSorting.class);
                String stationNo2 = forceFinishSorting.getStationNo2();
                Station station2 = stationService.getStationByNo(stationNo2);
                if (station2!=null){
                    log_station = station2.getStationNoL1();
                }
                log.info(logService.formatMap("从PLC成功接收强制结束工位分拣信号", log_station,JSON.toJSONString(startSortTask), null));
                //定时检测“forceFinishStationSorting”接口中的状态，如果状态从0变为1，
                if (forceFinishSorting.getStatus()==1 && forceFinishSortingStatus==0){
                    // 需要读取接口名称为“startSortTask”接口非“状态”的其他字段。
                    // 通过接口列表中的“起始地址”与“数量”属性，读取PLC写入的地址信息。组织数据，调用“钢板就位开始分拣（森峰）”。
                    boolean validate = forceFinishSortingFromPLCService.validate(forceFinishSorting.getTaskNo(),  forceFinishSorting.getStationNo2(),log_station,3);
                    if (validate){
                        forceFinishSortingFromPLCService.process(forceFinishSorting.getTaskNo(),  forceFinishSorting.getStationNo2(),log_station,3);
                    }
                }
                forceFinishSortingStatus = 0;
            }
            PalletChangeRequest palletToBeChanged = null;
            if (!palletToBeChangedMap.isEmpty()){
                palletToBeChanged = JSON.parseObject(JSON.toJSONString(palletToBeChangedMap), PalletChangeRequest.class);
                String stationNo2 = palletToBeChanged.getStationNo2();
                Station station2 = stationService.getStationByNo(stationNo2);
                if (station2!=null){
                    log_station = station2.getStationNoL1();
                }
                log.info(logService.formatMap("从PLC成功接收更换托盘请求信号", log_station,JSON.toJSONString(startSortTask), null));
                //定时检测“forceFinishStationSorting”接口中的状态，如果状态从0变为1，
                if (palletToBeChanged.getStatus()==1 && palletToBeChangedStatus==0){
                    // 需要读取接口名称为“startSortTask”接口非“状态”的其他字段。
                    // 通过接口列表中的“起始地址”与“数量”属性，读取PLC写入的地址信息。组织数据，调用“钢板就位开始分拣（森峰）”。
                    boolean validate = palletToBeChangedFromPLCService.validate(palletToBeChanged.getPalletPositionNo(),  forceFinishSorting.getStationNo2(),log_station,3);
                    if (validate){
                        palletToBeChangedFromPLCService.process(palletToBeChanged.getPalletPositionNo(),  forceFinishSorting.getStationNo2(),log_station,3);
                    }
                }
                palletToBeChangedStatus = 0;
            }

            if(AdsUtils.exception_code!=0){
                log.debug(logService.formatMap("定时读取PLC数据（ModbusTCP、ADS协议）（拐点日志结束:"+AdsUtils.exception_code+"）", log_station,null, null));
                AdsUtils.exception_code = 0;
            }
        } catch (AdsException e) {
            if( e.getErr() != AdsUtils.exception_code){
                LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                linkedHashMap.put("ERROR",e.getStackTrace());
                //TODO 记录日志
                log.error(logService.formatMap("定时读取PLC数据（ModbusTCP、ADS协议）（拐点日志开始:"+e.getErr()+"）异常,异常信息："+e.getMessage(), log_station,
                        JSON.toJSONString(linkedHashMap), linkedHashMap));
                AdsUtils.exception_code = e.getErr();
            }
        } catch (Exception e) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("ERROR",e.getStackTrace());
            //TODO 记录日志
            log.error(logService.formatMap("定时读取PLC数据（ModbusTCP、ADS协议）其他异常,异常信息："+e.getMessage(), log_station,
                    JSON.toJSONString(linkedHashMap), linkedHashMap));
        }finally {
            isRunning =false;
            if(PLCConfigMainService.plc_type_valid == 4 && l != 0){
                AdsCallDllFunction.adsPortCloseEx(l);
            }
        }

    }
}
