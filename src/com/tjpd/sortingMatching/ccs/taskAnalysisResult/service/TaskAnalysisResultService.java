package com.tjpd.sortingMatching.ccs.taskAnalysisResult.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.coding.casingPartCodings.domain.CasingPartCodings;
import com.tjpd.coding.casingPartCodings.service.CasingPartCodingsService;
import com.tjpd.coding.standardPartCodings.domain.StandardPartCodings;
import com.tjpd.coding.standardPartCodings.service.StandardPartCodingsService;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.errorcode.CcsErrorCode;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.taskAnalysisResult.thread.SendAnalysisResultToCcsThread;
import com.tjpd.sortingMatching.template.CasingPartTemplateService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TaskAnalysisResultService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(TaskAnalysisResultService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private StationService stationService;
    @Autowired
    private CasingPartCodingsService casingPartCodingsService;
    @Autowired
    private StandardPartCodingsService standardPartCodingsService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;
    @Autowired
    private CasingPartTemplateService casingPartTemplateService;

    /**
     * 工作站解析反馈
     *
     * @param jsonObject
     * @param logStationNo
     * @param keyFieldsMap
     * @return
     */
    public JSONObject processWorkstation(JSONObject jsonObject, String logStationNo, Map<String, Object> keyFieldsMap) {
        JSONObject returnJsonObject = new JSONObject();
        String requestId = jsonObject.getString("requestId");
        String casing_model = jsonObject.getString("casingModel");
        Integer code = jsonObject.getInteger("code");
        String err_msg = jsonObject.getString("err_msg");
        Integer source = jsonObject.getInteger("source");

        //2)工作站逻辑处理：
        //工作站的生产任务是在内部中控的“开始分拣信号”接口中插入，
        // 如果图纸解析结果成功，在内部中控“开始分拣信号”接口插入并将任务状态设置为“执行中”，
        // 如果图纸解析失败，则在内部中控接口插入任务状态为-1，解析结果状态为1（解析失败）的空任务。
        //code不等于1（解析失败）和10（套料图信息无变化）无需更新“生产任务表”和“生产任务子表”。

        //①　获取入参的解析结果代码，如果code不等于1和10时执行下面逻辑。
        if (code != 1 ) {
            //根据套料图型号更新任务表和任务子表数据
            updateTaskData(casing_model,logStationNo,keyFieldsMap);
        }

        //调用像中控发送报文处理线程
        SendAnalysisResultToCcsThread sendAnalysisResultToCcsThread = new SendAnalysisResultToCcsThread(jsonObject, logStationNo, keyFieldsMap);
        sendAnalysisResultToCcsThread.start();
        returnJsonObject.put("code", 0);
        returnJsonObject.put("message", "请求成功");
        return returnJsonObject;
    }
    /*
     * 根据套料图型号更新任务表和任务子表数据
     * */

    public void updateTaskData(String casing_model,String logStationNo,Map<String, Object> keyFieldsMap) {
        //是否使用中控打码内容
        String isControlCodingContent = stationService.getParam("is_control_coding_content");

        //②　获取需要更新的任务列表。根据入参套料图型号，从“生产任务表”获取“任务状态”为“-1”的任务列表。如果列表不为空则执行以下逻辑。
        List<Map<String, Object>> taskList = receiveTaskService.findByCasingModelAndStatus(casing_model, -1);

        if (taskList != null && !taskList.isEmpty()) {
            //③　获取套料图信息。根据套料图型号从“套料图表”获取数据。
            Casings casings = casingService.findByField("casing_model", casing_model);
            JSONObject others = JSON.parseObject(casings.getOthers());

            //④　获取套料图工件列表。根据第③步的“套料图表”id，从“套料图工件表”。
            List<Map<String, Object>> casingsMap = casingPartService.findByCasingsMap(casings.getId());

            //查询工位类型为‘分拣前钢板打码’ 的工位的启用状态
            List<Station> stationList = stationService.findByStationType(Global.stationType_1601);
            //是否分拣前打码
            boolean is_before_sorting_code = false;
            for (Station station : stationList) {
                if (station.getStatus() == 1) {
                    is_before_sorting_code = true;
                    break;
                }
            }

            //⑤　遍历第②步中的任务列表。
            //更新生产任务表。根据第③步获取的套料图信息更新生产任务表。
            //b.插入生产子表。将第④步获取的工件列表插入到生产任务子表。
            for (Map<String, Object> stringObjectMap : taskList) {
                String sub_task_no = stringObjectMap.get("task_no").toString();
                Tasks task = receiveTaskService.findByField("task_no", sub_task_no);
                task.setStatus(casings.getStatus());
                task.setSteel_material(casings.getSteel_material());
                task.setSteel_length(casings.getSteel_length());
                task.setSteel_width(casings.getSteel_width());
                task.setSteel_thickness(casings.getSteel_thickness());
                task.setSteel_utilization(casings.getSteel_utilization());//钢板利用率
                task.setCasing_no(others.getString("casing_no"));
                task.setAuto_sorting(casings.getAuto_sorting());//是否自动分拣工件
                task.setOthers(casings.getOthers());//其它属性
                receiveTaskService.save(task);
                log.debug(logService.formatMap("下发套料图--任务表数据保存--" + casing_model, logStationNo, JSON.toJSONString(task), keyFieldsMap));
                //任务子表数据
                List<TaskParts> taskParts = receiveTaskPartsService.findByTaskId(task.getId());
                if (taskParts.isEmpty()) {
                    for (Map<String, Object> casingPartMap : casingsMap) {
                        TaskParts taskPart = new TaskParts();
                        taskPart.setId(task.getId() + "_" + StringUtils.getStringValue(casingPartMap.get("ccs_line_no")));
                        taskPart.setTask_id(task.getId());
                        taskPart.setCcs_line_no(StringUtils.getStringValue(casingPartMap.get("ccs_line_no")));
                        //打码结果默认-1
                        taskPart.setCoding_result(-1);
                        //工件序号
                        taskPart.setSort_number(StringUtils.getIntegerValue(casingPartMap.get("sort_number")));
                        //工件型号
                        taskPart.setPart_model(StringUtils.getStringValue(casingPartMap.get("part_model")));
                        //工件型号数量
                        taskPart.setPart_model_qty(StringUtils.getIntegerValue(casingPartMap.get("part_model_qty")));
                        //工件长度（mm）
                        taskPart.setPart_lenth(StringUtils.getDoubleValue(casingPartMap.get("part_length")));
                        //工件宽度(mm)
                        taskPart.setPart_width(StringUtils.getDoubleValue(casingPartMap.get("part_width")));
                        //工件重量
                        taskPart.setPart_weight(StringUtils.getDoubleValue(casingPartMap.get("part_weight")));
                        //工件厚度
                        taskPart.setPart_thickness(StringUtils.getDoubleValue(casingPartMap.get("part_thickness")));
                        //工件尺寸类型id
                        taskPart.setSize_type_id(StringUtils.getStringValue(casingPartMap.get("size_type_id")));
                        //工件尺寸类型编号
                        taskPart.setSize_type_no(StringUtils.getIntegerValue(casingPartMap.get("size_type_no")));
                        //工件序号
                        taskPart.setProcess_route(StringUtils.getStringValue(casingPartMap.get("process_route")));
                        //机型
                        taskPart.setMachine_type(StringUtils.getStringValue(casingPartMap.get("machine_type")));
                        //工件流向
                        taskPart.setPart_flow(StringUtils.getStringValue(casingPartMap.get("part_flow")));
                        //是否自动分拣工件
                        taskPart.setAuto_sorting(StringUtils.getIntegerValue(casingPartMap.get("auto_sorting")));
                        //联抓编号
                        taskPart.setJoint_grab_no(StringUtils.getStringValue(casingPartMap.get("joint_grab_no")));

                        //其它属性
                        taskPart.setOthers(StringUtils.getStringValue(casingPartMap.get("others")));

                        String graph_code_content = "";
                        String plain_code_content = "";
                        graph_code_content = StringUtils.getStringValue(casingPartMap.get("graph_code_content"));
                        plain_code_content = StringUtils.getStringValue(casingPartMap.get("plain_code_content"));
                        if (is_before_sorting_code) {
                            //切割前打码：  查钢板工件的打码位置
                            CasingPartCodings casingPartCoding = casingPartCodingsService.findByField("casing_part_id", StringUtils.getStringValue(casingPartMap.get("id")));

                            if (casingPartCoding != null) {
                                //基于工件的打码位置中心点X坐标
                                taskPart.setCode_x_part(casingPartCoding.getCode_x_part());
                                //基于工件的打码位置中心点Y坐标
                                taskPart.setCode_y_part(casingPartCoding.getCode_y_part());
                            }
                            taskPart.setCoding_status(StringUtils.getIntegerValue(casingPartMap.get("coding_status")));
                            // graph_code_content = casingPart.getGraph_code_content();
                            // plain_code_content = casingPart.getPlain_code_content();
                        } else {
                            //切割后打码：   查标准工件的打码位置
                            StandardPartCodings standardPartCoding = standardPartCodingsService.findByField("standard_part_id", StringUtils.getStringValue(casingPartMap.get("part_model")));
                            StandardParts standardPart = standardPartsService.findByID(StringUtils.getStringValue(casingPartMap.get("part_model")));
                            if (standardPartCoding != null) {
                                //基于工件的打码位置中心点X坐标
                                taskPart.setCode_x_part(standardPartCoding.getCode_x_part());
                                //基于工件的打码位置中心点Y坐标
                                taskPart.setCode_y_part(standardPartCoding.getCode_y_part());
                                //查询标准工件信息 20240218 修改从套料图工件表中取
                                // graph_code_content = casingPart.getGraph_code_content();
                                // plain_code_content = casingPart.getPlain_code_content();
                            }
                            if (standardPart != null) {
                                taskPart.setCoding_status(standardPart.getCoding_status());
                            }

                        }

                        if (StringUtils.isNotEmpty(graph_code_content)) {
                            String graphCodeContent = taskPart.getGraph_code_content();
                            if (StringUtils.isEmpty(graphCodeContent)) {
                                taskPart.setGraph_code_content(graph_code_content);
                            }

                        }
                        if (StringUtils.isNotEmpty(plain_code_content)) {
                            String plainCodeContent = taskPart.getPlain_code_content();
                            if (StringUtils.isEmpty(plainCodeContent)) {
                                taskPart.setPlain_code_content(plain_code_content);
                            }
                        }
                        receiveTaskPartsService.save(taskPart);
                    }
                } else {
                    //将套料图工件表数据通过工件型号和任务子表关联，将数据存入任务子表
                    String taskCcsLineNo;       //任务子表中控记录行号
                    String casingPartCcsLineNo;     //套料图工件表中控记录行号
                    TaskParts taskPart;
                    StandardParts standardPart;     //标准工件
                    CasingPartCodings casingPartCoding;
                    StandardPartCodings standardPartCoding;
                    for (int i = 0; i < taskParts.size(); i++) {
                        taskPart = taskParts.get(i);
                        taskCcsLineNo = taskPart.getCcs_line_no();

                        for (Map<String, Object> casingPartMap : casingsMap) {
                            casingPartCcsLineNo = StringUtils.getStringValue(casingPartMap.get("ccs_line_no"));
                            if (taskCcsLineNo.equals(casingPartCcsLineNo)) {
                                //工件序号
                                taskPart.setSort_number(StringUtils.getIntegerValue(casingPartMap.get("sort_number")));
                                //工件型号
                                taskPart.setPart_model(StringUtils.getStringValue(casingPartMap.get("part_model")));
                                //工件型号数量
                                taskPart.setPart_model_qty(StringUtils.getIntegerValue(casingPartMap.get("part_model_qty")));
                                //工件长度（mm）
                                taskPart.setPart_lenth(StringUtils.getDoubleValue(casingPartMap.get("part_length")));
                                //工件宽度(mm)
                                taskPart.setPart_width(StringUtils.getDoubleValue(casingPartMap.get("part_width")));
                                //工件重量
                                taskPart.setPart_weight(StringUtils.getDoubleValue(casingPartMap.get("part_weight")));
                                //工件厚度
                                taskPart.setPart_thickness(StringUtils.getDoubleValue(casingPartMap.get("part_thickness")));
                                //工件尺寸类型id
                                taskPart.setSize_type_id(StringUtils.getStringValue(casingPartMap.get("size_type_id")));
                                //工件尺寸类型编号
                                taskPart.setSize_type_no(StringUtils.getIntegerValue(casingPartMap.get("size_type_no")));
                                //工件序号
                                taskPart.setProcess_route(StringUtils.getStringValue(casingPartMap.get("process_route")));
                                //机型
                                taskPart.setMachine_type(StringUtils.getStringValue(casingPartMap.get("machine_type")));
                                //工件流向
                                taskPart.setPart_flow(StringUtils.getStringValue(casingPartMap.get("part_flow")));
                                //是否自动分拣工件
                                taskPart.setAuto_sorting(StringUtils.getIntegerValue(casingPartMap.get("auto_sorting")));
                                //联抓编号
                                taskPart.setJoint_grab_no(StringUtils.getStringValue(casingPartMap.get("joint_grab_no")));
                                //其它属性
                                taskPart.setOthers(StringUtils.getStringValue(casingPartMap.get("others")));

                                String graph_code_content = "";
                                String plain_code_content = "";
                                graph_code_content = StringUtils.getStringValue(casingPartMap.get("graph_code_content"));
                                plain_code_content = StringUtils.getStringValue(casingPartMap.get("plain_code_content"));
                                if (is_before_sorting_code) {
                                    //切割前打码：  查钢板工件的打码位置
                                    casingPartCoding = casingPartCodingsService.findByField("casing_part_id", StringUtils.getStringValue(casingPartMap.get("id")));

                                    if (casingPartCoding != null) {
                                        //基于工件的打码位置中心点X坐标
                                        taskPart.setCode_x_part(casingPartCoding.getCode_x_part());
                                        //基于工件的打码位置中心点Y坐标
                                        taskPart.setCode_y_part(casingPartCoding.getCode_y_part());
                                    }
                                    taskPart.setCoding_status(StringUtils.getIntegerValue(casingPartMap.get("coding_status")));
                                    // graph_code_content = casingPart.getGraph_code_content();
                                    // plain_code_content = casingPart.getPlain_code_content();
                                } else {
                                    //切割后打码：   查标准工件的打码位置
                                    standardPartCoding = standardPartCodingsService.findByField("standard_part_id", StringUtils.getStringValue(casingPartMap.get("part_model")));
                                    standardPart = standardPartsService.findByID(StringUtils.getStringValue(casingPartMap.get("part_model")));
                                    if (standardPartCoding != null) {
                                        //基于工件的打码位置中心点X坐标
                                        taskPart.setCode_x_part(standardPartCoding.getCode_x_part());
                                        //基于工件的打码位置中心点Y坐标
                                        taskPart.setCode_y_part(standardPartCoding.getCode_y_part());
                                        //查询标准工件信息 20240218 修改从套料图工件表中取
                                        // graph_code_content = casingPart.getGraph_code_content();
                                        // plain_code_content = casingPart.getPlain_code_content();
                                    }
                                    if (null != standardPart){
                                        taskPart.setCoding_status(standardPart.getCoding_status());
                                    }
                                }

                                if (StringUtils.isNotEmpty(graph_code_content)) {
                                    String graphCodeContent = taskPart.getGraph_code_content();
                                    if (StringUtils.isEmpty(graphCodeContent)) {
                                        taskPart.setGraph_code_content(graph_code_content);
                                    }

                                }
                                if (StringUtils.isNotEmpty(plain_code_content)) {
                                    String plainCodeContent = taskPart.getPlain_code_content();
                                    if (StringUtils.isEmpty(plainCodeContent)) {
                                        taskPart.setPlain_code_content(plain_code_content);
                                    }
                                }
                                log.debug(logService.formatMap("下发套料图--任务子表数据保存--" + casing_model, logStationNo, JSON.toJSONString(taskPart), keyFieldsMap));
                                receiveTaskPartsService.save(taskPart);

                                //更新完的数据移除
                                taskParts.remove(i);
                                i--;
                                break;
                            }
                        }

                    }
                }
            }
        }

    //  更新生产任务“DUMMY”的“生产任务子表”的工艺路线、机型、工件流向。 更新“生产任务子表”中生产任务ID为“DUMMY”的工艺路线、机型、
        // 工件流向为“套料图工件表”中对应工件型号，套料图型号为当前解析的套料图型号工件的工艺路线、机型、工件流向。
        synchronized (this) {
            log.debug(logService.formatMap("下发套料图--更新生产任务“DUMMY”的“生产任务子表”数据开始", logStationNo, null, keyFieldsMap));


            try {
                String sql = "UPDATE task_parts a\n" +
                        "JOIN ( SELECT b.part_flow, b.part_model, b.machine_type, b.process_route FROM casing_parts b " +
                        "WHERE b.casing_id = '" + casing_model + "' ) g ON a.part_model = g.part_model \n" +
                        "SET a.part_flow = g.part_flow,\n" +
                        "a.machine_type = g.machine_type,\n" +
                        "a.process_route = g.process_route \n" +
                        "WHERE\n" +
                        "\ta.task_id = 'DUMMY'";

                receiveTaskPartsService.execteSql(sql, null);

            } catch (Exception e) {
                log.error(logService.formatMap("下发套料图--更新生产任务“DUMMY”的“生产任务子表”数据异常", logStationNo, null, keyFieldsMap));
                throw e;
            }
            log.debug(logService.formatMap("下发套料图--更新生产任务“DUMMY”的“生产任务子表”数据结束", logStationNo, null, keyFieldsMap));
        }

        //（二）发送套料图工件模板处理
        //（1）获取“已启用的一级工位列表”。
        // 调用“调取缓存数据通用方法”中的“获取所有启用的一级工位数据”方法。入参为：“状态”为“1 已启动”，“工位级别”为“1 一级”。
        List<Station> stationList = stationService.cloudStations(1, null, null, 1);
        //（2）判断是否需要发送套料图工件模板。
        // 遍历“已启用的一级工位列表”，
        // 如果其中工位的“是否（自动）分拣工位”为“true”,
        // 并且所有分拣工位的“识别钢板方式”属性都不为“1 ：先识别钢板位置再识别工件位置后多工件同时抓取”，则退出“发送套料图工件模板处理”模块。
        boolean isSendingCasingPartTemplate = false;
        if (stationList != null) {
            for (Station station : stationList) {
                if (station != null) {
                    boolean isSortingType = station.getIsSortingType();
                    int identifySteelPlateType = station.getIdentifySteelPlateType();

                    isSendingCasingPartTemplate = isSortingType && identifySteelPlateType == 1;
                    if (isSendingCasingPartTemplate) {
                        break;
                    }

                }
            }

        }
        if (!isSendingCasingPartTemplate){
            return;
        }

        //（3）获取“三级工位列表”。
        // 调用“调取缓存数据通用方法”中的“获取工位数据”方法。入参为：“状态”为“1 已启用”，“工位级别”为“3 三级”，“所属二级工位类型限制要求”为“2302：识别工件位置工位”。
        List<Station> station3List = stationService.cloudStations(1, null,null , 3, 2302);
        //（4）获取“套料图工件列表”。根据入参的套料图型号，从“套料图工件表”查询“工件状态”为“2：解析配置成功”的套料图工件列表。

//        List<CasingPart> casingPartList = casingPartService.findListByField("casing_id", casing_model).stream().filter(casingPart -> casingPart.getStatus() == 2).collect(Collectors.toList());
        List<CasingPart> casingPartList = Optional.ofNullable(casingPartService.findListByField("casing_id", casing_model))
                .orElse(Collections.emptyList())
                .stream()
                .filter(casingPart -> casingPart.getStatus() ==2) // 假设2代表激活状态
                .collect(Collectors.toList());

        //（5）遍历“三级工位列表”，执行以下逻辑：
        for (Station station : station3List) {
            //③　调用“发送套料图工件模板”。入参为：“套料图型号”、“套料图工件列表”、当前“三级工位实体”、模板生成方式（1）。
            casingPartTemplateService.sendTemplate(casing_model, casingPartList, station, 1);

        }

    }

    /**
     * 普通分拣图纸解析反馈
     *
     * @param jsonObject
     * @param logStationNo
     * @param keyFieldsMap
     * @return
     */
    public JSONObject processNormalSorting(JSONObject jsonObject, String logStationNo, Map<String, Object> keyFieldsMap) {
        JSONObject returnJsonObject = new JSONObject();
        String requestId = jsonObject.getString("requestId");
        String casing_model = jsonObject.getString("casingModel");
        Integer code = jsonObject.getInteger("code");
        String err_msg = jsonObject.getString("err_msg");
        Integer source = jsonObject.getInteger("source");
        String serverIp = "127.0.0.1";
        try {
            serverIp = InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            e.printStackTrace();
        }
        String ip = "http://"+serverIp+"";
        ip +=":9999/iicp/cloud/image/11/";

        //解析失败的情况下把任务表的任务改成解析失败,
        if (code != 1) {//解析成功
            //根据套料图型号更新任务表和任务子表数据
            updateTaskData(casing_model,logStationNo,keyFieldsMap);
        } else {//解析失败
            // //②　获取需要更新的任务列表。根据入参套料图型号，从“生产任务表”获取“任务状态”为“-1”的任务列表。如果列表不为空则执行以下逻辑。
            List<Map<String, Object>> taskList = receiveTaskService.findByCasingModelAndStatus(casing_model, -1);
            if (taskList != null && taskList.size() > 0) {
                for (Map<String, Object> map : taskList) {
                    String sub_task_no = StringUtils.getStringValue(map.get("task_no"));
                    Tasks task = receiveTaskService.findByField("task_no", sub_task_no);
                    task.setStatus(1);

                    receiveTaskService.save(task);
                }
            }
        }

        List<Tasks> tasks = receiveTaskService.findByCasingAndFeedback(casing_model, -1,0);
        List<TaskParts> taskPartsList = new ArrayList<>();
        if (null != tasks && tasks.size()>0) {
            Tasks tasksBean = tasks.get(0);
            taskPartsList = receiveTaskPartsService.findListByField("task_id", tasksBean.getId());
        }

        //反馈任务解析结果增加“工件列表”----start
        JSONArray partJsonArray = new JSONArray();
        List<CasingPart> casingPartList = casingPartService.findListByField("casing_id",casing_model);
        Set<String> casingPartModelSet = new HashSet<>();
        for(CasingPart cp : casingPartList){
            String partModel = cp.getPart_model();
            String externalPartModel = cp.getExternal_part_model();
            String processRoute = cp.getProcess_route();
            int sizeTypeNo = cp.getSize_type_no();
            int number = cp.getSort_number();
            String key = partModel + "$$" + sizeTypeNo;
            if(casingPartModelSet.contains(key)){
                continue;
            }
            casingPartModelSet.add(key);
            int partModelQty = cp.getPart_model_qty();
            JSONObject partJsonObject = new JSONObject();

            boolean is_exsit = false;//生产任务子表是否存在相同序号的工件（图纸解析失败时生产任务子表中工件序号都是0）
            for (TaskParts taskParts : taskPartsList) {
                int sort_number = taskParts.getSort_number();
                String part_model = taskParts.getPart_model();
                String ccs_part_model = taskParts.getCcs_part_model();
                if (sort_number == number){
                    is_exsit = true;
                    partJsonObject.put("part_model",ccs_part_model);
                    partJsonObject.put("inner_part_model",part_model);
                }
            }
            //如果任务子表中一个相同序号的工件都没有，那么中控工件型号包含“$$”字符的取字符之前的数据
            if (!is_exsit){
                partJsonObject.put("part_model",partModel.contains("$$")?partModel.split("$$")[0]:partModel);
                partJsonObject.put("inner_part_model",partModel);
            }

            partJsonObject.put("size_type_no",sizeTypeNo);
            partJsonObject.put("part_model_qty",partModelQty);
            partJsonObject.put("process_route",processRoute==null?"":processRoute);
            partJsonObject.put("std_part_url",ip+partModel+"?"+new Date());
            partJsonArray.add(partJsonObject);
        }
        if(!partJsonArray.isEmpty()){
            jsonObject.put("parts",partJsonArray);
        }
        //反馈任务解析结果增加“工件列表”----end
        log.debug(logService.formatMap("向中控子系统发送【任务解析结果】开启线程向中控发送数据", logStationNo, JSON.toJSONString(returnJsonObject), keyFieldsMap));
        //调用像中控发送报文处理线程
        SendAnalysisResultToCcsThread sendAnalysisResultToCcsThread = new SendAnalysisResultToCcsThread(jsonObject, logStationNo, keyFieldsMap);
        sendAnalysisResultToCcsThread.start();
        log.debug(logService.formatMap("向中控子系统发送【任务解析结果】开启线程向中控发送数据结束", logStationNo, JSON.toJSONString(returnJsonObject), keyFieldsMap));
        returnJsonObject.put("code", 0);
        returnJsonObject.put("message", "请求成功");
        return returnJsonObject;
    }

    /**
     * 合盘图纸解析反馈
     *
     * @param jsonObject
     * @param logStationNo
     * @param keyFieldsMap
     * @return
     */
    public JSONObject processMatching(JSONObject jsonObject, String logStationNo, Map<String, Object> keyFieldsMap) {
        //TODO:待设计
        JSONObject returnJson = new JSONObject();
        try {
            IicpRequestBody requestBody = new IicpRequestBody();
//            String logStationNo = "TZJX";
            String requestId = jsonObject.getString("requestId");
            String casingModel = jsonObject.getString("casingModel");
            Integer code = jsonObject.getInteger("code");
            String message = jsonObject.getString("message");
            Integer source = jsonObject.getInteger("source");
//            HashMap<String, Object> keyFieldsMap = new HashMap<>();
            //（1）定义变量“解析结果代码”：int resultCode= 0;。
            int resultCode= 0;
            //（2）定义变量“错误详细描述”：String errorMessage= “”;。
            String errorMessage= "";
            //（3）TODO 获取发送URL。根据接口id“ ”，调用“调取缓存数据通用方法”获取URL。如果没有取到接口URL，无需发送，结束处理。
            String urlId = "6112";//todo id补充后记得将“todo”删除
            String interfaceUrl = stationService.getInterfaceUrl(urlId);
            if (StringUtils.isEmpty(interfaceUrl)){
                log.debug(logService.formatMap("【ATS向LES发送合盘结构件图纸解析结果】获取不到url",logStationNo,JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return new JSONObject();
            }
            /**
             * （4）给变量“解析结果代码”和“错误详细描述”赋值。
             * 如果入参JSONObject中“解析结果代码”为“0：解析并配置成功”，将变量“解析结果代码”赋值为0。
             * 否则将变量“解析结果代码”赋值为1，将变量“错误详细描述”赋值为JSONObject中“解析结果描述”属性值。
             */
            if (code == 0){
                resultCode = 0;
            }else {
                resultCode = 1;
                errorMessage = message;
            }
            //（5）取得“工厂编号”。即系统参数中“系统代码”参数值。从“设备表”查询“设备编码（equipment_code）”为系统参数中“系统代码”参数值的记录，然后取得该记录的“工厂编号”属性值 。
            EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code",equipmentInfoService.getParam("sys_code"));
            String factoryId = equipmentInfo.getFactory_no();
            /**
             * （6）取得“结构件型号”和“层号”。
             * 从入参JSONObject中取得“套料图型号”，“套料图型号”中“$$”前面的为“结构件型号”，“套料图型号”中“$$”后面的为“层号”。将“层号”由字符串转换为整数。
             */
            String[] split = casingModel.split("\\$\\$");
            String structure_model = split[0];
            int layer_number = Integer.parseInt(split[1]);
            //（7）组织报文发送给中控系统。根据“工厂编号”、“套料图型号”、“层号”、变量“解析结果代码”和“错误详细描述”组织报文发送给lES系统。\
            requestBody.setRequest_code(requestId);
            requestBody.setRequest_name("ATS向LES发送合盘结构件图纸解析结果");
            Date date = new Date();
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String time = dateFormat.format(date);
            requestBody.setRequest_time(time);
            requestBody.setFactoryId(factoryId);
            JSONObject requestData = new JSONObject();
            requestData.put("structure_model",structure_model);
            requestData.put("layer_number",layer_number);
            requestData.put("result_code",resultCode);
            requestData.put("error_message",errorMessage);
            requestBody.setRequest_data(requestData);
            Map<String, Object> returnMap = new HashMap<String,Object>();
            try {
                returnMap = PostUtil.sendPost(interfaceUrl, requestBody);
            }catch (Exception e){
                e.printStackTrace();
            }
            //（8）如果给中控系统发送报文失败，将发送报文内容插入到“发送失败报文记录表”，60秒发一次，无限重试。
            JSONObject response = JSON.parseObject(StringUtils.getStringValue(returnMap.get("response")));
            String response_result = response.getString("response_result");
            if ("0".equals(response_result)){
                //（9） 记录成功或失败日志。
                log.info(logService.formatMap("【ATS向LES发送合盘结构件图纸解析结果】解析成功",logStationNo,JSON.toJSONString(requestBody,SerializerFeature.WriteMapNullValue)+response,keyFieldsMap));
                returnJson.put("code",0);
                returnJson.put("message","OK");
            }else {
                sendFailureMessagesService.addFailuerMessage(11,JSON.toJSONString(requestBody),date,interfaceUrl,urlId,1,0,null,null,logStationNo,keyFieldsMap);
                log.error(logService.formatMap("【ATS向LES发送合盘结构件图纸解析结果】解析失败",logStationNo,JSON.toJSONString(requestBody,SerializerFeature.WriteMapNullValue)+response,keyFieldsMap));
                returnJson.put("code", CcsErrorCode.ATS_SEND_COMBINE_TO_LES_FAILED);
                returnJson.put("message","发送失败");
            }
        }catch (Exception e){
            returnJson.put("code", CcsErrorCode.ATS_SEND_COMBINE_TO_LES_FAILED);
            returnJson.put("message","发送失败");
            e.printStackTrace();
            keyFieldsMap.put("ERROR",e.getStackTrace());
            log.error(logService.formatMap("【ATS向LES发送合盘结构件图纸解析结果】处理异常","TZJX",null,keyFieldsMap));
        }
        return returnJson;
    }
}
