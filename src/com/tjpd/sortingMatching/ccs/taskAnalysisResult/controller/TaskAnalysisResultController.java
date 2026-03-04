package com.tjpd.sortingMatching.ccs.taskAnalysisResult.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.taskAnalysisResult.service.TaskAnalysisResultService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.UnsupportedEncodingException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/taskAnalysisResult")
public class TaskAnalysisResultController extends BaseController<BusinessEntity> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(TaskAnalysisResultController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private TaskAnalysisResultService taskAnalysisResultService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private IicpLock iicpLock;

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }

    /**
     * 反馈任务解析结果
     *
     * @param data
     */
    @RequestMapping("/taskAnalysisResult.do")
    @ResponseBody
    public JSONObject taskAnalysisResult(@RequestBody String data) {
//        if(StringUtils.isNotEmpty(data)){
//            try {
//                data = new String(data.getBytes("ISO-8859-1"), "UTF-8");
//            } catch (UnsupportedEncodingException e) {
//                throw new RuntimeException(e);
//            }
//        }
        //等10秒再处理请求，给下套料图任务接口处理业务的时间
        try {
            Thread.sleep(10000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        JSONObject returnJsonObject = new JSONObject();
        JSONObject jsonObject;
        //记日志用
        String logStationNo = "TZJX";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logMsg = "";
//        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);

        try {
            jsonObject = JSON.parseObject(data);
        } catch (Exception e) {
            logMsg = "向中控子系统发送【任务解析结果】json转换异常";
            log.error(logService.formatMap(logMsg, logStationNo,
                    data, keyFieldsMap));
            return null;
        }
        String casing_model = "";
        try {
            casing_model = jsonObject.getString("casingModel");
            iicpLock.casingModelLock(casing_model);
            String requestId = jsonObject.getString("requestId");
            Integer code = jsonObject.getInteger("code");
            String err_msg = jsonObject.getString("err_msg");

            String module = "下发任务";
//            if (code == 0 || code == 1) {
//                module += ",分拣码盘记录";
//            }

            keyFieldsMap.put("REQUEST_ID", requestId);
            keyFieldsMap.put("MODULE",module );

            keyFieldsMap.put("CASING_MODEL", casing_model);
            keyFieldsMap.put("ERROR", err_msg);
            //②　获取需要更新的任务列表。根据入参套料图型号，从“生产任务表”获取“任务状态”为“-1”的任务列表。
            List<Map<String, Object>> taskList = receiveTaskService.findByCasingModelAndStatus(casing_model, -1);
            StringBuilder task_no = new StringBuilder();
            for (Map<String, Object> taskMap : taskList) {
                task_no.append(taskMap.get("task_no")).append(",");
            }
            if (task_no.length()>0){
                task_no.deleteCharAt(task_no.length()-1);
            }
            keyFieldsMap.put("TASK_NO", task_no);
            log.debug(logService.formatMap("向中控子系统发送【任务解析结果】开始更新任务表以及任务子表数据", logStationNo,
                    data + JSON.toJSONString(returnJsonObject), keyFieldsMap));
            Integer source = jsonObject.getInteger("source");
            //1)从入参中获取“source”属性，如果值为100到199则表示工作站解析反馈，执行“工作站解析反馈”；
            if (source>=100 && source<=199){
                returnJsonObject = taskAnalysisResultService.processWorkstation(jsonObject,logStationNo,keyFieldsMap);
            }else if (source>=0 && source<=99){//2)从入参中获取“source”属性，如果值为0到99执行普通分拣图纸解析反馈；
                returnJsonObject = taskAnalysisResultService.processNormalSorting(jsonObject,logStationNo,keyFieldsMap);
            }else if (source == 200){//从入参中获取“source”属性，如果值为200执行合盘图纸解析反馈。
                returnJsonObject = taskAnalysisResultService.processMatching(jsonObject,logStationNo,keyFieldsMap);
            }

            boolean simulatedException = isSimulatedException(jsonObject);
            if (simulatedException) {
                throw new Exception("模拟异常信号");
            }
            log.debug(logService.formatMap("向中控子系统发送【任务解析结果】更新任务表以及任务子表数据结束", logStationNo,
                    data + JSON.toJSONString(returnJsonObject), keyFieldsMap));
        } catch (Exception e) {
            e.printStackTrace();
//            responseBody.setResponse_result(1);
            returnJsonObject.put("code", 1);
            logMsg ="向中控子系统发送【任务解析结果】处理异常";
            keyFieldsMap.put("ERROR",e.getMessage());
            log.error(logService.formatMap(logMsg, logStationNo,
                    data, keyFieldsMap));
            LinkedHashMap<Object, Object> map = new LinkedHashMap<>();
            map.put("ERROR",e.getStackTrace());
            log.debug(logService.formatMap(logMsg, logStationNo,
                    JSON.toJSONString(map), keyFieldsMap));
//            logException(logStationNo,e,logMsg,keyFieldsMap, requestLogString, null);
            receiveTaskService.writeLogInfo(logMsg,logStationNo, JSON.toJSONString(map),JSON.toJSONString(returnJsonObject),keyFieldsMap, 2,100L,e);

        }finally {
//            responseBody.setResponse_result(1);
            iicpLock.unCasingModelLock(casing_model);
            logMsg = "向中控子系统发送【任务解析结果】退出处理";
            log.debug(logService.formatMap(logMsg, logStationNo,
                    data + JSON.toJSONString(returnJsonObject), keyFieldsMap));
        }
        return returnJsonObject;
    }

    public JSONObject taskAnalysisResult2(@RequestBody String data) {
//        if(StringUtils.isNotEmpty(data)){
//            try {
//                data = new String(data.getBytes("ISO-8859-1"), "UTF-8");
//            } catch (UnsupportedEncodingException e) {
//                throw new RuntimeException(e);
//            }
//        }
        //等10秒再处理请求，给下套料图任务接口处理业务的时间
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        JSONObject returnJsonObject = new JSONObject();
        JSONObject jsonObject;
        //记日志用
        String logStationNo = "TZJX";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logMsg = "";
//        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);

        try {

            try {
                jsonObject = JSON.parseObject(data);
            } catch (Exception e) {
                logMsg = "向中控子系统发送【任务解析结果】json转换异常";
                log.error(logService.formatMap(logMsg, logStationNo,
                        data, keyFieldsMap));
                return null;
            }
            String requestId = jsonObject.getString("requestId");
            String casing_model = jsonObject.getString("casingModel");
            Integer code = jsonObject.getInteger("code");
            String err_msg = jsonObject.getString("err_msg");

            String module = "下发任务";
            if (code == 0 || code == 1) {
                module += ",分拣码盘记录";
            }

            keyFieldsMap.put("REQUEST_ID", requestId);
            keyFieldsMap.put("MODULE",module );

            keyFieldsMap.put("CASING_MODEL", casing_model);
            keyFieldsMap.put("ERROR", err_msg);
            //②　获取需要更新的任务列表。根据入参套料图型号，从“生产任务表”获取“任务状态”为“-1”的任务列表。
            List<Map<String, Object>> taskList = receiveTaskService.findByCasingModelAndStatus(casing_model, -1);
            StringBuilder task_no = new StringBuilder();
            for (Map<String, Object> taskMap : taskList) {
                task_no.append(taskMap.get("task_no")).append(",");
            }
            if (task_no.length()>0){
                task_no.deleteCharAt(task_no.length()-1);
            }
            keyFieldsMap.put("TASK_NO", task_no);
            log.debug(logService.formatMap("向中控子系统发送【任务解析结果】成功", logStationNo,
                    data + JSON.toJSONString(returnJsonObject), keyFieldsMap));
            Integer source = jsonObject.getInteger("source");
            //1)从入参中获取“source”属性，如果值为100到199则表示工作站解析反馈，执行“工作站解析反馈”；
            if (source>=100 && source<=199){
                returnJsonObject = taskAnalysisResultService.processWorkstation(jsonObject,logStationNo,keyFieldsMap);
            }else if (source>=0 && source<=99){//2)从入参中获取“source”属性，如果值为0到99执行普通分拣图纸解析反馈；
                returnJsonObject = taskAnalysisResultService.processNormalSorting(jsonObject,logStationNo,keyFieldsMap);
            }else if (source == 200){//从入参中获取“source”属性，如果值为200执行合盘图纸解析反馈。
                returnJsonObject = taskAnalysisResultService.processMatching(jsonObject,logStationNo,keyFieldsMap);
            }

            boolean simulatedException = isSimulatedException(jsonObject);
            if (simulatedException) {
                throw new Exception("模拟异常信号");
            }
        } catch (Exception e) {
            e.printStackTrace();
//            responseBody.setResponse_result(1);
            returnJsonObject.put("code", 1);
            logMsg ="向中控子系统发送【任务解析结果】处理异常";
            keyFieldsMap.put("ERROR",e.getMessage());
            log.error(logService.formatMap(logMsg, logStationNo,
                    data, keyFieldsMap));
            LinkedHashMap<Object, Object> map = new LinkedHashMap<>();
            map.put("ERROR",e.getStackTrace());
            log.debug(logService.formatMap(logMsg, logStationNo,
                    JSON.toJSONString(map), keyFieldsMap));
//            logException(logStationNo,e,logMsg,keyFieldsMap, requestLogString, null);
            receiveTaskService.writeLogInfo(logMsg,logStationNo, JSON.toJSONString(map),JSON.toJSONString(returnJsonObject),keyFieldsMap, 2,100L,e);

        }finally {
//            responseBody.setResponse_result(1);

            logMsg = "向中控子系统发送【任务解析结果】退出处理";
            log.debug(logService.formatMap(logMsg, logStationNo,
                    data + JSON.toJSONString(returnJsonObject), keyFieldsMap));
        }
        return returnJsonObject;
    }
}
