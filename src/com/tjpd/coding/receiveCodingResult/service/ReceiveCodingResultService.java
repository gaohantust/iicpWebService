package com.tjpd.coding.receiveCodingResult.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.coding.codingResultParts.domain.CodingResultParts;
import com.tjpd.coding.codingResultParts.service.CodingResultPartsService;
import com.tjpd.coding.codingResults.domain.CodingResults;
import com.tjpd.coding.codingResults.service.CodingResultsService;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedPart.SortingCompletedPartService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.CodingTaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@Service
@Transactional
public class ReceiveCodingResultService {
    protected final static Logger log = LoggerFactory.getLogger(ReceiveCodingResultService.class);
    private LogService logService = new LogService();
    @Autowired
    private CasingService casingService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private CodingResultsService codingResultsService;
    @Autowired
    private CodingResultPartsService codingResultPartsService;
    @Autowired
    private SortingCompletedStationService sortingCompletedStationService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;

    public JSONObject validate(JSONObject jsonObject, AtomicReference<String> atomicReference, LinkedHashMap<String, Object> keyFieldsMap) {
        JSONObject returnData = new JSONObject();
        returnData.put("timestamp",System.currentTimeMillis());
        String uuid = UUIDGenerator.getUUID();
        returnData.put("code", uuid);
        JSONObject data = jsonObject.getJSONObject("data");
        atomicReference.set("XTJK");
        String requestStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);

        if (data == null) {
            log.error(logService.formatMap("从打码系统接收【接收反馈任务执行结果】数据不能为空", atomicReference.get(), requestStr, keyFieldsMap));
            returnData.put("message", "从打码系统接收【接收反馈任务执行结果】数据不能为空");
            returnData.put("success", "false");
            return returnData;
        }
        String equCode = data.getString("equCode");
        Station stationByNo = casingService.getStationByNo(equCode);
        String taskNo = data.getString("taskNo");
        keyFieldsMap.put("REQUEST_ID",uuid);
        keyFieldsMap.put("STATION_NO3",equCode);
        keyFieldsMap.put("TASK_NO",taskNo);
        keyFieldsMap.put("MODULE","打码");

        //（2）验证“喷码机编号”是否为空。如果为空，则提示“从打码系统接收【接收反馈任务执行结果】喷码机编号（equCode）不能为空”。
        if (StringUtils.isEmpty(equCode)) {
            log.error(logService.formatMap("从打码系统接收【接收反馈任务执行结果】喷码机编号（equCode）不能为空", atomicReference.get(), requestStr, keyFieldsMap));
            returnData.put("message", "从打码系统接收【接收反馈任务执行结果】喷码机编号（equCode）不能为空");
            returnData.put("success", "false");
            return returnData;
        }

        if (stationByNo == null) {
            log.error(logService.formatMap("从打码系统接收【接收反馈任务执行结果】喷码机编号（equCode）不存在", atomicReference.get(), requestStr, keyFieldsMap));
            returnData.put("message", "从打码系统接收【接收反馈任务执行结果】喷码机编号（equCode）不存在");
            returnData.put("success", "false");
            return returnData;
        };
        atomicReference.set(stationByNo.getStationNoL1());
        keyFieldsMap.put("STATION_NO2",stationByNo.getParentId());

        //（1）验证“任务编号”是否为空。如果为空，则提示“从打码系统接收【接收反馈任务执行结果】任务编号（task_no）不能为空”。

        if (StringUtils.isEmpty(taskNo)) {
            log.error(logService.formatMap("从打码系统接收【接收反馈任务执行结果】任务编号（task_no）不能为空", atomicReference.get(), requestStr, keyFieldsMap));
            returnData.put("message", "从打码系统接收【接收反馈任务执行结果】任务编号（task_no）不能为空");
            returnData.put("success", "false");
            return returnData;
        }
        //（3）验证“任务编号”是否存在。根据任务编号从“生产任务表”获取数据，
        // 如果数据不存在，则提示“从打码系统接收【接收反馈任务执行结果】任务编号（task_no）不存在”。
        Tasks tasks = receiveTaskService.findByID(taskNo);
        if (tasks == null) {
            log.error(logService.formatMap("从打码系统接收【接收反馈任务执行结果】任务编号（task_no）不存在", atomicReference.get(), jsonObject.toJSONString(), keyFieldsMap));
            returnData.put("message", "从打码系统接收【接收反馈任务执行结果】任务编号（task_no）不存在");
            returnData.put("success", "false");
            return returnData;
        }
        keyFieldsMap.put("CASING_MODEL",tasks.getCasing_model());
        int taskStatus = tasks.getTask_status();
        if (taskStatus != 1) {
            log.error(logService.formatMap("从打码系统接收【接收反馈任务执行结果】任务编号（task_no）不是正在打码中的任务", atomicReference.get(), jsonObject.toJSONString(), keyFieldsMap));
            returnData.put("message", "从打码系统接收【接收反馈任务执行结果】任务编号（task_no）不是正在打码中的任务");
            returnData.put("success", "false");
            return returnData;
        }
        //验证“喷码机编号”是否存在。根据喷码机编号调用“”类中“”方法，如果数据为空，则提示“从打码系统接收【接收反馈任务执行结果】喷码机编号（equCode）不存在”。注意：喷码机编号为三级工位编号。
        returnData.put("message", "true");
        returnData.put("success", "true");
        return returnData;
    }


    public String process(JSONObject jsonObject, AtomicReference<String> atomicReference, LinkedHashMap<String, Object> keyFieldsMap) {

        JSONObject returnData = new JSONObject();
        String requestStr = null;
        try {
            returnData.put("timestamp",System.currentTimeMillis());
            returnData.put("code", UUIDGenerator.getUUID());
            //（1）获取“打码结果基础表”数据。根据任务编号从“打码结果基础表”获取数据。
            JSONObject data = jsonObject.getJSONObject("data");

            requestStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
            String taskNo = data.getString("taskNo");

            JSONArray detailed = data.getJSONArray("detailed");
            CodingResults codingResults = codingResultsService.findByField("task_no", taskNo);
            //（2）获取“打码失败的工件列表”。获取JSONObject对象“detailed”打码失败列表。
            List<CodingResultParts> codingResultPartsList = new ArrayList<>();
            if (codingResults != null){
                codingResultPartsList= codingResultPartsService.findListByField("coding_result_id", codingResults.getId());
                //（3）修改“打码结果基础表”的数据。根据任务编号修改“打码结果基础表”的“结束时间”为当前系统时间。
                Date endTime = new Date();
                codingResults.setEnd_time(endTime);
                codingResultsService.save(codingResults);
                //（4）修改“打码结果基础表”的打码状态。
                //遍历“打码失败的工件列表”，
                // 对每一个工件修改“打码结果工件表”表中“打码结果”为“0（打码失败）”，
                // 结束时间为当前时间，条件为打码内容，工件序号、三级工位编号和打码结果基础表ID。
                //修改“打码结果工件表”表中“打码结果”为“1（打码成功）”，结束时间为当前时间，条件为打码内容，工件序号、三级工位编号和打码结果基础表ID。
                loop:for (int i = 0; i < codingResultPartsList.size(); i++) {
                    CodingResultParts codingResultParts = codingResultPartsList.get(i);
                    Integer sortNumber = codingResultParts.getSort_number();
                    codingResultParts.setEnd_time(endTime);
                    for (int k = 0; k < detailed.size(); k++) {
                        String partsSn = detailed.getJSONObject(k).getString("partsCode");
                        if (StringUtils.getStringValue(sortNumber).equals(partsSn)){
                            codingResultParts.setCoding_result(0);
                            codingResultPartsService.save(codingResultParts);
                            continue loop;
                        }
                    }
                    Integer codingResult = codingResultParts.getCoding_result();
                    if (codingResult == -1){
                        codingResultParts.setCoding_result(1);
                    }
                    codingResultPartsService.save(codingResultParts);
                }
                Tasks tasks = receiveTaskService.findByID(taskNo);
                //（5）调用报工。调用“SortingCompletedStationService”类中“sortingCompletionReport”方法。其中入参任务编号为对象中的“taskNo”，停靠位从第（1）步获取，结束方式为1（正常结束）。
                sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(),codingResults.getStation_no2(),tasks.getCasing_model(),1);
            }
            //（2）获取“生产任务子表”数据。根据任务编号从“生产任务子表”获取数据。
            List<TaskParts> taskParts = receiveTaskPartsService.findListByField("task_id", taskNo);

            //（6）修改“生产任务子表”的打码结果。遍历生产任务子表列表，
            // 如果“打码失败的工件列表”中存在当前工件序号的工件，修改“生产任务子表”表中“打码结果”为“0（打码失败）”，
            if (!taskParts.isEmpty()){
                for (TaskParts taskPart : taskParts) {
                    int no_exist_num = 0;//打码失败的工件列表中不存在这个工件序号的数量
                    int sort_number = taskPart.getSort_number();
                    Integer coding_status = taskPart.getCoding_status();
                    for (int k = 0; k < detailed.size(); k++) {
                        String partsSn = detailed.getJSONObject(k).getString("partsCode");
                        if (sort_number == Integer.parseInt(partsSn)){
                            taskPart.setCoding_result(0);    //-1未打码，0打码失败，1打码成功
                            receiveTaskPartsService.save(taskPart);
                            break;
                        }else {
                            no_exist_num++;
                        }
                    }
                    // 否则当打码状态不是-1和1时，修改“生产任务子表”表中“打码结果”为“1（打码成功）”。
                    if (no_exist_num==detailed.size()){
                        if (coding_status != -1 && coding_status != 1){ // -1 无需配置，0：配置中，1：配置失败，2：配置成功
                            taskPart.setCoding_result(1);    //-1未打码，0打码失败，1打码成功
                            receiveTaskPartsService.save(taskPart);
                        }
                    }
                }
            }

        } catch (Exception e) {
            LinkedHashMap<String, Object> map = new LinkedHashMap<>();
            map.put("ERROR",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从打码系统接收【接收反馈任务执行结果】处理异常", atomicReference.get(), requestStr+JSON.toJSONString(map), keyFieldsMap));
            returnData.put("message", "false");
            returnData.put("success", "从打码系统接收【接收反馈任务执行结果】处理异常");
            casingService.writeLogInfo("从打码系统接收【接收反馈任务执行结果】处理异常",atomicReference.get(),requestStr,JSONUtil.getJson(returnData),keyFieldsMap,2,100L,e);

            return JSONUtil.getJson(returnData);
        }
        log.info(logService.formatMap("从打码系统接收【接收反馈任务执行结果】成功", atomicReference.get(), requestStr, keyFieldsMap));
//        casingService.writeLogInfo("从打码系统接收【接收反馈任务执行结果】成功",atomicReference.get(),requestStr,JSONUtil.getJson(returnData),keyFieldsMap,0,100L);
        returnData.put("message", "true");
        returnData.put("success", "从打码系统接收【接收反馈任务执行结果】成功");
        return JSONUtil.getJson(returnData);
    }
}
