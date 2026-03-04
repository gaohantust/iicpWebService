package com.tjpd.extension.xgxf.ccs;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.ccs.startSortTask.controller.StartSortTaskController;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultStationsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.net.SocketTimeoutException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


@Controller
@RequestMapping("/services/messer/v1/xgxf")
public class SortingSystemDataInterfaceTransitionXGXFController extends BaseController<BusinessEntity> {
    private final static Logger log = LoggerFactory.getLogger(SortingCompletedStationService.class);
    private LogService logService = new LogService();

    @Autowired
    private RedisService redisService;
    @Autowired
    private StartSortTaskController startSortTaskController;
    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private SortingSystemDataInterfaceTransitionJSONFileXGXFServic sortingSystemDataInterfaceTransitionJSONFileXGXFServic;
    @Autowired
    private CasingService casingService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private SortingResultStationsService sortingResultStationsService;

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }

    /**
     * 接收钢板就位(徐工消防)
     *
     * @param data
     */
    @RequestMapping("/receiveSteelReady.do")
    @ResponseBody
    public IicpResponseBody startSortTask(@RequestBody IicpRequestBody data) {
        String interfaceUrl = "http://127.0.0.1/services/messer/v1/xgxf/receiveSteelReady.do";
        data.setRESEND_URL(interfaceUrl);
        data.setResend_status(1); // 设置为不需要重发
        String a = "";

        String jsonString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        String logStationNo = "XTJK";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(data.getRequest_data(), SerializerFeature.WriteMapNullValue));
        String station_no = jsonObject.getString("station_no");
        String task_no = jsonObject.getString("task_no");
        String casing_model = jsonObject.getString("casing_model");
        Station station = stationService.getStationByNo(station_no);

        //(1)如果异常已恢复，
        // 即redis缓存中“iicpWeb:trussSortingStation1:notExistException”为“true”,
        // 则设置redis缓存中“iicpWeb:trussSortingStation1:existException”为“false”,
        // 并设置redis缓存中“iicpWeb:trussSortingStation1:notExistException”的值为“fasle”。
//        if ("A23A00".equals(station_no) || "A25A00".equals(station_no)) {
//            Object o1 = redisService.get("iicpWeb:trussSortingStation1:notExistException");
//            logStationNo = station.getStationNoL1();
//            log.debug(logService.formatMap("【转换】向中控子系统发送【接收钢板就位】获取iicpWeb:trussSortingStation1:notExistException的值为" + o1, logStationNo, jsonString, keyFieldsMap));
//            if (o1 != null
//                    && (boolean) o1) {
//                redisService.set(Global.redis_existException, false);
//                redisService.set("iicpWeb:trussSortingStation1:notExistException", false);
//            }
//        }
        //(2)如果redis缓存中“iicpWeb:trussSortingStation1:existException”为true，
        // 则将入参data中“request_data”对象“station_no”设置为“A25A00(桁架大件分拣码盘一区- 桁架分拣停靠位5)”。
//        boolean existException = false;
//        Object o = redisService.get(Global.redis_existException);
//        log.debug(logService.formatMap("【转换】向中控子系统发送【接收钢板就位】获取" + Global.redis_existException + "的值为" + o, logStationNo, jsonString, keyFieldsMap));

//        if (o == null) {
//            redisService.set(Global.redis_existException, false);
//        } else {
//            existException = (boolean) o;
//        }
        //(1)如果工位为“A23A00”或“A25A00”,则清理并重新赋值redis缓存中“iicpWeb:trussSortingStation1:currentStationNo”的值为当前工位号。

//        if ("A23A00".equals(station_no) || "A25A00".equals(station_no)) {
//            redisService.set("iicpWeb:trussSortingStation1:currentStationNo", station_no);
//        }

        keyFieldsMap.put("status", 1);
        keyFieldsMap.put("station_no2", station_no + "," + station.getStationShortName());
        keyFieldsMap.put("task_no", task_no);
        keyFieldsMap.put("casing_model", casing_model);
//        if (existException && station_no.equals("A23A00")) {
//            jsonObject.put("station_no", "A25A00");
//            data.setRequest_data(jsonObject);
//        }

        //    (2)调用分拣系统“接收钢板就位”。内部调用“StartSortTaskController”类中的“startSortTask”方法。
        data.setRESEND_URL("");
        IicpResponseBody iicpResponseBody = startSortTaskController.startSortTask(data);
        if ("0".equals(iicpResponseBody.getResponse_result())) {
            log.debug(logService.formatMap("【转换】向中控子系统发送【接收钢板就位】发送成功", logStationNo, jsonString, keyFieldsMap));

        } else {
            log.debug(logService.formatMap("【转换】向中控子系统发送【接收钢板就位】发送失败", logStationNo, jsonString, keyFieldsMap));

        }
        return iicpResponseBody;
    }

    /**
     * 反馈工位分拣完成(徐工消防)
     *
     * @param data
     */
    @RequestMapping("/sortingCompletedStation.do")
    @ResponseBody
    public IicpResponseBody sortingCompletedStation(@RequestBody IicpRequestBody data) {
        if (1==1){
            JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(data.getRequest_data(), SerializerFeature.WriteMapNullValue));
            String station_no = jsonObject.getString("station_no");
            String task_no = jsonObject.getString("task_no");
            String casing_model = jsonObject.getString("casing_model");
            Integer end_type = jsonObject.getInteger("end_form");
            Station station = stationService.getStationByNo(station_no);
            Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
            keyFieldsMap.put("station_no2", station_no + "," + station.getStationShortName());
            String logStationNo = station.getStationNoL1();
            keyFieldsMap.put("status", 1);
            keyFieldsMap.put("task_no", task_no);
            keyFieldsMap.put("casing_model", casing_model);
            keyFieldsMap.put("END_FORM", end_type == 1 ? "正常结束" : "强制结束");
            String portUrl = "";
            portUrl = stationService.getExtendInterfaceUrl("1105");
            String jsonString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
            if (!StringUtils.isEmpty(portUrl)) {
                IicpResponseBody returnMap = receiveTaskService.sendMESReportPost(portUrl, data, "1105");
                String returnJsonString;
                String response_result = returnMap.getResponse_result();
                if ("0".equals(response_result)) {
                    returnJsonString = JSON.toJSONString(returnMap, SerializerFeature.WriteMapNullValue);
                    log.info(logService.formatMap("【转换】向中控子系统发送【反馈工位分拣完成】发送成功", logStationNo, jsonString + returnJsonString, keyFieldsMap));
                } else {
                    returnJsonString =  ("404".equals(returnMap.getResponse_result())?(String)returnMap.getResponse_data():JSON.toJSONString(returnMap, SerializerFeature.WriteMapNullValue));
                    keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(returnMap,portUrl));
                    log.error(logService.formatMap("【转换】向中控子系统发送【反馈工位分拣完成】发送失败", logStationNo, jsonString + returnJsonString, keyFieldsMap));
                }
                return returnMap;
            }
        }

        //(1)获取分拣工位号（停靠位）。从入参data中获取“request_data”对象的“station_no”属性。
//        JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(data.getRequest_data(), SerializerFeature.WriteMapNullValue));
//        String station_no = jsonObject.getString("station_no");
//        String task_no = jsonObject.getString("task_no");
//        String casing_model = jsonObject.getString("casing_model");
//        Integer end_type = jsonObject.getInteger("end_form");
//        //(2)如果为桁架大件分拣一区，工位编号为“A23A00”，正在分拣中的钢板遇到PLC报告异常，切换工位将剩余工件分拣到当前工位托盘。
//        Station station = stationService.getStationByNo(station_no);
//        boolean existException = (boolean) redisService.get("iicpWeb:trussSortingStation1:existException");
//        if ("A23A00".equals(station_no)) {
//            //获取“未分拣设置为自动强制结束的工件列表”。
//            // 如果分拣工位号为“A23A00（大件分拣一区，桁架分拣到链板线停靠位）”、
//            // redis缓存中“iicpWeb:trussSortingStation1:existException”为true，
//            // 根据任务编号和工位编号，通过“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，获取“分拣状态”为“98（自动强制结束）”的工件列表。
//            //如果“未分拣设置为自动强制结束的工件列表”不为空，则执行以下逻辑：
//            List<SortingResultParts> sortingResultParts = new ArrayList<>();
//            log.debug(logService.formatMap("【转换】向中控子系统发送【反馈工位分拣完成】获取iicpWeb:trussSortingStation1:existException的值为：" + existException, station.getStationNoL1(), null, null));
//            if ("A23A00".equals(station_no) && existException) {
//                sortingResultParts = sortingResultPartsService.findDataByTaskAndStation2(task_no, station_no, 98);
//            }
//            if (sortingResultParts.size() > 0) {
//                //a.获取“分拣结果基础表id”和“分拣结果工位记录ID”。根据任务编号和工位编号，
//                // 通过“分拣结果基础表”和“分拣结果工位记录表”联表查询获取“分拣结果基础表id”和“分拣结果工位记录ID”。
//                String sortingResultStationId = sortingResultParts.get(0).getSorting_result_station_id();
////            SortingResultStations sortingResultStations = sortingResultStationsService.findByID(sortingResultStationId);
////            String sortingResultsId = sortingResultStations.getSorting_results_id();
//
//                //b.更新“分拣结果工位记录表”数据。
//                // 使用update语句，将“分拣结果工位记录表”中的一级工位编号设置为“A25000”、停靠位设置为“A25A00”，
//                // 更新条件“分拣结果工位表ID”为上面获取的“分拣结果工位表ID”值。
//                String sql = "update sorting_result_stations set station_no='A25000', station_no2 = 'A25A00' where id = '" + sortingResultStationId + "'";
//                //c.更新“8.3.分拣/码盘结果工件记录表”数据。使用update语句，将“分拣/码盘结果工件记录表”中的分拣工位设置为“A25000”，停靠位设置为“A25A00”，机器人/桁架设置为固定前缀“A25”拼接原值的后三位，更新条件“分拣结果工位记录ID”为上面获取的“分拣结果工位记录ID”。
//                String sql2 = "UPDATE sorting_result_parts srp\n" +
//                        "JOIN (\n" +
//                        "    SELECT station_no3, RIGHT(station_no3, 3) AS right_part,\n" +
//                        "\t\tsort_number\n" +
//                        "    FROM sorting_result_parts \n" +
//                        "    WHERE sorting_result_station_id = '" + sortingResultStationId + "'\n" +
//                        ") AS temp_table ON srp.station_no3 = temp_table.station_no3 AND srp.sort_number = temp_table.sort_number\n" +
//                        "SET srp.station_no = 'A25000',\n" +
//                        "    srp.station_no2 = 'A25A00',\n" +
//                        "    srp.station_no3 = CONCAT('A25', temp_table.right_part)\n" +
//                        "WHERE srp.sorting_result_station_id = '" + sortingResultStationId + "'";
//
//                //d.更新“托盘预分配工件实时表”数据。使用update语句，将“托盘预分配工件实时表”中的“工位编号”设置为“A25A00”，机器人/桁架设置为固定前缀“A25”拼接原值的后三位。更新条件：任务编号为入参任务编号，停靠位为入参的停靠位。
//                //PALLET_PRE_ALLOCATE_PART_REALTIMES
//                String sql3 = "UPDATE pallet_pre_allocate_part_realtimes AS pprt\n" +
//                        "JOIN ( SELECT RIGHT ( sort_station, 3 ) AS right_part, sort_number FROM pallet_pre_allocate_part_realtimes WHERE task_no = '" + task_no + "' AND station_no = '" + station_no + "' ) AS temp ON pprt.sort_number = temp.sort_number \n" +
//                        "SET pprt.station_no = 'A25A00',\n" +
//                        "pprt.sort_station = CONCAT( 'A25', temp.right_part ) \n" +
//                        "WHERE\n" +
//                        "\ttask_no = '" + task_no + "' \n" +
//                        "\tAND station_no = '" + station_no + "'";
//                //更新“分拣结果工位记录表”数据。 分拣状态不为5的修改为-1
////            String sql4 = "UPDATE sorting_result_parts srp set srp.sorted_state = -1 where srp.sorted_state<>5";
//                sortingResultPartsService.execteSql(sql, null);
//                sortingResultPartsService.execteSql(sql2, null);
//                sortingResultPartsService.execteSql(sql3, null);
////            sortingResultPartsService.execteSql(sql4,null);
//                //e.调用“继续任务”按钮逻辑。
//                //声明“继续任务参数map”变量并赋值。
//                // 给“继续任务参数map”添加key为“id”、值为入参生产任务编号，添加key为“station_no”、值为“A25A00”。
//                //调用“ReceiveTaskService”类的“continueTask”方法。入参为“继续任务参数map”。
//                Map<String, Object> continueTaskParamMap = new HashMap<>();
//                continueTaskParamMap.put("id", task_no);
//                continueTaskParamMap.put("station_no", "A25A00");
//                Tasks tasks = receiveTaskService.findByID(task_no);
//                tasks.setStation_no("A25A00");
//                receiveTaskService.save(tasks);
//                receiveTaskService.continueTask(continueTaskParamMap);
//                //如果异常已恢复，即redis缓存中“iicpWeb:trussSortingStation1:notExistException”为“true”,
//                // 则设置redis缓存中“iicpWeb:trussSortingStation1:existException”为“false”。
//                Object o = redisService.get("iicpWeb:trussSortingStation1:notExistException");
//                log.debug(logService.formatMap("【转换】向中控子系统发送【反馈工位分拣完成】获取iicpWeb:trussSortingStation1:notExistException的值为：" + o, station.getStationNoL1(), null, null));
//
//                if (o != null
//                        && (boolean) o) {
//                    redisService.set("iicpWeb:trussSortingStation1:existException", false);
//                    //停线逻辑处理完成后讲该信号回复默认值
////                redisService.set("iicpWeb:trussSortingStation1:notExistException", false);
//
//                }
//                //f.结束整个方法处理。
//                IicpResponseBody iicpResponseBody = new IicpResponseBody();
//                iicpResponseBody.setRequest_code(UUIDGenerator.getUUID());
//                iicpResponseBody.setResponse_time(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
//                iicpResponseBody.setResponse_result(0);
//                iicpResponseBody.setResponse_data("【转换】向中控子系统发送【反馈工位分拣完成】在A25A00继续分拣任务");
//                return iicpResponseBody;
//            }
//        } else if ("A25A00".equals(station_no)) {//(3)如果为桁架大件分拣一区，工位编号为“A25A00”，正在分拣中的钢板遇到PLC报告异常已恢复，切换工位将剩余工件分拣到传送带。
//            //    获取“未分拣设置为自动强制结束的工件列表”。
//            // 如果分拣工位号为“A25A00（大件分拣一区，桁架分拣到托盘停靠位）”、redis缓存中“iicpWeb:trussSortingStation1:existException”为false，
//            // 根据任务编号和工位编号，通过“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，获取“分拣状态”为“98（自动强制结束）”的工件列表。
//            List<SortingResultParts> sortingResultParts = new ArrayList<>();
//            if ("A25A00".equals(station_no) && !existException) {
//                sortingResultParts = sortingResultPartsService.findDataByTaskAndStation2(task_no, station_no, 98);
//            }
//            if (sortingResultParts.size() > 0) {
//                //a.获取“分拣结果基础表id”和“分拣结果工位记录ID”。根据任务编号和工位编号，
//                // 通过“分拣结果基础表”和“分拣结果工位记录表”联表查询获取“分拣结果基础表id”和“分拣结果工位记录ID”。
//                String sortingResultStationId = sortingResultParts.get(0).getSorting_result_station_id();
//
//                // b.更新“分拣结果工位记录表”数据。使用update语句，
//                // 将“分拣结果工位记录表”中的一级工位编号设置为“A23000”、停靠位设置为“A23A00”，
//                // 更新条件“分拣结果基础ID”为上面获取的“分拣结果工位记录ID”值。
//                String sql = "update sorting_result_stations set station_no='A23000', station_no2 = 'A23A00' where id = '" + sortingResultStationId + "'";
//                //c.c.更新“分拣结果工位记录表”数据。
//                // 使用update语句，将“分拣/码盘结果工件记录表”中的分拣工位设置为“A23000”，停靠位设置为“A23A00”，
//                // 机器人/桁架设置为固定前缀“A23”拼接原值的后三位，更新条件“分拣结果工位记录ID”为上面获取的“分拣结果工位记录ID”。
//                String sql2 = "UPDATE sorting_result_parts srp\n" +
//                        "JOIN (\n" +
//                        "    SELECT station_no3, RIGHT(station_no3, 3) AS right_part,\n" +
//                        "\t\tsort_number\n" +
//                        "    FROM sorting_result_parts \n" +
//                        "    WHERE sorting_result_station_id = '" + sortingResultStationId + "'\n" +
//                        ") AS temp_table ON srp.station_no3 = temp_table.station_no3 AND srp.sort_number = temp_table.sort_number\n" +
//                        "SET srp.station_no = 'A23000',\n" +
//                        "    srp.station_no2 = 'A23A00',\n" +
//                        "    srp.station_no3 = CONCAT('A23', temp_table.right_part)\n" +
//                        "WHERE srp.sorting_result_station_id = '" + sortingResultStationId + "'";
//
//                //d.d.更新“托盘预分配工件实时表”数据。
//                // 使用update语句，将“托盘预分配工件实时表”中的“工位编号”设置为“A23A00”，机器人/桁架设置为固定前缀“A23”拼接原值的后三位。
//                // 更新条件：任务编号为入参任务编号，停靠位为入参的停靠位。
//                //PALLET_PRE_ALLOCATE_PART_REALTIMES
//                String sql3 = "UPDATE pallet_pre_allocate_part_realtimes AS pprt\n" +
//                        "JOIN ( SELECT RIGHT ( sort_station, 3 ) AS right_part, sort_number FROM pallet_pre_allocate_part_realtimes WHERE task_no = '" + task_no + "' AND station_no = '" + station_no + "' ) AS temp ON pprt.sort_number = temp.sort_number \n" +
//                        "SET pprt.station_no = 'A23A00',\n" +
//                        "pprt.sort_station = CONCAT( 'A23', temp.right_part ) \n" +
//                        "WHERE\n" +
//                        "\ttask_no = '" + task_no + "' \n" +
//                        "\tAND station_no = '" + station_no + "'";
//                sortingResultPartsService.execteSql(sql, null);
//                sortingResultPartsService.execteSql(sql2, null);
//                sortingResultPartsService.execteSql(sql3, null);
//
//                //e.根据任务编号，修改“生产任务表”中的“二级工位编号”为“A23A00”。
//                Tasks tasks = receiveTaskService.findByID(task_no);
//                tasks.setStation_no("A23A00");
//                receiveTaskService.save(tasks);
//
//                //e.调用“继续任务”按钮逻辑。
//                //声明“继续任务参数map”变量并赋值。
//                // 给“继续任务参数map”添加key为“id”、值为入参生产任务编号，添加key为“station_no”、值为“A23A00”。
//                //调用“ReceiveTaskService”类的“continueTask”方法。入参为“继续任务参数map”。
//                Map<String, Object> continueTaskParamMap = new HashMap<>();
//                continueTaskParamMap.put("id", task_no);
//                continueTaskParamMap.put("station_no", "A23A00");
//                receiveTaskService.continueTask(continueTaskParamMap);
//
//                //如果异常已恢复，即redis缓存中“iicpWeb:trussSortingStation1:notExistException”为“false”,
//                // 则设置redis缓存中“iicpWeb:trussSortingStation1:existException”为“true”。
//                Object o = redisService.get("iicpWeb:trussSortingStation1:notExistException");
//                log.debug(logService.formatMap("【转换】向中控子系统发送【反馈工位分拣完成】获取iicpWeb:trussSortingStation1:notExistException的值为：" + o, station.getStationNoL1(), null, null));
//
//                if (o != null
//                        && !(boolean) o) {
//                    redisService.set("iicpWeb:trussSortingStation1:existException", true);
//
//                }
//                //f.结束整个方法处理。
//                IicpResponseBody iicpResponseBody = new IicpResponseBody();
//                iicpResponseBody.setRequest_code(UUIDGenerator.getUUID());
//                iicpResponseBody.setResponse_time(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
//                iicpResponseBody.setResponse_result(0);
//                iicpResponseBody.setResponse_data("【转换】向中控子系统发送【反馈工位分拣完成】在A23A00继续分拣任务");
//                return iicpResponseBody;
//            }
//        }
//
//        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
//
//        keyFieldsMap.put("station_no2", station_no + "," + station.getStationShortName());
//        //(3)如果工位为“A23A00”或“A25A00”,将“request_data”对象中的“station_no”属性值设置为redis缓存中“iicpWeb:trussSortingStation1:currentStationNo”的值。
//        if (station_no.equals("A23A00") || station_no.equals("A25A00")) {
//            String value = (String) redisService.get("iicpWeb:trussSortingStation1:currentStationNo");
//            Station station1 = stationService.getStationByNo(station_no);
//            jsonObject.put("station_no", value);
//            keyFieldsMap.put("station_no2", value + "," + station1.getStationShortName());
//        }
//        String logStationNo = station.getStationNoL1();
////        //(2)如果分拣工位号为“A25A00（大件分拣一区，桁架分拣到托盘码盘停靠位）”，则执行以下逻辑：
////        if (station_no.equals("A25A00")) {
////            //①　需要将“request_data”对象中的“station_no”属性值设置为“A23A00（大件分拣一区，桁架分拣到动态链板线的停靠位）”。
////            jsonObject.put("station_no", "A23A00");
////            station_no = "A23A00";
////        }
//        keyFieldsMap.put("status", 1);
//        keyFieldsMap.put("task_no", task_no);
//        keyFieldsMap.put("casing_model", casing_model);
//        keyFieldsMap.put("END_FORM", end_type == 1 ? "正常结束" : "强制结束");
//        data.setRequest_data(jsonObject);
//        //(3)组织报文发送中控。
//        String portUrl = "";
//        // if ("1".equals(CcsParamManage.getProductionEnvironment().get(3))) {
//        portUrl = stationService.getExtendInterfaceUrl("1105");
//        // portUrl = "http://" + CcsParamManage.getCcsServerIp().get(3) + ":" + CcsParamManage.getCcsServerPort().get(3) + "/central_base_url/stateFeedBack.do";
//        // } else {
//        //     portUrl = "http://127.0.0.1:80/services/messer/v1/xgxf/returnSortingCompletedStation.do";
//        // }
//        String jsonString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
//        if (!StringUtils.isEmpty(portUrl)) {
//            IicpResponseBody returnMap = receiveTaskService.sendMESReportPost(portUrl, data, "反馈工位分拣完成");
//            String returnJsonString = JSON.toJSONString(returnMap, SerializerFeature.WriteMapNullValue);
//            String response_result = returnMap.getResponse_result();
//            if ("0".equals(response_result)) {
//                returnMap.setResponse_data("向中控子系统发送【反馈工位分拣完成】发送成功");
//                returnJsonString = JSON.toJSONString(returnMap, SerializerFeature.WriteMapNullValue);
//                log.info(logService.formatMap("【转换】向中控子系统发送【反馈工位分拣完成】发送成功", logStationNo, jsonString + returnJsonString, keyFieldsMap));
//            } else {
//                returnMap.setResponse_data("向中控子系统发送【反馈工位分拣完成】发送失败");
//                returnJsonString = JSON.toJSONString(returnMap, SerializerFeature.WriteMapNullValue);
//                log.error(logService.formatMap("【转换】向中控子系统发送【反馈工位分拣完成】发送失败", logStationNo, jsonString + returnJsonString, keyFieldsMap));
//            }
//            return returnMap;
//        }
        return null;
    }

    /**
     * 测试反馈工位分拣完成(徐工消防)
     *
     * @param data
     */
    @RequestMapping("/returnSortingCompletedStation.do")
    @ResponseBody
    public IicpResponseBody returnSortingCompletedStation(@RequestBody IicpRequestBody data) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data("向中控子系统发送【反馈工位分拣完成】发送成功");
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        iicpResponseBody.setResponse_time(sdf.format(new Date()));
        iicpResponseBody.setRequest_code(data.getRequest_code());
        return iicpResponseBody;
    }

    /**
     * @param data
     * @return
     * @author maohaiyang
     * @date 2023/11/20
     * @desc 内部中控兼容，解析结果的任务类型。在核心模块中配置上外挂URL。
     */
    @RequestMapping("/taskAnalysisResultXGXF.do")
    @ResponseBody
    public IicpResponseBody taskAnalysisResultXGXF(@RequestBody IicpRequestBody data) {
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        JSONObject request_data = JSON.parseObject(JSON.toJSONString(data.getRequest_data()));
        //请求报文ID
        String factoryId = data.getRequest_code();
        //模块
        String module = "下发任务";

        //任务编号
        String task_no = request_data.getString("task_no");

        //（1）获取套料图型号
        String casing_model = request_data.getString("casing_model");

        keyFieldsMap.put("CASING_MODEL", casing_model);
        keyFieldsMap.put("REQUEST_ID", factoryId);
        keyFieldsMap.put("MODULE", module);
        keyFieldsMap.put("task_no", task_no);

        //（2）获取工件尺寸类型列表
        List<Map<String, Object>> sizeTypeNoMapList = casingService.findSizeTypeNoByCasingModel(casing_model);
        //（3）获取拼接后的工件尺寸类型字符串
        StringBuffer buffer = new StringBuffer();
        for (int i = 0; i < sizeTypeNoMapList.size(); i++) {
            Map<String, Object> map = sizeTypeNoMapList.get(i);
            Object size_typeNo = map.get("size_type_no");
            String size_type_no = StringUtils.getStringValue(size_typeNo);
            if (!size_type_no.contains("-") && Integer.parseInt(size_type_no) > 0) {
//                buffer.append(size_type_no);
//                if (i != sizeTypeNoMapList.size() - 1) {
//                    buffer.append(",");//这里拼的是半角的逗号
//                }
                /**
                 * (3)获取拼接后的工件尺寸类型字符串。遍历上一步的工件尺寸类型列表，用“,”拼接成字符串。
                 * 注：字符串拼接不能出现两个一样的工件尺寸类型（例如：“10，20，30，30，31，31，40，70”，正
                 * 确的拼接结果为“10，20，30，31，40，70”）
                 */
                if (buffer.indexOf(size_type_no)==-1){
                    buffer.append(size_type_no);
                    if (i != sizeTypeNoMapList.size() - 1) {
                        buffer.append(",");//这里拼的是半角的逗号
                    }
                }
            }
        }

        if (buffer.length() > 0) {
            String substring = buffer.substring(buffer.length() - 1);
            if (substring.equals(",")) {
                buffer.deleteCharAt(buffer.length() - 1);
            }
        }
        //拼接后的工件尺寸类型字符串赋值给“task_type”
        request_data.put("task_type", buffer.toString());
        JSONObject response = new JSONObject();
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(data.getRequest_code());
       /* String response_time = DateUtils.getDate2();
        iicpResponseBody.setResponse_time(response_time);*/
        iicpResponseBody.setResponse_time(StringUtils.getStringValue(System.currentTimeMillis()));
        //组织报文给中控报工,报文格式参考接口文档
        data.setRequest_data(request_data);
        String jsonDataStr = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        String id = "1102";
        String interfaceUrl = casingService.getExtendInterfaceUrl(id);
        try {

            if (StringUtils.isNotEmpty(interfaceUrl)) {
                //上报中控并返回发送结果
                Map<String, Object> responseMap = PostUtil.sendPost("1102",interfaceUrl, jsonDataStr);
                Object respObj = responseMap.get("response");
                String msg = "【转换】向中控子系统发送【反馈任务解析结果】发送成功";
                if ("200".equals(responseMap.get("status"))) {
                    if (null == respObj) {
                        msg = "【转换】向中控子系统发送【反馈任务解析结果】发送失败";
                        iicpResponseBody.setResponse_data(msg);
                        casingService.writeLogInfo(msg, "TZJX", jsonDataStr, iicpResponseBody, keyFieldsMap, 2, 100L);
                    } else {
                        //respObj（postutil之后发回来的responseMap.get("response")）不为空的情况
                        //成功
                        response = JSONObject.parseObject(respObj.toString());
                        String response_result = response.getString("response_result");
                        if ("0".equals(response_result)) {
                            iicpResponseBody.setResponse_result(Integer.valueOf(response_result));
                            iicpResponseBody.setResponse_data(msg);
                            casingService.writeLogInfo(msg, "TZJX", jsonDataStr, iicpResponseBody, keyFieldsMap, 0, 100L);
                        } else {
                            msg = "【转换】向中控子系统发送【反馈任务解析结果】调用中控接口【"+interfaceUrl+"】异常";
                            iicpResponseBody.setResponse_data("中控系统（请求网址为"+interfaceUrl+"）返回报文内容错误。请中控系统排查反馈报文内容。"+respObj.toString());
                            iicpResponseBody.setResponse_result(1);
                            keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,interfaceUrl));
                            casingService.writeLogInfo(msg, "TZJX", jsonDataStr, iicpResponseBody, keyFieldsMap, 2, 100L);
                        }
                    }
                } else {
                    //发送失败 ：④　如果给中控发送失败，将发送报文内容插入到“发送失败报文记录表”。
                    Date date = new Date();
                    msg = "【转换】向中控子系统发送【反馈任务解析结果】发送失败";
                    sendFailureMessagesService.addFailuerMessage(11, jsonDataStr, date, interfaceUrl, id, 1, 0, "", "", "TZJX", keyFieldsMap);
                    iicpResponseBody.setResponse_data(msg);
                    log.error(logService.formatMap(msg, "TZJX", jsonDataStr, keyFieldsMap));
                }
            }
        } catch (SocketTimeoutException e){
            //发送失败 ：④　如果给中控发送失败，将发送报文内容插入到“发送失败报文记录表”。
            Date date = new Date();
//            sendFailureMessagesService.addFailuerMessage(11, jsonDataStr, date, interfaceUrl, id, 1, 0, "", "", "TZJX", keyFieldsMap);
            iicpResponseBody.setResponse_result(404);
            keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody,interfaceUrl));
            casingService.writeLogInfo("【转换】向中控子系统发送【反馈任务解析结果】发送失败", "TZJX", jsonDataStr, iicpResponseBody, keyFieldsMap, 3, 20l, null);
        } catch (Exception e) {
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            casingService.writeLogInfo("【转换】向中控子系统发送【反馈任务解析结果】发送处理异常", "TZJX", jsonDataStr, iicpResponseBody, keyFieldsMap, 2, 20l, e);
        }
        return iicpResponseBody;
    }

    @RequestMapping("/receiveTaskXGXF.do")
    @ResponseBody
    public IicpResponseBody autoReceiveTask(@RequestBody IicpRequestBody data) {
        String interfaceUrl = "http://127.0.0.1/services/messer/v1/xgxf/receiveTaskXGXF.do";
        data.setRESEND_URL(interfaceUrl);
        data.setResend_status(1); // 设置为不需要重发
        return sortingSystemDataInterfaceTransitionJSONFileXGXFServic.process(JSON.parseObject(JSON.toJSONString(data)), new JSONArray());
    }
}
