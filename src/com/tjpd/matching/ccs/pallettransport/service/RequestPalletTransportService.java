package com.tjpd.matching.ccs.pallettransport.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallet.service.PalletService;
import com.tjpd.matching.ccs.task.SchedueTaskService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.pallettransportrecording.domain.PalletTransportRecording;
import com.tjpd.matching.pallettransportrecording.service.PalletTransportRecordingService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class RequestPalletTransportService extends CommonMethod {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(RequestPalletTransportService.class);
    private final LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private PalletTransportRecordingService palletTransportRecordingService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private PalletService palletService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private SchedueTaskService schedueTaskService;
    @Autowired
    private CancelPalletTransportService cancelPalletTransportService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;

    /**
     * 转运类型：int  (
     * 1目标托盘从当前配盘合盘区转运到下一个配盘合盘区
     * 2目标托盘从当前配盘合盘区转运到缓存区
     * 3目标托盘从当前配盘合盘区转运到人工区
     * 4目标托盘从缓存区转运到配盘合盘区
     * 5目标托盘从人工区转运到配盘合盘区
     * 6目标托盘取消转运到缓存区尝试转运到目标工位
     * )
     * 生产任务实体（必须）：Tasks task
     * 目标托盘中控编号（必须）：String targetCcsPalletNo
     * 托盘转运记录实体（可空）：PalletTransportRecording palletTransportRecording
     * 转运类型说明：
     * 转运类型为“1目标托盘从当前配盘合盘区转运到下一个配盘合盘区”的触发时机：配盘合盘工位完成后处理--工位任务完成，但配盘合盘任务未完成，且可转运工位有可就位托盘位置。
     * 转运类型为“2目标托盘从当前配盘合盘区转运到缓存区”的触发时机：（转运类型2不会直接使用，而是通过转运类型1间接使用）配盘合盘工位完成后处理--工位任务完成，但配盘合盘任务未完成，且可转运工位没有可就位托盘位置。
     * 转运类型为“3目标托盘从当前配盘合盘区转运到人工区”的触发时机：ATS系统向LES系统上报异常信息时，如果是目标托盘出现异常，并且“托盘异常处理方式配置表”中该“异常代码”对应的“建议托盘目标区域”为“1拉到人工区域”时，需要转移到人工工位。
     * 转运类型为“4目标托盘从缓存区转运到配盘合盘区”的触发时机：目标工位的目标托盘或来料托盘拉走时，如果工位任务完成并且没有执行中的目标托盘，缓存区需转运到该工位的目标托盘在该工位有空闲托盘位置。
     * 转运类型为“5目标托盘从人工区转运到配盘合盘区”的触发时机：LES调用接口“LES向ATS发送目标托盘从人工区拉回”，如果拉回的工位有空闲托盘位置，则拉回到指定工位的指定托盘位置。
     * 转运类型为“6目标托盘取消转运到缓存区尝试转运到目标工位”的触发时机：转入工位托盘已拉走逻辑中，如果转出工位托盘等待转运到缓存区时，尝试将目标托盘从当前配盘合盘区转运到下一个配盘合盘区。
     * 返回值：
     * int code （-2未发送报文；-1发送报文失败；0发送报文成功）
     * @param transportType
     * @param task
     * @param targetCcsPalletNo
     * @param palletTransportRecording
     * @return
     */
    public synchronized int reqPalletTransport(int transportType, Tasks task, String targetCcsPalletNo, PalletTransportRecording palletTransportRecording){
        String logStationNo = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        /**
         * （1）获取接口“ATS向LES申请托盘转运”的URL。根据接口id“6113”，
         * 调用“调取缓存数据通用方法”获取接口URL。如果没有取到接口URL，
         * 记录信息日志“【ATS向LES申请托盘转运】接口URL为空或未启用，不发送”，返回“-2未发送报文”，结束处理。
         */
        String stationNo2 = task.getStation_no();
        if(StringUtils.isNotEmpty(stationNo2)){
            Station station2 = stationService.getStationByNo(stationNo2);
            if(station2 != null){
                logStationNo = station2.getStationNoL1();
            }
        }
        String interfaceUrl = stationService.getInterfaceUrl("6113",logStationNo,false);
        if (StringUtils.isEmpty(interfaceUrl)){
            log.error(logService.formatMap("【ATS向LES申请托盘转运】接口URL为空或未启用，不发送",logStationNo,null,keyFieldsMap));
            return -2;
        }
        try {
            /**
             * （2）取得“生产任务目标托盘实体”。
             * 从“生产任务目标托盘表”查询数据，查询条件：“目标托盘中控编号”为入参“目标托盘中控编号”，
             * “任务编号”为入参“生产任务实体”的“任务编号”属性值。
             */
            TaskTargetPallets taskTargetPallets = taskTargetPalletsService.findTargetCcsPalletNoAndTaskNo(targetCcsPalletNo, task.getTask_no());
            /**
             * （3）取得“托盘转运记录实体”。
             * 如果入参“托盘转运记录实体”为空，从“托盘转运记录表”查询数据，
             * 查询条件：“托盘中控编号”为入参“目标托盘中控编号”。
             * 如果查询结果有数据，将查询结果中第一条记录赋给入参“托盘转运记录实体”。
             */
            if (palletTransportRecording==null){
                palletTransportRecording = palletTransportRecordingService.findCcsPalletNo(targetCcsPalletNo);
            }
            //（4）根据入参“转运类型”执行下面相应章节内容。
            if (transportType==1){//转运类型为：1目标托盘从当前配盘合盘区转运到下一个配盘合盘区
                return reqPalletTransport1(transportType,taskTargetPallets,task,interfaceUrl,keyFieldsMap);
            }else if (transportType==3){//4.10.2.转运类型为：3目标托盘从当前配盘合盘区转运到人工区（评审通过）
                return reqPalletTransport3(transportType,taskTargetPallets,task,interfaceUrl,keyFieldsMap);
            }else if (transportType==4){
                return reqPalletTransport4(transportType,taskTargetPallets,task,targetCcsPalletNo,palletTransportRecording,interfaceUrl,keyFieldsMap);
            }else if (transportType==5){
                return reqPalletTransport5(transportType,taskTargetPallets,task,targetCcsPalletNo,palletTransportRecording,interfaceUrl,keyFieldsMap);
            }else if (transportType==6){
                return reqPalletTransport6(transportType,taskTargetPallets,task,targetCcsPalletNo,palletTransportRecording,interfaceUrl,keyFieldsMap);
            }
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",e.getStackTrace());
            log.error(logService.formatMap("【转运异常】", logStationNo, "", keyFieldsMap));
            e.printStackTrace();
        }
        return -2;
    }

    //转运类型为：1目标托盘从当前配盘合盘区转运到下一个配盘合盘区
    public int reqPalletTransport1(int transportType,TaskTargetPallets taskTargetPallets,Tasks task,String interfaceUrl,LinkedHashMap<String, Object> keyFieldsMap){
        /**
         * 实现逻辑步骤：
         * (1)取得“可转运工位列表”String transportStationNos 。
         * 根据“生产任务目标托盘实体”中“二级工位编号”属性值，
         * 调用云缓存数据接口“返回一个工位配置参数”方法取得“二级工位实体”，
         * 再从“二级工位实体”中取得“可转运工位列表”属性值（一级工位，多个工位用“,”分割）。
         * 如果“可转运工位列表”属性值为空，
         * 记录错误日志“【ATS向LES申请托盘转运】该工位未配置可转运工位列表”，返回“-2未发送报文”，结束处理。
         */
        String station_no2 = taskTargetPallets.getStation_no2();
        Station station2 = palletPreStackPartService.getStationByNo(station_no2);
        String transportStationNos = station2.getTransportStationNos();
        if (StringUtils.isEmpty(transportStationNos)){
            log.error(logService.formatMap("【ATS向LES申请托盘转运】该工位未配置可转运工位列表",station2.getStationNoL1(),null,keyFieldsMap));
            return -2;
        }
        /**
         * (2)取得“二级可转运工位编号”String stationNo2。
         * 根据入参“生产任务实体”、“可转运工位列表”调用“取得二级可转运工位编号”方法取得“二级可转运工位编号”。
         * 如果“二级可转运工位编号”为空，返回“-2未发送报文”，结束处理。
         */
        if (StringUtils.isEmpty(transportStationNos)){
            log.error(logService.formatMap("【ATS向LES申请托盘转运】二级可转运工位编号为空",station2.getStationNoL1(),null,keyFieldsMap));
            return -2;
        }
        String stationNo2 = getTransportToStationNo2(task, transportStationNos);
        if (StringUtils.isEmpty(stationNo2)){
            log.error(logService.formatMap("【ATS向LES申请托盘转运】取得可转运工位处理过程中出现异常，该工位的可转运工位列表属性配置有误或禁用",station2.getStationNoL1(),null,keyFieldsMap));
            return -2;
        }
        //(3)取得“可转运工位可就位的托盘位置编号”（注：该步骤代码块加同步锁synchronized）。
        String transportStationIdlePalletPosition = "";
        synchronized (task){
            /**
             * ①　根据入参“生产任务实体”、“目标托盘中控编号”、“二级可转运工位编号”
             * 调用“取得可转运工位可就位的托盘位置”方法取得“可转运工位可就位的托盘位置编号”。
             */
            PalletBasic targetPalletBasic = palletBasicService.findByField("pallet_no",taskTargetPallets.getTarget_pallet_no());
            transportStationIdlePalletPosition = getTransportStationIdlePalletPosition(task, taskTargetPallets.getTarget_ccs_pallet_no(), stationNo2);
            //②　如果“可转运工位可就位的托盘位置编号”为空，即可转运工位没找到可就位托盘位置：
            if (StringUtils.isEmpty(transportStationIdlePalletPosition)){
                //A.根据入参“生产任务实体”、“二级可转运工位编号”调用“规划二级可转运工位空托盘位置”方法。
                planEmptyPalletPositionForTransportStation2(task,stationNo2,targetPalletBasic.getPallet_type_id());
                /**
                 * B.将入参“转运类型”赋值为“2目标托盘从当前配盘合盘区转运到缓存区”。
                 * 记录信息日志“【ATS向LES申请托盘转运】可转运工位没有可就位的托盘位置，先转运到缓存区”。
                 */
                transportType = 2;
                keyFieldsMap.put("TASK_NO",task.getTask_no());
                log.debug(logService.formatMap("【ATS向LES申请托盘转运】可转运工位没有可就位的托盘位置，先转运到缓存区",station2.getStationNoL1(),null,keyFieldsMap));
            }
            /**
             * ③　新增托盘转运记录。
             * 根据入参“转运类型”、“生产任务目标托盘实体”、“二级可转运工位编号”、“可转运工位可就位的托盘位置编号”，
             * 调用“新增托盘转运记录”方法，如果该方法返回值不为“0成功”，返回“-2未发送报文”，结束处理。
             */
            int i = addPalletTransportRecord(transportType, taskTargetPallets, stationNo2, transportStationIdlePalletPosition);
            if (i!=0){
                return -2;
            }
        }
        /**
         * (4)组装申请托盘转运接口报文发送给LES系统。
         * 根据入参“转运类型”、“接口URL”、“生产任务目标托盘实体”、“二级可转运工位编号”、“可转运工位可就位的托盘位置编号”，
         * 调用“组装申请托盘转运接口报文发送给LES系统”方法，并返回该方法的返回值，结束处理。
         */
        log.debug(logService.formatMap("转运类型为：1目标托盘从当前配盘合盘区转运到下一个配盘合盘区方法中调用组装申请托盘转运接口报文发送给LES系统", station2.getStationNoL1(),"", null));
        return packPalletTransportMessageToLES(transportType,interfaceUrl,taskTargetPallets,stationNo2,transportStationIdlePalletPosition);
    }
    //转运类型为：3目标托盘从当前配盘合盘区转运到人工区
    public int reqPalletTransport3(int transportType,TaskTargetPallets taskTargetPallets,Tasks task,String interfaceUrl,LinkedHashMap<String, Object> keyFieldsMap){
        //(1)定义变量“可转运工位可就位的托盘位置编号”并赋值：String palletPositionNo = “TRANSPORT”;
        String palletPositionNo = "TRANSPORT";
        //(2)取得“二级工位编号”String stationNo2。从“生产任务目标托盘实体”中取得“二级工位编号”属性值。
        String stationNo2 = taskTargetPallets.getStation_no2();
        Station station2 = palletPreStackPartService.getStationByNo(stationNo2);
        /**
         * (3)新增托盘转运记录。根据入参“转运类型”、“生产任务目标托盘实体”、“二级工位编号”、
         * 变量“可转运工位可就位的托盘位置编号”，调用“新增托盘转运记录”方法。如果该方法返回值不为“0成功”，
         * 返回“-2未发送报文”，结束处理。
         */
        int i = addPalletTransportRecord(transportType, taskTargetPallets, stationNo2, palletPositionNo);
        if (i!=0){
            return -2;
        }
        /**
         * (4)组装申请托盘转运接口报文发送给LES系统。
         * 根据入参“转运类型”、“接口URL”、“工厂编号”、“生产任务目标托盘实体”、“二级工位编号”、
         * “可转运工位可就位的托盘位置编号”（值为空）、”，调用“组装申请托盘转运接口报文发送给LES系统”方法。
         */
        log.debug(logService.formatMap("转运类型为：3目标托盘从当前配盘合盘区转运到人工区方法中调用组装申请托盘转运接口报文发送给LES系统", station2.getStationNoL1(),"", null));
        return packPalletTransportMessageToLES(transportType,interfaceUrl,taskTargetPallets,stationNo2,palletPositionNo);
    }
    //转运类型为：4目标托盘从缓存区转运到配盘合盘区
    public int reqPalletTransport4(int transportType,TaskTargetPallets taskTargetPallets,Tasks task,String targetCcsPalletNo,PalletTransportRecording palletTransportRecording,String interfaceUrl,LinkedHashMap<String, Object> keyFieldsMap){
        //(1)取得“二级可转运工位编号”String stationNo2。从入参“托盘转运记录实体”中取得“目标工位”属性值。
        String stationNo2 = palletTransportRecording.getTo_station_no2();
        Station station2 = palletPreStackPartService.getStationByNo(stationNo2);
        //(2)取得“可转运工位可就位的托盘位置编号”（注：该步骤代码块加同步锁synchronized）。
        String transportStationIdlePalletPosition = "";
        synchronized (task){
            /**
             * ①　根据入参“生产任务实体”、“目标托盘中控编号”、“二级可转运工位编号”
             * 调用“取得可转运工位可就位的托盘位置”方法取得“可转运工位可就位的托盘位置编号”。
             */
            PalletBasic targetPalletBasic = palletBasicService.findByField("pallet_no",taskTargetPallets.getTarget_pallet_no());
            transportStationIdlePalletPosition = getTransportStationIdlePalletPosition(task, targetCcsPalletNo, stationNo2);
            //②　如果“可转运工位可就位的托盘位置编号”为空，即可转运工位没找到可就位托盘位置：
            if (StringUtils.isEmpty(transportStationIdlePalletPosition)){
                //A.根据入参“生产任务实体”、“二级可转运工位编号”调用“规划二级可转运工位空托盘位置”方法。
                planEmptyPalletPositionForTransportStation2(task,stationNo2,targetPalletBasic.getPallet_type_id());
                /**
                 * B.记录信息日志“【ATS向LES申请托盘转运】可转运工位没有可就位的托盘位置，暂时结束处理，
                 * 等检测到可转运工位存在可就位的托盘位置时再进行转运”，返回“-2未发送报文”，结束处理。
                 */
                log.info(logService.formatMap("【ATS向LES申请托盘转运】可转运工位没有可就位的托盘位置，暂时结束处理，等检测到可转运工位存在可就位的托盘位置时再进行转运",station2.getStationNoL1(),null,keyFieldsMap));
                return -2;
            }
            /**
             * ③　更新托盘转运记录。根据上面取得的“托盘转运记录实体”的“托盘编号”属性值、“可转运工位可就位的托盘位置编号”、
             * “更新后的托盘转运状态（值为：4目标工位转运中）”，
             * 调用“更新托盘转运记录”方法，如果该方法返回值不为“0成功”，返回“-2未发送报文”，结束处理。
             */
            int i = updatePalletTransportRecord(palletTransportRecording.getPallet_no(), transportStationIdlePalletPosition, 4);
            if (i!=0){
                return -2;
            }
        }
        /**
         * (3)组装申请托盘转运接口报文发送给LES系统。
         * 根据入参“转运类型”、“接口URL”、“生产任务目标托盘实体”、“二级可转运工位编号”、“可转运工位可就位的托盘位置编号”，
         * 调用“组装申请托盘转运接口报文发送给LES系统”方法，并返回该方法的返回值，结束处理。
         */
        log.debug(logService.formatMap("转运类型为：4目标托盘从缓存区转运到配盘合盘区方法中调用组装申请托盘转运接口报文发送给LES系统", station2.getStationNoL1(),"", null));
        return packPalletTransportMessageToLES(transportType, interfaceUrl, taskTargetPallets, stationNo2,transportStationIdlePalletPosition);
    }
    //转运类型为：5目标托盘从人工区转运到配盘合盘区
    public int reqPalletTransport5(int transportType,TaskTargetPallets taskTargetPallets,Tasks task,String targetCcsPalletNo,PalletTransportRecording palletTransportRecording,String interfaceUrl,LinkedHashMap<String, Object> keyFieldsMap){
        //(1)取得“二级可转运工位编号”String stationNo2。从入参“托盘转运记录实体”中取得“目标工位”属性值。
        String stationNo2 = palletTransportRecording.getTo_station_no2();
        Station station2 = palletPreStackPartService.getStationByNo(stationNo2);
        //(2)取得“可转运工位可就位的托盘位置编号”（注：该步骤代码块加同步锁synchronized）。
        String transportStationIdlePalletPosition = "";
        synchronized (task){
            /**
             * ①　根据入参“生产任务实体”、“目标托盘中控编号”、“二级可转运工位编号”
             * 调用“取得可转运工位可就位的托盘位置”方法取得“可转运工位可就位的托盘位置编号”。
             */
            PalletBasic targetPalletBasic = palletBasicService.findByField("pallet_no",taskTargetPallets.getTarget_pallet_no());
            transportStationIdlePalletPosition = getTransportStationIdlePalletPosition(task, targetCcsPalletNo, stationNo2);
            //②　如果“可转运工位可就位的托盘位置编号”为空，即可转运工位没找到可就位托盘位置：
            if (StringUtils.isEmpty(transportStationIdlePalletPosition)){
                //A.根据入参“生产任务实体”、“二级可转运工位编号”调用“规划二级可转运工位空托盘位置”方法。
                planEmptyPalletPositionForTransportStation2(task,stationNo2,targetPalletBasic.getPallet_type_id());
                /**
                 * B.更新托盘转运记录。
                 * 根据上面取得的“托盘转运记录实体”的“托盘编号”属性值、
                 * “可转运工位可就位的托盘位置编号”、“更新后的托盘转运状态（
                 * 值为：7 需人工工位转运到目标工位）”，调用“更新托盘转运记录”方法。
                 */
                updatePalletTransportRecord(palletTransportRecording.getPallet_no(),transportStationIdlePalletPosition,7);
                /**
                 * C.记录信息日志“【ATS向LES申请托盘转运】可转运工位没有可就位的托盘位置，暂时结束处理，等检测到可转运工位存在可就位的托盘位置时再进行转运”，
                 * 返回“-2未发送报文”，结束处理。
                 */
                log.info(logService.formatMap("【ATS向LES申请托盘转运】可转运工位没有可就位的托盘位置，暂时结束处理，等检测到可转运工位存在可就位的托盘位置时再进行转运",station2.getStationNoL1(),null,keyFieldsMap));
                return -2;
            }
            /**
             * ③　更新托盘转运记录。根据上面取得的“托盘转运记录实体”的“托盘编号”属性值、“可转运工位可就位的托盘位置编号”、
             * “更新后的托盘转运状态（值为：4目标工位转运中）”，
             * 调用“更新托盘转运记录”方法，如果该方法返回值不为“0成功”，返回“-2未发送报文”，结束处理。
             */
            int i = updatePalletTransportRecord(palletTransportRecording.getPallet_no(), transportStationIdlePalletPosition, 4);
            if (i!=0){
                return -2;
            }
        }
        /**
         * (3)组装申请托盘转运接口报文发送给LES系统。
         * 根据入参“转运类型”、“接口URL”、“生产任务目标托盘实体”、“二级可转运工位编号”、“可转运工位可就位的托盘位置编号”，
         * 调用“组装申请托盘转运接口报文发送给LES系统”方法，并返回该方法的返回值，结束处理。
         */
        log.debug(logService.formatMap("转运类型为：5目标托盘从人工区转运到配盘合盘区方法中调用组装申请托盘转运接口报文发送给LES系统", station2.getStationNoL1(),"", null));
        return packPalletTransportMessageToLES(transportType, interfaceUrl, taskTargetPallets, stationNo2,transportStationIdlePalletPosition);
    }
    //转运类型为：6目标托盘取消转运到缓存区尝试转运到目标工位
    public int reqPalletTransport6(int transportType,TaskTargetPallets taskTargetPallets,Tasks task,String targetCcsPalletNo,PalletTransportRecording palletTransportRecording,String interfaceUrl,LinkedHashMap<String, Object> keyFieldsMap){
        //(1)取得“二级可转运工位编号”String stationNo2。从入参“托盘转运记录实体”中取得“转入二级工位编号”属性值。
        String stationNo2 = palletTransportRecording.getTo_station_no2();
        Station station2 = palletPreStackPartService.getStationByNo(stationNo2);
        //(2)取得“可转运工位可就位的托盘位置编号”（注：该步骤代码块加同步锁synchronized）。
        String transportStationIdlePalletPosition = "";
        synchronized (task){
            /**
             * ①　根据入参“生产任务实体”、“目标托盘中控编号”、“二级可转运工位编号”
             * 调用“取得可转运工位可就位的托盘位置”方法取得“可转运工位可就位的托盘位置编号”。
             */
            transportStationIdlePalletPosition = getTransportStationIdlePalletPosition(task, targetCcsPalletNo, stationNo2);
            //②　如果“可转运工位可就位的托盘位置编号”为空，即可转运工位没找到可就位托盘位置，结束处理。
            if (StringUtils.isEmpty(transportStationIdlePalletPosition)){
                return -2;
            }
            /**
             * (3)取消托盘转运到缓存区。根据入参“目标托盘中控编号”调用接口“ATS向LES申请取消托盘转运”，
             * 如果该接口返回代码为0，设置入参“转运类型”为“1目标托盘从当前配盘合盘区转运到下一个配盘合盘区”；
             * 否则，设置入参“转运类型”为“4目标托盘从缓存区转运到配盘合盘区”。
             */
            int cancelPalletTransport = cancelPalletTransportService.cancelPalletTransport(targetCcsPalletNo);
            if (cancelPalletTransport==0){
                transportType = 1;
            }else{
                transportType = 4;
            }
            /**
             * ③　更新托盘转运记录。根据上面取得的“托盘转运记录实体”的“托盘编号”属性值、“可转运工位可就位的托盘位置编号”、
             * “更新后的托盘转运状态（值为：4目标工位转运中）”，
             * 调用“更新托盘转运记录”方法，如果该方法返回值不为“0成功”，返回“-2未发送报文”，结束处理。
             */
            int i = updatePalletTransportRecord(palletTransportRecording.getPallet_no(), transportStationIdlePalletPosition, 4);
            if (i!=0){
                return -2;
            }
        }
        /**
         * (4)更新托盘转运记录。根据上面取得的“托盘转运记录实体”的“托盘编号”属性值、“可转运工位可就位的托盘位置编号”、
         * “更新后的托盘转运状态（值为：3等待转运到目标工位）”，调用“更新托盘转运记录”方法。
         */
        updatePalletTransportRecord(palletTransportRecording.getPallet_no(),transportStationIdlePalletPosition,3);
        /**
         * 根据入参“转运类型”、“接口URL”、“生产任务目标托盘实体”、“二级可转运工位编号”、“可转运工位可就位的托盘位置编号”，调用“组装申请托盘转运接口报文发送给LES系统”方法，并返回该方法的返回值，结束处理。
         */
        log.debug(logService.formatMap("转运类型为：6目标托盘取消转运到缓存区尝试转运到目标工位方法中调用组装申请托盘转运接口报文发送给LES系统", station2.getStationNoL1(),"", null));
        return packPalletTransportMessageToLES(transportType, interfaceUrl, taskTargetPallets, stationNo2,transportStationIdlePalletPosition);
    }
    /**
     * 取得二级可转运工位编号
     *
     * 生产任务实体：Tasks task
     * 可转运工位列表：String transportStationNos （一级工位，多个工位用“,”分隔）
     * @param task
     * @param transportStationNos
     * @return
     */
    public String getTransportToStationNo2(Tasks task,String transportStationNos){
        /**
         * 可转运工位需满足“可转运工位可配盘合盘工件尺寸类型列表”与“生产任务未完成工件尺寸类型编号列表”有交集。具体步骤如下。
         */
        String logStationNo = "XTJK";
        /**
         * （1）取得“生产任务未完成工件尺寸类型编号列表”List<String sizeTypeNo> undoneSizeTypeNos。
         *
         * 通过“配盘合盘工件实时表”查询去重后的“工件尺寸类型编号”，
         * 查询条件：生产任务编号为入参“生产任务实体”的任务编号，
         * 预规划可分拣为0否，“码盘状态”不为“5分拣（码盘）成功“。
         * 排序规则：按“工件尺寸类型编号”正序排序。
         */
        try {
            List<String> undoneSizeTypeNos = matchingPartRealtimesService.findTaskNo(task.getTask_no());
            //（2）定义变量“可转运工位编号”：String stationNo2 = null；
            String stationNo2 = null;
            //（3）遍历“,”分隔的入参“可转运工位列表”，对于每一个一级“可转运工位编号”：
            String[] split = transportStationNos.split(",");
            boolean boo = true;
            for (int i = 0; i < split.length; i++) {
                /**
                 * ①　取得“可转运工位实体”。根据当前“可转运工位编号”，调用云缓存数据接口“返回一个工位配置参数”方法获取“可转运工位实体”。
                 * 如果“可转运工位实体”的“可配盘/合盘工件尺寸类型”属性值与“生产任务未完成工件尺寸类型编号列表”没有交集，
                 * 继续处理下一个“可转运工位编号”。
                 */
                Station station = stationService.getStationByNo(split[i]);
                String stationTransportStationNos = station.getPartSizeTypeNos();
                for (int j = 0; j < undoneSizeTypeNos.size(); j++) {
                    String s = undoneSizeTypeNos.get(j);
                    if (stationTransportStationNos.contains(s)){
                        boo = false;
                        break;
                    }
                }
                if (boo){
                    continue;
                }else{
                    /**
                     * ②　取得当前可转运工位的“二级工位实体列表”。
                     * 调用云缓存数据接口“返回所有工位配置参数”方法获取。
                     * 其中请求参数“上级工位编号”为当前“可转运工位编号”。
                     */
                    List<Station> stations = stationService.cloudStations(1, station.getId(), null, 2);
                    /**
                     * ③　取得“可转运工位编号”。如果当前可转运工位的“二级工位实体列表”不为空，取得第一条记录的“工位编号”属性值。
                     */
                    if (stations!=null&&stations.size()>0){
                        return stations.get(0).getStationNo();
                    }
                }
            }
        } catch (Exception e) {
            /**
             * （4）记录错误日志“取得可转运工位处理过程中出现异常，该工位的可转运工位列表属性配置有误或禁用”，
             * 在详情中记录“可转运工位列表为[入参可转运工位列表],生产任务未完成工件尺寸类型编号列表为[20小件,30中件,...]”。
             */
            log.error(logService.formatMap("取得可转运工位处理过程中出现异常，该工位的可转运工位列表属性配置有误或禁用", logStationNo, "", null));
        }
        return null;
    }

    /**
     * 取得可转运工位可就位的托盘位置
     *
     * 生产任务实体：Tasks task
     * 目标托盘中控编号：String targetCcsPalletNo
     * 二级可转运工位编号：String stationNo2
     * @param task
     * @param targetCcsPalletNo
     * @param stationNo2
     *
     * 返回值：
     * 托盘位置编号：String palletPositionNo
     */
    public String getTransportStationIdlePalletPosition(Tasks task,String targetCcsPalletNo,String stationNo2 ){

        Map<String,Object> keyMap = new LinkedHashMap<>();
        keyMap.put("task_no",task.getTask_no());

        /**
         * 可就位托盘位置需满足以下条件：
         * 可就位托盘位置所属三级工位为启用状态
         * 可就位托盘位置与待转运目标托盘的托盘类型相同
         * 可就位托盘位置相关柔性点位都空闲
         */
        //(1)定义变量“工件尺寸类型是否有交集”boolean existSizeTypeMatch = false;
        boolean existSizeTypeMatch = false;
        Station station2 = stationService.getStationByNo(stationNo2);
        /**
         * (2)取得“二级工位下托盘位置列表”。
         * 调用接口方法“返回工位下的托盘位置信息”，请求参数“工位编号”为入参“二级可转运工位编号”、“是否返回托盘基础信息”为true。
         */
        JSONArray palletPositionNo = stationService.getPalletPositionNos(stationNo2, 1, 1, false, false, "", true);
        if (palletPositionNo==null||palletPositionNo.size()==0){
            log.info(logService.formatMap("可转运工位禁用或未配置", station2.getStationNoL1(), "", null));
            return null;
        }
        /**
         * (3)声明并初始化“可转运三级工位目标托盘数量集合”Map<String 三级工位编号, Integer目标托盘数量>。
         * 遍历“二级工位下托盘位置列表”，对于每一条“托盘位置记录”，
         * 如果当前记录的“托盘类型编号”为入参“生产任务实体”的“目标托盘类型ID”、
         * 并且“允许托盘用途”属性值为“-1未指定”或“2目标托盘”，
         * 则将该记录的“三级工位编号”属性值作为key、0作为value，
         * 添加到“可转运三级工位目标托盘数量集合”中。
         */
        HashMap<String, Integer> map = new HashMap<>();
        for (int i = 0; i < palletPositionNo.size(); i++) {
            JSONObject jsonObject = palletPositionNo.getJSONObject(i);
            String palletTypeId = task.getTarget_pallet_type_id();
            String palletTypeNo = jsonObject.getString("palletTypeNo");
            Integer palletUsage = jsonObject.getInteger("palletUsage");
            if (palletTypeId.equals(palletTypeNo)&&(palletUsage==-1||palletUsage==2)){
                String stationNo3 = jsonObject.getString("stationNo3");
                boolean grabType = getGrabType(task, stationNo3);
                if (grabType){
                    map.put(stationNo3,0);
                }
            }
        }
        if (map==null||map.size()==0){
            keyMap.put("detail","可转运工位编号为["+stationNo2+"]");
            keyMap.put("TASK_NO",task.getTask_no());
            log.info(logService.formatMap("可转运工位没有空闲托盘位置", station2.getStationNoL1(), "", keyMap));
            return null;
        }
        /**
         * (4)更新“可转运三级工位目标托盘数量集合”。
         * 遍历“二级工位下托盘位置列表”，对于每一条“托盘位置记录”，如果当前记录的“实际托盘用途”属性值为“2目标托盘” ：
         * A.取得当前记录的“三级工位编号”属性值；
         * B.如果“可转运三级工位目标托盘数量集合”中包含当前“三级工位编号”，
         * 则将该集合中该“三级工位编号”对应的“目标托盘数量”累加1。
         */
        for (int i = 0; i < palletPositionNo.size(); i++) {
            JSONObject jsonObject = palletPositionNo.getJSONObject(i);
            Integer actualPalletUsage = jsonObject.getInteger("actualPalletUsage");
            if (actualPalletUsage==2){
                String stationNo3 = jsonObject.getString("stationNo3");
                boolean grabType = getGrabType(task, stationNo3);
                if (grabType){
                    Integer integer = map.get(stationNo3);
                    if (integer!=null){
                        map.put(stationNo3,integer+1);
                    }
                }

            }
        }
        /**
         * (5)取得“需转入三级工位编号”。从“可转运三级工位目标托盘数量集合”中取得“目标托盘数量”最少的“三级工位编号”。
         */
        String station3 = "";
        int number = 100;
        Set<String> set = map.keySet();
        for (String s : set) {
            Integer integer = map.get(s);
            if (integer<number){
                station3 = s;
                number = integer;
            }
        }
        /**
         * (6)取得“需转入三级工位实体”。调用接口方法“返回一个工位配置参数”取得。
         */
        Station station = stationService.getStationByNo(station3);
        /**
         * (7)取得“工位现有可用的目标托盘位置编号列表” List<String> palletPositionNos。
         * 根据入参“生产任务实体”、“需转入三级工位实体”、入参“生产任务实体”的“目标托盘类型编号”属性值
         * 调用“获取工位现有可用的目标托盘位置编号列表”方法取得。
         */
        List<String> palletPositionNos = null;
        if (station!=null){
            palletPositionNos = palletService.getUsableTargetPalletPositionNos(task, station, task.getTarget_pallet_type_id());
            /**
             * (8)如果“工位现有可用的目标托盘位置编号列表”List<String> palletPositionNos中有数据，返回列表中第一个托盘位置编号，结束处理。
             */
            if (palletPositionNos!=null&&palletPositionNos.size()>0){
                task.setStation_no3(station3);
                receiveTaskService.update(task);
                return palletPositionNos.get(0);
            }else{
                /**
                 * (9)记录信息日志“可转运工位没有空闲托盘位置”，在详情中记录“可转运工位编号为[入参可转运工位编号]”。
                 */
                keyMap.put("detail","可转运工位编号为["+stationNo2+"]");
                log.info(logService.formatMap("可转运工位没有空闲托盘位置", station.getStationNoL1(), "", keyMap));
            }
        }else{
            Station stationByNo = stationService.getStationByNo(stationNo2);
            keyMap.put("detail","可转运工位编号为["+stationNo2+"]");
            log.info(logService.formatMap("可转运工位没有空闲托盘位置", stationByNo.getStationNoL1(), "", keyMap));
        }
        //(10)返回空，结束处理。
        return null;
    }

    /**
     * 抓取类型是否包含双抓
     * @param task
     * @param station_no3
     * @return
     */
    public boolean getGrabType(Tasks task,String station_no3){
        Station station = stationPalletRelationService.getStationByNo(station_no3);
        boolean isDoubleTruss = station.getIsDoubleTruss();
        //查询配盘合盘工件实时表
        List<Map<String, Object>> list = matchingPartRealtimesService.queryGrabType(task.getId());
        if (list.size()>0){
            for (Map<String, Object> map : list) {
                Integer grab_type = StringUtils.getIntegerValue(map.get("grab_type"));
                if(isDoubleTruss&&grab_type==2){
                    return true;
                }else if(!isDoubleTruss&&grab_type==1){
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 新增托盘转运记录
     *
     * 转运类型（必须）：int realTransportType(
     * 1目标托盘从当前配盘合盘区转运到下一个配盘合盘区
     * 2目标托盘从当前配盘合盘区转运到缓存区
     * 3目标托盘从当前配盘合盘区转运到人工区
     * )
     * 生产任务目标托盘实体（必须）：TaskTargetPallets taskTargetPallets
     * 二级可转运工位编号（必须）：String targetStationNo2
     * 可转运工位可就位的托盘位置编号（转运类型为1时必须）：String palletPositionNo
     */
    public int addPalletTransportRecord(int realTransportType, TaskTargetPallets taskTargetPallets, String targetStationNo2, String palletPositionNo) {
        Station station = stationService.getStationByNo(targetStationNo2);
        try {
            /**
             * （1）新增托盘转运记录。
             * 组装“新增托盘转运记录SQL”，向“托盘转运记录表”插入一条记录，各字段赋值说明如下：
             * 任务编号：“生产任务目标托盘实体”的“任务编号”属性值。
             * 托盘编号：“生产任务目标托盘实体”的“目标托盘编号”属性值。
             * 托盘中控编号：“生产任务目标托盘实体”的“目标托盘中控编号”属性值。
             * 托盘用途：2目标托盘
             * 转出二级工位编号：入参“生产任务目标托盘实体”的“二级工位编号”属性值
             * 转入二级工位编号：入参“二级可转运工位编号”
             * 转入工位托盘位置编号：入参“可转运工位可就位的托盘位置编号”
             * 托盘转运状态：
             * 如果入参“转运类型”为“1目标托盘从当前配盘合盘区转运到下一个配盘合盘区”，则“托盘转运状态”为“3等待转运到目标工位”；
             * 如果入参“转运类型”为“2目标托盘从当前配盘合盘区转运到缓存区”，则“托盘转运状态”为“1等待转运到缓存区”；
             * 如果入参“转运类型”为“3目标托盘从当前配盘合盘区转运到人工区”，则“托盘转运状态”为“5等待转运到人工工位”。
             * 已发送转运次数：1
             */
            /**
             * palletPositionNo 不等于空的时候获取三级工位编号
             * STATION_PALLET_RELATIONS
             */
            PalletTransportRecording palletTransportRecording = new PalletTransportRecording();
            palletTransportRecording.setTask_no(taskTargetPallets.getTask_no());
            palletTransportRecording.setPallet_no(taskTargetPallets.getTarget_pallet_no());
            palletTransportRecording.setCcs_pallet_no(taskTargetPallets.getTarget_ccs_pallet_no());
            palletTransportRecording.setPallet_purpose(2);
            palletTransportRecording.setFrom_station_no2(taskTargetPallets.getStation_no2());
            if (StringUtils.isNotEmpty(palletPositionNo)&&!palletPositionNo.equals("TRANSPORT")){
                List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findByPallePositionId(palletPositionNo);
                List<String> list = new ArrayList<>();
                for (StationPalletRelation stationPalletRelation : stationPalletRelations) {
                    list.add(stationPalletRelation.getStationId());
                }
                String station3 = getStation3(taskTargetPallets.getTask_no(), list);
                palletTransportRecording.setTo_station_no3(station3);
            }
            palletTransportRecording.setTo_station_no2(targetStationNo2);
            palletTransportRecording.setPallet_position_no(palletPositionNo);
            if (realTransportType == 1) {
                palletTransportRecording.setStatus(3);
            } else if (realTransportType == 2) {
                palletTransportRecording.setStatus(1);
            } else if (realTransportType == 3) {
                palletTransportRecording.setStatus(5);
            }
            palletTransportRecording.setSent_count(1);
            palletTransportRecordingService.save(palletTransportRecording);
            /**
             * （2）更新转运前的托盘基础信息。
             * 更新“托盘基础信息表”的“托盘（就绪）状态”为“8待拉走”，
             * 更新条件：“托盘编号”为入参“生产任务目标托盘实体”的“目标托盘编号”属性值。
             */
            String target_pallet_no = taskTargetPallets.getTarget_pallet_no();
            PalletBasic palletBasic = palletBasicService.findByID(target_pallet_no);
            palletBasic.setStatus(8);
            palletBasicService.update(palletBasic);
            /**
             * （3）锁定可转运工位可就位托盘位置。
             * 如果入参“可转运工位可就位的托盘位置编号”为空，将该入参赋值为固定值“TRANSPORT”。
             */
            if (StringUtils.isEmpty(palletPositionNo)) {
                palletPositionNo = "TRANSPORT";
            }
            /**
             * 取得“托盘基础信息实体”。从“托盘基础信息表”中查询数据，查询条件：
             * “托盘编号”为入参“生产任务目标托盘实体”的“目标托盘编号”属性值。?????前边不是已经获取到了嘛
             */

            /**
             * 向“托盘基础信息表”插入一条转运后的目标托盘基础信息记录，各字段赋值说明如下：
             * 托盘编号：“托盘基础信息实体”的“托盘编号”属性值拼接后缀“_ZY”。
             * 主键id：同“托盘编号”。
             * 中控托盘编号：“托盘基础信息实体”的“中控托盘编号”属性值 拼接后缀“_ZY”。
             * 托盘位置ID：入参“可转运工位可就位的托盘位置编号”。
             * 就绪状态：0未就绪。
             * 可放置工件尺寸类型、托盘类型ID、工件流向、码盘策略、放置工件方式、端拾器固定释放高度、
             * 端拾器动态最大释放高度、预码放重量、预码放数量、已码放重量、已码放数量、是否已预码放、是否混码、
             * 是否已满、托盘网格行数、托盘网格列数、未占用网格占比、是否第一次使用、工件间安全距离、托盘用途：
             * 从前面步骤获取的“托盘基础信息实体”中获取相应属性值。
             */

            PalletBasic basic = new PalletBasic();
            BeanUtils.copyProperties(palletBasic, basic);
            basic.setId(basic.getId() + "_ZY");
            basic.setPallet_no(basic.getPallet_no() + "_ZY");
            basic.setCcs_pallet_no(basic.getCcs_pallet_no() + "_ZY");
            basic.setPallet_position_id(palletPositionNo);
            basic.setStatus(0);
            try {
                palletBasicService.save(basic);
            } catch (Exception e) {
                //如果向“托盘基础信息表”插入记录失败，记录错误日志“锁定可转运工位可就位托盘位置失败”，返回“-1失败”，结束处理。
                log.error(logService.formatMap("锁定可转运工位可就位托盘位置失败", station.getStationNoL1(), "", null));
                return -1;
            }
        } catch (BeansException e) {
            log.error(logService.formatMap("新增托盘转运记录失败", station.getStationNoL1(), "", null));
            return -1;
        }
        return 0;
    }

    public String getStation3(String task_no,List<String> stationNo3s){
        //是否存在双抓
        boolean existDoubleGrab = false;
        //是否存在单抓
        boolean existSingleGrab = false;
        List<Integer> undoneGrabTypes = matchingPartRealtimesService.findGrabType(task_no);
        if (undoneGrabTypes != null && undoneGrabTypes.size() > 0) {
            for (Integer grab_type : undoneGrabTypes) {
                if (grab_type == 1) {
                    existSingleGrab = true;
                } else if (grab_type == 2) {
                    existDoubleGrab = true;
                }
            }
        }
        for (String stationNo3 : stationNo3s) {
            Station stationByNo = getStationByNo(stationNo3);
            boolean isDoubleTruss = stationByNo.getIsDoubleTruss();
            boolean isSingleTruss = stationByNo.getIsSingleTruss();
            if(stationByNo.getIsRobot()){
                isSingleTruss = true;
            }
            if (existSingleGrab&&existDoubleGrab){
                if (isDoubleTruss||isSingleTruss){
                    return stationByNo.getStationNo();
                }
            }else if (existSingleGrab){
                if (isSingleTruss){
                    return stationByNo.getStationNo();
                }
            }else if (existDoubleGrab){
                if (isDoubleTruss){
                    return stationByNo.getStationNo();
                }
            }
        }
        return "";
    }
    /**
     * 更新托盘转运记录
     * 目标托盘编号（必须）：String targetPalletNo
     * 可转运工位可就位的托盘位置编号（可空）：String palletPositionNo
     * 更新后的托盘转运状态（必须）：int palletTransportStatus
     * 返回值：
     * int code（-1失败，0成功）
     */
    public int updatePalletTransportRecord(String targetPalletNo,String palletPositionNo,int palletTransportStatus){
        try {
            //（1）获取“托盘转运记录实体”。从“托盘转运记录表”查询数据，查询条件：“托盘编号”为入参“目标托盘编号”。
            PalletTransportRecording palletTransportRecording = palletTransportRecordingService.findPalletNo(targetPalletNo);
            /**
             * （2）取得“已发送转运次数”变量。
             * 从“托盘转运记录实体”取得“已发送转运次数”属性值。
             * 如果“托盘转运记录实体”的“托盘转运状态”为1、入参“更新后的托盘转运状态”为3，或者原“托盘转运状态”为2、
             * 入参“更新后的托盘转运状态”为4，或者原“托盘转运状态”为6、入参“更新后的托盘转运状态”为4，
             * 则将变量“已发送转运次数”累加1。
             */
            Integer sent_count = palletTransportRecording.getSent_count();
            Integer status = palletTransportRecording.getStatus();
            if ((status==1&&palletTransportStatus==3)||(status==2&&palletTransportStatus==4)||(status==6&&palletTransportStatus==4)){
                sent_count += 1;
            }
            /**
             * （3）取得变量“转入工位托盘位置编号”。
             * 从“托盘转运记录实体”取得“转入工位托盘位置编号”属性值。
             * 如果入参“可转运工位可就位的托盘位置编号”不为空，
             * 将入参“可转运工位可就位的托盘位置编号”赋值给变量“转入工位托盘位置编号”。
             */
            String pallet_position_no = palletTransportRecording.getPallet_position_no();
            if (StringUtils.isNotEmpty(palletPositionNo)){
                pallet_position_no = palletPositionNo;
            }
            /**
             * （4）更新托盘转运记录。
             * 更新“托盘转运记录表”：更新“托盘转运状态”为入参“更新后的托盘转运状态”；
             * 更新“已发送转运次数”为变量“已发送转运次数”；
             * 更新“转入工位托盘位置编号”为变量“转入工位托盘位置编号”。
             * 更新条件：“托盘编号”为入参“目标托盘编号”。
             */
            palletTransportRecording.setStatus(palletTransportStatus);
            palletTransportRecording.setSent_count(sent_count);
            palletTransportRecording.setPallet_position_no(pallet_position_no);
            if (StringUtils.isNotEmpty(palletPositionNo)){
                List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findByPallePositionId(palletPositionNo);
                StationPalletRelation stationPalletRelation = stationPalletRelations.get(0);
                palletTransportRecording.setTo_station_no3(stationPalletRelation.getStationId());
                TaskTargetPallets taskTargetPallets = taskTargetPalletsService.findByField("target_pallet_no", targetPalletNo);
                taskTargetPallets.setStation_no3(stationPalletRelation.getStationId());
                taskTargetPalletsService.update(taskTargetPallets);
            }
            palletTransportRecordingService.update(palletTransportRecording);
            /**
             * （5）锁定可转运工位可就位托盘位置。
             * 如果入参“可转运工位可就位的托盘位置编号”不为空，
             * 更新“托盘基础信息表”的“托盘位置ID”为入参“可转运工位可就位的托盘位置编号”，
             * 更新条件：“托盘编号”为[入参“目标托盘编号”+“_ZY”]。
             */
            if (StringUtils.isNotEmpty(palletPositionNo)){
                PalletBasic palletBasic = null;
                if (palletTransportStatus==4){
                    palletBasic = palletBasicService.findByID(targetPalletNo);
                }else{
                    palletBasic = palletBasicService.findByID(targetPalletNo + "_ZY");
                }
                palletBasic.setPallet_position_id(palletPositionNo);
                palletBasicService.update(palletBasic);
            }
        } catch (Exception e) {
            //（6）如果上面任何一步执行失败，记录错误日志“更新托盘转运记录失败”，返回“-1失败”；否则返回“0成功”。
            log.error(logService.formatMap("更新托盘转运记录失败", "XTJK", "", null));
            return -1;
        }
        return 0;
    }

    /**
     * 组装申请托盘转运接口报文发送给LES系统
     * 转运类型（必须）：int realTransportType(
     * 1目标托盘从当前配盘合盘区转运到下一个配盘合盘区
     * 2目标托盘从当前配盘合盘区转运到缓存区
     * 3目标托盘从当前配盘合盘区转运到人工区
     * 4目标托盘从缓存区转运到配盘合盘区
     * 5目标托盘从人工区转运到配盘合盘区
     * )
     * 接口URL（必须）：String url
     * 转运前生产任务目标托盘实体（必须）：TaskTargetPallets taskTargetPallets
     * 二级目标工位编号（必须）：String targetStationNo2
     * 可转运工位可就位的托盘位置编号（转运类型为2或3时传空，否则必须）：String palletPositionNo
     * @param realTransportType
     * @param url
     * @param taskTargetPallets
     * @param targetStationNo2
     * @param palletPositionNo
     * @return
     */
    public int packPalletTransportMessageToLES(int realTransportType,String url,TaskTargetPallets taskTargetPallets,String targetStationNo2,String palletPositionNo){
        String logStationNo = "XTJK";
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        Station stationByNo = stationService.getStationByNo(targetStationNo2);
        logStationNo = stationByNo.getStationNoL1();
        /**
         * （1）取得“工厂编号”。从“设备表”查询“设备编码（equipment_code）”为系统参数中“系统代码”参数值的记录，然后取得该记录的“工厂编号”属性值。
         */
        EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code",stationService.getParam("sys_code"));
        String factoryId = equipmentInfo.getFactory_no();
        /**
         * （2）取得“目标托盘已码放工件列表”。
         * 从“配盘合盘工件实时表”中查询“工件型号”、“图形码内容”、“明码内容”字段。
         * 查询条件：“任务编号”为入参“生产任务实体”的“任务编号”属性值，
         * “目标托盘编号”为入参“转运前生产任务目标托盘实体”中“目标托盘编号”属性值，
         * “码盘状态”为“5分拣（码盘）成功”。排序规则：按 “工件型号”、“图形码内容”、“明码内容”正序排序。
         */
        List<Map<String, Object>> list = matchingPartRealtimesService.findTaskNoAndPalletNo(taskTargetPallets.getTask_no(), taskTargetPallets.getTarget_pallet_no());
        /**
         * （3）根据接口文档中“申请托盘转运”接口的请求参数组装JSON报文。接口的主要请求参数赋值说明如下：
         * 工厂编号：上面取得的“工厂编号”。
         * 任务编号：入参“生产任务实体”的“任务编号”属性值。
         * 中控托盘编号：入参“转运前生产任务目标托盘实体”中“目标托盘中控编号”属性值。
         * 转运类型：入参“转运类型”。
         * 转运前二级工位编号：如果入参“转运类型”为“1目标托盘从当前配盘合盘区转运到下一个配盘合盘区、
         * 2目标托盘从当前配盘合盘区转运到缓存区、或3目标托盘从当前配盘合盘区转运到人工区”，
         * 该值为入参“转运前生产任务目标托盘实体”中“二级工位编号”属性值，否则该值为“空”。
         * 转运前托盘位置编号：如果入参“转运类型”为“1目标托盘从当前配盘合盘区转运到下一个配盘合盘区、
         * 2目标托盘从当前配盘合盘区转运到缓存区、或3目标托盘从当前配盘合盘区转运到人工区”，
         * 该值为入参“转运前生产任务目标托盘实体”中“目标托盘位置编号”属性值，否则该值为“空”。
         * 转运后二级工位编号：如果入参“转运类型”为“2目标托盘从当前配盘合盘区转运到缓存区”
         * 或“3目标托盘从当前配盘合盘区转运到人工区”，该值为“空”，否则该值为入参“二级目标工位编号”。
         * 转运后托盘位置编号：如果入参“转运类型”为“2目标托盘从当前配盘合盘区转运到缓存区”或
         * “3目标托盘从当前配盘合盘区转运到人工区”，该值为“空”，否则该值为入参“可转运工位可就位的托盘位置编号”。
         * 托盘中的工件型号列表：
         * 如果“目标托盘已码放工件列表”中没有数据，接口请求参数“托盘中的工件型号列表”为空，
         * 否则遍历“目标托盘已码放工件列表”，执行以下步骤：
         * 记录每种工件型号，并统计该型号工件数量
         * 拼接每种工件型号的“打码内容”。按照“图形码内容1,明码内容1，图形码内容2,明码内容2，...”格式拼接。如果“图形码内容”为空，则处理为空字符串；如果“明码内容”为空，则处理为空字符串。
         */
        IicpRequestBody iicpRequestBody = new IicpRequestBody();
        iicpRequestBody.setFactoryId(factoryId);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        iicpRequestBody.setRequest_code(UUIDGenerator.getUUID());
        iicpRequestBody.setRequest_name("ATS向LES申请托盘转运");
        iicpRequestBody.setRequest_time(sdf.format(new Date()));
        iicpRequestBody.setStationNo1(logStationNo);
        iicpRequestBody.setRESEND_URL(url);
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
        iicpRequestBody.setCLEAR_URL(sendURL);
        iicpRequestBody.setRESEND_URL(url);
        JSONObject requestData = new JSONObject();
        requestData.put("task_no",taskTargetPallets.getTask_no());
        keyFieldsMap.put("TASK_NO",taskTargetPallets.getTask_no());
        requestData.put("ccs_pallet_no",taskTargetPallets.getTarget_ccs_pallet_no());
        keyFieldsMap.put("CCS_PALLET_NO",taskTargetPallets.getTarget_ccs_pallet_no());
        requestData.put("transport_type",realTransportType);
        if (realTransportType==1){
            keyFieldsMap.put("TRANSPORT_TYPE","目标托盘从当前配盘合盘区转运到下一个配盘合盘区");
        }else if (realTransportType==2){
            keyFieldsMap.put("TRANSPORT_TYPE","目标托盘从当前配盘合盘区转运到缓存区");
        }else if (realTransportType==3){
            keyFieldsMap.put("TRANSPORT_TYPE","目标托盘从当前配盘合盘区转运到人工区");
        }else if (realTransportType==4){
            keyFieldsMap.put("TRANSPORT_TYPE","目标托盘从缓存区转运到配盘合盘区");
        }else if (realTransportType==5){
            keyFieldsMap.put("TRANSPORT_TYPE","目标托盘从人工区转运到配盘合盘区");
        }
        if (realTransportType==1||realTransportType==2||realTransportType==3){
            requestData.put("from_station_no2",taskTargetPallets.getStation_no2());
            requestData.put("from_pallet_position_no",taskTargetPallets.getTarget_pallet_position_no());
        }else{
            requestData.put("from_station_no2","");
            requestData.put("from_pallet_position_no","");
        }
        if (realTransportType==2||realTransportType==3){
            requestData.put("to_station_no2","");
            requestData.put("to_pallet_position_no","");
        }else{
            requestData.put("to_station_no2",targetStationNo2);
            requestData.put("to_pallet_position_no",palletPositionNo);
        }
        String station_no3 = taskTargetPallets.getStation_no3();
        if (StringUtils.isNotEmpty(station_no3)){
            //转运的时候目标托盘的三级工位是空
            Station station = stationService.getStationByNo(station_no3);
            logStationNo = station.getStationNoL1();
        }
        for(Map<String,Object> map : list){
            String partModel = StringUtils.getStringValue(map.get("part_model"));
            if(partModel.contains("$$")){
                partModel = partModel.split("\\$\\$")[0];
                map.put("part_model",partModel);
            }
        }

        requestData.put("part_models",list);
        iicpRequestBody.setRequest_data(requestData);
        //（4）将组装好的JSON报文通过入参“接口URL”发送给LES系统。
        String requestStr = JSON.toJSONString(iicpRequestBody);
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        try {
            iicpResponseBody = sendFailureMessagesService.sendMESReportPost(url, iicpRequestBody, "");

            String response_result = iicpResponseBody.getResponse_result();
            String responseData = JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue);

            if ("0".equals(response_result)) {
                log.info(logService.formatMap("【ATS向LES申请托盘转运】请求成功", logStationNo, JSON.toJSONString(iicpRequestBody) + responseData, keyFieldsMap));
            } else {
                keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody,url));
                log.error(logService.formatMap("【ATS向LES申请托盘转运】发送失败", logStationNo, JSON.toJSONString(iicpRequestBody) +("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
                if("404".equals(iicpResponseBody.getResponse_result())) {
                    sendFailureMessagesService.addFailuerMessage(ID,61,JSON.toJSONString(iicpRequestBody),new Date(),url,"6113",1,0,null,"",logStationNo,keyFieldsMap);
                }
            }

        } catch (Exception e) {
            //（6）如果给LES发送报文失败，将发送报文内容插入到“发送失败报文记录表”，一分钟尝试一次，
            // 无限尝试；记录日志“【ATS向LES申请托盘转运】请求失败”。返回“-1发送失败”，结束处理。
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_time(StringUtils.getStringValue(System.currentTimeMillis()));
            iicpResponseBody.setResponse_data("【【ATS向LES申请托盘转运】请求异常");
            iicpResponseBody.setRequest_code(iicpRequestBody.getRequest_code());
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("【ATS向LES申请托盘转运】请求异常",logStationNo,JSON.toJSONString(iicpRequestBody)+JSON.toJSONString(iicpResponseBody),keyFieldsMap));
            sendFailureMessagesService.addFailuerMessage(ID,61,JSON.toJSONString(iicpRequestBody),new Date(),url,"6113",1,0,null,"",logStationNo,keyFieldsMap);
            return -1;
        }
        //（5）如果给LES发送报文成功，记录成功日志“【ATS向LES申请托盘转运】请求成功”。返回“0发送成功”，结束处理。
//        log.info(logService.formatMap("【ATS向LES申请托盘转运】请求成功",logStationNo,JSON.toJSONString(iicpRequestBody)+JSON.toJSONString(iicpResponseBody),keyFieldsMap));
        return 0;
    }

    /**
     * 规划二级可转运工位空托盘位置
     * 生产任务实体：Tasks task
     * 二级可转运工位编号：String stationNo2
     * @param task
     * @param stationNo2
     */
    public void planEmptyPalletPositionForTransportStation2(Tasks task,String stationNo2,String palletType){
        /**
         * 思路：如果二级可转运工位有空闲的三级工位，则新启动一个线程异步调用“规划出空托盘位置”方法。
         */
        /**
         * （1）取得二级可转运工位的“三级工位实体列表”。调用云缓存数据接口“返回所有工位配置参数”方法获取。
         * 其中请求参数“上级工位ID”为入参“二级可转运工位编号”、“工位级别”为“3”。
         */
        List<Station> stations = stationService.cloudStations(1, stationNo2, null, 3);
        /**
         * （2）取得“有任务三级工位编号集合”Set<String//三级工位编号> stationNo3s。
         */
        Set<String> stationNo3s = new HashSet<>();
        /**
         * ①　取得“有任务的三级工位编号列表”。从“生产任务目标托盘表”查询三级工位编号，
         * 查询条件：“二级工位编号”为入参“二级可转运工位编号”，“目标托盘执行状态”不为“2已完成”。
         */
        List<TaskTargetPallets> TaskTargetPalletsList = taskTargetPalletsService.findStationNo2(stationNo2);
        if (TaskTargetPalletsList!=null&&TaskTargetPalletsList.size()>0){
            /**
             * ②　如果“有任务的三级工位编号列表”不为空，遍历“有任务的三级工位编号列表”，对于每一个三级工位编号：
             */
            for (TaskTargetPallets taskTargetPallets : TaskTargetPalletsList) {
                //A.将当前三级工位编号添加到“有任务三级工位编号集合”中。
                stationNo3s.add(taskTargetPallets.getStation_no3());
                //B.从“三级工位实体列表”中找到对应的三级工位实体。
                for (Station station : stations) {
                    if (station.getId().equals(taskTargetPallets.getStation_no3())){
                        /**
                         * C.如果该三级工位实体的“是否单桁架”属性值为true，
                         * 将该三级工位实体的“单桁架对应的双桁架工位编号”属性值中每一个工位编号
                         * 添加到“有任务三级工位编号集合”set中。
                         */
                        if (station.getIsSingleTruss()){
                            String doubleTrussStationNos = station.getDoubleTrussStationNos();
                            String[] split = doubleTrussStationNos.split(",");
                            for (int i = 0; i < split.length; i++) {
                                stationNo3s.add(split[i]);
                            }
                        }
                        /**
                         * D.如果当前三级工位实体的“是否双桁架”属性值为true，
                         * 将该三级工位实体的“双桁架对应的单桁架工位编号”属性值中每一个工位编号
                         * 添加到变量“有任务三级工位编号集合”set中。
                         */
                        if (station.getIsDoubleTruss()){
                            String singleTrussStationNos = station.getSingleTrussStationNos();
                            String[] split = singleTrussStationNos.split(",");
                            for (int i = 0; i < split.length; i++) {
                                stationNo3s.add(split[i]);
                            }
                        }
                    }
                }
            }
        }
        /**
         * （3）遍历二级可转运工位的“三级工位实体列表”，对于每一个三级工位实体：
         */
        for (Station station : stations) {
            /**
             * 如果该实体的“工位编号”属性值不在“有任务三级工位编号集合”中：
             */
            if (!stationNo3s.contains(station.getId())){
                /**
                 * 判断该三级工位下是否存在需要的托盘类型。
                 * 调用“返回工位下的托盘位置信息”方法，
                 * 入参“工位编号”为当前三级工位编号，
                 * “托盘类型编号”为“生产任务实体”的“目标托盘类型ID”属性值。
                 * 如果查询结果不为空，则新启动一个线程，
                 * 根据入参“生产任务实体”、当前三级工位实体、“生产任务实体”的“目标托盘类型ID”属性值
                 * 异步调用“规划出空托盘位置”方法，
                 * 退出循环，结束处理。
                 */
                JSONArray palletPositionNos = getPalletPositionNos(station.getId(), 1, 1, false, false, task.getTarget_pallet_type_id(), false);
                if (palletPositionNos.size()>0){
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                Thread.sleep(1000);
                                String msg = "【规划二级可转运工位空托盘位置】调用【规划出空托盘位置】，pallet_type_id 为【"+palletType+"】";
                                schedueTaskService.planEmptyPalletPosition(task, station,palletType,msg);
                            }catch (Exception e){
                                log.debug(logService.formatMap("规划二级可转运工位空托盘位置方法中调用规划出空托盘位置方法时出错", station.getStationNoL1(),null,null));
                                e.printStackTrace();
                            }
                        }
                    }).start();
                }

            }
        }
    }
}
