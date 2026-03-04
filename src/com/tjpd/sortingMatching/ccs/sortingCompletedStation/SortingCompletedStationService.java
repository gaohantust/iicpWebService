package com.tjpd.sortingMatching.ccs.sortingCompletedStation;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.coding.codingResultParts.service.CodingResultPartsService;
import com.tjpd.coding.codingResults.domain.CodingResults;
import com.tjpd.coding.codingResults.service.CodingResultsService;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.*;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.tasks.service.SortingTasksService;
import com.tjpd.sortingMatching.ccs.usedCodingContent.UsedCodingContentService;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultsService;
import com.tjpd.system.GlobalLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class SortingCompletedStationService {
    private final static Logger log = LoggerFactory.getLogger(SortingCompletedStationService.class);
    private LogService logService = new LogService();

    @Autowired
    private SortingResultsService sortingResultsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private UsedCodingContentService usedCodingContentService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private SortingTasksService sortingTasksService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private CodingResultsService codingResultsService;
    @Autowired
    private CodingResultPartsService codingResultPartsService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private StationService stationService;

    public void sortingCompletionReport(String task_no, String sort_station_no) {
        Station secondLayerStation = sortingResultsService.getStationByNo(sort_station_no);
        //查询实时表中有没有要分拣的工件
        String sql = "select 1 from pallet_pre_allocate_part_realtimes where task_no =:task_no and station_no =:station_no and status = 0";
        Map<String, Object> queryMap = new HashMap<String, Object>();
        queryMap.put("task_no", task_no);
        queryMap.put("station_no", sort_station_no);
        log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】开始判断是否反馈", secondLayerStation.getStationNoL1(), "", queryMap));
        List<Map<String, Object>> mapList = sortingTasksService.findListBySql(sql, queryMap);
        if (mapList.isEmpty()) {
            int end_type = 1;
            List<Map<String, Object>> sortResultPartList = sortingResultPartsService.findByTaskAndStation(task_no, sort_station_no);
            if (!sortResultPartList.isEmpty()) {
                end_type = 2;
            }
            Tasks task = sortingTasksService.findByField("task_no", task_no);
            //调用【反馈工位分拣完成】接口。
            stationCompletionReport(task.getTask_group_no(), sort_station_no, task.getCasing_model(), end_type);
        } else {
            log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】当前任务有要分拣的工件，暂不反馈工位分拣完成信号", secondLayerStation.getStationNoL1(), "", queryMap));
        }
    }


    /**
     * 反馈工位分拣/打码完成(第二批)
     * 反馈工位分拣完成
     *
     * @param task_group_no 任务组编号
     * @param station_no    停靠工位编号
     * @param casingModel   套料图型号
     * @param end_type      结束方式（1：正常结束，2：强制结束）
     */
    public void stationCompletionReport(String task_group_no, String station_no, String casingModel, int end_type) {
        Station station = sortingResultsService.getStationByNo(station_no);

        //(1)获取“任务组内任务列表”。从“生产任务表”查询。查询条件：“任务组编号”为入参的“任务组编号”。排序条件：按“任务顺序号”正序排序。
        List<Tasks> tasksList = receiveTaskService.findListByField("task_group_no", task_group_no);
        tasksList.sort((t1, t2) -> t1.getTask_group_no().compareTo(t2.getTask_group_no()));

        //(2)声明“是否需要发送报文”变量。默认为true。
        boolean isNeedSendMessage = true;

        //(3)创建“请求报文对象列表”。
        List<JSONObject> jsonObjects = new ArrayList<>();

        //(4)遍历“任务组内任务列表”，执行以下逻辑：
        //调用“单个任务工位完成处理”。入参为：当前“任务编号”，入参“停靠工位编号”，入参“结束方式”。如果方法返回值不为空，则将方法返回值添加到“请求报文对象列表”中。
        for (Tasks tasks : tasksList) {
            String taskNo = tasks.getTask_no();
            String casingModel1 = tasks.getCasing_model();
            JSONObject jsonObject = singleTaskStationCompletion(taskNo, station_no, casingModel1, end_type);
            if (null != jsonObject) {
                jsonObjects.add(jsonObject);
            }
        }

        //(5)如果“请求报文对象列表”长度不为“任务组内任务列表”的长度，则结束处理。
        if (null != jsonObjects && jsonObjects.size() != tasksList.size()) return;

        //(6)发送报文给中控。
        //1)获取“是否多钢板分拣”。从系统参数中获取“是否多钢板分拣”。
        String multiSteelSort = sortingResultsService.getParam("multi_steel_sort");//0否（默认值），1是

        IicpRequestBody sanyRequestBody = new IicpRequestBody();

        //2)如果“是否多钢板分拣”为“false”，从“发送报文数据列表”中获取第一条数据对象添加到key“request_data”的值，按对象发送报文，否则将“发送报文数据列表”添加到key为“request_data”的值，按数组发送报文。
        if (multiSteelSort.equals("0")) {
            JSONObject jsonObject = jsonObjects.get(0);
            sanyRequestBody.setRequest_data(jsonObject);
        } else {
            sanyRequestBody.setRequest_data(jsonObjects);
        }

        String interfaceUrl = "";
        //获取发送URL。如果“工位实体”的“是否打码工位”为“true”,传入“1123”。如果“工位实体”的“是否（自动）分拣工位”为“true”或“是否人工分拣工位”为“true”，
        // 传入“1105”。调用“调取缓存数据通用方法”获取URL,没有接口URL地址无需发送，结束处理
        if (station.getIsCodingType()) {
            interfaceUrl = receiveTaskService.getInterfaceUrl("1123");
            sanyRequestBody.setRequest_name("反馈工位打码完成");
        }

        if (station.getIsSortingType() || station.getIsManualSortingType()) {
            interfaceUrl = receiveTaskService.getInterfaceUrl("1105");
            sanyRequestBody.setRequest_name("反馈工位分拣完成");
        }
        if (StringUtils.isEmpty(interfaceUrl)) return;


        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        Date requestTime = new Date();
        String requestTimeStr = sdf.format(requestTime);
        String requestId = UUIDGenerator.getUUID();
        sanyRequestBody.setRESEND_URL(interfaceUrl);
        sanyRequestBody.setRequest_code(requestId);
        sanyRequestBody.setRequest_time(requestTimeStr);
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://" + localIPAndPort + "/clearResendRecord.do?id=" + ID;
        sanyRequestBody.setCLEAR_URL(sendURL);

        String logStationNo = station.getStationNoL1();
        sanyRequestBody.setStationNo1(logStationNo);

        String stationNo2ForKeyMap = station.getStationNo() + ", " + station.getStationShortName();
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        keyFieldsMap.put("REQUEST_ID", requestId);
        keyFieldsMap.put("STATION_NO2", stationNo2ForKeyMap);
        keyFieldsMap.put("TASK_NO", task_group_no);
        keyFieldsMap.put("CASING_MODEL", casingModel);
        keyFieldsMap.put("END_FORM", end_type == 1 ? "正常结束" :end_type == 2? "强制结束":"处理失败");
        keyFieldsMap.put("ERROR", "");
        Station stationByNo = stationService.getStationByNo(station_no);
        int stationType = 0;
        if (stationByNo.getStationType()==Global.stationType_2301){
            stationType = 2301;

        }
        List<Station> stations = sortingResultsService.cloudStations(null, station_no, null, null, stationType);
        if (stations.isEmpty()) { //修改BUG:6613
            keyFieldsMap.put("DETAIL", "当前钢板工位下的所有机器人/桁架工位全部禁用");
        }

        String requestData = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue);

        //4)上报中控。
        if (station.getIsCodingType()) {
            try {
                IicpResponseBody returnMap = receiveTaskService.sendMESReportPost(interfaceUrl, sanyRequestBody, "1123");
                String response_result = returnMap.getResponse_result();
                String responseData = ("404".equals(returnMap.getResponse_result()) ? (String) returnMap.getResponse_data() : JSON.toJSONString(returnMap, SerializerFeature.WriteMapNullValue));

                if ("0".equals(response_result)) {
                    //发送成功
                    receiveTaskService.writeLogInfo("向中控子系统发送【反馈打码工位打码完成】发送成功", logStationNo, requestData, responseData, keyFieldsMap, 0, 100L);

                } else {
                    keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(returnMap, interfaceUrl));
                    receiveTaskService.writeLogInfo("向中控子系统发送【反馈打码工位打码完成】发送失败", logStationNo, requestData, responseData, keyFieldsMap, 2, 100L);
                    if ("404".equals(returnMap.getResponse_result())) {
                        SendFailureMessages sendFailureMessages = new SendFailureMessages();
                        sendFailureMessages.setId(ID);
                        sendFailureMessages.setSend_to_system(11);
                        sendFailureMessages.setInterface_id("1123");
                        sendFailureMessages.setBusiness_key(task_group_no);
                        sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                        sendFailureMessages.setPending_url(interfaceUrl);
                        sendFailureMessages.setNeed_send(1);
                        sendFailureMessages.setFirst_sent_time(new Date());
                        sendFailureMessages.setSent_times(0);
                        sendFailureMessages.setLast_sent_time(new Date());
                        sendFailureMessages.setStation_no1(logStationNo);
                        Map<String, Object> keyFieldsMap2 = new LinkedHashMap<String, Object>();
                        keyFieldsMap2.putAll(keyFieldsMap);
                        keyFieldsMap2.remove("ERROR");
                        sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap2));
                        sendFailureMessagesService.save(sendFailureMessages);
                        receiveTaskService.writeLogInfo("向中控子系统发送【反馈打码工位打码完成】发送失败-存入异常重发表信息", logStationNo, requestData, responseData, keyFieldsMap2, 3, 120L);
                    }
                }

            } catch (Exception e) {
                keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                log.error(logService.formatMap("向中控子系统发送【反馈打码工位打码完成】出现问题", logStationNo, "", keyFieldsMap));
                throw new RuntimeException(e);
            }
        } else {

            try {
                IicpResponseBody iicpResponseBody = receiveTaskService.sendMESReportPost(interfaceUrl, sanyRequestBody, "1105");
                String response_result = iicpResponseBody.getResponse_result();

                String responseData = ("404".equals(iicpResponseBody.getResponse_result()) ? (String) iicpResponseBody.getResponse_data() : JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue));
                if ("0".equals(response_result)) {
                    //发送成功
                    log.info(logService.formatMap("向中控子系统发送【反馈工位分拣完成】发送成功", logStationNo, requestData + responseData, keyFieldsMap));
                } else {
                    keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody, interfaceUrl));
                    //发送失败
                    log.error(logService.formatMap("向中控子系统发送【反馈工位分拣完成】发送失败", logStationNo, requestData + responseData, keyFieldsMap));
                    if ("404".equals(iicpResponseBody.getResponse_result())) {
                        SendFailureMessages sendFailureMessages = new SendFailureMessages();
                        sendFailureMessages.setId(ID);
                        sendFailureMessages.setSend_to_system(11);
                        sendFailureMessages.setInterface_id("1105");
                        sendFailureMessages.setBusiness_key(task_group_no);
                        sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                        sendFailureMessages.setPending_url(interfaceUrl);
                        sendFailureMessages.setNeed_send(1);
                        sendFailureMessages.setFirst_sent_time(new Date());
                        sendFailureMessages.setSent_times(0);
                        sendFailureMessages.setLast_sent_time(new Date());
                        sendFailureMessages.setStation_no1(logStationNo);
                        keyFieldsMap.remove("ERROR");
                        sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                        sendFailureMessagesService.save(sendFailureMessages);
                        log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】发送失败-存入异常重发表信息", logStationNo, JSON.toJSONString(sendFailureMessages), keyFieldsMap));
                    }
                }

            } catch (Exception e) {
                keyFieldsMap.put("ERROR", e.getMessage());
                SendFailureMessages sendFailureMessages = new SendFailureMessages();
                sendFailureMessages.setId(ID);
                sendFailureMessages.setSend_to_system(11);
                sendFailureMessages.setInterface_id("1105");
                sendFailureMessages.setBusiness_key(task_group_no);
                sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                sendFailureMessages.setPending_url(interfaceUrl);
                sendFailureMessages.setNeed_send(1);
                sendFailureMessages.setFirst_sent_time(new Date());
                sendFailureMessages.setSent_times(0);
                sendFailureMessages.setLast_sent_time(new Date());
                sendFailureMessages.setStation_no1(logStationNo);
                keyFieldsMap.remove("ERROR");
                sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                sendFailureMessagesService.save(sendFailureMessages);
                //发送失败
                log.error(logService.formatMap("向中控子系统发送【反馈工位分拣完成】发送失败", logStationNo, requestData, keyFieldsMap));
                log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】发送失败-存入异常重发表信息", logStationNo, JSON.toJSONString(sendFailureMessages), keyFieldsMap));
                throw new RuntimeException(e);
            }


        }

    }


    /**
     * 8.1.5.1.单个任务工位完成处理
     *
     * @param task_no     任务编号
     * @param station_no  停靠工位编号
     * @param casingModel 套料图型号
     * @param end_type    结束方式（1：正常结束，2：强制结束）
     * @return JSONObject requestData 请求报文requestData对象
     */
    public JSONObject singleTaskStationCompletion(String task_no, String station_no, String casingModel, int end_type) {
        //获取工位信息。根据停靠位调用“BaseService”类中的“getStationByNo”方法获取工位信息。
        Station secondLayerStation = sortingResultsService.getStationByNo(station_no);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        String interfaceUrl = receiveTaskService.getInterfaceUrl("1105");
        sanyRequestBody.setRESEND_URL(interfaceUrl);

        //组装报文任务数据
        LinkedHashMap requestDataJsonObject = new LinkedHashMap();


        //A.如果工位信息的“是否打码工位”为“true”,则执行一下逻辑：
        if (secondLayerStation.getIsCodingType()) {
            //（1）获取任务实体。根据入参任务编号和入参停靠位工位编号从“生产任务表”获取实体。
            Tasks tasks = receiveTaskService.findByField("task_no", task_no);
            //（2）修改【生产任务表】中的任务状态。
            // 任务状态为2（已完成）。
            tasks.setTask_status(2);
            receiveTaskService.save(tasks);
            //（3）获取“打码结果基础表”数据。根据任务编号从“打码结果基础表”获取数据。
            CodingResults codingResults = codingResultsService.findByField("task_no", task_no);

            //（4）获取“任务对应工件的打码工件列表”。根据任务编号，从“打码结果基础表”和“打码结果工件表”联表查询，根据“打码顺序号”正序排序，
            // 获取工件列表。其中查询SQL时将打码结果为“0打码失败”、“2异常报警”、“3.配置打码失败”和“4无需打码”均处理为“2（失败）”。
            List<Map<String, Object>> list = codingResultPartsService.findByCodingResultId(codingResults.getId());
            // （5）组织报文发送给中控。
            //获取发送URL。传入“1105”，调用“调取缓存数据通用方法”获取URL,没有接口URL地址无需发送，结束处理。
            String postUrl = sortingResultsService.getInterfaceUrl("1123");
            if (StringUtils.isEmpty(postUrl)) {
                return null;
            }
            String startTimeStr = sdf.format(codingResults.getStart_time());
            String endTimeStr = codingResults.getEnd_time() == null ? "" : sdf.format(codingResults.getEnd_time());

            requestDataJsonObject.put("task_no", task_no);
            requestDataJsonObject.put("casing_model", casingModel);
            requestDataJsonObject.put("station_no", station_no);
            requestDataJsonObject.put("total_qty", list.size());
            Integer counts = StringUtils.getIntegerValue(list.get(0).get("counts"));
            requestDataJsonObject.put("success_qty", counts);
            requestDataJsonObject.put("end_form", end_type);
            requestDataJsonObject.put("start_time", startTimeStr);
            requestDataJsonObject.put("end_time", endTimeStr);

            //太重打码完成报工，start_time字段使用长整型，其余项目使用字符串
            if ("tz_fj".equals(sortingResultsService.getParam("sys_code"))) {
                requestDataJsonObject.put("start_time", codingResults.getStart_time().getTime());
                requestDataJsonObject.put("end_time", codingResults.getEnd_time() == null ? "" : codingResults.getEnd_time().getTime());
            } else {
                requestDataJsonObject.put("start_time", startTimeStr);
                requestDataJsonObject.put("end_time", endTimeStr);
            }

            List<LinkedHashMap> partJsonArray = new ArrayList<>();
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String endTime = dateFormat.format(new Date());
            //    遍历“任务对应工件的打码工件列表”，并组织报文。
            for (Map<String, Object> map : list) {
                Integer sort_number = StringUtils.getIntegerValue(map.get("sort_number"));
                String part_no = null== map.get("part_no")?"":StringUtils.getStringValue(map.get("part_no"));
                String station_no3 = StringUtils.getStringValue(map.get("station_no3"));
                String part_model = StringUtils.getStringValue(map.get("part_model"));
                String graph_code_content = null== map.get("graph_code_content")?"":StringUtils.getStringValue(map.get("graph_code_content"));
                String plain_code_content = null== map.get("plain_code_content")?"":StringUtils.getStringValue(map.get("plain_code_content"));
                Integer coding_result_status = StringUtils.getIntegerValue(map.get("coding_result_status"));
                String partStartTimeStr = StringUtils.getStringValue(map.get("start_time"));
                String partEndTimeStr = StringUtils.getStringValue(map.get("end_time"));
                String code_x_steel = StringUtils.getStringValue(map.get("code_x_steel"));
                String code_y_steel = StringUtils.getStringValue(map.get("code_y_steel"));
                String id = StringUtils.getStringValue(map.get("id"));
                double part_weight = StringUtils.getDoubleValue(map.get("weight"));
                String others = StringUtils.getStringValue(map.get("others"));
                String pallet_type_no = null == map.get("pallet_type_no") ? "" : StringUtils.getStringValue(map.get("pallet_type_no"));
                String pallet_position_no = null == map.get("pallet_position_no") ? "" : StringUtils.getStringValue(map.get("pallet_position_no"));
                String ccs_pallet_no = null == map.get("ccs_pallet_no") ? "" : StringUtils.getStringValue(map.get("ccs_pallet_no"));

                //更新打码结果工件表中时间是空的为当前时间
                codingResultPartsService.updateEndTimeById(id, endTime);

                LinkedHashMap partJsonObject = new LinkedHashMap();
                partJsonObject.put("sort_number", sort_number);
                partJsonObject.put("part_no", part_no);
                partJsonObject.put("part_model", part_model);
                partJsonObject.put("graph_code_content", graph_code_content);
                partJsonObject.put("plain_code_content", plain_code_content);
                partJsonObject.put("part_start_time", partStartTimeStr);
                partJsonObject.put("part_end_time", StringUtils.isEmpty(partEndTimeStr) ? endTime : partEndTimeStr);
                partJsonObject.put("station_no3", station_no3);
                partJsonObject.put("process_route", "");
                partJsonObject.put("xCode", code_x_steel);
                partJsonObject.put("yCode", code_y_steel);
                if (coding_result_status == 98 || coding_result_status == 99) {
                    coding_result_status = 3;
                }
                partJsonObject.put("part_sort_result", coding_result_status);
                partJsonObject.put("weight", part_weight);
                partJsonObject.put("others", JSON.parseObject(others));
                if (secondLayerStation.getHasRealPallets()) {
                    partJsonObject.put("pallet_position_no", pallet_position_no);
                    partJsonObject.put("pallet_no", ccs_pallet_no);
                    partJsonObject.put("pallet_type_no", pallet_type_no);
                } else {
                    partJsonObject.put("pallet_position_no", "");
                    partJsonObject.put("pallet_no", "");
                    partJsonObject.put("pallet_type_no", "");
                }
                partJsonArray.add(partJsonObject);
            }
            requestDataJsonObject.put("parts", partJsonArray);

            Date requestTime = new Date();
            String requestTimeStr = sdf.format(requestTime);
            String requestId = UUIDGenerator.getUUID();
            sanyRequestBody.setRequest_code(requestId);
            sanyRequestBody.setRequest_name("反馈工位打码完成");
            sanyRequestBody.setRequest_time(requestTimeStr);
            sanyRequestBody.setRequest_data(requestDataJsonObject);
            String localIPAndPort = PostUtil.getLocalIPAndPort();
            String ID = UUIDGenerator.getUUID();
            String sendURL = "http://" + localIPAndPort + "/clearResendRecord.do?id=" + ID;
            sanyRequestBody.setCLEAR_URL(sendURL);


            //监控中心日志----start
            String logStationNo = secondLayerStation.getStationNoL1();
            String requestData = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue);
            String stationNo2ForKeyMap = secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName();
            String endFormForKeyMap = dictionaryService.replace("end_type", end_type + "");
            Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
            keyFieldsMap.put("REQUEST_ID", requestId);
            keyFieldsMap.put("STATION_NO2", stationNo2ForKeyMap);
            keyFieldsMap.put("TASK_NO", task_no);
            keyFieldsMap.put("CASING_MODEL", casingModel);
            keyFieldsMap.put("END_FORM", end_type == 1 ? "正常结束" : "强制结束");
            keyFieldsMap.put("ERROR", "");
            List<Station> stations = sortingResultsService.cloudStations(null, station_no, null, null);
            if (stations.isEmpty()) { //修改BUG:6613
                keyFieldsMap.put("DETAIL", "当前钢板工位下的所有机器人/桁架工位全部禁用");
            }

            return new JSONObject(requestDataJsonObject);

            //上报中控
          /*  if (!StringUtils.isEmpty(postUrl)) {
                try {
                    sanyRequestBody.setStationNo1(logStationNo);
                    boolean is_send = true;
                    *//*List<Debugs> debugs = debugsService.findListByField("type", 2);
                    if (!debugs.isEmpty()) {
                        for (Debugs debug : debugs) {
                            String stationNo = debug.getStation_no();
                            String taskNo = debug.getTask_no();
                            if (logStationNo.equals(stationNo) && taskNo.equals(taskParam.getTask_no())){
                                is_send = false;
                                break;
                            }
                        }
                    }*//*

                    String sql = "select station_no,task_no from debugs where data_index = 2";
                    List<Map<String, Object>> mapList = sortingResultsService.findListBySql(sql, null);
                    if (!mapList.isEmpty()) {
                        for (Map<String, Object> debug : mapList) {
                            String stationNo = StringUtils.getStringValue(debug.get("station_no"));
                            String taskNo = StringUtils.getStringValue(debug.get("task_no"));
                            if (logStationNo.equals(stationNo) && taskNo.equals(task_no)) {
                                is_send = false;
                                break;
                            }
                        }
                    }

                    if (is_send) {
                        IicpResponseBody returnMap = receiveTaskService.sendMESReportPost(postUrl, sanyRequestBody, "1123");
                        String response_result = returnMap.getResponse_result();
                        String responseData = ("404".equals(returnMap.getResponse_result()) ? (String) returnMap.getResponse_data() : JSON.toJSONString(returnMap, SerializerFeature.WriteMapNullValue));

                        if ("0".equals(response_result)) {
                            //发送成功
//                            log.info(logService.formatMap("向中控子系统发送【反馈打码工位打码完成】发送成功", logStationNo, requestData + responseData, keyFieldsMap));
                            receiveTaskService.writeLogInfo("向中控子系统发送【反馈打码工位打码完成】发送成功", logStationNo, requestData, responseData, keyFieldsMap, 0, 100L);

                        } else {
                            keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(returnMap, postUrl));
                            receiveTaskService.writeLogInfo("向中控子系统发送【反馈打码工位打码完成】发送失败", logStationNo, requestData, responseData, keyFieldsMap, 2, 100L);
                            if ("404".equals(returnMap.getResponse_result())) {
                                SendFailureMessages sendFailureMessages = new SendFailureMessages();
                                sendFailureMessages.setId(ID);
                                sendFailureMessages.setSend_to_system(11);
                                sendFailureMessages.setInterface_id("1123");
                                sendFailureMessages.setBusiness_key(task_no);
                                sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                                sendFailureMessages.setPending_url(postUrl);
                                sendFailureMessages.setNeed_send(1);
                                sendFailureMessages.setFirst_sent_time(new Date());
                                sendFailureMessages.setSent_times(0);
                                sendFailureMessages.setLast_sent_time(new Date());
                                sendFailureMessages.setStation_no1(logStationNo);
                                Map<String, Object> keyFieldsMap2 = new LinkedHashMap<String, Object>();
                                keyFieldsMap2.putAll(keyFieldsMap);
                                keyFieldsMap2.remove("ERROR");
                                sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap2));
                                sendFailureMessagesService.save(sendFailureMessages);
                                receiveTaskService.writeLogInfo("向中控子系统发送【反馈打码工位打码完成】发送失败-存入异常重发表信息", logStationNo, requestData, responseData, keyFieldsMap2, 3, 120L);
                            }
                        }
                    }
                } catch (Exception e) {
                    keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                    log.error(logService.formatMap("向中控子系统发送【反馈打码工位打码完成】出现问题", logStationNo, "", keyFieldsMap));
                    throw new RuntimeException(e);
                }
            }*/


        } else if (secondLayerStation.getIsSortingType() || secondLayerStation.getIsManualSortingType()) {
            //B.如果工位信息的“是否（自动）分拣工位”为“true”或“是否人工分拣工位”为“true”，则执行原先逻辑：

            String sql0 = "select * from PALLET_PRE_ALLOCATE_PART_REALTIMES where task_no = '" + task_no + "' and station_no = '" + station_no + "' and status = 0";
            List<Map<String, Object>> mapList0 = sortingResultsService.findListBySql(sql0, null);
            if (!mapList0.isEmpty()) {
                log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】当前钢板还有要分拣的工件 不会向中控反馈", secondLayerStation.getStationNoL1(), JSON.toJSONString(mapList0), null));
                return null;
            }

            //太重302工位因等待303工位 再次调起反馈时该标志位会暂时有值 用词此来标记302工位再次调起此方法方法时 后面的部分方法无需执行
            boolean tj_flag = "tz_fj".equals(sortingResultsService.getParam("sys_code")) && task_no.equals(redisService.get(Global.redis_existException3)) && secondLayerStation.getIsTrussSorting1Type();


            String portUrl = "";
            String ID = UUIDGenerator.getUUID();
            // try {

            log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】准备发送", secondLayerStation.getStationNoL1(), null, null));

            //查询到当前停靠位任务相关信息
//        String task_no = tasks.getTask_no();
            List<Map<String, Object>> sortingResultMapList =
                    sortingResultsService.getSortResultByTaskNoAndStationNo(task_no, station_no);

            //查询到当前停靠位任务工件相关信息
            List<Map<String, Object>> sortingPartMapList =
                    sortingResultsService.getSortPartsByTaskNoAndStationNo(task_no, station_no);

            //③　修改【生产任务表】中的任务状态。
            //获取任务实体。根据任务编号和停靠位从“生产任务表”获取实体。
//            Tasks tasks = receiveTaskService.getByTaskNoAndStationNo2(task_no,station_no);
            Tasks tasks = receiveTaskService.findByField("task_no", task_no);
//            BeanUtils.copyProperties(taskParam, tasks);
            log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】获取任务完成", secondLayerStation.getStationNoL1(), JSON.toJSONString(tasks), null));
//            int forceFinishStatus = tasks.getForce_finish_status();
//            if(1 == forceFinishStatus){
//                tasks.setForce_finish_status(2);
//            }
//            int reportStatus = tasks.getReport_status();
//            if(0 == reportStatus || 1 == reportStatus){
//                tasks.setReport_status(2);
//            }

            int task_status = 2;
            int successNum = 0;
//                //如果入参结束方式为1（正常结束），那么任务状态为2（已完成）。“结束任务后处理”属性为1（报工）
//                if (end_type == 1) {
//                    task_status = 2;
//                }

            //遍历当前停靠位任务工件相关信息，获取分拣成功的工件数量

            for (Map<String, Object> sortingPart : sortingPartMapList) {
                String sortedState = StringUtils.getStringValue(sortingPart.get("sorted_state"));
                if ("5".equals(sortedState) || "8".equals(sortedState)) {
                    successNum++;
                }
                if (end_type == 2) {
                    if ("98".equals(StringUtils.getStringValue(sortingPart.get("sorted_state")))) {
                        task_status = 98;
                    }
                    if ("99".equals(StringUtils.getStringValue(sortingPart.get("sorted_state")))) {
                        task_status = 99;
                    }
                }
            }

//                tasks.setAction_after_finished(1);
//                tasks.setTask_status(task_status);
//        tasks.setVersion(tasks.getVersion()+1);
            //③更新“强制结束任务状态”或“强制报工状态”为2（已结束）或2（已报工）。

            //如果第①步获取的“强制结束任务状态”为1，则修改“生产任务表”中“强制结束任务状态”为2。
            if (1 == tasks.getForce_finish_status() || 0 == tasks.getForce_finish_status()) {
                //0：默认，1：需结束，2：已结束
                tasks.setForce_finish_status(2);
            }
            //如果第①步获取的“强制报工状态”为1，则修改“生产任务表”中“强制报工状态”为2。
            // if (1 == tasks.getReport_status()) {
            //2024年8月12日10:27:19 只有强制报才会修改状态为2
//                if (end_type == 2) {
//                    tasks.setReport_status(2);
//                }
            //如果任务实体的“暂停任务状态”为1，则任务实体中“暂停任务状态”设置为2
            if (tasks.getPause_status() == 1) {
                tasks.setPause_status(2);
            }
            //声明“是否工作站模式”变量并赋值。调用“Boolean isSortingWorkstation = stationService.getPermissions().getBoolean("sortingWorkstation"); ”
            boolean isSortingWorkstation = receiveTaskService.getPermissions().getBoolean("sortingWorkstation");
            //如果“是否工作站模式”为“true”，则任务状态为“3（已完成任务）”，“结束任务后处理”属性为1（报工）。
            if (isSortingWorkstation) {
                tasks.setTask_status(3);
                tasks.setAction_after_finished(1);
            } else {
                //如果入参结束方式为1（正常结束），那么任务状态为2（已完成）。“结束任务后处理”属性为1（报工）
                if (end_type == 1) {
                    task_status = 2;
                } else {
                    if (end_type == 2) {
                        //遍历当前停靠位任务工件相关信息，获取分拣成功的工件数量
                        for (Map<String, Object> sortingPart : sortingPartMapList) {
                            if ("98".equals(StringUtils.getStringValue(sortingPart.get("sorted_state")))) {
                                task_status = 98;
                            }
                            if ("99".equals(StringUtils.getStringValue(sortingPart.get("sorted_state")))) {
                                task_status = 99;
                            }
                        }
                    }
                }

                tasks.setAction_after_finished(1);
                tasks.setTask_status(task_status);
            }
            tasks.setStart_soring_filename("");
            //如果“是否工作站模式”为“false”，则执行以下逻辑：
            receiveTaskService.save(tasks);
//        receiveTaskService.updateTaskStatus(task_no, task_status);
            log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】任务实体已修改", secondLayerStation.getStationNoL1(), null, null));


            //准备报文任务相关数据
            int totalQty = 0;
            int successQty = 0;
      /*      Date startTime = new Date();
            Date endTime = new Date();*/
            String startTimeStr = "";
            String endTimeStr = "";
            if (sortingResultMapList.size() > 0) {
                Map<String, Object> map = sortingResultMapList.get(0);
                String totalQtyStr = StringUtils.getStringValue(map.get("qty"));
                if (StringUtils.isNotEmpty(totalQtyStr)) {
                    totalQty = StringUtils.getIntegerValue(totalQtyStr);
                }
                String successQtyStr = StringUtils.getStringValue(map.get("need_grab_qty"));
                if (StringUtils.isNotEmpty(successQtyStr)) {
                    successQty = StringUtils.getIntegerValue(successQtyStr);
                }
                startTimeStr = StringUtils.getStringValue(map.get("start_time"));
               /* if (StringUtils.isNotEmpty(startTimeStr)) {
                    try {
                        startTime = sdf.parse(startTimeStr);
                    } catch (ParseException e) {
                    }
                }*/
                endTimeStr = StringUtils.getStringValue(map.get("end_time"));
               /* if (StringUtils.isNotEmpty(endTimeStr)) {
                    try {
                        endTime = sdf.parse(endTimeStr);
                    } catch (ParseException e) {
                    }
                }*/
            }
            log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】开始组织JSON报文", secondLayerStation.getStationNoL1(), null, null));
            Date date = new Date();
            if (StringUtils.isEmpty(startTimeStr)) {
                startTimeStr = DateUtils.getCurrentYYYYMMDDHHMMSS(date);
            }
            if (StringUtils.isEmpty(endTimeStr)) {
                endTimeStr = DateUtils.getCurrentYYYYMMDDHHMMSS(date);
            }
            //组装报文任务数据

            requestDataJsonObject.put("task_no", task_no);
            requestDataJsonObject.put("casing_model", casingModel);
            requestDataJsonObject.put("station_no", station_no);
            requestDataJsonObject.put("total_qty", totalQty);
            requestDataJsonObject.put("success_qty", successNum);
            requestDataJsonObject.put("end_form", end_type);
            requestDataJsonObject.put("start_time", startTimeStr);
            requestDataJsonObject.put("end_time", endTimeStr);

            //组装报文任务工件相关数据
            List<LinkedHashMap> partJsonArray = new ArrayList<>();
            for (Map<String, Object> map : sortingPartMapList) {
                String partModel = StringUtils.getStringValue(map.get("part_model"));
                String graph_code_content =  null== map.get("graph_code_content")?"":StringUtils.getStringValue(map.get("graph_code_content"));
                String plain_code_content =  null== map.get("plain_code_content")?"":StringUtils.getStringValue(map.get("plain_code_content"));
                String pallet_type_no = null == map.get("pallet_type_no") ? "" : StringUtils.getStringValue(map.get("pallet_type_no"));
                String pallet_position_no = null == map.get("pallet_position_no") ? "" : StringUtils.getStringValue(map.get("pallet_position_no"));
                String ccs_pallet_no = null == map.get("ccs_pallet_no") ? "" : StringUtils.getStringValue(map.get("ccs_pallet_no"));
                if (partModel.contains("$")) {
                    int index = partModel.indexOf("$");
                    partModel = partModel.substring(0, index);
                }
             /*   Date partStartTime = new Date();
                Date partEndTime = new Date();*/
                String process_route = StringUtils.getStringValue(map.get("process_route"));
                int partSortResult = 2;
                String partStartTimeStr = StringUtils.getStringValue(map.get("start_time"));
               /* if (StringUtils.isNotEmpty(partStartTimeStr)) {
                    try {
                        partStartTime = sdf.parse(partStartTimeStr);
                    } catch (ParseException e) {
                    }
                }*/
                String partEndTimeStr = StringUtils.getStringValue(map.get("end_time"));
              /*  if (StringUtils.isNotEmpty(partEndTimeStr)) {
                    try {
                        partEndTime = sdf.parse(partEndTimeStr);
                    } catch (ParseException e) {
                    }
                }*/
                String partSortResultStr = StringUtils.getStringValue(map.get("sorted_state"));
                int sort_number = StringUtils.getIntegerValue(map.get("sort_number"));
                String part_no =  null== map.get("part_no")?"":StringUtils.getStringValue(map.get("part_no"));
                String code_x_part = StringUtils.getStringValue(map.get("code_x_part"));
                String code_y_part = StringUtils.getStringValue(map.get("code_y_part"));
                if (code_x_part != null) {
                    BigDecimal bigDecimal1 = new BigDecimal(code_x_part);
                    code_x_part = bigDecimal1.stripTrailingZeros().toPlainString();
                }

                if (code_y_part != null) {
                    BigDecimal bigDecimal2 = new BigDecimal(code_y_part);
                    code_y_part = bigDecimal2.stripTrailingZeros().toPlainString();
                }
                double part_weight = StringUtils.getDoubleValue(map.get("weight"));
                String others = StringUtils.getStringValue(map.get("others"));
                String station_no3 = StringUtils.getStringValue(map.get("station_no3"));
                LinkedHashMap partJsonObject = new LinkedHashMap();
                partJsonObject.put("sort_number", sort_number);
                partJsonObject.put("part_no", part_no);
                partJsonObject.put("part_model", partModel);
                partJsonObject.put("graph_code_content", graph_code_content);
                partJsonObject.put("plain_code_content", plain_code_content);
                partJsonObject.put("part_start_time", partStartTimeStr);
                partJsonObject.put("part_end_time", partEndTimeStr);
                partJsonObject.put("station_no3", station_no3);
                partJsonObject.put("process_route", process_route);
                partJsonObject.put("xCode", code_x_part);
                partJsonObject.put("yCode", code_y_part);
                if ("5".equals(partSortResultStr) || "8".equals(partSortResultStr)) {
                    partSortResult = 1;
                } else if ("98".equals(partSortResultStr) || "99".equals(partSortResultStr)) {
                    partSortResult = 3;
                }
                partJsonObject.put("part_sort_result", partSortResult);
                partJsonObject.put("weight", part_weight);
                partJsonObject.put("others", JSON.parseObject(others));
                if (secondLayerStation.getHasRealPallets()) {
                    partJsonObject.put("pallet_position_no", pallet_position_no);
                    partJsonObject.put("pallet_no", ccs_pallet_no);
                    partJsonObject.put("pallet_type_no", pallet_type_no);
                } else {
                    partJsonObject.put("pallet_position_no", "");
                    partJsonObject.put("pallet_no", "");
                    partJsonObject.put("pallet_type_no", "");
                }
                partJsonArray.add(partJsonObject);
            }
            requestDataJsonObject.put("parts", partJsonArray);
            //上报中控

            Date requestTime = new Date();
            String requestTimeStr = sdf.format(requestTime);
            String requestId = UUIDGenerator.getUUID();
            sanyRequestBody.setRequest_code(requestId);
            sanyRequestBody.setRequest_name("反馈工位分拣完成");
            sanyRequestBody.setRequest_time(requestTimeStr);
            sanyRequestBody.setRequest_data(requestDataJsonObject);
            String localIPAndPort = PostUtil.getLocalIPAndPort();
            String sendURL = "http://" + localIPAndPort + "/clearResendRecord.do?id=" + ID;
            sanyRequestBody.setCLEAR_URL(sendURL);
            portUrl = sortingResultsService.getInterfaceUrl("1105", secondLayerStation.getStationNoL1(), true);

            log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】URL为【" + portUrl + "】", secondLayerStation.getStationNoL1(), null, null));
            //监控中心日志----start
            String logStationNo = secondLayerStation.getStationNoL1();
            String requestData = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue);
            String stationNo2ForKeyMap = secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName();
            String endFormForKeyMap = dictionaryService.replace("end_type", end_type + "");
            Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
            keyFieldsMap.put("REQUEST_ID", requestId);
            keyFieldsMap.put("STATION_NO2", stationNo2ForKeyMap);
            keyFieldsMap.put("TASK_NO", task_no);
            keyFieldsMap.put("CASING_MODEL", casingModel);
            keyFieldsMap.put("END_FORM", end_type == 1 ? "正常结束" : "强制结束");
            keyFieldsMap.put("ERROR", "");
            List<Station> stations = sortingResultsService.cloudStations(null, station_no, null, null);
            if (stations.isEmpty()) { //修改BUG:6613
                keyFieldsMap.put("DETAIL", "当前钢板工位下的所有机器人/桁架工位全部禁用");
            }

            //监控中心日志----end
            log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】JSON报文已组织完成", secondLayerStation.getStationNoL1(), null, null));
            if (!StringUtils.isEmpty(portUrl)) {
                // try {
                sanyRequestBody.setStationNo1(logStationNo);
                boolean is_send = true;
                       /* List<Debugs> debugs = debugsService.findListByField("type", 2);
                        if (!debugs.isEmpty()) {
                            for (Debugs debug : debugs) {
                                String stationNo = debug.getStation_no();
                                String taskNo = debug.getTask_no();
                                if (logStationNo.equals(stationNo) && taskNo.equals(task_no)) {
                                    is_send = false;
                                    break;
                                }
                            }
                        }*/
                String sql = "select station_no,task_no from debugs where data_index = 2";
                List<Map<String, Object>> mapList = sortingResultsService.findListBySql(sql, null);
                if (!mapList.isEmpty()) {
                    for (Map<String, Object> debug : mapList) {
                        String stationNo = StringUtils.getStringValue(debug.get("station_no"));
                        String taskNo = StringUtils.getStringValue(debug.get("task_no"));
                        if (logStationNo.equals(stationNo) && taskNo.equals(task_no)) {
                            is_send = false;
                            break;
                        }
                    }
                }
                //如果生产任务的“暂停任务状态”为1或2，则无需给中控发送报文，退出处理。说明：暂停任务时无需通知中控。
                if (tasks.getPause_status() == 1 || tasks.getPause_status() == 2) {
                    is_send = false;
                    log.warn(logService.formatMap("向中控子系统发送【反馈工位分拣完成】暂停任务时无需通知中控", logStationNo, requestData, keyFieldsMap));
                    return null;
                }

                        // if (is_send) {
                            // IicpResponseBody iicpResponseBody = receiveTaskService.sendMESReportPost(portUrl, sanyRequestBody, "1105");
                            // String response_result = iicpResponseBody.getResponse_result();
                            // if ("0".equals(response_result)){
                            //     iicpResponseBody.setResponse_data("向中控子系统发送【反馈工位分拣完成】发送成功");
                            // }else {
                            //     iicpResponseBody.setResponse_data("向中控子系统发送【反馈工位分拣完成】发送失败");
                            // }
                            // String responseData = ("404".equals(iicpResponseBody.getResponse_result()) ? (String) iicpResponseBody.getResponse_data() : JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue));
                            // if ("0".equals(response_result)) {
                            //     //发送成功
                            //     log.info(logService.formatMap("向中控子系统发送【反馈工位分拣完成】发送成功", logStationNo, requestData + responseData, keyFieldsMap));
                            // } else {
                            //     keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody, portUrl));
                            //     //发送失败
                            //     log.error(logService.formatMap("向中控子系统发送【反馈工位分拣完成】发送失败", logStationNo, requestData + responseData, keyFieldsMap));
                            //     if ("404".equals(iicpResponseBody.getResponse_result())) {
                            //         SendFailureMessages sendFailureMessages = new SendFailureMessages();
                            //         sendFailureMessages.setId(ID);
                            //         sendFailureMessages.setSend_to_system(11);
                            //         sendFailureMessages.setInterface_id("1105");
                            //         sendFailureMessages.setBusiness_key(task_no);
                            //         sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                            //         sendFailureMessages.setPending_url(portUrl);
                            //         sendFailureMessages.setNeed_send(1);
                            //         sendFailureMessages.setFirst_sent_time(new Date());
                            //         sendFailureMessages.setSent_times(0);
                            //         sendFailureMessages.setLast_sent_time(new Date());
                            //         sendFailureMessages.setStation_no1(logStationNo);
                            //         keyFieldsMap.remove("ERROR");
                            //         sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                            //         sendFailureMessagesService.save(sendFailureMessages);
                            //         log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】发送失败-存入异常重发表信息", logStationNo, JSON.toJSONString(sendFailureMessages), keyFieldsMap));
                            //     }
                            // }
                        // } else {
                        //     log.warn(logService.formatMap("向中控子系统发送【反馈工位分拣完成】暂停任务时无需通知中控", logStationNo, requestData, keyFieldsMap));
                        //
                        // }
                // } catch (Exception e) {
                //     keyFieldsMap.put("ERROR", e.getMessage());
                //     SendFailureMessages sendFailureMessages = new SendFailureMessages();
                //     sendFailureMessages.setId(ID);
                //     sendFailureMessages.setSend_to_system(11);
                //     sendFailureMessages.setInterface_id("1105");
                //     sendFailureMessages.setBusiness_key(task_no);
                //     sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                //     sendFailureMessages.setPending_url(portUrl);
                //     sendFailureMessages.setNeed_send(1);
                //     sendFailureMessages.setFirst_sent_time(new Date());
                //     sendFailureMessages.setSent_times(0);
                //     sendFailureMessages.setLast_sent_time(new Date());
                //     sendFailureMessages.setStation_no1(logStationNo);
                //     keyFieldsMap.remove("ERROR");
                //     sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                //     sendFailureMessagesService.save(sendFailureMessages);
                //     //发送失败
                //     log.error(logService.formatMap("向中控子系统发送【反馈工位分拣完成】发送失败", logStationNo, requestData, keyFieldsMap));
                //     log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】发送失败-存入异常重发表信息", logStationNo, JSON.toJSONString(sendFailureMessages), keyFieldsMap));
                //     throw new RuntimeException(e);
                // }
            }

            if (!tj_flag) {
                //调用“反馈已使用打码内容”接口
                if (tasks.getPause_status() == 0) {
                    //暂停状态为0时调用
                    usedCodingContentService.usedCodingContent(station_no, task_no);
                }


                //清空停靠位已发送returnPart工件集合
                if (GlobalLock.partsOfSentReturnPart.containsKey(station_no)) {
                    GlobalLock.partsOfSentReturnPart.remove(station_no);
                }
//        ⑦　修改“工位运行状态表”中“工位运行状态”为“0（空闲）”。
//        根据停靠位通过工位编号，修改“工位运行状态表”中“工位运行状态”为“0（空闲）”。
                StationRunStatus stationRunStatus = stationRunStatusService.findByField("station_no", station_no);
                if (stationRunStatus != null) {
                    stationRunStatus.setRunning_status(0);
                    stationRunStatusService.save(stationRunStatus);
                }
                //⑧　设置redis缓存中“iicpWeb:trussSortingStation1:hasNewTask”为true。
                //如果“工位类型为1101（机器人分拣到运动传送带）或者1102（机器人分拣到托盘）”，并且当前工位为最后一个停靠位(nextStationNoL2为空)，设置redis缓存中“iicpWeb:trussSortingStation1:hasNewTask”为true（表示桁架分拣1工位有新任务）。
                Station station1 = stationRunStatusService.getStationByNo(secondLayerStation.getStationNoL1());
                int stationType = station1.getStationType();
                if (Global.stationType_1101 == stationType || Global.stationType_1102 == stationType) {
                    String nextStationNoL2 = secondLayerStation.getNextStationNoL2();
                    if (StringUtils.isEmpty(nextStationNoL2)) {
                        redisService.set(Global.redis_hasNewTask, true);
                    }
                }
                if ("tz_fj".equals(sortingResultsService.getParam("sys_code")) && secondLayerStation.getIsTrussSorting1Type()) {
                    redisService.set(Global.redis_existException3, task_no, 3600 * 12);
                }
            }

            //    ⑩　获取“钢板分拣完成是否换盘”。getParam("change_pallet_after_sorted")。
            String change_pallet_after_sorted = sortingTasksService.getParam("change_pallet_after_sorted");
            //    ⑪　调用更换托盘逻辑。如果“工位实体”中的“是否（自动）分拣工位”为true并且“是否拥有实物托盘”为true并且“钢板分拣完成是否换盘”为1（是），并且暂停任务状态为0则执行以下逻辑：
            if (secondLayerStation.getIsSortingType() && secondLayerStation.getHasRealPallets() && change_pallet_after_sorted.equals("1") && tasks.getPause_status() == 0) {
                // a.获取“三级工位列表”，调用“BaseService”类中的“getStation3sByParentId”方法。
                List<Station> station3sByParentId = sortingTasksService.getStation3sByParentId(station_no);
                if (!station3sByParentId.isEmpty()) {
                    //    b.遍历“三级工位列表”，对每个三级工位都按以下逻辑处理：
                    for (Station station : station3sByParentId) {
                        //    获取“已码放工件的托盘位置列表”。根据三级工位编号，从“工位托盘关系表”和“托盘基础信息表”通过“托盘位置ID”左关联联表查询，

                        //查询条件：“是否子托盘”为“0 否”，“（就绪）状态”为“1 已就绪”，“已码放数量”大于0的托盘列表。
                        List<Map<String, Object>> pallets = palletBasicService.findPalletListByStation(station.getStationNo());
                        //    遍历“已码放工件的托盘位置列表”，调用“ChangePalletService”类中的“changePallet”方法，其中入参为托盘位置编号和flag为4（钢板分拣完成调用）。
                        if (!pallets.isEmpty()) {
                            for (Map<String, Object> map : pallets) {
                                String pallet_position_id = StringUtils.getStringValue(map.get("pallet_position_id"));
                                changePalletService.changePallet(pallet_position_id, 4, null);
                            }
                        }
                    }
                }
            }


            // } catch (Exception e) {
            //     Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
            //     SendFailureMessages sendFailureMessages = new SendFailureMessages();
            //     sendFailureMessages.setId(ID);
            //     sendFailureMessages.setSend_to_system(11);
            //     sendFailureMessages.setInterface_id("1105");
            //     sendFailureMessages.setBusiness_key(task_no);
            //     sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
            //     sendFailureMessages.setPending_url(portUrl);
            //     sendFailureMessages.setNeed_send(1);
            //     sendFailureMessages.setFirst_sent_time(new Date());
            //     sendFailureMessages.setSent_times(0);
            //     sendFailureMessages.setLast_sent_time(new Date());
            //     sendFailureMessages.setStation_no1(secondLayerStation.getStationNoL1());
            //     keyFieldsMap.remove("ERROR");
            //     sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
            //     sendFailureMessagesService.save(sendFailureMessages);
            //     receiveTaskService.logException(secondLayerStation.getStationNoL1(), e, "向中控子系统发送【反馈工位分拣完成】发送失败", keyFieldsMap, null);
            //     log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】发送失败-存入异常重发表信息", secondLayerStation.getStationNoL1(), JSON.toJSONString(sendFailureMessages), keyFieldsMap));
            //     throw new RuntimeException(e);
            // }
            if (!tj_flag && secondLayerStation.getIsRobot() && secondLayerStation.getIsSortingType()) {
                keyFieldsMap = new LinkedHashMap<String, Object>();
                String sql = "select 1 from TASK_PARTS where task_no = '" + task_no + "' and sent_content = 1";
                List<Map<String, Object>> mapList = receiveTaskService.findListBySql(sql, null);
                log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】共给视觉下发了" + mapList.size() + "条打码内容", secondLayerStation.getStationNoL1(), "", keyFieldsMap));
            }


        }

        return new JSONObject(requestDataJsonObject);
    }


}
