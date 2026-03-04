package com.tjpd.sortingMatching.ccs.receiveTask.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.plc.receiveLocalCasing.LocalJsonCasingFormat4Service;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.*;
import com.tjpd.sortingMatching.ccs.startSortTask.controller.StartSortTaskController;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.StartSortTaskService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * 生产任务管理
 */
@Controller
@RequestMapping("/sortingMatching/ccs/receiveTask")
public class ReceiveTaskController extends BaseController<Tasks> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveTaskController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private StartSortTaskService startSortTaskService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private StartSortTaskController startSortTaskController;
    @Autowired
    private ReceiveTaskZCService receiveTaskZCService;
    @Autowired
    private ReceiveTaskLTKService receiveTaskLTKService;
    @Autowired
    private ReceiveTaskJiaqiangService receiveTaskJiaqiangService;
    @Autowired
    private RedisService redisService;

    @Override
    public BaseService<Tasks> getService() {
        return receiveTaskService;
    }

    /**
     * 根据时间段删除钢板数据和图  分拣中的任务不能删
     *
     * @param map
     */
    @RequestMapping("/delData.do")
    @ResponseBody
    public String deleteData(@RequestBody Map<String, Object> map) {
        try {
            String beginDate = map.get("b_date") == null ? "" : map.get("b_date").toString();
            String EndDate = map.get("e_date") == null ? "" : map.get("e_date").toString();
            String id = map.get("id") == null ? "" : map.get("id").toString();
            receiveTaskService.deleteData(beginDate, EndDate, id,1);
        } catch (Exception e) {
            e.printStackTrace();
            return JSONUtil.getJson("删除任务失败,请联系管理员!");
        }
        return JSONUtil.getJson("删除任务成功!");
    }


    /**
     * 接收删除生产任务
     *
     */
    @RequestMapping("/batchDelTasks.do")
    @ResponseBody
    public IicpResponseBody batchDelTasks(@RequestBody IicpRequestBody data) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String logStationNo = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logMsg = "从中控子系统【接收删除生产任务】接收成功";

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(sdf.format(new Date()));
        iicpResponseBody.setResponse_data(logMsg);
        String requestJSONString = "";
        try {
            requestJSONString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
            JSONObject jsonObject = null;
            try {
                jsonObject = JSON.parseObject(requestJSONString);
            } catch (Exception e) {
                logMsg = "从中控子系统【接收删除生产任务】JSON转换异常";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
            JSONObject dataJsonObject = jsonObject.getJSONObject("request_data");
            if(dataJsonObject == null){
                logMsg = "从中控子系统【接收删除生产任务】未获取到请求数据";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
            JSONArray taskNoJsonArray = dataJsonObject.getJSONArray("task_nos");
            if(taskNoJsonArray == null || taskNoJsonArray.isEmpty()){
                logMsg = "从中控子系统【接收删除生产任务】生产任务编号列表为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
            Set<String> taskNoSet = new HashSet<>();
            List<String> errorMsgList = new ArrayList<>();
            for(int i = 0;i<taskNoJsonArray.size();i++){
                JSONObject taskNoJsonObject = taskNoJsonArray.getJSONObject(i);
                String taskNo = taskNoJsonObject.getString("task_no");
                if(taskNoSet.contains(taskNo)){
                    continue;
                }
                taskNoSet.add(taskNo);
                keyFieldsMap.put("TASK_NO",taskNo);
                try {
                    receiveTaskService.deleteData(null, null, taskNo,2);
                }catch (Exception e){
                    //如果 异常 为BusinessException类型，执行以下逻辑：
                    if(e instanceof BusinessException){
                        String errorMsg = "生产任务编号【"+taskNo+"】失败原因："+e.getMessage();
                        errorMsgList.add(errorMsg);
                        logMsg = "从中控子系统【接收删除生产任务】，" + e.getMessage();
                    }else{
                        keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
                        logMsg = "从中控子系统【接收删除生产任务】，删除生产任务异常";
                    }
                    log.error(logService.formatMap(logMsg, logStationNo, requestJSONString, keyFieldsMap));
                    keyFieldsMap.remove("ERROR");
                }
            }
            if(errorMsgList.size() > 0){
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(errorMsgList);
            }
        } catch (Exception e) {
                logMsg = "从中控子系统【接收删除生产任务】处理异常";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
        }finally {
            logMsg = "从中控子系统【接收删除生产任务】退出处理";
            log.debug(logService.formatMap(logMsg, logStationNo,
                    requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
        }
        return iicpResponseBody;
    }


    /**
     * 任务重发（重置任务按钮）
     *
     * @param info
     */
    @RequestMapping("/resetTask.do")
    @ResponseBody
    public String resetTask(@RequestBody  Map<String, Object> info) {
        Map<String,String> resetTask = new HashMap<>();
        try {
            resetTask = receiveTaskService.resetTask(info);
        } catch (Exception e) {
            e.printStackTrace();
            resetTask.put("code","1");
            resetTask.put("msg","该工位有正在执行的任务，不能重发任务");
            return JSONUtil.getJson(resetTask);
        }
        return JSONUtil.getJson(resetTask);
    }

    /**
     * 重置状态
     *
     * @param id
     */
    @RequestMapping("/resetsStatus.do")
    @ResponseBody
    public String resetsStatus(@RequestBody String id) {
        Map<String,String> resetTask = new HashMap<>();
        try {
            resetTask = receiveTaskService.restStatus(id);
        } catch (Exception e) {
            e.printStackTrace();
            resetTask.put("code","1");
            resetTask.put("msg","重置任务状态失败,请联系管理员!");
            return JSONUtil.getJson(resetTask);
        }
        return JSONUtil.getJson(resetTask);
    }

    @RequestMapping("/continueTask.do")
    @ResponseBody
    public String continueTask(@RequestBody Map<String,Object> map) {
        String continueTask = null;
        try {
            continueTask = receiveTaskService.continueTask(map);
        } catch (Exception e) {
            e.printStackTrace();
            return JSONUtil.getJson("继续任务失败,请联系管理员!");
        }
        return JSONUtil.getJson(continueTask);
    }

    /**
     * 查询停靠位
     *
     * @return
     */
    @RequestMapping("/findStation.do")
    @ResponseBody
    public String findStation() {
        return JSONUtil.getJson(receiveTaskService.findStation());
    }

    /**
     * 修改当前任务停靠位
     *
     * @param info
     */
    @RequestMapping("/updateStation.do")
    @ResponseBody
    public void updateStation(@RequestBody Map<String, Object> info) {
        receiveTaskService.updateStation(info);
    }

    /*
     *
     * 8.3.1.下发任务
     * */
    @RequestMapping("/service.do")
    @ResponseBody
    public IicpResponseBody autoReceiveTask(@RequestBody IicpRequestBody data) {
        IicpResponseBody responseBody = new IicpResponseBody();
        AtomicReference<String> logStationNo = new AtomicReference<>();
        logStationNo.set("TZJX");

        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        //记日志用
        String logMsg = "";
        if(data.getResend_status() == 0){
            String interfaceUrl = receiveTaskService.getInterfaceUrl("1101");
            data.setRESEND_URL(interfaceUrl);
        }
        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
        try {
            //组织响应头
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            responseBody.setResponse_time(sdf.format(new Date()));
            String request_code = data.getRequest_code();
            responseBody.setRequest_code(request_code);
            JSONObject jsonObject;
            try {
                String s = JSONObject.toJSONString(data,SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
                jsonObject = JSON.parseObject(s);
            } catch (Exception e) {
                logMsg = "从中控子系统接收【下发图纸任务】报文格式错误";
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                responseBody.setResponse_data(logMsg);
                responseBody.setStationNo1(logStationNo.get());
                return responseBody;
            }
            String str = JSON.toJSONString(data.getRequest_data());
            JSONObject json = JSON.parseObject(str);
            //获取报文内容
            JSONArray task = json.getJSONArray("tasks");
            JSONObject oldRequestData = json.getJSONObject("oldRequestData");
            if(oldRequestData != null && !oldRequestData.isEmpty()){
                requestLogString = JSON.toJSONString(oldRequestData, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
            }


            String[] task_nos = new String[task.size()];
            String casing_model = "";
            keyFieldsMap.put("REQUEST_ID",request_code);
            keyFieldsMap.put("MODULE","下发任务");
            String source = "";
            for (int i = 0; i <task.size() ; i++) {
                String task_no = task.getJSONObject(i).getString("task_no");
                casing_model = task.getJSONObject(i).getString("casing_model");
                source = task.getJSONObject(i).getString("source");

                task_nos[i] = task_no;
                if (task.size()==1){
                    keyFieldsMap.put("TASK_NO",task_no);
                }
            }
            if (task.size()>1){
                keyFieldsMap.put("TASK_NO",task_nos);
            }
            keyFieldsMap.put("CASING_MODEL",casing_model);

            logMsg = "从中控子系统接收【下发图纸任务】开始处理";
            log.info(logService.formatMap(logMsg, logStationNo.get(),"", keyFieldsMap));
            /**
             * 获取图纸来源。获取入参“data”下“request_data”下“tasks”下“source”属性值。
             * 如果“图纸来源”为“2 卓畅套料软件导出JSON图纸”，
             * 则调用“卓畅套料图（数据源为2）”的数据验证和业务处理，
             * 否则调用“其他dxf套料图和JSON图纸（有外挂）”的数据验证和业务处理。
             */
            //进行数据正确性校验
            if ("2".equals(source)){
                responseBody = receiveTaskZCService.validate(jsonObject, logStationNo, keyFieldsMap);
            }else if("3".equals(source)){
                responseBody = receiveTaskLTKService.validate(jsonObject, logStationNo, keyFieldsMap);
            } if ("4".equals(source)){
                responseBody = receiveTaskJiaqiangService.validate(jsonObject, logStationNo, keyFieldsMap);
            }else {
                responseBody = receiveTaskService.validate(jsonObject, logStationNo, keyFieldsMap);
            }

            //校验通过后
            if (!responseBody.getResponse_result().equals("0")) {
                responseBody.setStationNo1(logStationNo.get());
                return responseBody;
            }
            //进行业务处理
            if ("2".equals(source)){
                responseBody = receiveTaskZCService.process(jsonObject,logStationNo.get(),keyFieldsMap);
            }else if ("3".equals(source)){
                responseBody = receiveTaskLTKService.process(jsonObject,logStationNo.get(),keyFieldsMap);
            } else if ("4".equals(source)){
                responseBody = receiveTaskJiaqiangService.process(jsonObject,logStationNo.get(),keyFieldsMap);
            }else{
                responseBody = receiveTaskService.process(jsonObject,logStationNo.get(),keyFieldsMap);
            }

            String result = responseBody.getResponse_result();
            if("0".equals(result)){
                logMsg = "从中控子系统接收【下发图纸任务】完成处理 ";
//                keyFieldsMap.put("MODULE","下发任务，分拣码盘记录");
//                log.info(logService.formatMap(logMsg, logStationNo.get(),
//                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                receiveTaskService.writeLogInfo(logMsg,logStationNo.get(),requestLogString,responseBody,keyFieldsMap,0,100L);
            }else{
                keyFieldsMap.put("error",responseBody.getResponse_data().toString());
//                log.error(logService.formatMap(logMsg, logStationNo.get(),
//                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                String msg = "从中控子系统接收【下发图纸任务】处理出现错误";
                if (responseBody.getResponse_data()==null){
                    responseBody.setResponse_data(msg);
                }
                receiveTaskService.writeLogInfo(msg,logStationNo.get(),requestLogString,responseBody,keyFieldsMap,2,100L);
            }

            responseBody.setResponse_data(logMsg);
            responseBody.setStationNo1(logStationNo.get());
            String s = JSON.toJSONString(jsonObject.get("request_data"));
            JSONObject check_data = JSON.parseObject(s);
            boolean simulatedException = isSimulatedException(check_data);
            if (simulatedException){
                throw new Exception("模拟异常信号");
            }
        } catch (Exception e) {
            responseBody.setResponse_result(1);
            e.printStackTrace();
            responseBody.setStationNo1(logStationNo.get());
            logMsg = "从中控子系统成功接收【下发图纸任务】处理异常";
            responseBody.setResponse_data(logMsg);
            receiveTaskService.writeLogInfo(logMsg,logStationNo.get(),requestLogString,responseBody,keyFieldsMap, 2,100L,e);
        }
//        finally {
//
//            logMsg = "从中控子系统成功接收【下发图纸任务】退出处理";
//            writeLogInfo(logMsg,logStationNo.get(),requestLogString,responseBody,keyFieldsMap,0);
//        }
        return responseBody;
    }


    /**
     * 查询是否双板任务
     *
     * @param info
     */
    @RequestMapping("/findIsDoubleSteel.do")
    @ResponseBody
    public boolean findIsDoubleSteel(@RequestBody Map<String, Object> info) {
        String taskId = StringUtils.getStringValue(info.get("id"));
        return receiveTaskService.findIsDoubleSteel(taskId);
    }


    /**
     * 根据时间段删除钢板数据和图  分拣中的任务不能删
     *
     * @param map
     */
    @RequestMapping("/delDoubleData.do")
    @ResponseBody
    public String delDoubleData(@RequestBody Map<String, Object> map) {
        try {
            String id = map.get("id") == null ? "" : map.get("id").toString();
            receiveTaskService.deleteById(id);
        } catch (Exception e) {
            e.printStackTrace();
            return JSONUtil.getJson("删除任务失败,请联系管理员!");
        }
        return JSONUtil.getJson("删除任务成功!");
    }

  /**
     * 根据套料图型号查询使用该套料图的正在进行中的任务
     *
     * @param casingModel
     */
    @RequestMapping("/findByCasingModel.do")
    @ResponseBody
    public String findByCasingModel(@RequestBody String casingModel) {
       return JSONUtil.getJson(receiveTaskService.findByCasingModelAndTaskStatus(casingModel,1));
    }

    /**
     *
     * @param condition
     * @return
     */
    @RequestMapping("/findPageInfo.do")
    @ResponseBody
    public String findPageInfo(@RequestBody QueryCondition condition) {
        return receiveTaskService.findPageInfo(condition);
    }

    /**
     *  验证套料图或者标准工件是否正在被执行中任务使用
     * @param ids 套料图或者标准工件ID
     * @param type 1.套料图 2.标准工件
     * @return
     */
    @RequestMapping("/checkCasingsOrParts/{type}.do")
    @ResponseBody
    public String checkCasingsOrParts(@RequestBody String ids, @PathVariable("type") int type) {
        return receiveTaskService.checkCasingsOrParts(ids,type);
    }

    /**
     *  标准工件是否被套料图使用
     * @param ids 标准工件ID
     * @return
     */
    @RequestMapping("/checkCasingsOrParts2.do")
    @ResponseBody
    public String checkCasingsOrParts2(@RequestBody String ids) {
        return receiveTaskService.checkCasingsOrParts2(ids);
    }

//    @RequestMapping("/pausedTask.do")
//    @ResponseBody
//    public String pausedTask(@RequestBody String stationL2) {
//        LinkedHashMap<String, String> map = new LinkedHashMap<>();
//        Station stationByNo = receiveTaskService.getStationByNo(stationL2);
//        String logMsg = "人工点击【暂停任务】按钮，调用“发送结束分拣钢板信号”接口，不会给中控报工";
//        Map<String,Object> keyFieldsMap = new LinkedHashMap<>();
//        keyFieldsMap.put("STATION_NO2",stationL2);
//        keyFieldsMap.put("DETAIL", "请耐心等待视觉反馈安全信号，系统自动结束分拣任务");
//        //①　根据停靠位从“生产任务表”中查询任务状态为“1（执行中）”中的任务编号。
//        Tasks tasks = receiveTaskService.findByStationNoAndStatus(stationL2, 1);
//        keyFieldsMap.put("TASK_NO",tasks.getTask_no());
//
//        //②　根据任务号和停靠位从“已请求托盘位置未返回码盘结果表”查询数据。
//        String task_no = tasks.getTask_no();
//        List<GotPositionNotReturnResult> gotPositionNotReturnResultList = gotPositionNotReturnResultService.findByTaskNumberAndStation2(task_no, stationL2);
//        //③　“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，
//        // 根据任务编号和停靠位查询分拣状态为-1（未分拣）的数据，剔除第②步存在的工件，将剩余的工件修改为99（强制结束）。
//        Set<String> detailPalletOrStationL3 = new HashSet<>();
//        boolean hasPallet = true;
//        List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findDataByTaskAndStation2(task_no, stationL2, -1);
//        for (GotPositionNotReturnResult gotPositionNotReturnResult : gotPositionNotReturnResultList) {
//            int sort_number = gotPositionNotReturnResult.getSort_number();
//            String part_model = gotPositionNotReturnResult.getPart_model();
//            String palletPositionNo = gotPositionNotReturnResult.getPallet_position_no();
//            String palletNo = gotPositionNotReturnResult.getPallet_no();
//            String stationNo3 = gotPositionNotReturnResult.getStation_no3();
//            if(StringUtils.isNotEmpty(palletPositionNo)){
//                detailPalletOrStationL3.add(palletPositionNo+"（"+palletNo+"）");
//            }else{
//                hasPallet = false;
//                detailPalletOrStationL3.add(stationNo3);
//            }
//            for (int j = 0; j < sortingResultPartsList.size(); j++) {
//                SortingResultParts sortingResultParts = sortingResultPartsList.get(j);
//                int sortNumber = sortingResultParts.getSort_number();
//                String partModel = sortingResultParts.getPart_model();
//                if (sort_number == sortNumber && part_model.equals(partModel)) {
//                    sortingResultPartsList.remove(j);
//                    break;
//                }
//            }
//
//        }
//        // 使用Java 8+的流(Stream) API进行处理
//        String idsInSqlFormat = sortingResultPartsList.stream()
//                .map(SortingResultParts::getId) // 提取每个对象的id
//                .map(id -> "'" + id + "'")     // 将id包裹在单引号中
//                .collect(Collectors.joining(","));
//        if (!idsInSqlFormat.isEmpty()){
//            sortingResultPartsService.updateSortedStatus(idsInSqlFormat,99);
//        }
//
//        //④　如果第②步有数据首先根据第①步获取的任务编号，修改“生产任务表”中“暂停任务状态”为“1（需暂停）”。
//        if (!gotPositionNotReturnResultList.isEmpty()){
//            tasks.setAction_after_finished(4);
//            tasks.setPause_status(1);
//            receiveTaskService.save(tasks);
//            //⑤　如果第②步存在数据，则执行以下逻辑：
//            //界面提示：
//            //“托盘已码放数量不等于预码放数量，无法暂停任务。请耐心等待，工件码放完成后，自动发送结束信号。”
//            //“若长时间未暂停任务，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。”
//            String detailPalletOrStationL3Str = detailPalletOrStationL3.stream().collect(Collectors.joining(", "));
//            logMsg = "人工点击【暂停任务】按钮，托盘已码放数量≠预码放数量，无法暂停任务";
//            keyFieldsMap.put("DETAIL","请耐心等待，工件码放完成后，自动发送结束信号。若长时间未更换托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。"
//                    +"涉及到的"+(hasPallet?"托盘":"三级工位")+"："+detailPalletOrStationL3Str);
//            log.info(logService.formatMap(logMsg, stationByNo.getStationNoL1(),"", keyFieldsMap));
//
//            map.put("message","托盘已码放数量不等于预码放数量，无法暂停任务。请耐心等待，工件码放完成后，自动发送结束信号。</br>" +
//                    "若长时间未暂停任务，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。");
//            return JSONUtil.getJson(map);
//        }else {
//            log.info(logService.formatMap(logMsg, stationByNo.getStationNoL1(),"", keyFieldsMap));
//            tasks.setAction_after_finished(4);
//            tasks.setPause_status(2);
//            receiveTaskService.save(tasks);
//            //⑥　如果第②步无数据，则调用“结束分拣处理公共方法”公共方法。
//            int stationTypeL1 = stationByNo.getStationTypeL1();
//            String uuid = UUIDGenerator.getUUID();
//            startSortTaskService.endSortingDispose(task_no,stationL2, stationTypeL1,2,uuid,null,null);
//        }
//        map.put("message","暂停任务成功");
//        return JSONUtil.getJson(map);
//
//
//    }

    @RequestMapping("/pausedTask.do")
    @ResponseBody
    public String pausedTask(@RequestBody String stationL2) {
        LinkedHashMap<String, String> map = new LinkedHashMap<>();
        Station stationByNo = receiveTaskService.getStationByNo(stationL2);
        String logMsg = "人工点击【暂停任务】按钮，调用“发送结束分拣钢板信号”接口，不会给中控报工";
        Map<String,Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("STATION_NO2",stationL2);
        keyFieldsMap.put("DETAIL", "请耐心等待视觉反馈安全信号，系统自动结束分拣任务");
        //①　根据停靠位从“生产任务表”中查询任务状态为“1（执行中）”中的任务编号。
        List<Tasks> tasksList = receiveTaskService.getByStationNoAndStatus(stationL2, 1);
        if (!tasksList.isEmpty()) {
            if (tasksList.size() > 1) {
                StringBuilder task_no = new StringBuilder();
                for (int i = 0; i < tasksList.size(); i++) {
                    Tasks tasks = tasksList.get(i);
                    Integer pauseStatus = tasks.getPause_status();//暂停任务状态
                    Integer forceFinishStatus = tasks.getForce_finish_status();//强制结束任务状态
                    String startSoringFilename = tasks.getStart_soring_filename();
                    if (forceFinishStatus != 0){
                        // throw new BusinessException("code", "任务["+tasks.getTask_no()+"]的状态为需结束或已结束，不能点击暂停任务按钮。");
                        throw new BusinessException("code", "任务["+tasks.getTask_no()+"]已在结束处理中，不能暂停任务！");
                    }
                    // if (pauseStatus != 0){
                    //     throw new BusinessException("code", "正在停止["+tasks.getTask_no()+"]任务，请耐心等待返回安全标志信号。");
                    // }
                    if (StringUtils.isEmpty(startSoringFilename)){
                        Object redisValue = redisService.get("iicpWeb:"+stationL2+":underPlanningCount");
                        int underPlanningCount = redisValue==null?0:(int)redisValue;
                        if(underPlanningCount>0){
                            throw new BusinessException("code", "系统正在对托盘进行规划，请耐心等待。在此过程中，请暂时不要点击暂停任务按钮，待规划完成后即可操作。");
                        }else{
                            throw new BusinessException("code", "已向视觉发送了结束信号，请不要重复点击“暂停任务”按钮。");
                        }

                    }


                    String sub_task_no = tasks.getTask_no();
                    if (!task_no.toString().isEmpty() && !sub_task_no.isEmpty()) {
                        task_no.append(" ,").append(sub_task_no);
                    } else {
                        task_no.append(sub_task_no);
                    }

                }
                keyFieldsMap.put("TASK_NO", task_no.toString());
            } else {
                Tasks tasks = tasksList.get(0);
                Integer pauseStatus = tasks.getPause_status();//暂停任务状态
                Integer forceFinishStatus = tasks.getForce_finish_status();//强制结束任务状态
                String startSoringFilename = tasks.getStart_soring_filename();
                if (forceFinishStatus != 0){
                    // throw new BusinessException("code", "任务["+tasks.getTask_no()+"]的状态为需结束或已结束，不能点击暂停任务按钮。");
                    throw new BusinessException("code", "任务["+tasks.getTask_no()+"]已在结束处理中，不能暂停任务！");
                }
                // if (pauseStatus != 0){
                //     throw new BusinessException("code", "正在停止["+tasks.getTask_no()+"]任务，请耐心等待返回安全标志信号。");
                // }
                if (StringUtils.isEmpty(startSoringFilename)){
                    Object redisValue = redisService.get("iicpWeb:"+stationL2+":underPlanningCount");
                    int underPlanningCount = redisValue==null?0:(int)redisValue;
                    if(underPlanningCount>0){
                        throw new BusinessException("code", "系统正在对托盘进行规划，请耐心等待。在此过程中，请暂时不要点击暂停任务按钮，待规划完成后即可操作。");
                    }else{
                        throw new BusinessException("code", "已向视觉发送了结束信号，请不要重复点击“暂停任务”按钮。");
                    }

                }

                String task_no = tasks.getTask_no();
                keyFieldsMap.put("TASK_NO", task_no);
            }
        }
        boolean boo = true;
        for (Tasks tasks : tasksList) {
            //②　根据任务号和停靠位从“已请求托盘位置未返回码盘结果表”查询数据。
            String task_no = tasks.getTask_no();
            List<GotPositionNotReturnResult> gotPositionNotReturnResultList = gotPositionNotReturnResultService.findByTaskNumberAndStation2(task_no, stationL2);
            //③　“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，
            // 根据任务编号和停靠位查询分拣状态为-1（未分拣）的数据，剔除第②步存在的工件，将剩余的工件修改为99（强制结束）。
            Set<String> detailPalletOrStationL3 = new HashSet<>();
            boolean hasPallet = true;
            List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findDataByTaskAndStation2(task_no, stationL2, -1);
            for (GotPositionNotReturnResult gotPositionNotReturnResult : gotPositionNotReturnResultList) {
                int sort_number = gotPositionNotReturnResult.getSort_number();
                String part_model = gotPositionNotReturnResult.getPart_model();
                String palletPositionNo = gotPositionNotReturnResult.getPallet_position_no();
                String palletNo = gotPositionNotReturnResult.getPallet_no();
                String stationNo3 = gotPositionNotReturnResult.getStation_no3();
                if(StringUtils.isNotEmpty(palletPositionNo)){
                    detailPalletOrStationL3.add(palletPositionNo+"（"+palletNo+"）");
                }else{
                    hasPallet = false;
                    detailPalletOrStationL3.add(stationNo3);
                }
                for (int j = 0; j < sortingResultPartsList.size(); j++) {
                    SortingResultParts sortingResultParts = sortingResultPartsList.get(j);
                    int sortNumber = sortingResultParts.getSort_number();
                    String partModel = sortingResultParts.getPart_model();
                    if (sort_number == sortNumber && part_model.equals(partModel)) {
                        sortingResultPartsList.remove(j);
                        break;
                    }
                }

            }
            // 使用Java 8+的流(Stream) API进行处理
            String idsInSqlFormat = sortingResultPartsList.stream()
                    .map(SortingResultParts::getId) // 提取每个对象的id
                    .map(id -> "'" + id + "'")     // 将id包裹在单引号中
                    .collect(Collectors.joining(","));
            if (!idsInSqlFormat.isEmpty()){
                sortingResultPartsService.updateSortedStatus(idsInSqlFormat,99);
            }

            //④　如果第②步有数据首先根据第①步获取的任务编号，修改“生产任务表”中“暂停任务状态”为“1（需暂停）”。
            if (!gotPositionNotReturnResultList.isEmpty()){
                tasks.setAction_after_finished(4);
                tasks.setPause_status(1);
                receiveTaskService.save(tasks);
                //⑤　如果第②步存在数据，则执行以下逻辑：
                //界面提示：
                //“托盘已码放数量不等于预码放数量，无法暂停任务。请耐心等待，工件码放完成后，自动发送结束信号。”
                //“若长时间未暂停任务，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。”
                String detailPalletOrStationL3Str = detailPalletOrStationL3.stream().collect(Collectors.joining(", "));
                logMsg = "人工点击【暂停任务】按钮，托盘已码放数量≠预码放数量，无法暂停任务";
                keyFieldsMap.put("DETAIL","请耐心等待，工件码放完成后，自动发送结束信号。若长时间未更换托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。"
                        +"涉及到的"+(hasPallet?"托盘":"三级工位")+"："+detailPalletOrStationL3Str);
                log.info(logService.formatMap(logMsg, stationByNo.getStationNoL1(),"", keyFieldsMap));

                map.put("message","托盘已码放数量不等于预码放数量，无法暂停任务。请耐心等待，工件码放完成后，自动发送结束信号。</br>" +
                        "若长时间未暂停任务，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。");
//                return JSONUtil.getJson(map);
                boo = false;

            }else {
                // log.info(logService.formatMap(logMsg, stationByNo.getStationNoL1(),"", keyFieldsMap));
                tasks.setAction_after_finished(4);
                tasks.setPause_status(2);
                receiveTaskService.save(tasks);
                //⑥　如果第②步无数据，则调用“结束分拣处理公共方法”公共方法。
                int stationTypeL1 = stationByNo.getStationTypeL1();
                String uuid = UUIDGenerator.getUUID();

            }
        }
        if (boo){
            logMsg = "人工点击【暂停任务】按钮，调用“发送结束分拣钢板信号”接口，不会给中控报工";
            keyFieldsMap.put("DETAIL", "请耐心等待视觉反馈安全信号，系统自动结束分拣任务");
            log.info(logService.formatMap(logMsg, stationByNo.getStationNoL1(),"", keyFieldsMap));
            startSortTaskService.endSortingDispose(tasksList.get(0).getTask_no(),stationL2, stationByNo.getStationTypeL1(),2,UUIDGenerator.getUUID(),null,null);
            map.put("message","暂停任务成功");
        }
        return JSONUtil.getJson(map);


    }


    /**
     * 模拟安全信号
     * @param stationL2
     * @return
     */
    @RequestMapping("/simulationSecuritySign.do")
    @ResponseBody
    public String simulationSecuritySign(@RequestBody String stationL2) {
        return receiveTaskService.simulationSecuritySign(stationL2);
    }

    @RequestMapping("/creatTask.do")
    @ResponseBody
    public Map<String,Object> creatTask(@RequestBody JSONObject requestData) {

            Map<String, Object> map = new HashMap<>();
            String task_no = requestData.getString("task_no");
            String casing_model = requestData.getString("casing_model");
            String station_no = requestData.getString("station_no");
            JSONObject otherAttributeNamesBySysCode = requestData.getJSONObject("otherAttributeNamesBySysCode");
            Boolean isCreatTaskNow = requestData.getBoolean("isCreatTaskNow");
            //①　验证“套料图型号”的正确性。
            // 根据输入的套料图型号，从“套料图表”获取数据，
            // 如果数据未获取到，提示“套料图型号不存在，请输入正确的套料图型号”
            // 如果“图纸状态”为“-1待解析”或“0：解析配置中”或“1：解析配置失败”，
            // 则提示“套料图状态不为解析成功，不能创建任务”。
            // 如果工位类型为“切割前打码”，并且套料图的“打码位置配置状态”为“0：配置中”或“1：配置失败”，提示“套料图打码位置配置状态不为配置成功，不能创建任务”。

            Casings casings = casingService.findByID(casing_model);
            if (casings == null) {
                map.put("message", "套料图型号不存在，请输入正确的套料图型号");
                map.put("code", 1);
                return map;
            }
            int status = casings.getStatus();
            if (status == -1 || status == 0 || status == 1) {
                map.put("message", "套料图状态不为解析成功，不能创建任务");
                map.put("code", 1);
                return map;
            }
            Station stationByNo = casingService.getStationByNo(station_no);
            int stationType = stationByNo.getStationTypeL1();
            int codingStatus = casings.getCoding_status();
            if (stationType == Global.stationType_1601 && (codingStatus == 0 || codingStatus == 1)) {
                map.put("message", "套料图打码位置配置状态不为配置成功，不能创建任务");
                map.put("code", 1);
                return map;
            }

            //②　如果“任务编号”已存在，则提示“任务编号已存在，请重新输入”。
            Tasks tasks = receiveTaskService.findByID(task_no);
            if (tasks != null) {
                map.put("message", "任务编号已存在，请重新输入");
                map.put("code", 1);
                return map;
            }
        try {
            //后端将“套料图表”的信息拷贝到“生产任务表”，任务状态为“-1 已下发”，
            Tasks tasksNew = new Tasks();
            tasksNew.setId(task_no);
            tasksNew.setCasing_model(casing_model);
            tasksNew.setTask_no(task_no);
            tasksNew.setTask_status(-1);
            tasksNew.setStatus(casings.getStatus());
            // tasksNew.setSub_task_no(task_no);
            //（强制）结束任务状态	force_finish_status	int	0：默认，1：需结束，2：已结束
            tasksNew.setForce_finish_status(0);
            //强制报工状态	report_status	int	0：默认，1：需报工，2：已报工
            tasksNew.setReport_status(0);
            //暂停任务状态	pause_status	int	0：默认，1：需暂停，2：已暂停
            tasksNew.setPause_status(0);
            //完成整张钢板报工状态	finish_status	int	0未报工（初始值）、1已报工
            tasksNew.setFinish_status(0);
            //结束任务后处理	action_after_finished	int	0 默认，1报工，2同时步进，3 切换工位，4 结束视觉任务，不报工中控
            tasksNew.setAction_after_finished(0);
            //钢板材质	steel_material	varchar(40)
            tasksNew.setSteel_material(casings.getSteel_material());
            //钢板长度	steel_length	double	单位毫米
            tasksNew.setSteel_length(casings.getSteel_length());
            //钢板宽度	steel_width	double
            tasksNew.setSteel_width(casings.getSteel_width());
            //钢板厚度	steel_thickness	double
            tasksNew.setSteel_thickness(casings.getSteel_thickness());
            //钢板利用率	steel_utilization	varchar(10)	可空
            tasksNew.setSteel_utilization(casings.getSteel_utilization());
            //套料图号	casing_no	varchar(40)	可空
            //是否自动分拣工件	auto_sorting	int	1：自动分拣，默认值
            tasksNew.setAuto_sorting(1);//0：手动分拣
            //二级工位编号	station_no	varchar(40)	二级（分拣/配盘合盘）工位编号 对于配盘合盘，为初始二级工位编号，中控下发任务时如果有，则赋值。否则在钢板就位时更新
            tasksNew.setStation_no(station_no);
            //任务类型	task_type	int	0:分拣任务，1配盘任务，2合盘任务
            tasksNew.setTask_type(0);
            //其它属性	others	varchar(4000)	以下字段从接口others属性中获取
            tasksNew.setOthers(casings.getOthers());
            tasksNew.setFeedback_successful(1);
            receiveTaskService.save(tasksNew);
            // 将“套料图工件表”的信息拷贝到“生产任务子表”。
            List<CasingPart> casingPartList = casingPartService.findByCasingId(casing_model);
            // 其中图形码内容和明码内容，如果包含“{taskNo}”的需要替换为任务编号；如果包含“{partNo}”的需要替换为工件编号。
            for (int i = 0; i < casingPartList.size(); i++) {
                CasingPart casingPart = casingPartList.get(i);
                JSONObject jsonObject = JSON.parseObject(casingPart.getOthers());
                jsonObject.put("otherAttributeNamesBySysCode", otherAttributeNamesBySysCode);
                String others = JSONObject.toJSONString(jsonObject);
                TaskParts taskParts = new TaskParts();
                //生产任务ID	task_id	varchar(40)
                taskParts.setTask_id(task_no);
                //中控记录行号	ccs_line_no	varchar(4)	与套料图工件表中的字段对应
                taskParts.setCcs_line_no(casingPart.getCcs_line_no());
                //同工件形状组名	part_group_name	varchar(40)	工件形状相同，为不同的机型或加工工艺设置不同的工件型号时，必须提供该字段。看作相同工件形状，不同外部工件型号的内部工件型号。
//            taskParts.setPart_group_name(casingPart.getPart_group_name());
                //中控工件型号	ccs_part_model	varchar(40)	中控提供的工件型号 使用“同工件形状组名”或“外部工件型号”确定提供给套料图工件的“外部工件型号”
                taskParts.setCcs_part_model(casingPart.getExternal_part_model());
                //工件型号	part_model	varchar(40)	内部工件型号
                taskParts.setPart_model(casingPart.getPart_model());
                //工件SN	part_no	varchar(40)
                taskParts.setPart_no(casingPart.getPart_no());
                //工件图纸路径	part_url	String	原始图纸路径
                taskParts.setPart_url(casingPart.getImage_path());
                int sort_number = casingPart.getSort_number();
                //图形码内容(例如二维码打码内容)	graph_code_content	varchar(200)
                // 如果系统参数“是否使用中控打码内容”为1，则在下发任务接口处理中需要保存到该字段，根据套料图工件更新子表时不更新该信息。
                String graphCodeContent = casingPart.getGraph_code_content();
                if (graphCodeContent.contains("{taskNo}")) {
                    graphCodeContent = graphCodeContent.replace("{taskNo}", task_no);
                }
                if (graphCodeContent.contains("{partNo}")) {
                    graphCodeContent = graphCodeContent.replace("{partNo}", casingPart.getPart_no());
                }
                if (graphCodeContent.contains("{sortNumber}")) {
                    graphCodeContent = graphCodeContent.replace("{sortNumber}", sort_number + "");
                }
                Set<String> set = otherAttributeNamesBySysCode.keySet();
                for (String s : set) {
                    String string = otherAttributeNamesBySysCode.getString(s);
                    if (graphCodeContent.contains("{" + s + "}")) {
                        graphCodeContent = graphCodeContent.replace("{" + s + "}", string);
                    }
                }
                while (graphCodeContent.contains("{")) {
                    int starting = graphCodeContent.indexOf("{");
                    int end = graphCodeContent.indexOf("}");
                    String sub = graphCodeContent.substring(starting, end + 1);
                    graphCodeContent = graphCodeContent.replace(sub, "");
                }
                taskParts.setGraph_code_content(graphCodeContent);
                //如果为0，则根据根据套料图工件更新子表时更新该信息。
                //明码内容	plain_code_content	v archar(200)
                String plainCodeContent = casingPart.getPlain_code_content();
                if (plainCodeContent.contains("{taskNo}")) {
                    plainCodeContent = plainCodeContent.replace("{taskNo}", task_no);
                }
                if (plainCodeContent.contains("{partNo}")) {
                    plainCodeContent = plainCodeContent.replace("{partNo}", casingPart.getPart_no());
                }
                if (plainCodeContent.contains("{sortNumber}")) {
                    plainCodeContent = plainCodeContent.replace("{sortNumber}", sort_number + "");
                }
                for (String s : set) {
                    String string = otherAttributeNamesBySysCode.getString(s);
                    if (plainCodeContent.contains("{" + s + "}")) {
                        plainCodeContent = plainCodeContent.replace("{" + s + "}", string);
                    }
                }
                while (plainCodeContent.contains("{")) {
                    int starting = plainCodeContent.indexOf("{");
                    int end = plainCodeContent.indexOf("}");
                    String sub = plainCodeContent.substring(starting, end + 1);
                    plainCodeContent = plainCodeContent.replace(sub, "");
                }
                taskParts.setPlain_code_content(plainCodeContent);
                //
                //工件序号	sort_number	int
                taskParts.setSort_number(sort_number);
                //工件型号数量	part_model_qty	int
                //工件长度（mm）	part_lenth	double
                taskParts.setPart_lenth(casingPart.getPart_length());
                //工件宽度(mm)	part_width	double
                taskParts.setPart_width(casingPart.getPart_width());
                //工件厚度	part_thickness	double	单位为毫米,存在小数情况。
                taskParts.setPart_thickness(casingPart.getPart_thickness());
                //工件重量	part_weight	double	单位kg
                taskParts.setPart_weight(casingPart.getPart_weight());
                //工件尺寸类型编号	size_type_no	int
                taskParts.setSize_type_no(casingPart.getSize_type_no());
                //工件尺寸类型id	size_type_id	varchar(40)	工件尺寸类型表id
                taskParts.setSize_type_id(casingPart.getSize_type_id());
                //工艺路线	process_route	varchar(40)
                taskParts.setProcess_route(casingPart.getProcess_route());
                //机型	machine_type	varchar(40)
                taskParts.setMachine_type(casingPart.getMachine_type());
                //工件流向	part_flow	varchar(500)
                taskParts.setPart_flow(casingPart.getPart_flow());
                //是否自动分拣工件	auto_sorting	int	1：自动分拣，默认值  0：手动分拣 对于过大或过小的件可以不进行机器人或桁架自动分拣
                taskParts.setAuto_sorting(casingPart.getAuto_sorting());
                //基于工件的打码位置中心点X坐标	code_x_part	double	单位mm
//            taskParts.setCode_x_part(casingPart.getCode_x_part());
                //基于工件的打码位置中心点Y坐标	code_y_part	double	单位mm

                //打码位置配置状态	coding_status	int	-1 无需配置，0：配置中，1：配置失败，2：配置成功
                taskParts.setCoding_status(casingPart.getCoding_status());
                //
                //是否已人工分拣	manual_sorted	int	0:否，1：是
//            taskParts.setManual_sorted(casingPart.getManual_sorted());
                //是否已下发打码内容	sent_content	int	0:未发送，1：已发送
                //打码结果	coding_result	int	-1未打码，0打码失败，1打码成功，2异常报警、3.配置打码失败、4无需打码，98自动强制结束、99手动强制结束
                taskParts.setCoding_result(-1);
                //其它属性	others	varchar(4000)
                taskParts.setOthers(others);
                receiveTaskPartsService.save(taskParts);
            }
            // 如果勾选了“立即执行任务”，则组织报文调用“StartSortTaskController”类的“startSortTask”方法。
            if (isCreatTaskNow) {
                IicpRequestBody iicpRequestBody = new IicpRequestBody();
                iicpRequestBody.setRequest_code(UUIDGenerator.getUUID());
                iicpRequestBody.setRequest_name("手动创建任务");
                iicpRequestBody.setRequest_time(DateUtils.getCurrentYYYYMMDDHHMMSS());
                //request_data	JSON Object
                //	task_no	String		任务号(唯一)
                //	casing_model	String		套料图型号
                //	station_no	String		二级工位编号(停靠位)
                //	position_type	Int	Y	钢板工件定位方式。1巡边盲抓、2单工件定位抓取。
                //注：如果不需要，不提供该属性。
                //	offset_x	Double	Y	X偏移量（盲抓时使用，可从切割机获取巡边数据）
                //	offset_y	Double	Y	Y偏移量（盲抓时使用，可从切割机获取巡边数据）
                //	offset_angle	Double	Y	角度偏移量，顺时针为正，逆时针为负。（盲抓时使用，可从切割机获取巡边数据）
                JSONObject request_data = new JSONObject();
                request_data.put("task_no", task_no);
                request_data.put("casing_model", casing_model);
                request_data.put("station_no", station_no);
//            request_data.put("position_type",position_type);
                iicpRequestBody.setRequest_data(request_data);
                IicpResponseBody iicpResponseBody = startSortTaskController.startSortTask(iicpRequestBody);
                if ("0".equals(iicpResponseBody.getResponse_result())) {
                    map.put("message", "创建任务成功");
                    map.put("code", 0);
                    return map;
                } else {
                    map.put("message", iicpResponseBody.getResponse_data());
                    map.put("code", 1);
                    return map;
                }
            }
            map.put("message", "创建任务成功");
            map.put("code", 0);
            return map;
        }catch (Exception e){

            e.printStackTrace();

            String logMsg = "点击手动创建任务报错";
            Map<String,Object> keyFieldsMap = new LinkedHashMap<>();
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap(logMsg,stationByNo.getStationNoL1(),"",keyFieldsMap));
            map.put("message", "内部服务器错误,请联系管理员！");
            map.put("code", 1);
            return map;
        }
    }

    @RequestMapping("/demo.do")
    @ResponseBody
    public void demo() {
        /**
         * 读取指定文件中的字符串
         */
        try {
            String plainCodeContent = FileUtils.readFileToString(new File("D:\\vision\\A\\Temp.json"), "utf-8");
            LocalJsonCasingFormat4Service localJsonCasingFormat4Service = BeanUtil.getBean(LocalJsonCasingFormat4Service.class);
            localJsonCasingFormat4Service.createNewJsonFile(plainCodeContent, "D:\\vision\\B\\Temp.json");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

}
