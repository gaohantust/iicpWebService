package com.tjpd.sortingMatching.ccs.receiveTask.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.ccs.plc.receiveLocalCasing.LocalJsonCasingFormat2Service;
import com.tjpd.sortingMatching.ccs.plc.receiveLocalCasing.LocalJsonCasingFormat3Service;
import com.tjpd.sortingMatching.ccs.receiveTask.dao.ReceiveTaskDao;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.taskAnalysisResult.controller.TaskAnalysisResultController;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
@Service
public class ReceiveTaskLTKService extends BaseService<Tasks> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveTaskLTKService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private ReceiveTaskDao receiveTaskDao;//生产任务表
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private LocalJsonCasingFormat3Service localJsonCasingFormat3Service;
    @Autowired
    private TaskAnalysisResultController taskAnalysisResultController;

    @Override
    public BaseDao<Tasks> getDao() {
        return receiveTaskDao;
    }

    /**
     * 方法名称：validate(JSONObject jsonObject,AtomicReference stationNo,LinkedHashMap<String, Object> keyFieldsMap)
     * 入参：JSONObject 主方法RequestBody转换后的对象；stationNo 一级工位；keyFieldsMap 关键字
     * 返回值：ResponseBody
     */
    public IicpResponseBody validate(JSONObject data, AtomicReference<String> logStationNo, Map<String, Object> keyFieldsMap) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = StringUtils.getStringValue(data.get("request_code"));
        responseBody.setRequest_code(request_code);
        String logMsg = "";
        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
        //转换json对象
        String s = JSON.toJSONString(data.get("request_data"));
        JSONObject jsonObject = JSON.parseObject(s);

        //获取原始报文内容
        JSONObject oldRequestData = jsonObject.getJSONObject("oldRequestData");
        if(oldRequestData != null && !oldRequestData.isEmpty()){
            requestLogString = JSON.toJSONString(oldRequestData, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
            jsonObject.remove("oldRequestData");
        }

        //获取报文内容
        JSONArray task = jsonObject.getJSONArray("tasks");
        //（2）验证“任务列表”是否为空。如果为空，则提示“从中控子系统接收【下发图纸任务】任务列表（tasks）不能为空”
        if (task == null || task.size() == 0) {
            logMsg = "从中控子系统接收【下发图纸任务】任务列表（tasks）不能为空";
            responseBody.setResponse_result(1);
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(),
                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
            return responseBody;
        }
        //（1）验证“任务列表”是否超过2张钢板。判断任务列表中的数量，如果超过两张，提示“从中控子系统接收【下发图纸任务】只能为单板或双板任务”。
        if (task.size() > 2) {
            logMsg = "从中控子系统接收【下发图纸任务】只能为单板或双板任务";
            responseBody.setResponse_result(1);
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(),
                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
            return responseBody;
        }
        //（3）验证“任务编号”是否为空。如果为空，则提示“从中控子系统接收【下发图纸任务】任务编号（task_no）不能为空”。
        String task_group_no = jsonObject.getString("task_group_no");//任务组编号
        if (task.size() == 2) {
            //如果是双板，则验证任务组编号是否为空，如果为空，则提示“从中控子系统接收【下发图纸任务】任务组编号不能为空”
            if (StringUtils.isEmpty(task_group_no)) {
                logMsg = "从中控子系统接收【下发图纸任务】双板任务的任务组编号（task_group_no）不能为空";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            }
            String casing_model0 = task.getJSONObject(0).getString("casing_model");
            String casing_model1 = task.getJSONObject(1).getString("casing_model");
            //判断两张钢板的套料图型号是否一致，如果不一致，则提示“从中控子系统接收【下发图纸任务】双板任务仅能使用相同的套料图型号”
            if (!casing_model0.equals(casing_model1)) {
                logMsg = "从中控子系统接收【下发图纸任务】双板任务仅能使用相同的套料图型号";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            }

            //获取已存在的任务记录。根据任务组编号从“生产任务表”查询任务记录
            List<Map<String, Object>> taskList = receiveTaskService.findTaskByTaskGroupNo(task_group_no);

            /*判断“数据库已存在的任务编号列表”和“当前子任务编号列表”存在相同的任务编号，也存在不同的任务编号，
            则提示“从中控子系统接收【下发图纸任务】任务{A}已存在双板任务{相同的任务编号}中存在，不能再次下发为新的双板任务”。*/
            String task_no0 = task.getJSONObject(0).getString("task_no");
            String task_no1 = task.getJSONObject(1).getString("task_no");

            StringBuilder sub_task_no = new StringBuilder();
            String task_no = "";
            if (taskList.size() == 2) {//如果数据库存在该任务组号的双板任务
                for (int i = 0; i < taskList.size(); i++) {
                    task_no = StringUtils.getStringValue(taskList.get(i).get("task_no"));
                    sub_task_no.append(taskList.get(i).get("task_no")).append(",");
                }
                if (sub_task_no.indexOf(task_no0) != -1) {
                    if (sub_task_no.indexOf(task_no1) == -1) { //两条子任务，子任务1数据库存在，子任务2不存在
                        logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
                        keyFieldsMap.put("ERROR", "任务" + task_no0 + "已在双板任务" + task_no + "中存在，不能再次下发为新的双板任务");
                        responseBody.setResponse_result(1);
                        responseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo.get(),
                                requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                        return responseBody;
                    }
                } else if (sub_task_no.indexOf(task_no0) == -1) {
                    if (sub_task_no.indexOf(task_no1) == -1) {      //两条子任务在数据库都不存在
                        logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
                        keyFieldsMap.put("ERROR", "已有双板任务" + task_no + "（子任务编号" + task_no0 + "，子任务编号" + task_no1 + "），如需再次下发该双板任务，子任务应与上次下发的一致");
                        responseBody.setResponse_result(1);
                        responseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo.get(),
                                requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                        return responseBody;
                    } else {     //两条子任务，子任务1数据库不存在，子任务2存在
                        logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
                        keyFieldsMap.put("ERROR", "任务" + task_no1 + "已在双板任务" + task_no + "中存在，不能再次下发为新的双板任务");
                        responseBody.setResponse_result(1);
                        responseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo.get(),
                                requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                        return responseBody;

                    }
                }
            }
            //查询子任务号等于task_no0或task_no1的任务
            Tasks bySubTaskNo0 = receiveTaskService.findBySubTaskNo(task_no0);
            Tasks bySubTaskNo1 = receiveTaskService.findBySubTaskNo(task_no1);
            //两个子任务编号查出1条报错提示
            if (bySubTaskNo0 != null && bySubTaskNo1 == null) {
                logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
                keyFieldsMap.put("ERROR", "任务" + task_no0 + "已下发为单板任务，不能再次下发为双板任务");
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            } else if (bySubTaskNo0 == null && bySubTaskNo1 != null) {
                logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
                keyFieldsMap.put("ERROR", "任务" + task_no1 + "已下发为单板任务，不能再次下发为双板任务");
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            } else if (bySubTaskNo0 != null && bySubTaskNo1 != null) {
                //如果数据库存在两条
                if (bySubTaskNo0.getTask_no().equals(bySubTaskNo1.getTask_no())
                        && !bySubTaskNo0.getTask_no().equals(task_group_no)) {

                    logMsg = "从中控子系统接收【下发图纸任务】该任务曾经下发，本次与上次任务不匹配";
                    keyFieldsMap.put("ERROR", "任务编号【" + task_no0 + "," + task_no1 + "】已在其他双板任务中存在，不能再次下发");
                    responseBody.setResponse_result(1);
                    responseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo.get(),
                            requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                    return responseBody;
                }
            }


        } else if (task.size() == 1) {
            //校验-下发单板任务任务组编号和任务编号应一致
            if (StringUtils.isNotEmpty(task_group_no)) {
                String task_no = task.getJSONObject(0).getString("task_no");
                if (StringUtils.isNotEmpty(task_no) && !task_group_no.equals(task_no)) {
                    logMsg = "从中控子系统接收【下发图纸任务】任务为单板，任务编号（task_no）与任务组编号（task_group_no）应一致";
                    responseBody.setResponse_result(1);
                    responseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo.get(),
                            requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                    return responseBody;
                }
            }
        }
        //TODO 删除验证 （4）验证“套料图型号”是否为空。如果为空，则提示“从中控子系统接收【下发图纸任务】套料图型号（casing_model）不能为空”。
        //（5）验证”套料图下载文件路径“是否为空。如果为空，则提示“从中控子系统接收【下发图纸任务】套料图文件下载路径（casing_url）不能为空”。
        //（6）从【生产任务表】中查询出该“任务编号”并且任务状态不等于-1时，则提示“从中控子系统接收【下发图纸任务】任务编号（task_no）已存在，且任务正在进行中”。
        JSONObject taskObject;
        String task_no;
        String casing_model;
        String casing_url;
        for (int i = 0; i < task.size(); i++) {
            taskObject = task.getJSONObject(i);
            task_no = taskObject.getString("task_no");
            casing_url = taskObject.getString("casing_url");
            if (StringUtils.isEmpty(task_no)) {
                logMsg = "从中控子系统接收【下发图纸任务】任务编号（task_no）不能为空";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            }
            if (StringUtils.isEmpty(casing_url)) {
                logMsg = "从中控子系统接收【下发图纸任务】套料图文件下载路径（casing_url）不能为空";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            }
            Tasks tasks = this.findByField("task_no", task_no);
            if (tasks != null && tasks.getTask_status() != -1) {
                logMsg = "从中控子系统接收【下发图纸任务】任务编号（task_no）已存在";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            }

        }
        responseBody.setResponse_result(0);
        return responseBody;
    }

    public IicpResponseBody process(JSONObject data, String logStationNo, Map<String, Object> keyFieldsMap) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = StringUtils.getStringValue(data.get("request_code"));
        responseBody.setRequest_code(request_code);
        //记日志用
        String logMsg = "";
        //下发套料图路径
        String monitorCenterUrl = getParam("monitor_center_url");
        String postUrl = monitorCenterUrl + "/iicp/drawing/issueCasing";
        String s = JSON.toJSONString(data.get("request_data"));
        JSONObject jsonObject = JSON.parseObject(s);
        //获取报文内容
        JSONArray task = jsonObject.getJSONArray("tasks");
        String task_group_no = jsonObject.getString("task_group_no");
        //(一)处理业务逻辑
        for (int i = 0; i < task.size(); i++) {
            JSONObject taskObject = task.getJSONObject(i);
            String task_no = taskObject.getString("task_no");
            Integer steelDegrees = taskObject.getInteger("steelDegrees")==null?taskObject.getInteger("steel_degrees"):taskObject.getInteger("steelDegrees");
            //(1)获取“JSON文件内容”。根据入参的“套料图文件下载路径”获取JSON文件内容。
            String casing_url = taskObject.getString("casing_url");//这个是http路径
            JSONObject json = PostUtil.fetchJson(casing_url);
            if (json == null) {
                responseBody.setResponse_result(1);
                logMsg = "从中控子系统成功接收【下发图纸任务】从套料图下载路径" + casing_url + "获取套料图失败";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return responseBody;
            }
            //(2)获取“文件名称”。根据入参的“套料图文件下载路径”截取文件名称。
            String fileName = casing_url.substring(casing_url.lastIndexOf("/") + 1);
            //(3)生成“新文件的路径”。“D:\website\shareFiles\”+{系统代码}+“\temp\”+“文件名称”+“.json”。
            String newFilePath = "D:\\website\\shareFiles\\" + getParam("sys_code") + "\\temp\\" + fileName ;
            //(4)获取“JSON文件中的套料图工件列表”和套料图型号和钢板厚度。
            // 根据“JSON文件内容”调用“LocalJsonCasingFormat2Service”类的“getPartList”方法，
            Map<String, Object> partMap = localJsonCasingFormat3Service.getPartList(json.toJSONString());
            // 其中返回值的“套料图工件列表”为“JSON文件中的套料图工件列表”，
            Object partsList = partMap.get("parts");

            boolean flag = partMap.containsKey("flag");
            if (flag) {
                responseBody.setResponse_result(1);
                logMsg = "从中控子系统成功接收【下发图纸任务】读取json内容异常，请检查json文件内容是否符合要求！";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return responseBody;
            }
            //⑤　验证“套料图工件列表”是否为空，
            // 如果“套料图工件列表”为空，
            // 则记录错误日志“套料图目录中不存在工件图纸文件”，组织“返回值变量（其中flag=false）”并返回。
            if (partsList == null) {
                responseBody.setResponse_result(1);
                logMsg = "从中控子系统成功接收【下发图纸任务】获取到的工件列表为空";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return responseBody;
            }
            // 如果入参的套料图型号为空，则通过获取的套料图型号给入参的套料图型号重新赋值，
            String casing_model = StringUtils.getStringValue(taskObject.getString("casing_model"));
            String material = StringUtils.getStringValue(partMap.get("material"));
            String steelMaterial = taskObject.getString("steel_material");
            if (StringUtils.isEmpty(casing_model)) {
                casing_model = StringUtils.getStringValue(partMap.get("casing_model"));
                taskObject.put("casing_model", casing_model);
            }
            // 如果入参的钢板厚度为空，则通过获取的钢板厚度给入参的钢板厚度重新赋值。
            String steelThickness = taskObject.getString("steel_thickness");
            String steel_thicknessjson = StringUtils.getStringValue(partMap.get("steel_thickness"));
            if (StringUtils.isEmpty(steelThickness)) {
                steelThickness = steel_thicknessjson;
            }
            if (!steelThickness.equals(steel_thicknessjson)){
                steelThickness = steel_thicknessjson;
            }
            if (StringUtils.isEmpty(steelMaterial)){
                steelMaterial = material;
            }
            Double steel_thickness = Double.parseDouble(steelThickness);
            //(5)如果“套料图型号”为空，将任务编号赋值给“套料图型号”。
            if (StringUtils.isEmpty(casing_model)) {
                casing_model = task_no;
                taskObject.put("casing_model", casing_model);
            }
            //(6)调用“生成转换后的新json文件”。
            // 调用“LocalJsonCasingFormat2Service”的“createNewJsonFile”子方法
            // ，入参为“JSON文件内容”、“新文件路径”。如果返回值为“false”，则记录错误日志，结束处理。
            if (!localJsonCasingFormat3Service.createNewJsonFile(json.toJSONString(), newFilePath)) {
                responseBody.setResponse_result(1);
                logMsg = "从中控子系统成功接收【下发图纸任务】生成转换后的新json文件失败";
                responseBody.setResponse_result(1);
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return responseBody;
            }
            //(7)遍历入参的任务列表，执行以下逻辑：
            //①　处理当前任务报文的“工件列表”。
            //A.获取“报文中的工件列表”
            JSONArray partsJsonArray = taskObject.getJSONArray("parts");
            Integer partListType = taskObject.getInteger("part_list_type");//工件列表类型 1：工件列表  2：工件型号列表，3：工件和工件型号混合列表  默认为1  注：如果为3，需要把混合列表中的工件型号的根据数量拆成工件列表
            //B.如果“报文中的工件列表”为空，则将“JSON文件中的套料图工件列表”添加到当前任务的工件列表中。
            //C.如果“报文中的工件列表”不为空，则执行以下逻辑：

            if (partsJsonArray!=null&&partsJsonArray.size() > 0) {
                JSONArray jsonArray = new JSONArray();
                int index = 1;
                for (int k = 0; k < partsJsonArray.size(); k++) {
                    JSONObject partObject = partsJsonArray.getJSONObject(k);
                    String graphCodeContent = partObject.getString("graph_code_content");
                    index = index+k;
                    //如果“工件列表类型”为“1 工件列表”，则执行以下逻辑：
                    if (partListType == 1) {
                        //如果“报文中的工件列表”的长度和“JSON文件中的套料图工件列表”的长度不一致，则提示“从中控子系统接收【下发图纸任务】报文工件数量和图纸文件中工件数量不一致”，结束处理。
                        List<Map<String, Object>> mapList = (List<Map<String, Object>>) partsList;
                        if (partsJsonArray.size() != mapList.size()){
                            responseBody.setResponse_result(1);
                            logMsg = "从中控子系统接收【下发图纸任务】报文工件数量和图纸文件中工件数量不一致";
                            responseBody.setResponse_result(1);
                            responseBody.setResponse_data(logMsg);
                            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                            return responseBody;
                        }

                        //。如果当前报文的“图形码内容”为空，则根据当前工件索引从“JSON文件中的套料图工件列表”获取对应工件索引的“图形码内容”并赋值。
                        if (StringUtils.isEmpty(graphCodeContent)){
                            Map<String, Object> map = mapList.get(k);
                            partObject.put("graph_code_content",StringUtils.getStringValue(map.get("graphCodeContent")));
                        }

                        partObject.put("css_line_no",index);
                        jsonArray.add(partObject);
                    }
                    if (partListType == 2||partListType == 3) {
                        Integer partNum = partObject.getInteger("part_num");
                        for (int j = 0; j < partNum; j++) {
                            index = index+j;
                            JSONObject part = new JSONObject();
                            //深拷贝partObject的值到part
                            String jsonString = partObject.toJSONString();
                            part = JSONObject.parseObject(jsonString);
                            part.put("css_line_no",index);
                            part.put("part_num",1);
                        }
                    }
                }
                //如果“工件列表类型”为“1 工件列表”，根
                // 据中控记录行号为工件列表索引，将“JSON文件中的套料图工件列表”工件的属性赋值给当前任务报文的“工件列表”。
                //如果“工件列表类型”为“2
                // 工件型号列表”，根据首先工件数量拆成单个工件
                // ，然后将“JSON文件中的套料图工件列表”工件的属性赋值给根据工件数量拆分后的“工件列表”，最后修改“工件列表类型”为“1 工件列表”。
                //如果“工件列表类型”为“3 工
                // 件和工件型号混合列表”，则首先根据工件数量拆成单个工件，
                // 然后将“JSON文件中的套料图工件列表”工件的属性赋值给根据工件数量拆分后的“工件列表”，最后修改“工件列表类型”为“1 工件列表”。

            }else {
                partsJsonArray = new JSONArray();
                partsJsonArray.addAll((List) partsList);

                taskObject.put("parts", partsJsonArray);
            }
            taskObject.put("part_list_type", 1);
            //②　组织报文，调用《分拣子系统数据接口中的“2.3.下发套料图”》接口进行异步解析。其中入参为：
            JSONObject request = new JSONObject();
            //“请求报文ID”：入参的request_code。
            request.put("requestId", request_code);
            //“套料图型号”：当前任务报文的套料图型号。
            request.put("casingModel", casing_model);
            //“钢板材质”：当前任务报文的钢板材质。
            request.put("steelMaterial", steelMaterial);
            //“钢板长度”：当前任务报文的钢板长度。
            double steelLength = taskObject.getDoubleValue("steel_length");
            double steelWidth = taskObject.getDoubleValue("steel_width");
            request.put("steelLength", steelLength);
            //“钢板宽度”：当前任务报文的钢板宽度。
            request.put("steelWidth", steelWidth);
            //“钢板厚度”：当前任务报文的钢板厚度。
            request.put("steelThickness", steel_thickness);
            //“套料图文件路径”：上面获取的“新文件的路径”。
            request.put("casingUrl", newFilePath);
            //"钢板顺时针旋转角度"
            request.put("steelDegrees", steelDegrees == null?0:steelDegrees);
            //“调用接口图纸来源”：3。
            request.put("source", 3);
            //“任务编号”：当前任务报文的任务编号。
            request.put("taskNo", taskObject.getString("task_no"));
            //套料图其它扩展字段
            String others1 = taskObject.getString("others");
            if (StringUtils.isNotEmpty(others1)) {
                Map<String, Object> others = JSONObject.parseObject(others1, Map.class);
                request.put("others", others);
            }
            //“工件信息列表”：处理当前任务报文的“工件列表”。

            LinkedList<Map<String, Object>> partList = new LinkedList<>();
            for (int k = 0; k < partsJsonArray.size(); k++) {
                JSONObject object = partsJsonArray.getJSONObject(k);
                //转成Map<String,Object>
                Map<String, Object> map = JSON.toJavaObject(object, Map.class);
                //
                Map<String, Object> stringStringMap = ReceiveTaskService.convertKeysToCamelCase(map);
                partList.add(stringStringMap);

            }
            request.put("parts", partList);

            log.info(logService.formatMap("开始调用“下发套料图”接口", "TZJX", null,keyFieldsMap));


            Map<String,Object> returnMap = null;
            try {
                returnMap = PostUtil.sendPost("",postUrl, JSON.toJSONString(request,SerializerFeature.WriteMapNullValue));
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
                    log.info(logService.formatMap(logMsg, "TZJX",  JSON.toJSONString(request,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(returnMap), keyFieldsMap));


                    //④　调用“生成任务数据处理”的“ceeateTask”方法。
                    receiveTaskService.createTask(jsonObject,request_code,logStationNo);

                }else {
                    keyFieldsMap.put("ERROR",message);
                    logMsg = "完成调用“下发套料图”接口,接口返回处理错误";
                    log.debug(logService.formatMap(logMsg, "TZJX", JSON.toJSONString(request,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(returnMap), keyFieldsMap));
                    responseBody.setResponse_result(1);
                    responseBody.setResponse_data(message);
                    // ，调用“反馈任务解析结果”结束处理。如果返回code为0或1时，表示调用成功。
                    //调用图纸解析模块失败，没调起来 调用“反馈套料图解析结果”
                    //组织响应数据
                    Map<String, Object> receiveMap = new HashMap<>();
                    receiveMap.put("requestId", request_code);
                    receiveMap.put("task_no", task_no);
                    receiveMap.put("casingModel", casing_model);
                    receiveMap.put("result", 2);
                    receiveMap.put("code", 1);
                    receiveMap.put("source", 2);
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
        logMsg = "从中控子系统成功接收【下发图纸任务】";
        responseBody.setResponse_result(0);
        responseBody.setResponse_data(logMsg);
        //log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
        return responseBody;
    }
}
