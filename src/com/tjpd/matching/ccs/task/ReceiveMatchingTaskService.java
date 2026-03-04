package com.tjpd.matching.ccs.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.schedue.ReceiveNewTaskService;
import com.tjpd.matching.errorcode.CcsErrorCode;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.structureparts.domain.StructureParts;
import com.tjpd.matching.structureparts.service.StructurePartsService;
import com.tjpd.matching.taskLayers.domain.TaskLayers;
import com.tjpd.matching.taskLayers.service.TaskLayersService;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

/**
 * @author maohaiyang
 * @date 2023/10/23
 */
@Service
public class ReceiveMatchingTaskService {
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private StructurePartsService structurePartsService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private TaskLayersService taskLayersService;
    @Autowired
    private ReceiveNewTaskService receiveNewTaskService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;

    protected final static org.slf4j.Logger log=LoggerFactory.getLogger(ReceiveMatchingTaskService.class);
    private final LogService logService = new LogService();

    //数据验证
    public IicpResponseBody process(JSONObject requestJson) {
        //---------------------------------------响应报文基础数据装填----开始
        IicpResponseBody responseBody = new IicpResponseBody();
        String request_code = requestJson.getString("request_code");
        //long timeStamp = System.currentTimeMillis();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_time(DateUtils.getDate2());
//---------------------------------------响应报文基础数据装填----结束
        try {
            //返回代码
            int responseResult = 0;
            //返回消息或异常描述
            String responseData = "【LES向ATS发送配盘或合盘任务】接收成功";
            //任务类型(配盘；1，合盘：2)
            int taskType = 2;

            JSONObject jsonObject = requestJson.getJSONObject("request_data");
            //用于打印日志jsonString
            String jsonString = JSON.toJSONString(requestJson, SerializerFeature.WriteMapNullValue);
            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
            String logStationNo = "XTJK";
            String station_no3 = jsonObject.getString("station_no3");
            String station_no2 = jsonObject.getString("station_no2");
            String ccs_pallet_no = jsonObject.getString("ccs_pallet_no");
            keyFieldsMap.put("STATION_NO3", station_no3);
            keyFieldsMap.put("STATION_NO2", station_no2);
            keyFieldsMap.put("CCS_PALLET_NO", ccs_pallet_no);
            Station station2 = null;
            Station station3 = null;
      /*  if (StringUtils.isNotEmpty(station_no2) ) {
            station2 = commonMethod.getStationByNo(station_no2);
        }*/
            if (StringUtils.isNotEmpty(station_no3)) {
                station3 = receiveTaskService.getStationByNo(station_no3);
            }
            if (StringUtils.isNotEmpty(station_no3)) {
                //station_no2 = station3.getParentId();
                if (StringUtils.isNotEmpty(station3.getStationNoL1())) {
                    logStationNo = station3.getStationNoL1();
                }
            } else {
                //三级工位为空，拿二级工位的
                if (StringUtils.isNotEmpty(station_no2)) {
                    station2 = receiveTaskService.getStationByNo(station_no2);
                    if (null != station2) {
                        if (StringUtils.isNotEmpty(station2.getStationNoL1())) {
                            logStationNo = station2.getStationNoL1();
                        }
                    }
                }
            }
            //验证是否为2级工位。
            if ((null != station2 && station2.getStationLevel() != 2)||(null != station2 && station2.getStatus() != 1)) {
                responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_STA2_NOEXEIST_OR_DISABLED;
                responseData = "【LES向ATS发送配盘或合盘任务】二级工位编号（station_no2）不存在或未启用。";
                // 跳转到最后一步记录日志。keyFieldsMap
                responseBody.setResponse_data(responseData);
                responseBody.setResponse_result(responseResult);
                String jsonString1 = JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                return responseBody;
            } else if (null == station2) {
                responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_STA2_NOEXEIST_OR_DISABLED;
                responseData = "【LES向ATS发送配盘或合盘任务】二级工位编号（station_no2）不存在或未启用。";
                // 跳转到最后一步记录日志。keyFieldsMap
                responseBody.setResponse_data(responseData);
                responseBody.setResponse_result(responseResult);
                String jsonString1 = JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                return responseBody;
            }
            String structure_model = jsonObject.getString("structure_model");
            keyFieldsMap.put("structure_model", structure_model);
            if (StringUtils.isEmpty(structure_model)) {
                taskType = 1;
            }
            keyFieldsMap.put("TASK_TYPE", taskType==1?"配盘":"合盘");
            //任务编号验证
            //任务编号
            String task_no = jsonObject.getString("task_no");
            keyFieldsMap.put("REQUEST_ID", request_code);
            keyFieldsMap.put("TASK_NO", task_no);
            if (StringUtils.isEmpty(task_no)) {
                responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_TASKNONULL;
                responseData = "【LES向ATS发送配盘或合盘任务】任务编号（task_no）不能为空";
                // 跳转到最后一步记录日志。keyFieldsMap
                responseBody.setResponse_data(responseData);
                responseBody.setResponse_result(responseResult);
                String jsonString1 = JSON.toJSONString(responseBody);
                log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));

                return responseBody;
            }
            //用于接受任务实体
            //根据“任务编号”从“生产任务表”中查询“生产任务实体”
            Tasks task = receiveTaskService.findByField("task_no", task_no);
            if (task != null && task.getTask_status() != -1) {
                //已下发（未开始）
                responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_TASKNOEXIST_TASK_NOTDOWN;
                responseData = "【LES向ATS发送配盘或合盘任务】任务编号（task_no）已存在，但任务状态不“-1“：已下发（未开始）";
                //跳转到最后一步记录日志。
                responseBody.setResponse_data(responseData);
                responseBody.setResponse_result(responseResult);
                String jsonString1 = JSON.toJSONString(responseBody);
                log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));

                return responseBody;

            }
            //验证结构件型号。如果变量“任务类型”为“2合盘任务”
            //合盘任务
            //String structure_model = jsonObject.getString("structure_model");
            //定义结构件的变量--------结构件记录
            StructureParts structureModel = null;
            Map<String,Integer> casingPartModelQtyMap = new HashMap<>();
            //F.从“套料图表”一次性查询出该结构件所有层的“套料图记录列表”
            List<Map<String, Object>> casingsList = new ArrayList<>();
            if (taskType == 2) {
                //结构件型号
                //String structure_model = task.getStructure_model();
                //根据“结构件型号”从“结构件表”查询数据--------结构件记录
                structureModel = structurePartsService.findByField("structure_model", structure_model);
                if (structureModel == null) {
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_NOTFOUND_STRUMODEL;
                    responseData = "【LES向ATS发送配盘或合盘任务】没找到结构件型号（structure_model）";
                    // 跳转到最后一步记录日志
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));

                    return responseBody;
                }
                //获取结构件所有层的“套料图记录列表”
                //总层数
                int total_layers = structureModel.getTotal_layers();
                //图纸样式
                int casing_form = structureModel.getCasing_form();
                //结构件套料图型号集合
                String casingModels = "";
                if (casing_form == 1) {
                    casingModels = "'" + structure_model + "$$00" + "'";
                }
                if (casing_form == 2) {
                    for (int i = 1; i <= total_layers; i++) {
                        String layers = String.format("%02d", i);
                        casingModels += "'" + structure_model + "$$" + layers + "'";
                        if (i < total_layers) {
                            casingModels += ",";
                        }
                    }
                }
                casingsList = casingService.findListByCasingModels(casingModels);
                //G.如果“套料图记录列表”为空或size为0
                if (casingsList == null || casingsList.size() == 0) {
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_STRUMODEL_NOTDOWN;
                    responseData = "【LES向ATS发送配盘或合盘任务】结构件型号（structure_model）所有层的套料图都未下发";
                    // 跳转到最后一步记录日志
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));

                    return responseBody;
                }
                //获取套料图型号（已下发）的字符串  逗号拼接
                StringBuffer buffer = new StringBuffer();
                for (int i1 = 0; i1 < casingsList.size(); i1++) {
                    String casing_model = casingsList.get(i1).toString();
                    buffer.append(casing_model);
                    if (casingsList.size() - 1 != i1) {
                        buffer.append(",");
                    }
                }
                //H.如果“图纸形式”为“2每层排版图不同”并且“套料图记录列表”的长度与“总层数”不一致
                if (casing_form == 2 && casingsList.size() != total_layers) {
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_STRUMODEL_CASING_INCOMPLETE;
                    responseData = "【LES向ATS发送配盘或合盘任务】结构件型号（structure_model）的套料图下发不完整";
                    // 在日志详情中记录“总层数为<总层数>
                    // 已下发套料图型号为<列出所有套料图型号，中间逗号分隔>”。
                    // 跳转到最后一步记录日志。
                    String details = "总层数为[" + total_layers + "],已下发套料图型号为[" + buffer + "]";
                    keyFieldsMap.put("DETAIL", details);
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                    return responseBody;
                }

                //I.遍历“套料图记录列表” casingsList
                for (Map<String, Object> map : casingsList) {
                    int status = StringUtils.getIntegerValue(map.get("status"));
                    if (2 != status) {
                        responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_STRUMODEL_CASING_UNSOLVED;
                        responseData = "【LES向ATS发送配盘或合盘任务】结构件型号（structure_model）的套料图未解析成功";
                        // 在日志详情中记录“层号为<层号>
                        // 套料图状态为<套料图状态>”。
                        // 跳转到最后一步记录日志。
                        //套料图型号是由结构件型号拼接而成（把层号拆出来）
                        String casing_model = map.get("casing_model").toString();
                        //定义层号
                        int layer = 1;
                        String target = "$$";
                        int index = casing_model.indexOf(target);
                        String end = casing_model.substring(index + target.length());
                        if (!end.equals("00")) {
                            if (end.startsWith("0")) {
                                layer = Integer.parseInt(end.substring(1));
                            } else {
                                layer = Integer.parseInt(end);
                            }
                        }
                        String casingStatus = dictionaryService.replace("casing_status", StringUtils.getStringValue(status));
                        String details = "层号为[" + layer + "],套料图状态为[" + casingStatus + "]";
                        keyFieldsMap.put("DETAIL", details);
                        responseBody.setResponse_data(responseData);
                        responseBody.setResponse_result(responseResult);
                        String jsonString1 = JSON.toJSONString(responseBody);
                        log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                        return responseBody;
                    }else {
                        String casingId = StringUtils.getStringValue(map.get("id"));
                        List<CasingPart> casingPartList = casingPartService.findListByField("casing_id",casingId);
                        for(CasingPart cp : casingPartList){
                            String partModel = cp.getExternal_part_model();
                            int partModelQty = 1;
                            if(casingPartModelQtyMap.containsKey(partModel)){
                                partModelQty = casingPartModelQtyMap.get(partModel) + 1;
                            }
                            casingPartModelQtyMap.put(partModel,partModelQty);
                        }
                    }
                }
            }
            //(4)、验证目标托盘尺寸类型。从入参jsonObject中获取“目标托盘尺寸类型
            String pallet_size_type = jsonObject.getString("pallet_size_type");

            if (StringUtils.isEmpty(pallet_size_type)) {
                responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_TARGETPALLET_EMPTY;
                responseData = "【LES向ATS发送配盘或合盘任务】目标托盘尺寸类型（pallet_size_type）不能为空";
                // 跳转到最后一步记录日志。
                responseBody.setResponse_data(responseData);
                responseBody.setResponse_result(responseResult);
                String jsonString1 = JSON.toJSONString(responseBody);
                log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                return responseBody;
            }
            //从托盘类型配置表--查--托盘类型编号---的范围
            List<PalletType> palletTypeList = palletTypeService.getSizeTypeNoList();
            List<String> sizeTypenoList = new ArrayList<>();
            if (palletTypeList != null) {
                for (PalletType palletType : palletTypeList) {
                    sizeTypenoList.add(palletType.getSize_type_no());
                }
            }
            if (!sizeTypenoList.contains(pallet_size_type)) {
                //目标托盘尺寸类型”不在“托盘类型配置表”的“托盘类型编号”范围内
                responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_TARGETPALLET_SIZETYPE_INVALID;
                responseData = "【LES向ATS发送配盘或合盘任务】目标托盘尺寸类型（pallet_size_type）无效";
                // 跳转到最后一步记录日志。
                responseBody.setResponse_data(responseData);
                responseBody.setResponse_result(responseResult);
                String jsonString1 = JSON.toJSONString(responseBody);
                log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));

                return responseBody;
            }
            //(5)验证初始“二级工位编号”和“机器人或桁架工位编号”------------------
            //String station_no2 = "";
            //String station_no3 = "";
            //station_no2 = jsonObject.getString("station_no2");
            //station_no3 = jsonObject.getString("station_no3");

            if (StringUtils.isEmpty(station_no2) && StringUtils.isEmpty(station_no3)) {
                responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_STA2ORSTA3_EMPTY;
                responseData = "【LES向ATS发送配盘或合盘任务】二级工位编号（station_no2）和机器人或桁架工位编号（station_no3）不能都为空";
                // 跳转到最后一步记录日志
                responseBody.setResponse_data(responseData);
                responseBody.setResponse_result(responseResult);
                String jsonString1 = JSON.toJSONString(responseBody);
                log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                return responseBody;
            }

            //用于接收二级工位实体
            //Station station2 = new Station();
            //用于接收三级工位实体
            //Station station3 = new Station();
            //根据“机器人或桁架工位编号”调用云缓存数据接口“返回一个工位配置参数”获取“初始三级工位实体”
            //CommonMethod commonMethod = new CommonMethod();
            if (!StringUtils.isEmpty(station_no3)) {
                //station3 = commonMethod.getStationByNo(station_no3);
                if (station3 == null || station3.getStatus() != 1) {
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_STA3_NOEXEIST_OR_DISABLED;
                    responseData = "【LES向ATS发送配盘或合盘任务】机器人或桁架工位编号（station_no3）不存在或未启用";
                    // 跳转到最后一步记录日志。
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                    return responseBody;
                }
                if (StringUtils.isNotEmpty(station_no2) && !station3.getParentId().equals(station_no2)) {
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_STA2_NOMATCH_STA3;
                    responseData = "【LES向ATS发送配盘或合盘任务】机器人或桁架工位编号（station_no3）与二级工位编号（station_no2）不匹配";
                    // 跳转到最后一步记录日志。
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                    return responseBody;
                }
                if (station3 != null) {
                    station_no2 = station3.getParentId();
                }
                station2 = receiveTaskService.getStationByNo(station_no2);

                //如果没取到“初始二级工位实体”或该实体的“状态”不为“1：已启用”
                if (station2 == null || 1 != station2.getStatus()) {
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_STA2_NOEXEIST_OR_DISABLED;
                    responseData = "【LES向ATS发送配盘或合盘任务】二级工位编号（station_no2）不存在或未启用";
                    // 跳转到最后一步记录日志。
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));

                    return responseBody;
                }
                if ((taskType == 1 && station2.getIsMatchingType() == false)
                        || (taskType == 2 && station2.getIsMatchingCombiningType() == false)) {
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_STATIONTYPE_NOMATCH_TASKTYPE;
                    responseData = "【LES向ATS发送配盘或合盘任务】工位类型与任务类型不匹配";
                    // B.在日志详情中显示“工位类型为<工位类型>
                    // 任务类型为<任务类型>”
                    // 跳转到最后一步记录日志.
                    String stationType = "";
                    String details = "工位类型为[" + station2.getStationType() + "],任务类型为[" + taskType + "]";
                    keyFieldsMap.put("DETAIL", details);
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));

                    return responseBody;
                }

            }
            //(6)验证中控托盘编号（即目标托盘编号）------------------------
            if (!StringUtils.isEmpty(ccs_pallet_no)) {
                //从“生产任务表”中查询生产任务数据
                String[] taskTypeAll = {"'1'", "'2'"};
                String[] taskStatusAll = {"'-1'", "'3'"};
                List<Map<String, Object>> tasks = receiveTaskService.getTasksByCondition(ccs_pallet_no, taskTypeAll, taskStatusAll);
                if (tasks != null && tasks.size() > 0) {
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_CCSPALLETNO_TASK_IN_USE;
                    responseData = "【LES向ATS发送配盘或合盘任务】中控托盘编号（ccs_pallet_no）正在被任务使用";
                    // 跳转到最后一步记录日志
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));

                    return responseBody;
                }
                //验证生产任务目标托盘
                boolean targetPalletNo = taskTargetPalletsService.findTargetPalletNo(ccs_pallet_no);
                boolean sourceCcsPallet = taskSourcePalletsService.findSourceCcsPallet(ccs_pallet_no);
                if (!targetPalletNo||!sourceCcsPallet){
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_CCSPALLETNO_TASK_IN_USE;
                    responseData = "【LES向ATS发送配盘或合盘任务】中控托盘编号（ccs_pallet_no）正在使用";
                    // 跳转到最后一步记录日志
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));

                    return responseBody;
                }
            }
            //(7)验证任务的工件型号列表（暂不验证工件型号跨区域的正确性）
            //获取“任务的工件型号列表”
            JSONObject request_data = requestJson.getJSONObject("request_data");
            JSONArray part_models = request_data.getJSONArray("part_models");
            if (null == part_models || 0 == part_models.size()) {
                responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_TASK_PARTMODEL_NULL;
                responseData = "【LES向ATS发送配盘或合盘任务】任务的工件型号列表（part_models）不能为空";
                // 跳转到最后一步记录日志
                responseBody.setResponse_data(responseData);
                responseBody.setResponse_result(responseResult);
                String jsonString1 = JSON.toJSONString(responseBody);
                log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));

                return responseBody;
            }

            //②　任务的工件型号数量集合”：Map<String //工件型号, Integer //工件型号数量> partModelQtysOfTask。
            Map<String, Integer> partModelQtysOfTask = new HashMap<>();
            //③　定义变量“结构件的工件型号数量集合”：Map<String //工件型号, Integer //工件型号数量> partModelQtysOfStructure。
            Map<String, Integer> partModelQtysOfStructure = new HashMap<>();
            //根据圈4d 标准工件数据列表，新建一个集合：
            Map<String, Map<String, Object>> standardPartList = new HashMap<>();
            //圈4遍历“任务的工件型号列表”，对于每一种“工件型号信息”，取得当前“工件型号”和“工件型号数量”
            for (int i = 0; i < part_models.size(); i++) {  //填充“任务的工件型号数量集合”（partModelQtysOfTask）
                //工件型号
                String part_model = part_models.getJSONObject(i).getString("part_model");
                //工件型号数量(需求调整  getIntValue会把小数变成整数，校验小数)
                //int part_model_qty = part_models.getJSONObject(i).getIntValue("part_model_qty");
                Object qty = part_models.getJSONObject(i).getString("part_model_qty");

                if (StringUtils.isEmpty(part_model)) {
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_PARTMODEL_NULL;
                    responseData = "【LES向ATS发送配盘或合盘任务】工件型号（part_model）不能为空";
                    // 在日志详情中显示“工件型号索引为<i>”，
                    // 跳转到最后一步记录日志。
                    String details = "工件型号索引为[" + i + "]";
                    keyFieldsMap.put("DETAIL", details);
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                    return responseBody;
                }
                //--------------------------------------------------------------------------------------------------------------------------------
                //如果“工件型号列表”中任意一条数据的“工件型号数量”不为正整数，记录日志
                boolean flag = true;//true代表是正整数
                if (qty instanceof Integer) {
                    int number = (Integer) qty;
                    flag = number > 0;
                } else if (qty instanceof String) {
                    String str = (String) qty;
                    Pattern pattern = Pattern.compile("^[1-9]\\d*$");
                    flag = pattern.matcher(str).matches();
                }
                if (!flag) {//不是正整数
                    String msg = "【LES向ATS发送配盘或合盘任务】工件型号数量（part_model_qty）只能是正整数";
                    responseBody.setResponse_data(msg);
                    responseBody.setResponse_result(4519);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(msg, logStationNo, jsonString + jsonString1, keyFieldsMap));
                    return responseBody;
                }
                //通过校验后将qty转化为整数数据
                int part_model_qty = StringUtils.getIntegerValue(qty);
                //--------------------------------------------------------------------------------------------------------------------------------
                if (part_model_qty <= 0) {
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_PARTMODEL_QTY_NULL_LOWERZERO;
                    responseData = "【LES向ATS发送配盘或合盘任务】工件型号数量（part_model_qty）不能小于等于0或空";
                    // 在日志详情中显示“工件型号索引为<i>”，
                    // 跳转到最后一步记录日志。
                    String details = "工件型号索引为[" + i + "]";
                    keyFieldsMap.put("DETAIL", details);
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                    return responseBody;
                }
                //--------------------------------------------------------------------------------------------------------------------
                //C、标准工件表”和“标准工件打码位置配置表”根据当前“工件型号”左关联中查询
                List<Map<String, Object>> maps = standardPartsService.findByPartModel(part_model);
                //a
                if (maps.isEmpty()) {
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_PARTMODEL_STANDARDPART_NOEXIST;
                    responseData = "【LES向ATS发送配盘或合盘任务】工件型号（part_model）的标准工件不存在";
                    // 在日志详情中显示“工件型号索引为<i>”，跳转到最后一步记录日志。
                    String details = "工件型号索引为[" + i + "]";
                    keyFieldsMap.put("DETAIL", details);
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                    return responseBody;
                } else {
                    Map<String, Object> stadardPartsMap = maps.get(0);
                    Object status = stadardPartsMap.get("status");
                    if (status != null) {
                        Integer intStatus = StringUtils.getIntegerValue(status);
                        if (0 == intStatus || -1 == intStatus) {//b
                            responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_PARTMODEL_STANDARDPART_ANALYSING;
                            responseData = "【LES向ATS发送配盘或合盘任务】工件型号（part_model）的标准工件正在解析配置中";
                            // 在日志详情中显示“工件型号索引为<i>，工件型号为<工件型号>”，跳转到最后一步记录日志。
                            String details = "工件型号索引为[" + i + "]工件型号为[" + part_model + "]";
                            keyFieldsMap.put("DETAIL", details);
                            responseBody.setResponse_data(responseData);
                            responseBody.setResponse_result(responseResult);
                            String jsonString1 = JSON.toJSONString(responseBody);
                            log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                            return responseBody;
                        }
                        if (1 == intStatus) {//c
                            responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_PARTMODEL_STANDARDPART_FAILED_ANALYS;
                            responseData = "【LES向ATS发送配盘或合盘任务】工件型号（part_model）的标准工件解析配置失败";
                            // c.在日志详情中显示“工件型号索引为<i>，
                            // 工件型号为<工件型号>”，跳转到最后一步记录日志。
                            String details = "工件型号索引为[" + i + "]工件型号为[" + part_model + "]";
                            keyFieldsMap.put("DETAIL", details);
                            responseBody.setResponse_data(responseData);
                            responseBody.setResponse_result(responseResult);
                            String jsonString1 = JSON.toJSONString(responseBody);
                            log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                            return responseBody;
                        }
                        //d将查询结果中第一条记录添加到“标准工件数据列表”中
                        standardPartList.put(part_model, stadardPartsMap);
                    }
                }

                if(taskType==2&&!casingPartModelQtyMap.containsKey(part_model)){
                    responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_PARTMODEL_CASINGPART_NOEXIST;
                    responseData = "【LES向ATS发送配盘或合盘任务】工件列表（part_models）中的工件在结构件中不存在";
                    String details = "工件型号索引为[" + i + "]工件型号为[" + part_model + "]";
                    keyFieldsMap.put("DETAIL", details);
                    responseBody.setResponse_data(responseData);
                    responseBody.setResponse_result(responseResult);
                    String jsonString1 = JSON.toJSONString(responseBody);
                    log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                    return responseBody;
                }
                //D.将当前“工件型号”和“工件型号数量”添加到变量“任务的工件型号数量集合”中。
                partModelQtysOfTask.put(part_model, part_model_qty);
            }


            //taskType==2的情况下  结构件编号不为空  可以取结构件表
            if (structureModel != null) { //填充"结构件的工件型号数量集合”(partModelQtysOfStructure)
                //@5 取得“结构件的工件型号数量集合”
                //取得套料图工件表 ：工件型号part_no”和“工件型号数量count(工件型号)as partModalCount
                List<Map<String, Object>> struPartCountList = casingPartService.findByStructureModel(structure_model);
                Map<String, Integer> partModelQtysOfStructureTemp = new HashMap<>();
                for(Map<String, Object> map : struPartCountList){
                    String partModel = StringUtils.getStringValue(map.get("part_model"));
                    if (partModel.contains("$$")){
                        partModel = partModel.split("\\$\\$")[0];
                    }
                    int structurePartModelQty = StringUtils.getIntegerValue(map.get("partmodalcount"));
                    if (partModelQtysOfStructureTemp.containsKey(partModel)) {
                        structurePartModelQty += partModelQtysOfStructureTemp.get(partModel);
                    }
                    partModelQtysOfStructureTemp.put(partModel,structurePartModelQty);
                }

                //总层数
                int total_layers = structureModel.getTotal_layers();

                for(Map.Entry<String,Integer> entry : partModelQtysOfStructureTemp.entrySet()){
                    String partModel = entry.getKey();
                    int partModelQty = entry.getValue();
                    int realPartModelQty = partModelQty;
                    if(1 == structureModel.getCasing_form()){
                        realPartModelQty = partModelQty * total_layers;
                    }
                    partModelQtysOfStructure.put(partModel,realPartModelQty);
                }

                //@6遍历变量“任务的工件型号数量集合
                for(Map.Entry<String,Integer> entry : partModelQtysOfTask.entrySet()){
                    String taskPartModel = entry.getKey();
                    int taskPartModelQty = entry.getValue();
                    if(partModelQtysOfStructure.containsKey(taskPartModel) && partModelQtysOfStructure.get(taskPartModel) < taskPartModelQty){
                        responseResult = CcsErrorCode.LES_SEND_TASK_TO_ATS_PARTMODEL_STANDARDPART_HIGHER;
                        responseData = "【LES向ATS发送配盘或合盘任务】任务中工件型号（part_model）数量大于结构件中该工件型号数量";
                        // 在日志详情中显示“工件型号为<工件型号>
                        // 任务中工件型号数量为<任务列表中工件型号数量>
                        // 结构件中工件型号数量为<结构件中工件型号数量>”。跳转到最后一步记录日志。
                        String details = "工件型号为[" + taskPartModel + "]，任务中工件型号数量为[" +taskPartModelQty + "]，结构件中工件型号数量为[" + partModelQtysOfStructure.get(taskPartModel) + "]";
                        keyFieldsMap.put("DETAIL", details);
                        responseBody.setResponse_data(responseData);
                        responseBody.setResponse_result(responseResult);
                        String jsonString1 = JSON.toJSONString(responseBody);
                        log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
                        return responseBody;
                    }
                }
            }

            //(8)、向LES系统返回响应报文
            //组装报文-------------------------------

      /*  responseBody.setRequest_code(requestJson.getString("request_code"));
        responseBody.setResponse_time(format.format(new Date()));*/
            responseBody.setResponse_result(responseResult);
            responseBody.setResponse_data(responseData);
            String jsonString1 = JSON.toJSONString(responseBody);
            if (0 != responseResult) {
                // (9)记录错误日志，否则记录信息日志，日志内容都为变量“返回消息或异常描述responseData”。
                log.error(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
            } else {//否则记录信息日志,日志内容都为变量“返回消息或异常描述responseData”。
                log.info(logService.formatMap(responseData, logStationNo, jsonString + jsonString1, keyFieldsMap));
            }

            if (task != null && -1 == task.getTask_status()) {
                deleteTaskRelatedData(task_no);
            }
            //---(2)该方法返回“生产任务实体”（后面执行“调度生产任务”公共方法会用到）。
            Tasks tasks = addTask(jsonObject, station2);
            //(3)如果入参jsonObject中“结构件型号”不为空,需要新增“生产任务层数”记录
            if (!StringUtils.isEmpty(structure_model)) {
                //合盘任务,需要新增“生产任务层数”记录
                addTaskLayers(task_no, structureModel, casingsList);
            }
            //（4）新增“配盘合盘工件实时记录”--------
            addMatchingPartRealtimes(jsonObject, taskType, standardPartList, structureModel, partModelQtysOfTask);
            String logStationNo1 = logStationNo;
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Thread.sleep(1000);
                        log.debug(logService.formatMap("LES向ATS发送配盘或合盘任务方法中调用收到新任务后处理方法",logStationNo1,null,null));
                        receiveNewTaskService.processAfterReceiveNewTask(tasks);
                    } catch (Exception e) {
                        LinkedHashMap<String, Object> errorMap = new LinkedHashMap<String, Object>();
                        errorMap.put("error", e.getStackTrace());
                        log.error(logService.formatMap("LES向ATS发送配盘或合盘任务方法中调用收到新任务后处理方法异常",logStationNo1,null,errorMap));
                        e.printStackTrace();
                    }
                }
            }).start();
            return responseBody;

        } catch (Exception e) {
            e.printStackTrace();
            String message = e.getMessage();
            HashMap<String, Object> keyFieldsMap = new HashMap<>();
            keyFieldsMap.put("ERRPR",message);
            responseBody.setResponse_data("【LES向ATS发送配盘或合盘任务】出现异常");
            responseBody.setResponse_result(CcsErrorCode.LES_SEND_TASK_TO_ATS_FAILED);
            String jsonString = JSON.toJSONString(responseBody);
            log.error(logService.formatMap("【LES向ATS发送配盘或合盘任务】出现异常", "XTJK", JSON.toJSONString(requestJson) + jsonString, keyFieldsMap));
            return responseBody;
        }
    }

    //---4.3.1.2.1删除生产任务相关数据---方法
    private void deleteTaskRelatedData(String taskNo) {
        //4.3.1.2.1（1）删除“配盘合盘工件实时记录”
        matchingPartRealtimesService.deleteByTaskNo(taskNo);
        //4.3.1.2.1（2）删除“生产任务层数记录”
        taskLayersService.deleteByTaskNo(taskNo);
        //4.3.1.2.1（3）删除“删除任务记录”
        receiveTaskService.deleteByTaskNo(taskNo);
    }

    //---4.3.1.2.2-------新增生产任务记录---方法
    private Tasks addTask(JSONObject jsonObject, Station station2) {
        String task_no = jsonObject.getString("task_no");
        String station_no2 = jsonObject.getString("station_no2");
        String station_no3 = jsonObject.getString("station_no3");
        String structure_model = jsonObject.getString("structure_model");
        String pallet_size_type = jsonObject.getString("pallet_size_type");
        String ccs_pallet_no = jsonObject.getString("ccs_pallet_no");

        //新增一条“生产任务记录”
        Tasks tasks = new Tasks();
        tasks.setId(task_no);
        tasks.setTask_no(task_no);
       // tasks.setSub_task_no(task_no);
        tasks.setForce_finish_status(0);
        tasks.setReport_status(0);
        tasks.setStation_no(station_no2);
        tasks.setStation_no3(station_no3);
        tasks.setTask_status(-1);
        if (StringUtils.isEmpty(structure_model)) {
            tasks.setTask_type(1);
        } else {
            tasks.setTask_type(2);
        }
        tasks.setStructure_model(structure_model);
        tasks.setTarget_pallet_type_id(pallet_size_type);
        tasks.setTarget_ccs_pallet_no(ccs_pallet_no);
        tasks.setAction_after_finished(1);
        receiveTaskService.create(tasks);
        //返回上面新增的“生产任务记录”
        return tasks;
    }

    //-----4.3.1.2.3新增合盘生产任务层数记录---方法
    private void addTaskLayers(String taskNo, StructureParts structureParts, List<Map<String, Object>> casingList) {
        //向“生产任务层数表”中插入“生产任务层数”记录，记录数量等于入参“结构件记录”中“总层数”属性值
        int total_layers = structureParts.getTotal_layers();
        double stake_height = structureParts.getStake_height();
        int casing_form = structureParts.getCasing_form();
        String structure_model = structureParts.getStructure_model();


        for (int i = 1; i <= total_layers; i++) {
            TaskLayers layers = new TaskLayers();
            layers.setTask_no(taskNo + "$$" + i);
            layers.setTask_no(taskNo);
            layers.setLayer_number(i);
            layers.setCurrent_layer_status(-1);
            layers.setTotal_layers(total_layers);
            layers.setStake_height(stake_height);
            String casing1 = structure_model + "$$00";
            String format = String.format("%02d", i);
            String casing2 = structure_model + "$$" + format;
            String casing_model = "";
            if (1 == casing_form) {
                casing_model = casing1;
                layers.setCasing_model(casing_model);
            } else {
                casing_model = casing2;
                layers.setCasing_model(casing_model);
            }
            //根据“套料图型号”从“套料图记录列表”中取得对应的“套料图记录”
            for (Map<String, Object> map : casingList) {
                if (map.get("casing_model").equals(casing_model)) {
                    layers.setStatus((int) map.get("status"));
                }
            }
            // 向“生产任务层数表”中插入“生产任务层数”记录
            taskLayersService.insert(layers);
        }

    }

    //--------4.3.1.2.4新增配盘合盘工件实时记录---方法

    /**
     *
     * @param jsonObject JSON对象
     * @param taskType 任务类型
     * @param standardPartList 标准工件数据列表
     * @param structureParts 结构件记录
     * @param partModelQtysOfTask 任务的工件型号数量集合：Map<String//工件型号,Integer//工件型号数量>
     */
    private void addMatchingPartRealtimes(JSONObject jsonObject,
                                          int taskType,
                                          Map<String, Map<String, Object>> standardPartList,//part_model工件型号，左连接的标准工件对象
                                          StructureParts structureParts,
                                          Map<String, Integer> partModelQtysOfTask) {
        if (1 == taskType) {//配盘任务
            Iterator<Map.Entry<String, Integer>> iterator = partModelQtysOfTask.entrySet().iterator();
            int sort_no = 1;
            while (iterator.hasNext()) {
                Map.Entry<String, Integer> next = iterator.next();
                String key = next.getKey();//入参的工件型号
                Map<String, Object> standardPart = standardPartList.get(key);
                Integer value = next.getValue();//入参的工件数量
                for (Integer i = 0; i < value; i++) {
                    MatchingPartRealtimes results = new MatchingPartRealtimes();
                    results.setTask_no(StringUtils.getStringValue(jsonObject.getString("task_no")));
                    results.setTask_type(taskType);
                    results.setPart_model(key);
                    results.setStation_no2("");
                    results.setStation_no3("");
                    results.setGrab_type(StringUtils.getIntegerValue(standardPart.get("grab_type")));
                    results.setPart_model(key);
                    results.setStructure_model("");
                    results.setLayer_number(0);
                    results.setSort_number(sort_no++);
                    results.setSize_type_no(Integer.parseInt(standardPart.get("size_type_no").toString()));
                    results.setSize_type_id(standardPart.get("size_type_id").toString());
                    results.setSource_pallet_no("");
                    results.setSource_pallet_position_no("");
                    results.setSource_ccs_pallet_no("");
                    results.setMatching_time(null);
                    results.setStatus(-1);
                    results.setPreplan_sortable(0);
                    results.setIs_used("0");
                    matchingPartRealtimesService.create(results);
                }
            }

        }
        if (2 == taskType) {//合盘任务
            String task_no = jsonObject.getString("task_no");
            String part_Status = "2";//工件状态”为“2解析配置成功
            //--取得“结构件所有层工件列表”List<Map<String, Object>>：
            List<Map<String, Object>> allLayersPartsList = taskLayersService.getAllStrPart(task_no, part_Status);

            HashMap<String, Integer> hashMap = new HashMap<>();
            //--遍历“结构件所有层工件列表”
            for (Map<String, Object> map : allLayersPartsList) {
                //如果“当前套料图工件”的“工件型号”在入参“任务的工件型号数量集合”key中，
                // 则向-----“配盘合盘工件实时表”------中插入一条记录
                String modelPartValue = StringUtils.getStringValue(map.get("part_model"));
                if (modelPartValue.contains("$$")){
                    modelPartValue = modelPartValue.split("\\$\\$")[0];
                }
                if (partModelQtysOfTask.containsKey(modelPartValue)) {
                    int partCount = partModelQtysOfTask.get(modelPartValue);

                    if (hashMap.get(modelPartValue)==null){
                        hashMap.put(modelPartValue,1);
                    }else{
                        int count = hashMap.get(modelPartValue);
                        if (partCount==count){
                            continue;
                        }
                        hashMap.put(modelPartValue,count+1);
                    }
                    MatchingPartRealtimes realtimes = new MatchingPartRealtimes();
//                    MatchingPartRealtimes results = new MatchingPartRealtimes();
                    realtimes.setTask_no(StringUtils.getStringValue(jsonObject.getString("task_no")));
                    realtimes.setTask_type(taskType);
                    realtimes.setPart_model(StringUtils.getStringValue(map.get("part_model")));
                    realtimes.setStation_no2("");
                    realtimes.setStation_no3("");
                    realtimes.setStructure_model(structureParts.getStructure_model());
                    realtimes.setLayer_number(Integer.parseInt(map.get("layer_number").toString()));
                    realtimes.setSort_number(Integer.parseInt(map.get("sort_number").toString()));
                    realtimes.setGrab_type(StringUtils.getIntegerValue(map.get("grab_type")));
                    realtimes.setSize_type_no(Integer.parseInt(map.get("size_type_no").toString()));
                    realtimes.setSize_type_id(map.get("size_type_id").toString());
                    realtimes.setSource_pallet_no("");
                    realtimes.setSource_pallet_position_no("");
                    realtimes.setSource_ccs_pallet_no("");
                    realtimes.setMatching_time(null);
                    realtimes.setStatus(-1);
                    realtimes.setIs_used("0");
                    matchingPartRealtimesService.create(realtimes);
                    Integer part_modelCount = partModelQtysOfTask.get(modelPartValue);
                    part_modelCount -= 1;
                    if (0 == part_modelCount) {
                        //如果该工件型号的数量减1后为0，将该工件型号从“任务的工件型号数量集合”中删除
                        partModelQtysOfTask.remove(modelPartValue);
                    }
                }
            }
        }
    }


}

