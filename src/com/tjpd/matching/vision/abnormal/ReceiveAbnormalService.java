package com.tjpd.matching.vision.abnormal;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.abnormal.ReportAbnormalService;
import com.tjpd.matching.matchingpartrealtimes.dao.MatchingPartRealtimesDao;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.matchingresults.dao.MatchingResultsDao;
import com.tjpd.matching.palletabnormal.domain.PalletAbnormal;
import com.tjpd.matching.palletabnormal.service.PalletAbnormalService;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.matching.sourcepalletpartmodeldetail.dao.SourcePalletPartModelDetailDao;
import com.tjpd.matching.sourcepalletpartmodeldetail.domain.SourcePalletPartModelDetail;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.dao.ReceiveTravelLimitDao;
import com.tjpd.matching.tasktargetpallets.dao.TaskTargetPalletsDao;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.matching.vision.pallet.TargetPalletService;
import com.tjpd.matching.vision.sourcepallet.SendSourcePalletPartsService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.controller.NotifySteelArriveCacheStationController;
import com.tjpd.sortingMatching.ccs.receiveTask.dao.ReceiveTaskDao;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.dao.PalletBasicDao;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author hanyubao
 */
@Service
public class ReceiveAbnormalService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveAbnormalService.class);//新增

    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTravelLimitDao receiveTravelLimitDao;

    @Autowired
    private MatchingPartRealtimesDao matchingPartRealtimesDao;

    @Autowired
    private MatchingResultsDao matchingResultsDao;

    @Autowired
    private TaskTargetPalletsDao taskTargetPalletsDao;

    @Autowired
    private SourcePalletPartModelDetailDao sourcePalletPartModelDetailDao;

    @Autowired
    private PalletPositionService palletPositionService;

    @Autowired
    private ReceiveTaskDao receiveTaskDao;
    @Autowired
    private ReceiveTaskService receiveTaskService;

    @Autowired
    private PalletBasicDao palletBasicDao;
    @Autowired
    private PalletAbnormalService palletAbnormalService;

    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;
    @Autowired
    private SendSourcePalletPartsService sendSourcePalletPartsService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private ReportAbnormalService reportAbnormalService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;

    /**
     * 接收异常信息
     *
     * @param data     视觉文件内容
     * @param fileName 视觉文件名称
     */
    public void process(JSONObject data, String fileName) {
        String logMsg = "";
        String logStationNo = "XTJK";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        JSONObject resultMap = new JSONObject();//报文map
//(1)参数从入参JSONObject data获取。
//        String task_no = data.getString("task_no");
        String station_no3 = data.getString("station_no3");
        String pallet_position_no = data.getString("pallet_position_no");
        String pallet_no = data.getString("pallet_no");
        Integer error_code = data.getInteger("error_code");
        String error_message = data.getString("error_message");
        JSONArray parts = data.getJSONArray("parts");
        Object[] partsArray = new JSONArray(Collections.singletonList(parts.toString())).toArray();
//        resultMap.put("task_no", task_no);
        resultMap.put("station_no3", station_no3);
        resultMap.put("pallet_position_no", pallet_position_no);
        //bug 7748  若列表和工件均有异常码，则优先使用列表的异常码, 若列表和工件均仅有一个存在异常码，则哪个有用那个
        if (error_code == null) {//列表为空
            if (null != parts) {
                for (int i = 0; i < parts.size(); i++) {
                    JSONObject partObj = parts.getJSONObject(i);
                    if (null != partObj) {
                        Integer errorCode = partObj.getInteger("error_code");
                        if (errorCode != null) {
                            error_code = errorCode;
                            break;
                        }
                    }
                }
            }
        }
        if (StringUtils.isEmpty(error_message)) {
            if (null != parts) {
                for (int i = 0; i < parts.size(); i++) {
                    JSONObject partObj = parts.getJSONObject(i);
                    if (null != partObj) {
                        String errorMessage = partObj.getString("error_message");
                        if (StringUtils.isNotEmpty(errorMessage)) {
                            error_message = errorMessage;
                            break;
                        }
                    }
                }
            }
        }
        String station_no2=null;
        Station station3 = stationService.getStationByNo(station_no3);

        if (station3 != null && !("".equals(station_no3))){
            String parentId = station3.getParentId();
            logStationNo = station3.getStationNoL1();
            station_no2 = parentId;
        }
        keyFieldsMap.put("STATION_NO2",station_no2);
        keyFieldsMap.put("STATION_NO3",station_no3);
        keyFieldsMap.put("PALLET_POSITION_NO",pallet_position_no);
        keyFieldsMap.put("PALLET_NO",pallet_no);
        if (StringUtils.isEmpty(StringUtils.getStringValue(error_code))) {////代表列表和工件的error_code都为空
            logMsg = "从视觉子系统接收【异常信息】异常代码（error_code）不能为空";
            //logMsg = "从视觉子系统接收【异常信息】工件异常代码（error_code）不能为空";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            return;
        }
        resultMap.put("error_code", error_code);

        if (StringUtils.isEmpty(error_message)) {
            logMsg = "从视觉子系统接收【异常信息】异常信息（error_message）不能为空";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            return;
        }
        resultMap.put("error_message", error_message);

        //（2）验证生产任务编号task_no是否为空。
//        if (StringUtils.isEmpty(task_no)) {
//            logMsg = "从视觉子系统接收【异常信息】生产任务编号（task_no）不能为空";
//            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//            return;
//        }
        //（3）验证三级工位编号station_no3是否为空。
        if (StringUtils.isEmpty(station_no3)) {
            logMsg = "从视觉子系统接收【异常信息】三级工位编号（station_no3）不能为空";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
            return;
        }
        //（4）验证托盘位置编号pallet_position_no是否为空。
        if (StringUtils.isEmpty(pallet_position_no)) {
            logMsg = "从视觉子系统接收【异常信息】托盘位置编号（pallet_position_no）不能为空";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
            return;
        }
        //（5）验证托盘编号pallet_no是否为空。
        if (StringUtils.isEmpty(pallet_no)) {
            logMsg = "从视觉子系统接收【异常信息】托盘编号（pallet_no）不能为空";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
            return;
        }
        resultMap.put("pallet_no",pallet_no);
        //（6）验证生产任务。
//        Tasks tasks = receiveTaskDao.findByField("task_no", task_no);
//        if (tasks == null) {
//            logMsg = "从视觉子系统接收【异常信息】生产任务编号（task_no）不存在";
//            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
//            return;
//        } else {
//            if (tasks.getTask_status() != 1) {
//                logMsg = "从视觉子系统接收【异常信息】生产任务编号（task_no）不在执行中";
//                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
//                return;
//            }
//        }
        //（7）验证三级工位。
        if (station3 == null) {
            logMsg = "从视觉子系统接收【异常信息】三级工位编号（station_no3）不存在";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
            return;
        } else {
            if (station3.getStatus() != 1) {
                logMsg = "从视觉子系统接收【异常信息】三级工位编号（station_no3）未启用";
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
                return;
            }
            resultMap.put("station_no2", station3.getParentId());
        }
        //（8）验证托盘位置编号pallet_position_no是否存在。
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
        if (palletPosition == null) {
            logMsg = "从视觉子系统接收【异常信息】托盘位置编号（pallet_position_no）不存在";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
            return;
        } else {
            //（9）验证托盘是否禁用。
            if (palletPosition.getPallet_state() == 0) {
                logMsg = "从视觉子系统接收【抓取行程受限信息】托盘位置编号（pallet_position_no）已禁用";
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
                return;
            }
        }
        //（10）验证托盘位置编号pallet_position_no是否就绪。
        PalletBasic palletBasic = palletBasicDao.findByField("pallet_position_id", pallet_position_no);
        if (palletBasic == null) {
            logMsg = "从视觉子系统接收【异常信息】托盘位置编号（pallet_position_no）未就绪";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
            return;
        } else {
            if (palletBasic.getStatus() != 1) {
                logMsg = "从视觉子系统接收【异常信息】托盘位置编号（pallet_position_no）未就绪";
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
                return;
            }
            resultMap.put("ccs_pallet_no", palletBasic.getCcs_pallet_no());
        }
        //（11）验证托盘编号。
        if ( !(pallet_no.equals(palletBasic.getPallet_no()))) {
            logMsg = "从视觉子系统接收【异常信息】托盘编号（pallet_no）与托盘位置不匹配";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
            return;
        }

        //（12）验证托盘位置编号pallet_position_no是否与工位匹配。
        JSONArray palletPositionNos = stationService.getPalletPositionNos(station_no3, 1, 1, false, false,null,false);
        List<String> palletPositionNoList = new ArrayList<>();
        for (Object obj : palletPositionNos) {
            JSONObject jsonObject = JSONObject.parseObject(JSON.toJSONString(obj));
            palletPositionNoList.add(jsonObject.getString("palletPositionNo"));
        }
        if (!palletPositionNoList.contains(pallet_position_no)) {
            logMsg = "从视觉子系统接收【异常信息】托盘位置编号（pallet_position_no）与工位号不匹配";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
            return;
        }
        //（13）通过三级工位编号从生产任务表获取状态为0已分配和1执行中的生产任务，如果获取的生产任务为空记录日志“从视觉子系统接收【异常信息】三级工位没有执行中的任务”，结束处理。
        /*Tasks tasks = receiveTaskService.findByStationNo3AndStatus(station_no3,1);
        if(tasks == null){
            tasks = receiveTaskService.findByStationNo3AndStatus(station_no3,0);
        }*/
    //----------------------新增start--------------------------------------------------------------------------------------------------
        //(13)步骤：测试步骤 修改 为取-1，即0，1，2，3，98，99的数据，按照时间倒序排序取第一条
        //Map<String,Object> tasks= receiveTaskService.findByStationNo3AndNoStatus(station_no3, -1);
        Integer pallet_usage = palletBasic.getPallet_usage();
        Tasks tasks = null;
        boolean flag = false;
        String task_no = "";
        if (pallet_usage == 1) {
            TaskSourcePallets sourcePallets = taskSourcePalletsService.findByField("source_pallet_no", palletBasic.getPallet_no());
            if (null==sourcePallets){
                flag = true;
            }else {
                task_no = sourcePallets.getTask_no();
            }
        }else if(pallet_usage==2){
            TaskTargetPallets targetPallets = taskTargetPalletsService.findByField("target_pallet_no",palletBasic.getPallet_no());
            if (null==targetPallets){
                flag = true;
            }else {
                task_no = targetPallets.getTask_no();
            }
        }
        if(flag){
            logMsg = "从视觉子系统接收【异常信息】三级工位没有执行中的任务";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
            return;
        }else {
            if (StringUtils.isNotEmpty(task_no)){
                tasks = receiveTaskService.findByID(task_no);
                if (null == tasks || -1 == tasks.getTask_status()) {
                    logMsg = "从视觉子系统接收【异常信息】三级工位没有执行中的任务";
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
                    return;
                }
            }else {
                logMsg = "从视觉子系统接收【异常信息】三级工位没有执行中的任务";
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
                return;
            }
        }
             /*   if(tasks == null||tasks.size() == 0){
            logMsg = "从视觉子系统接收【异常信息】三级工位没有执行中的任务";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
            return;
        }*/
    //----------------------新增end--------------------------------------------------------------------------------------------------


        /*//（14）如果前面步骤获取的“异常代码”（error_code）为1料托盘工件清单信息不全。
        if (error_code == 1) {
            logMsg = "从视觉子系统接收【异常信息】异常代码（error_code）为料托盘工件清单信息不全";
            log.error(logService.formatMap(logMsg, station_no3, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) + responseData, keyFieldsMap));
            //①　获取目标托盘编号target_pallet_no。
            String targetPalletNo = taskTargetPalletsService.findTargetPalletNo(task_no, pallet_position_no);
            PalletBasic targetPallet = palletBasicService.findByField("target_pallet_no", targetPalletNo);
            //②　获取目标托盘基础信息。从“托盘基础信息表”（PALLET_BASIC）查询，根据前面步骤获取的“目标托盘编号”（target_pallet_no）查询。
            //③　生产任务实体task为前面步骤获取的生产任务实体task。
            //④　来料托盘基础信息sourecePalletBasic为前面步骤获取的托盘基础信息palletBasic。
            //⑤　三级工位实体station3为前面步骤获取的三级工位实体
            sendSourcePalletPartsService.process(tasks,palletBasic,targetPallet,station3);
        }*/

        // （15）获取“ATS向LES上报异常信息”接口的URL。
        String interfaceUrl = stationService.getInterfaceUrl("6110"); //id等确认后填写
        // （16）获取“建议托盘目标区域”（target_place）。
        PalletAbnormal palletAbnormal = null;
        if (error_code!=null){
            palletAbnormal = palletAbnormalService.findByField("code", error_code);
        }
        if (palletAbnormal != null){
            Integer target_place = palletAbnormal.getTarget_place();
            resultMap.put("target_place", target_place);
        }else {
            resultMap.put("target_place", 0);
        }

        //（18）获取异常工件型号part_model。
        if (parts != null && parts.size() != 0) {
            JSONObject part = JSONObject.parseObject(JSON.toJSONString(parts.get(0)));
            String part_model = part.getString("part_model");
            if (StringUtils.isEmpty(part_model)) {
                logMsg = "从视觉子系统接收【异常信息】工件型号（part_model）不能为空";
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return;
            }
            resultMap.put("part_model", part_model);
        } else {
            /*resultMap.put("part_model", "");*/
        }
        //（13）打印日志“从视觉子系统接收【异常信息】成功”。
        logMsg = "从视觉子系统接收【异常信息】成功";
        keyFieldsMap.put("MODULE", new String[]{"分拣码盘记录","托盘记录"});
        log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
        //（19）为“ATS向LES上报异常信息”接口组织JSONObject结构报文。
        resultMap.put("task_no", StringUtils.getStringValue(tasks.getTask_no()));
        resultMap.put("station_no2",station3.getParentId());
        resultMap.put("station_no3",station_no3);
        resultMap.put("pallet_position_no",pallet_position_no);
        resultMap.put("ccs_pallet_no",palletBasic.getCcs_pallet_no());
        JSONArray part_models = new JSONArray();

        if(1 == palletBasic.getPallet_usage() ){
            Map<String, Integer[]> sourcePalletRemainingPartQty = sourcePalletPartModelDetailService.getSourcePalletRemainingPartQty(pallet_no);
            List<SourcePalletPartModelDetail> sourcePalletPartModelDetailList = sourcePalletPartModelDetailService.findListByField("pallet_no",pallet_no);
            Map<String,String> partModelCodeContentMap = new HashMap<>();
            for(SourcePalletPartModelDetail sppmd : sourcePalletPartModelDetailList){
                partModelCodeContentMap.put(sppmd.getPart_model(),sppmd.getGraph_code_content());
            }
            for (Map.Entry<String, Integer[]> stringEntry : sourcePalletRemainingPartQty.entrySet()) {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("part_model", stringEntry.getKey());
                jsonObject.put("part_model_qty", stringEntry.getValue()[3]);
                jsonObject.put("code_content", partModelCodeContentMap.get(stringEntry.getKey()));
                if (stringEntry.getValue()[3] != 0) {
                    part_models.add(jsonObject);
                }
            }
        }else{
            List<Map<String, Object>> targetPalletRemainingPartQty = matchingPartRealtimesService.getTargetPalletRemainPartQty(pallet_no, 5);
            for(Map<String, Object> map :targetPalletRemainingPartQty ){
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("part_model", StringUtils.getStringValue(map.get("part_model")));
                jsonObject.put("part_model_qty", StringUtils.getIntegerValue(map.get("part_model_qty")));
                jsonObject.put("code_content", StringUtils.getStringValue(map.get("graph_code_content")));
                if (StringUtils.getIntegerValue(map.get("part_model_qty")) != 0) {
                    part_models.add(jsonObject);
                }
            }
        }

        resultMap.put("part_models",part_models);
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(UUID.randomUUID().toString());
        sanyRequestBody.setRequest_name("接收异常信息");
        sanyRequestBody.setRequest_time(String.valueOf(System.currentTimeMillis()));
        sanyRequestBody.setFactoryId(matchingPartRealtimesService.getParam("sys_code"));
        sanyRequestBody.setRequest_data(resultMap);
        //（20）调用“ATS向LES上报异常信息”接口。
        JSONObject jsonObject = JSONObject.parseObject(JSON.toJSONString(sanyRequestBody,SerializerFeature.WriteMapNullValue));
        reportAbnormalService.reportAbnormal(jsonObject);
        //IicpResponseBody responseBody = stationService.sendMESReportPost(interfaceUrl, sanyRequestBody, "调取缓存数据通用方法");

    }
}
