package com.tjpd.matching.ccs.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.matching.ccs.pallettransport.service.RequestPalletTransportService;
import com.tjpd.matching.ccs.schedue.PalletTookAwayService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartTempService;
import com.tjpd.matching.pallettransportrecording.domain.PalletTransportRecording;
import com.tjpd.matching.pallettransportrecording.service.PalletTransportRecordingService;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.service.NotifySteelArriveCacheStationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @author maohaiyang
 * @date 2023/11/08
 */
@Service
public class TookAwayPalletService {
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private MatchingPartTempService matchingPartTempService;
    @Autowired
    private PalletTookAwayService palletTookAwayService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private LogUtil logUtil;
    @Autowired
    private EquipmentInfoService equipmentInfoService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private PalletTransportRecordingService palletTransportRecordingService;
    @Autowired
    private RequestPalletTransportService requestPalletTransportService;


    //打印日志相关------------------------开始
    protected final static Logger log = LoggerFactory.getLogger(NotifySteelArriveCacheStationService.class);

    private LogService logService = new LogService();

    //打印日志相关------------------------结束

    public IicpResponseBody validate(JSONObject jsonObject, AtomicReference<String> logStationNoA) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logStationNo = "XTJK";
        //-------------------------打印日志的一级工位的取得-start------------------------------------------------------------------------------------------
        JSONObject request_data = jsonObject.getJSONObject("request_data");
        if (null != request_data) {
            String ccs_pallet_no = request_data.getString("ccs_pallet_no");
            PalletBasic basic = palletBasicService.findByField("ccs_pallet_no", ccs_pallet_no);
            if (null != basic) {
                String pallet_position_id = basic.getPallet_position_id();
                if (StringUtils.isNotEmpty(pallet_position_id)) {
                    StationPalletRelation relation = stationPalletRelationService.findByField("palletPositionId", pallet_position_id);
                    if (null != relation) {
                        String station_no3 = relation.getStationId();
                        if (StringUtils.isNotEmpty(station_no3)) {
                            Station stationByNo = palletBasicService.getStationByNo(station_no3);
                            if (null != stationByNo) {
                                logStationNo = stationByNo.getStationNoL1();
                                logStationNoA.set(logStationNo);
                            }
                        }
                    }
                }
            }
        }
        //-------------------------打印日志一级工位的取得-end------------------------------------------------------------------------------------------

        //---------------------------------------响应报文基础数据装填----开始
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setRequest_code(jsonObject.getString("request_code"));
        responseBody.setResponse_time(DateUtils.getDate2());
        int responseResult = 0;//返回代码
        String responseData = "【LES向ATS发送托盘已拉走信号】接收成功";//返回消息或异常描述
        //---------------------------------------响应报文基础数据装填------结束
        try {
            if (request_data != null && request_data.size() > 0) {
                String ccs_pallet_no = request_data.getString("ccs_pallet_no");
                if (StringUtils.isNotEmpty(ccs_pallet_no)) {
                    keyFieldsMap.put("CCS_PALLET_NO", request_data.getString("ccs_pallet_no"));
                    PalletBasic palletBasic = palletBasicService.findByField("ccs_pallet_no", ccs_pallet_no);
                    String detailForKeyMap = "";
                }
            }
            keyFieldsMap.put("REQUEST_ID", jsonObject.getString("request_code"));


            //验证工厂编号
            String factoryId = jsonObject.getString("factoryId");
            //验证中控托盘编号是否为空
            String ccs_pallet_no = "";
            if (request_data != null) {
                ccs_pallet_no = request_data.getString("ccs_pallet_no");
                if (StringUtils.isEmpty(ccs_pallet_no)) {
                    responseResult = 4903;
                    responseData = "【LES向ATS发送托盘已拉走信号】中控托盘编号（ccs_pallet_no）不能为空";
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString = JSON.toJSONString(responseBody,SerializerFeature.WriteMapNullValue);
                    log.error(logService.formatMap(responseData, logStationNo, JSONObject.toJSONString(jsonObject,SerializerFeature.WriteMapNullValue) + jsonString, keyFieldsMap));
                    return responseBody;
                }
            }
            //验证中控托盘编号对应的托盘状态（待拉走状态）。
            // 从“托盘基础信息表”中查询“查询托盘基础信息实体
            PalletBasic palletBasic = palletBasicService.findByField("ccs_pallet_no", ccs_pallet_no);

            if (palletBasic != null) {
                String pallet_no = palletBasic.getPallet_no();
                keyFieldsMap.put("PALLET_NO", pallet_no);
                String pallet_position_id = palletBasic.getPallet_position_id();
                PalletPosition palletPosition = palletPositionService.findByID(pallet_position_id);
                if (null != palletPosition) {
                    keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_id + "," + palletPosition.getPallet_short_name());
                    //----------------------------------------------------------------
                    int palletState = palletPosition.getPallet_state();
                    String standardStatus = dictionaryService.replace("standard_status", palletState + "");
                    String pallet_state_str = dictionaryService.replace("pallet_state", palletBasic.getStatus()+"");
                    String detailForKeyMap = "托盘就绪前的状态["+standardStatus+"]"+",托盘就绪前的就绪状态[" + pallet_state_str + "]";
                    keyFieldsMap.put("DETAIL",detailForKeyMap);
                    //----------------------------------------------------------------
                }
                List<Map<String, Object>> station3ListMap = stationPalletRelationService.getStation3List(pallet_position_id);
                if (null != station3ListMap && station3ListMap.size() > 0) {
                    if (station3ListMap.size() == 1) {
                        String station_id = (String) station3ListMap.get(0).get("station_id");
                        Station stationByNo = stationPalletRelationService.getStationByNo(station_id);
                        if (null != stationByNo) {
                            logStationNo = stationByNo.getStationNoL1();
                            logStationNoA.set(logStationNo);
                        }
                        keyFieldsMap.put("STATION_NO3", station_id + "," + stationByNo.getStationShortName());
                    }
                    if (station3ListMap.size() == 2) {
                        String station_id1 = (String) station3ListMap.get(0).get("station_id");
                        String station_id2 = (String) station3ListMap.get(1).get("station_id");
                        Station stationByNo1 = stationPalletRelationService.getStationByNo(station_id1);
                        Station stationByNo2 = stationPalletRelationService.getStationByNo(station_id2);
                        keyFieldsMap.put("STATION_NO3", station_id1 + "," + stationByNo1.getStationShortName()+" "+ station_id2 + "," + stationByNo2.getStationShortName());
                    }
                }

                Integer pallet_usage = palletBasic.getPallet_usage();
                String palletUsageStr = pallet_usage == 1 ? "来料托盘" : "目标托盘";
                keyFieldsMap.put("PALLET_USAGE", palletUsageStr);
                String pallet_type_id = palletBasic.getPallet_type_id();
                PalletType palletType = palletTypeService.findByID(pallet_type_id);
                if (palletType != null) {
                    keyFieldsMap.put("PALLET_SIZE_TYPE", palletType.getSize_type_name());
                }
                Integer status = palletBasic.getStatus();
                if (status != 8) {//不为8（待拉走）
                    responseResult = 4904;
                    responseData = "【LES向ATS发送托盘已拉走信号】中控托盘编号（ccs_pallet_no）对应托盘状态不为待拉走";
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString = JSON.toJSONString(responseBody,SerializerFeature.WriteMapNullValue);
                    log.error(logService.formatMap(responseData, logStationNo, JSONObject.toJSONString(jsonObject,SerializerFeature.WriteMapNullValue) + jsonString, keyFieldsMap));
                    return responseBody;
                }
            }else {
                responseResult = 4904;
                responseData = "【LES向ATS发送托盘已拉走信号】中控托盘编号（ccs_pallet_no）对应托盘状态不为待拉走";
                responseBody.setResponse_data(responseData);
                responseBody.setResponse_result(responseResult);
                String jsonString = JSON.toJSONString(responseBody,SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(responseData, logStationNo, JSONObject.toJSONString(jsonObject,SerializerFeature.WriteMapNullValue) + jsonString, keyFieldsMap));
                return responseBody;
            }
            if (StringUtils.isEmpty(factoryId)) {
                responseBody.setResponse_result(4901);
                responseData = "【LES向ATS发送托盘已拉走信号】工厂编号（factoryId）不能为空";
                responseBody.setResponse_data(responseData);
                String jsonString = JSON.toJSONString(responseBody,SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(responseData, logStationNo, JSONObject.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue) + jsonString, keyFieldsMap));
                return responseBody;
            }
            //如果jsonObject中“工厂编号”与“系统代码”参数配置不一致
            EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code",equipmentInfoService.getParam("sys_code"));
            String factoryidSystem = equipmentInfo.getFactory_no();
            if (!factoryId.equals(factoryidSystem)) {
                responseResult = 4902;
                responseData = "【LES向ATS发送托盘已拉走信号】工厂编号（factoryId）与系统代码<配置的系统代码>不一致";
                responseBody.setResponse_data(responseData);
                responseBody.setResponse_result(responseResult);
                String jsonString = JSON.toJSONString(responseBody,SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(responseData, logStationNo, JSONObject.toJSONString(jsonObject,SerializerFeature.WriteMapNullValue) + jsonString, keyFieldsMap));
                return responseBody;
            }
        }catch (Exception e) {
            /*    public void logException(
            String log_station,
            Exception e,
            String logMsg,
            Integer response_result,
             Map<String, Object> log_map,
             String requestLogString,
             IicpResponseBody responseBody) {
             */
            keyFieldsMap.put("ERROR",e.getStackTrace());
            log.debug(logService.formatMap("【LES向ATS发送托盘已拉走信号】处理异常",logStationNo,JSONObject.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue)),keyFieldsMap);
            e.printStackTrace();
            responseData = "【LES向ATS发送托盘已拉走信号】处理异常";
            responseResult = 1;
            responseBody.setResponse_data(responseData);
            responseBody.setResponse_result(responseResult);
            logUtil.logException(logStationNo,e, responseData, responseResult, keyFieldsMap, JSONObject.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), responseBody);
            return responseBody;
        }


        //（5）记录成功日志，日志内容同变量“返回消息或异常描述responseData”一致，封装IicpResponseBody并返回，结束处理。
        responseBody.setResponse_result(responseResult);
        responseBody.setResponse_data(responseData);
        String jsonString = JSON.toJSONString(responseBody,SerializerFeature.WriteMapNullValue);
        keyFieldsMap.put("MODULE", "托盘记录");
        log.info(logService.formatMap(responseData, logStationNo, JSONObject.toJSONString(jsonObject) + jsonString, keyFieldsMap));

        return responseBody;
    }

    /**
     * 业务处理
     * @param ccsPalletNo 中控托盘编号
     */
    public IicpResponseBody process(String ccsPalletNo,IicpResponseBody responseBody){
        //获取托盘基础信息实体
        PalletBasic palletBasic = palletBasicService.findByField("ccs_pallet_no", ccsPalletNo);
        /**
         * （2）取得“托盘转运记录实体”。根据“中控托盘编号”从“托盘转运记录表”查询数据。
         */
        PalletTransportRecording palletTransportRecording = palletTransportRecordingService.findByField("ccs_pallet_no", ccsPalletNo);
        //获取三级工位编号   根据 pallet_position_id
        List<StationPalletRelation> relationList = null;
        relationList= stationPalletRelationService.findListByField("palletPositionId", palletBasic.getPallet_position_id());
        Set<String> stationNoSet = new HashSet<>();
        String stationNo3 = "";
        if (relationList != null && relationList.size() > 0) {
            for(StationPalletRelation spr : relationList){
                stationNo3 = spr.getStationId();
                stationNoSet.add(spr.getStationId());
            }
        }
        //(3)删除“托盘基础信息表”中id为托盘基础信息实体的id。
        palletBasicService.delete(palletBasic.getId());
        /**
         * 如果“托盘转运记录实体”为空
         */
        if (palletTransportRecording==null){
            //（4）删除“托盘已码放工件信息表”中“托盘基础信息表id”为“托盘基础信息实体”的id。
            palletPostStackPartService.deleteByPalletBasicId(palletBasic.getId());
            //删除“托盘预码放工件表”中“托盘基础信息表id”为“托盘基础信息实体”的id。
            palletPreStackPartService.deleteByPalletBasicId(palletBasic.getId());
        }
        //（6）根据三级工位编号调用“返回一个工位配置参数”方法，取得三级工位实体的工位名称和一级工位名称。
        Station station3 = palletPreStackPartService.getStationByNo(stationNo3);
        //（7）LES向ATS发送托盘已拉走信号
        Integer pallet_usage = palletBasic.getPallet_usage();
        String task_no = "";
        if (pallet_usage == 2) {
            TaskTargetPallets targetPallet = taskTargetPalletsService.findByField("target_pallet_no", palletBasic.getId());
            task_no = targetPallet.getTask_no();
            if (palletTransportRecording==null){
            //删除生产任务目标托盘表
            taskTargetPalletsService.delete(targetPallet.getId());
            }
        }else{
            /**
             * （7）如果为来料托盘。
             * ①　删除“生产任务来料托盘表”中托盘编号为托盘基础信息实体的id的数据。
             * ②　删除“来料托盘工件型号详情表”中托盘编号为托盘基础信息实体的id的数据。
             */
            //删除生产任务来料托盘表和来料托盘工件型号详情表
            taskSourcePalletsService.deletePallet(palletBasic.getId());
        }
        //(8)删除配盘合盘工件实时表数据。
        //根据上面取得的生产任务编号，从“生产任务表”查询生产任务实体。
        Tasks tasks = receiveTaskService.findByField("task_no", task_no);
        if(tasks != null){
            if (pallet_usage == 2 && (tasks.getTask_status() == 3 || tasks.getTask_status() == 98 || tasks.getTask_status() == 99)) {
                //（8）将“配盘合盘工件实时表”中数据删除，筛选条件：任务编号为生产任务实体的任务编号。
                matchingPartTempService.deleteByTaskNo(tasks.getId());
            }
        }
        //(9) 判断重发表里有没有这个工件的信息
        SendFailureMessages business_key = sendFailureMessagesService.findByField("business_key", ccsPalletNo);
        if (business_key!=null){
            sendFailureMessagesService.delete(business_key.getId());
        }


        /**
         * （11）转出工位托盘已拉走处理。如果“托盘转运记录实体”不为空：
         */
        if (palletTransportRecording != null) {
            /**
             * ①　如果“托盘转运记录实体”的“托盘转运状态”属性值不为“1等待转运到缓存区、
             * 3等待转运到目标工位或5等待转运到人工工位”，将变量“返回代码responseResult”设置为4905
             * ，将变量“返回消息或异常描述responseData”设置为“【LES向ATS发送托盘已拉走信号】托盘转运记录的转运状态不正确”
             * ，记录日志“【LES向ATS发送托盘已拉走信号】托盘转运记录的转运状态不正确”，在详情中描述“托盘转运状态为[2xxx]”，结束处理。
             */
            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
            String logStationNo = "XTJK";
            if (StringUtils.isNotEmpty(stationNo3)) {
                Station stationByNo = palletBasicService.getStationByNo(stationNo3);
                if (null != stationByNo) {
                    logStationNo = stationByNo.getStationNoL1();
                }
            }
            int status = palletTransportRecording.getStatus();
            if (status!=1&&status!=3&&status!=5){
                responseBody.setResponse_result(4905);
                responseBody.setResponse_data("【LES向ATS发送托盘已拉走信号】托盘转运记录的转运状态不正确");
                String detailForKeyMap = "托盘转运状态为["+status+""+"]";
                keyFieldsMap.put("DETAIL",detailForKeyMap);
                log.error(logService.formatMap("【LES向ATS发送托盘已拉走信号】托盘转运记录的转运状态不正确", logStationNo, "", keyFieldsMap));
                return responseBody;
            }
            //②　更新托盘转运记录状态。
            int newPalletTransportStatus = 0;//定义变量“更新后的托盘转运状态”
            //给变量“更新后的托盘转运状态”赋值。“更新后的托盘转运状态”赋值为[当前“托盘转运状态”值 + 1”]。
            newPalletTransportStatus = status+1;
            //更新托盘转运记录。根据上面取得的“托盘转运记录实体”的“托盘编号”属性值、
            // “可转运工位可就位的托盘位置编号（值为null）”、变量“更新后的托盘转运状态”，调用“更新托盘转运记录”方法。
            int i = requestPalletTransportService.updatePalletTransportRecord(palletTransportRecording.getPallet_no(), null, newPalletTransportStatus);
            /**
             * ③　解绑生产任务目标托盘表转出工位托盘与三级工位。
             * 更新“生产任务目标托盘表”的“二级工位编号”为null、“三级工位编号”为null、“目标托盘位置编号”为null、
             * “是否转运后第一次使用”为1是，更新条件：“目标托盘编号”为“托盘基础信息实体”的“托盘编号”属性值。
             */
            TaskTargetPallets targetPallet = taskTargetPalletsService.findByField("target_pallet_no", palletBasic.getId());
            targetPallet.setStation_no2(null);
            targetPallet.setStation_no3(null);
            targetPallet.setTarget_pallet_position_no(null);
            targetPallet.setIs_first_use(1);
            taskTargetPalletsService.update(targetPallet);
            /**
             * ④　解绑生产任务表转出工位。更新“生产任务表”的“二级工位编号”为null、
             * “三级工位编号”为null，更新条件：“任务编号”为“生产任务实体”的“任务编号”属性值。
             */
            tasks.setStation_no(null);
            tasks.setStation_no3(null);
            receiveTaskService.update(tasks);
            /**
             * ⑤　更新转入托盘基础信息记录。更
             * 新“托盘基础信息表”的“主键id”、“托盘编号”、“中控托盘编号”为上面取得的“托盘基础信息实体”的“主键id”、
             * “托盘编号”、“中控托盘编号”。更新条件：“主键id”为“托盘基础信息实体”的“主键id”拼接后缀“_ZY”。
             */
            PalletBasic pallet = palletBasicService.findByField("id", palletBasic.getId() + "_ZY");
            PalletBasic basic = new PalletBasic();
            BeanUtils.copyProperties(pallet,basic);
            palletBasicService.delete(pallet.getId());
            basic.setId(palletBasic.getId());
            basic.setPallet_no(palletBasic.getPallet_no());
            basic.setCcs_pallet_no(palletBasic.getCcs_pallet_no());
            basic.setVersion(pallet.getVersion()+1);
            palletBasicService.update(basic);
        }

        /**
         * （9）异步调用“收到托盘已拉走信号后处理”。
         */
        Thread thread = new Thread(()->{
            log.debug(logService.formatMap("LES向ATS发送托盘已拉走信号方法中调用收到托盘已拉走信号后处理方法",station3.getStationNoL1(),null,null));
            palletTookAwayService.processAfterPalletTookAway(stationNoSet);
        });
        thread.start();
        return responseBody;
    }
}
