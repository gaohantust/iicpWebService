package com.tjpd.sortingMatching.ccs.receiveTask.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.ccs.plc.receiveLocalCasing.LocalJsonCasingFormat4Service;
import com.tjpd.sortingMatching.ccs.receiveTask.dao.ReceiveTaskDao;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.taskAnalysisResult.controller.TaskAnalysisResultController;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson.JSONObject;
import org.springframework.transaction.PlatformTransactionManager;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ReceiveTaskJiaqiangService extends BaseService<Tasks> {

    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveTaskJiaqiangService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private ReceiveTaskDao receiveTaskDao;//生产任务表
    @Autowired
    private LocalJsonCasingFormat4Service localJsonCasingFormat4Service;
    @Autowired
    private TaskAnalysisResultController taskAnalysisResultController;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Override
    public BaseDao<Tasks> getDao() {
        return receiveTaskDao;
    }
    /**
     * 方法名称：validate(JSONObject jsonObject,String stationNo,LinkedHashMap<String, Object> keyFieldsMap)
     * 入参：JSONObject 主方法RequestBody转换后的对象；stationNo 一级工位；keyFieldsMap 关键字
     * 返回值：ResponseBody
     */
    public IicpResponseBody validate(JSONObject jsonObject, AtomicReference<String> logStationNo, Map<String, Object> keyFieldsMap) {
        /**
         * （1）验证“任务列表”是否超过2张钢板。判断任务列表中的数量，如果超过两张，提示“从中控子系统接收【下发图纸任务】只能为单板或双板任务”。
         */
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = StringUtils.getStringValue(jsonObject.get("request_code"));
        responseBody.setRequest_code(request_code);
        String logMsg = "";
        String requestLogString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
        //转换json对象
        String s = JSON.toJSONString(jsonObject.get("request_data"));
        JSONObject dataJsonObject = JSON.parseObject(s);

        //获取原始报文内容
        JSONObject oldRequestData = dataJsonObject.getJSONObject("oldRequestData");
        if(oldRequestData != null && !oldRequestData.isEmpty()){
            requestLogString = JSON.toJSONString(oldRequestData, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
            jsonObject.remove("oldRequestData");
        }

        //获取报文内容
        JSONArray tasks = dataJsonObject.getJSONArray("tasks");
        /**
         * （1）验证“任务列表”是否超过2张钢板。判断任务列表中的数量，如果超过两张，提示“从中控子系统接收【下发图纸任务】只能为单板或双板任务”。
         */
        /**
         * （3）验证“任务列表”是否为空。如果为空，则提示“从中控子系统接收【下发图纸任务】任务列表（tasks）不能为空”
         */
        if (tasks == null||tasks.size()==0){
            logMsg = "从中控子系统接收【下发图纸任务】任务列表（tasks）不能为空";
            responseBody.setResponse_result(1);
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(),
                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
        }
        if (tasks.size() > 2) {
            logMsg = "从中控子系统接收【下发图纸任务】只能为单板或双板任务";
            responseBody.setResponse_result(1);
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(),
                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
        }
        for (int i = 0; i < tasks.size(); i++) {
            JSONObject task = tasks.getJSONObject(i);
            /**
             * （2）如果入参的“casing_data 套料图原始图纸内容”为空，则提示“从中控子系统接收【下发图纸任务】套料图原始图纸内容不能为空”。
             */
            String casingData = task.getString("casing_data");
            if (StringUtils.isEmpty(casingData)) {
                logMsg = "从中控子系统接收【下发图纸任务】套料图原始图纸内容不能为空";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
            }
            /**
             * （4）验证“任务编号”是否为空。如果为空，则提示“从中控子系统接收【下发图纸任务】任务编号（task_no）不能为空”。
             */
//            String task_no = task.getString("task_no");
//            if (StringUtils.isEmpty(task_no)) {
//                logMsg = "从中控子系统接收【下发图纸任务】任务编号（task_no）不能为空";
//                responseBody.setResponse_result(1);
//                responseBody.setResponse_data(logMsg);
//                log.error(logService.formatMap(logMsg, logStationNo.get(),
//                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//            }
            /**
             * （5）从【生产任务表】中查询出该“任务编号”并且任务状态不等于-1时，则提示“从中控子系统接收【下发图纸任务】任务编号（task_no）已存在，且任务正在进行中”。
             */
//            Tasks tasksRecord = receiveTaskDao.findByID(task_no);
//            if (tasksRecord != null && tasksRecord.getStatus() != -1){
//                logMsg = "从中控子系统接收【下发图纸任务】任务编号（task_no）已存在，且任务正在进行中";
//                responseBody.setResponse_result(1);
//                responseBody.setResponse_data(logMsg);
//                log.error(logService.formatMap(logMsg, logStationNo.get(),
//                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
//            }
        }
        responseBody.setResponse_data(logMsg);
        responseBody.setResponse_result(0);
//        log.info(logService.formatMap(logMsg, logStationNo.get(),
//                requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
        return responseBody;
    }

    /**
     * ReceiveTaskJiaqiangService中业务处理方法名：
     * process(JSONObject jsonObject)
     * 入参：JSONObject 主方法RequestBody转换后的对象
     * 返回值：ResponseBody
     */
    public IicpResponseBody process(JSONObject jsonObject,String logStationNo, Map<String, Object> keyFieldsMap) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = StringUtils.getStringValue(jsonObject.get("request_code"));
        responseBody.setRequest_code(request_code);
        String requestLogString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
        //记日志用
        String logMsg = "";
        //下发套料图路径
        String monitorCenterUrl = getParam("monitor_center_url");
        String postUrl = monitorCenterUrl + "/iicp/drawing/issueCasing";
        /**
         * (1)获取“JSON文件内容”。从入参的“casing_data”属性值获取。
         * (2)获取“文件名称”。从入参的“文件名称径”属性值获取。//TODO
         */
        JSONObject requestData = jsonObject.getJSONObject("request_data");
        JSONArray tasks = requestData.getJSONArray("tasks");
        for (int i = 0; i < tasks.size(); i++) {
            JSONObject tasksJSONObject = tasks.getJSONObject(i);
            String taskNo = tasksJSONObject.getString("task_no");
            String casingModel = tasksJSONObject.getString("casing_model");
            String casingData = tasksJSONObject.getString("casing_data");
            String fileName = tasksJSONObject.getString("casing_url");
            /**
             * (3)生成“新文件的路径”。“D:\website\shareFiles\”+{系统代码}+“\temp\”+“文件名称”。
             */
            String newFilePath = "D:\\website\\shareFiles\\" + getParam("sys_code") + "\\temp\\" + fileName ;
            /**
             * (4)获取“JSON文件中的套料图工件列表”和套料图型号和钢板厚度。
             * 根据“JSON文件内容”调用“LocalJsonCasingFormat4Service”类的“getPartList”方法，
             * 其中返回值的“套料图工件列表”为“JSON文件中的套料图工件列表”，
             * 如果入参的钢板厚度为空，则通过获取的钢板厚度给入参的钢板厚度重新赋值，
             * 如果入参的钢板材质为空，则通过获取的钢板材质给入参的钢板材质重新赋值。
             */
            Map<String, Object> partList = localJsonCasingFormat4Service.getPartList(casingData);
            Double steelThickness = tasksJSONObject.getDouble("steel_thickness");
            if (steelThickness == null||steelThickness == 0){
                steelThickness = StringUtils.getDoubleValue(partList.get("steel_thickness"));
                tasksJSONObject.put("steel_thickness", steelThickness);
            }
            String steelMaterial = tasksJSONObject.getString("steel_material");
            if (StringUtils.isEmpty(steelMaterial)){
                steelMaterial = StringUtils.getStringValue(partList.get("steel_material"));
                tasksJSONObject.put("steel_material", steelMaterial);
            }

            /**
             * (5)调用“生成转换后的新json文件”。调用“LocalJsonCasingFormat4Service”的“createNewJsonFile”子方法，
             * 入参为“JSON文件内容”、“新文件路径”。如果返回值为“false”，则记录错误日志，结束处理。
             */
            if (!localJsonCasingFormat4Service.createNewJsonFile(casingData, newFilePath)) {
                logMsg = "从中控子系统成功接收【下发图纸任务】生成转换后的新json文件失败";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo,
                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            }
            /**
             * (6)遍历入参的任务列表，执行以下逻辑：
             * ①　处理当前任务报文的“工件列表”。
             * A.获取“报文中的工件列表”。
             */
            JSONArray partsJsonArray = tasksJSONObject.getJSONArray("parts");
            /**
             * B.如果“报文中的工件列表”为空，则将“JSON文件中的套料图工件列表”添加到当前任务的工件列表中。
             */
            if (partsJsonArray == null || partsJsonArray.size() == 0) {
                tasksJSONObject.put("parts", partList.get("parts"));
            }
            /**
             * ②　组织报文，调用《分拣子系统数据接口中的“2.3.下发套料图”》接口进行异步解析。其中入参为：
             * “请求报文ID”：入参的request_code。
             * “套料图型号”：当前任务报文的套料图型号。
             * “钢板材质”：当前任务报文的钢板材质。
             * “钢板长度”：当前任务报文的钢板长度。
             * “钢板宽度”：当前任务报文的钢板宽度。
             * “钢板厚度”：当前任务报文的钢板厚度。
             * “套料图文件路径”：上面获取的“新文件的路径”。
             * “钢板顺时针旋转角度”：当前任务报文中的钢板顺时针旋转角度。
             * “调用接口图纸来源”：4。
             * “任务编号”：当前任务报文的任务编号。
             * “工件信息列表”：处理当前任务报文的“工件列表”。注：将当前报文的“工件列表”转成核心图纸解析报文格式。
             */
            JSONObject sendObject = new JSONObject();
            sendObject.put("requestId", request_code);
            sendObject.put("casingModel", tasksJSONObject.getString("casing_model"));
            sendObject.put("steelMaterial", steelMaterial);
            sendObject.put("steelLength", tasksJSONObject.getDouble("steel_length"));
            sendObject.put("steelWidth", tasksJSONObject.getDouble("steel_width"));
            sendObject.put("steelThickness", steelThickness);
            sendObject.put("casingUrl", newFilePath);
            sendObject.put("steelDegrees", tasksJSONObject.getDouble("steelDegrees"));
            sendObject.put("source", 4);
            sendObject.put("taskNo", tasksJSONObject.getString("task_no"));
            sendObject.put("parts", partList.get("parts"));

            log.info(logService.formatMap("开始调用“下发套料图”接口", "TZJX", null,keyFieldsMap));


            Map<String,Object> returnMap = null;
            try {
                returnMap = PostUtil.sendPost("",postUrl, JSON.toJSONString(sendObject,SerializerFeature.WriteMapNullValue));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            if ("200".equals( StringUtils.getStringValue(returnMap.get("status")))){
                Object responseObject = returnMap.get("response");
                JSONObject response = JSONObject.parseObject(responseObject.toString());
                Integer code = response.getInteger("code");
                String message = response.getString("message");
                if (code==0||code==1){
                    //状态码 0表示“完成接收处理，等待解析”，
                    // 1表示“套料图解析正在处理中，
                    // 不能再次启动”，其它数字表示处理出错。具体错误信息请参考message属性内容。
                    logMsg = "完成调用“下发套料图”接口,接口返回处理成功";
                    log.info(logService.formatMap(logMsg, "TZJX",  JSON.toJSONString(sendObject,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(returnMap), keyFieldsMap));
                    //④　调用“生成任务数据处理”的“ceeateTask”方法。
                    receiveTaskService.createTask(requestData,request_code,logStationNo);
                    responseBody.setResponse_result(0);
                    responseBody.setResponse_data(message);

                }else {
                    keyFieldsMap.put("ERROR",message);
                    logMsg = "完成调用“下发套料图”接口,接口返回处理错误";
                    log.debug(logService.formatMap(logMsg, "TZJX", JSON.toJSONString(sendObject,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(returnMap), keyFieldsMap));
                    // ，调用“反馈任务解析结果”结束处理。如果返回code为0或1时，表示调用成功。
                    //调用图纸解析模块失败，没调起来 调用“反馈套料图解析结果”
                    //组织响应数据
                    Map<String, Object> receiveMap = new HashMap<>();
                    receiveMap.put("requestId", request_code);
                    receiveMap.put("task_no", taskNo);
                    receiveMap.put("casingModel", casingModel);
                    receiveMap.put("result", 2);
                    receiveMap.put("code", 1);
                    receiveMap.put("source", 4);
                    String requestDataStr = JSON.toJSONString(receiveMap);
                    taskAnalysisResultController.taskAnalysisResult2(requestDataStr);
                    responseBody.setResponse_result(1);
                    responseBody.setResponse_data(message);
                    return responseBody;
                }
            }else {
                logMsg = "完成调用“下发套料图”接口,接口返回处理错误";
                log.debug(logService.formatMap(logMsg, "TZJX", JSON.toJSONString(jsonObject)+JSON.toJSONString(returnMap), keyFieldsMap));
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                return responseBody;
            }
        }
        return responseBody;
    }
}
