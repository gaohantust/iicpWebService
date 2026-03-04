package com.tjpd.sortingMatching.vision.recognition;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.util.*;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.ReturnTemplateVisionSenderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Service
public class SteelPositionService {
    private final static Logger logger = LoggerFactory.getLogger(SteelPositionService.class);
    private LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private SortingCompletedStationService sortingCompletedStationService;

    /**
     * 接收钢板位置识别信息
     * 方法名称及路径：
     * SteelPositionService中主方法名
     * 方法名称：SteelPosition(JSONObject jsonObject)
     * 入参：jsonObject  钢板位置识别信息对象
     * 返回值：无
     */
    public Map<String,Object> steelPosition(JSONObject jsonObject, AtomicReference<String> atomicReference, Map<String, Object> keyMap) {
		Map<String,Object> returnMap = new HashMap<>();
        //（1）定义final变量"是否给中控报工" int reportToCCS = false；
        final int FALSE = 0;
        final int TRUE = 1;
        int isReportToCCS = FALSE;
        String logStationNo = "XTJK";
        //（2）定义final变量"报工结束方式" int endForm，设置默认值为"1 正常结束"。
        int endForm = 1;

        String visionInterfaceType = stationService.getParam("vision_interface_type");
        //如果不是HTTP交互
        if(!"1".equals(visionInterfaceType)) {
            keyMap.put("vision_interface_type","共享文件夹");
        }else {
            keyMap.put("vision_interface_type","HTTP");
        }

        List<Tasks> tasksList = new LinkedList<>();
        String station_no = jsonObject.getString("station_no");
        try {
            /**
             * jsonObject参数
             * station_no	String	是	二级工位编号 "2301：识别钢板位置工位"类型工位
             * steel_positions	array	是	多张钢板轮廓的位置识别信息
             * 	base_x	double	是	基于视觉基准点的钢板基准点x坐标，单位mm
             * 	base_y	double	是	基于视觉基准点的钢板基准点y坐标，单位mm
             * 	offset_angle	double	是	基于横向的钢板顺时针偏移角度
             */
            //（4）解析jsonObject获取：二级工位编号(station_no)、多张钢板轮廓的位置识别信息数组（steel_positions）。

            JSONArray steelPositions = jsonObject.getJSONArray("steel_positions");
            // 将 JSONArray 转换为 List<JSONObject> 以便排序
            //多张钢板轮廓的位置识别信息数组
            List<JSONObject> steelPositionsList = new LinkedList<>();


            keyMap.put("station_no2", station_no);

            //（5）验证"二级工位编号"。
            //如果"二级工位编号"为空，则提示"从视觉子系统【接收钢板位置识别信息】二级工位编号（station_no）不能为空"，结束处理。
            if (StringUtils.isEmpty(station_no)) {
                String msg = "从视觉子系统【接收钢板位置识别信息】二级工位编号（station_no）不能为空";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                logger.error(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(jsonObject)+JSONObject.toJSONString(returnMap), keyMap));
                return returnMap;
            }

            //获取"二级工位实体"。根据入参二级工位编号调用"调取缓存数据通用方法"中getStationByNo方法，
            // 获取二级工位实体。如果"二级工位实体"的"工位类型"不是"2301：识别钢板位置工位"，
            // 则提示"从视觉子系统【接收钢板位置识别信息】二级工位编号（station_no）的工位类型不是[2301：识别钢板位置工位]"，结束处理。
            Station stationByNo = stationService.getStationByNo(station_no);

            if (stationByNo == null) {
                String msg = "从视觉子系统【接收钢板位置识别信息】二级工位编号（station_no）不存在";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                logger.error(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(jsonObject)+JSONObject.toJSONString(returnMap), keyMap));
                return returnMap;
            }
            logStationNo = stationByNo.getStationNoL1();
            atomicReference.set(logStationNo);
            int stationType = stationByNo.getStationType();
            if (stationType != Global.stationType_2301) {
                String msg = "从视觉子系统【接收钢板位置识别信息】二级工位编号（station_no）的工位类型不是[2301：识别钢板位置工位]";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                logger.error(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(jsonObject)+JSONObject.toJSONString(returnMap), keyMap));
                return returnMap;
            }
            List<Station> stationList = stationService.cloudStations(-3, stationByNo.getId(), null, 3, 2301);
            Station station3 = null;
            if (stationList != null && !stationList.isEmpty()) {
                station3 = stationList.get(0);
            }

            //（6）验证"多张钢板轮廓的位置识别信息数组"。
            //①　如果"多张钢板轮廓的位置识别信息数组"为空，
            // 则提示"从视觉子系统【接收钢板位置识别信息】多张钢板轮廓的位置识别信息数组（steel_positions）不能为空"，结束处理。
            if (steelPositions == null || steelPositions.isEmpty()) {
                String msg = "从视觉子系统【接收钢板位置识别信息】多张钢板轮廓的位置识别信息数组（steel_positions）不能为空";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                logger.error(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(jsonObject)+JSONObject.toJSONString(returnMap), keyMap));
                return returnMap;
            }
            for (int j = 0; j < steelPositions.size(); j++) {
                steelPositionsList.add(steelPositions.getJSONObject(j));
            }

            //②　获取"生产任务列表"。从"生产任务表"查询数据，
            // 查询条件："二级工位编号"为上面获取的"二级工位编号"变量、"任务状态"为"1执行中"、"任务类型"为"0分拣任务"。
            tasksList = receiveTaskService.findByStationNoAndStatusAndType(station_no, 1, 0);

            //A.如果"生产任务列表"为空，则提示"从视觉子系统【接收钢板位置识别信息】二级工位编号（station_no）没有生产任务"，结束处理。
            if (tasksList == null || tasksList.isEmpty()) {
                String msg = "从视觉子系统【接收钢板位置识别信息】二级工位编号（station_no）没有生产任务";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                logger.error(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(jsonObject)+JSONObject.toJSONString(returnMap), keyMap));
                return returnMap;
            }

            String taskNos = "";
            String casingModels = "";
            for (Tasks tasks : tasksList) {
                String taskNo = tasks.getTask_no();
                String casingModel = tasks.getCasing_model();
                taskNos = taskNo + ",";
                casingModels = casingModel + ",";
            }

            if (StringUtils.isNotEmpty(taskNos)) {
                keyMap.put("task_no", taskNos.substring(0, taskNos.length() - 1));
            }
            if (StringUtils.isNotEmpty(casingModels)) {
                keyMap.put("CASING_MODEL", casingModels.substring(0, casingModels.length() - 1));
            }


            //B.如果"多张钢板轮廓的位置识别信息数组"的长度小于"生产任务列表"的长度，执行以下逻辑：
            if (steelPositionsList.size() < tasksList.size()) {
                //a.记录日志提示"从视觉子系统【接收钢板位置识别信息】识别到的钢板数量[多张钢板轮廓的位置识别信息数组长度]不能小于该工位生产任务数量[生产任务列表长度]"
                String msg = "从视觉子系统【接收钢板位置识别信息】识别到的钢板数量[" + steelPositionsList.size() + "]不能小于该工位生产任务数量[" + tasksList.size() + "]";
                logger.error(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(jsonObject), keyMap));
                //b.调用分拣与视觉接口"发送分拣过程异常信息"
                // （error_code传"1"，error_message传"识别到的钢板数量[多张钢板轮廓的位置识别信息数组长度]不能小于该工位生产任务数量[生产任务列表长度]"）；
                if (station3 != null) {
                    String visionShareFolder = station3.getVisionShareFolder();
                    if (visionShareFolder.contains("{STATION_SHORT_NAME3}")) {
                        visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", station3.getStationShortName());
                    }
                    if (!visionShareFolder.endsWith("\\")) {
                        visionShareFolder = visionShareFolder + "\\";
                    }
                    JSONObject errorObject = new JSONObject();
                    errorObject.put("error_code", 1);
                    errorObject.put("error_message", "识别到的钢板数量[" + steelPositionsList.size() + "]不能小于该工位生产任务数量[" + tasksList.size() + "]");


                    if("1".equals(visionInterfaceType)){
                        //发送分拣过程异常信息
                        DefaultVisionSenderService.OperationResult isSendJson = DefaultVisionSenderService.getSender("", ReturnTemplateVisionSenderService.class)
                                .sendVisionReportPost("2114",station3.getVisionShareFolder(),errorObject,station3,"",keyMap);
                        if (isSendJson.getCode() == 0) {
                            msg = "向视觉子系统发送【发送分拣过程异常信息】发送成功";
                            logger.info(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(errorObject)+ JSON.toJSONString(isSendJson.getResponse()), keyMap));
                        }
                    }else{
                        //{yyyyMMddHHmmssSSS}_{二级工位编号}_error.json
                        FileUtil.writeFile(visionShareFolder + DateUtils.getCurrentYYYYMMDDHHMMSSNew() + "_" + station3.getParentId() + "_error.json", errorObject.toJSONString(), logStationNo, keyMap);
                        msg = "向视觉子系统发送【发送分拣过程异常信息】发送成功";
                        logger.info(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(errorObject), keyMap));
                    }
                }
                //c.设置"是否给中控报工"为"true"；设置"报工结束方式"为"3处理失败"；
                isReportToCCS = TRUE;
                endForm = 3;

                //d.结束处理。
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                return returnMap;
            }

            //③　验证数组内每个元素的数据是否为空。遍历"多张钢板轮廓的位置识别信息数组"，对于数组内每个元素对象执行以下逻辑：
            for (int i = 0; i < steelPositionsList.size(); i++) {
                //A.如果当前对象的"基于视觉基准点的钢板基准点x坐标"为空，则提示"从视觉子系统【接收钢板位置识别信息】索引[当前索引]的钢板轮廓信息中[基于视觉基准点的钢板基准点x坐标]（base_x）不能为空"，结束处理。
                JSONObject steelPositionsJSONObject = steelPositionsList.get(i);
                Double base_x = steelPositionsJSONObject.getDouble("base_x");
                if (base_x == null) {
                    String msg = "从视觉子系统【接收钢板位置识别信息】索引[" + i + "]的钢板轮廓信息中[基于视觉基准点的钢板基准点x坐标]（base_x）不能为空";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    logger.error(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(jsonObject)+JSONObject.toJSONString(returnMap), keyMap));
                    return returnMap;
                }
                //B.如果当前对象的"基于视觉基准点的钢板基准点y坐标"为空，则提示"从视觉子系统【接收钢板位置识别信息】索引[当前索引]的钢板轮廓信息中[基于视觉基准点的钢板基准点y坐标]（base_y）不能为空"，结束处理。
                Double base_y = steelPositionsJSONObject.getDouble("base_y");
                if (base_y == null) {
                    String msg = "从视觉子系统【接收钢板位置识别信息】索引[" + i + "]的钢板轮廓信息中[基于视觉基准点的钢板基准点y坐标]（base_y）不能为空";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    logger.error(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(jsonObject)+JSONObject.toJSONString(returnMap), keyMap));
                    return returnMap;
                }
                //C.如果当前对象的"基于横向的钢板顺时针偏移角度"为空，则提示"从视觉子系统【接收钢板位置识别信息】索引[当前索引]的钢板轮廓信息中[基于横向的钢板顺时针偏移角度]（offset_angle）不能为空"，结束处理。
                Double offset_angle = steelPositionsJSONObject.getDouble("offset_angle");
                if (offset_angle == null) {
                    String msg = "从视觉子系统【接收钢板位置识别信息】索引[" + i + "]的钢板轮廓信息中[基于横向的钢板顺时针偏移角度]（offset_angle）不能为空";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    logger.error(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(jsonObject)+JSONObject.toJSONString(returnMap), keyMap));
                    return returnMap;
                }
            }

            //（7）切割偏移量坐标转换处理。对"生产任务列表"中每个生产任务执行"切割偏移量坐标转换处理"。
            // TODO
            for (Tasks tasks : tasksList) {

            }

            //（8）更新生产任务列表的钢板轮廓位置识别信息。执行以下逻辑：
            // for (int i = 0; i < tasksList.size(); i++) {
            //     Tasks tasks = tasksList.get(i);
            //①　定义"匹配的钢板位置索引列表"变量List<int 视觉识别钢板轮廓的索引>。
            List<Integer> matched_steel_position_index_list = new LinkedList<>();
            //②　如果"生产任务列表"长度为1，则向"匹配的钢板位置索引列表"中插入0。否则执行以下逻辑：
            if (tasksList.size() == 1) {
                matched_steel_position_index_list.add(0);
            } else {
                //A.将"生产任务列表"按"钢板X方向偏移量"从小到大排序、"钢板Y方向偏移量"从小到大排序；
                tasksList = tasksList.stream().sorted(Comparator.comparingDouble(Tasks::getSteel_x_offset).thenComparingDouble(Tasks::getSteel_y_offset)).collect(Collectors.toList());
                //B.将"多张钢板轮廓的位置识别信息数组" 按 "基于视觉基准点的钢板基准点x坐标"从小到大排序、按 "基于视觉基准点的钢板基准点y坐标"从小到大排序。
                // 排序：按 base_x 升序，再按 base_y 升序
                steelPositionsList = steelPositionsList.stream().sorted(
                        Comparator.comparingDouble((JSONObject o) -> o.getDouble("base_x"))
                                .thenComparingDouble(o -> o.getDouble("base_y"))
                ).collect(Collectors.toList());

                //C.定义"当前匹配位置索引"变量int，设为0。
                int current_match_index = 0;

                //D.对"多张钢板轮廓的位置识别信息数组"进行两层嵌套循环，外层循环索引从0到（数组长度-2），内层循环索引从（外层当前索引+1）到（数组长度-1）。
                for (int j = 0; j <= steelPositionsList.size() - 2; j++) {
                    //外层循环内添加以下逻辑：
                    //a.计算"当前任务钢板与上一任务钢板偏移量X的差值"：（"当前匹配位置索引" + 1）的任务的"钢板X方向偏移量" - "当前匹配位置索引"的任务的"钢板X方向偏移量"
                    double offsetXDiff = tasksList.get(current_match_index + 1).getSteel_x_offset() - tasksList.get(current_match_index).getSteel_x_offset();
                    //b.计算"当前任务钢板与上一任务钢板偏移量Y的差值"：（"当前匹配位置索引" + 1）的任务的"钢板Y方向偏移量" - "当前匹配位置索引"的任务的"钢板Y方向偏移量"
                    double offsetYDiff = tasksList.get(current_match_index + 1).getSteel_y_offset() - tasksList.get(current_match_index).getSteel_y_offset();

                    for (int k = j + 1; k <= steelPositionsList.size() - 1; k++) {
                        //内层循环执行以下逻辑：
                        //a.计算"内层钢板轮廓与外层钢板轮廓基准点X的差值"：内层数组的"钢板基准点X坐标" - 外层数组的"钢板基准点X坐标"
                        double positionXDiff = steelPositionsList.get(k).getDouble("base_x") - steelPositionsList.get(j).getDouble("base_x");

                        //b.计算"内层钢板轮廓与外层钢板轮廓基准点Y的差值"：内层数组的"钢板基准点Y坐标" - 外层数组的"钢板基准点Y坐标"
                        double positionYDiff = steelPositionsList.get(k).getDouble("base_y") - steelPositionsList.get(j).getDouble("base_y");

                        //c.计算（当前任务钢板与上一任务钢板偏移量X的差值 - 内层钢板轮廓与外层钢板轮廓基准点X的差值）的绝对值。
                        //如果该绝对值大于系统参数"识别钢板位置最大允许偏差"，则内层循环continue处理。
                        // 注意：这里需要获取系统参数"识别钢板位置最大允许偏差"，暂时使用默认值
                        Double identifySteelMaxDeviation = StringUtils.getDoubleValue(stationService.getParam("identify_steel_max_deviation"));
                        double maxAllowableDeviation = identifySteelMaxDeviation == null ? 10.0 : identifySteelMaxDeviation; // 应从系统参数获取
                        if (Math.abs(offsetXDiff - positionXDiff) > maxAllowableDeviation) {
                            continue;
                        }

                        //d.计算（当前任务钢板与上一任务钢板偏移量Y的差值 - 内层钢板轮廓与外层钢板轮廓基准点Y的差值）的绝对值。
                        //如果该绝对值大于系统参数"识别钢板位置最大允许偏差"，则内层循环continue处理。
                        if (Math.abs(offsetYDiff - positionYDiff) > maxAllowableDeviation) {
                            continue;
                        }

                        //e.如果"外层循环当前索引"不在"匹配的钢板位置索引列表"变量中，则添加到该列表中；
                        //如果"内层循环当前索引"不在"匹配的钢板位置索引列表"变量中，则添加到该列表中。
                        if (!matched_steel_position_index_list.contains(j)) {
                            matched_steel_position_index_list.add(j);
                        }
                        if (!matched_steel_position_index_list.contains(k)) {
                            matched_steel_position_index_list.add(k);
                        }

                        //f.如果"匹配的钢板位置索引列表"长度与"生产任务列表"的长度一致，跳出所有循环。
                        if (matched_steel_position_index_list.size() == tasksList.size()) {
                            break;
                        }

                        //g.将"当前匹配位置索引"变量 设置为"匹配的钢板位置索引列表"的长度 - 1 。
                        //将外层循环索引设置为内层循环索引。
                        current_match_index = matched_steel_position_index_list.size() - 1;
                        // 注意：这里应该使用break跳出内层循环，而不是修改外层循环变量
                        break;
                    }

                    // 如果已经匹配完所有任务，跳出外层循环
                    if (matched_steel_position_index_list.size() == tasksList.size()) {
                        break;
                    }
                }
            }

            //③　如果"匹配的钢板位置索引列表"长度与"生产任务列表"长度不一致，执行以下逻辑：
            if (matched_steel_position_index_list.size() != tasksList.size()) {
                //A.记录日志提示"从视觉子系统【接收钢板位置识别信息】匹配出的钢板位置数量与就位钢板数量不一致"，详情记录"实际就位钢板数量为[生产任务列表的长度]，匹配钢板数量为["匹配的钢板位置索引列表"的长度]"。
                String msg = "从视觉子系统【接收钢板位置识别信息】匹配出的钢板位置数量与就位钢板数量不一致，实际就位钢板数量为[" + tasksList.size() + "]，匹配钢板数量为[" + matched_steel_position_index_list.size() + "]";
                logger.error(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(jsonObject), keyMap));

                //B.调用分拣与视觉接口"发送分拣过程异常信息"（error_code传"1"，error_message传"匹配出的钢板位置数量与就位钢板数量不一致"）。
                if (station3 != null) {
                    String visionShareFolder = station3.getVisionShareFolder();
                    if (visionShareFolder.contains("{STATION_SHORT_NAME3}")) {
                        visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", station3.getStationShortName());
                    }
                    if (!visionShareFolder.endsWith("\\")) {
                        visionShareFolder = visionShareFolder + "\\";
                    }
                    JSONObject errorObject = new JSONObject();
                    errorObject.put("error_code", 1);
                    errorObject.put("error_message", "匹配出的钢板位置数量与就位钢板数量不一致");

                    if("1".equals(visionInterfaceType)){
                        //发送分拣过程异常信息
                        DefaultVisionSenderService.OperationResult isSendJson = DefaultVisionSenderService.getSender("", ReturnTemplateVisionSenderService.class)
                                .sendVisionReportPost("2114",station3.getVisionShareFolder(),errorObject,station3,"",keyMap);
                        if (isSendJson.getCode() == 0) {
                            msg = "向视觉子系统发送【发送分拣过程异常信息】发送成功";
                            logger.info(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(errorObject)+JSON.toJSONString(isSendJson.getResponse()), keyMap));
                        }
                    }else{
                        //{yyyyMMddHHmmssSSS}_{二级工位编号}_error.json
                        FileUtil.writeFile(visionShareFolder + DateUtils.getCurrentYYYYMMDDHHMMSSNew() + "_" + station3.getParentId() + "_error.json", errorObject.toJSONString(), logStationNo, keyMap);
                        msg = "向视觉子系统发送【发送分拣过程异常信息】发送成功";
                        logger.info(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(errorObject), keyMap));
                    }
                }
                //C.设置"是否给中控报工"为"true"；设置"报工结束方式"为"3处理失败"。
                isReportToCCS = TRUE;
                endForm = 3;

                //D.结束处理。
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                return returnMap;
            }

            //④　遍历生产任务列表，从"匹配的钢板位置索引列表"对应索引位置找出入参中"多张钢板轮廓的位置识别信息"中的钢板位置轮廓，
            //更新"当前生产任务"的"钢板基准点X"为"基于视觉基准点的钢板基准点x坐标"、"钢板基准点Y"为"基于视觉基准点的钢板基准点y坐标"、
            //"钢板实际角度"为"基于横向的钢板顺时针偏移角度"、"任务顺序号"为当前索引+1。
            for (int index = 0; index < tasksList.size(); index++) {
                Tasks currentTask = tasksList.get(index);
                int positionIndex = matched_steel_position_index_list.get(index);
                JSONObject steelPosition = steelPositionsList.get(positionIndex);

                // 更新任务信息
                currentTask.setSteel_base_x(steelPosition.getDouble("base_x"));
                currentTask.setSteel_base_y(steelPosition.getDouble("base_y"));
                currentTask.setSteel_actual_angle(steelPosition.getDouble("offset_angle"));
                currentTask.setTask_sort_number(index + 1);

            }

            //⑤　将上面更新后的"生产任务列表"保存到数据库中。
            for (Tasks task : tasksList) {
                receiveTaskService.save(task);
            }

            //⑥　设置"是否给中控报工"为"true"；
            isReportToCCS = TRUE;
            // }

        } finally {
            returnMap.put("response_result","0");
            returnMap.put("response_data","从交互设备接收【接收钢板位置识别信息】接收成功");
            logger.info(logService.formatMap("从交互设备接收【接收钢板位置识别信息】接收成功", logStationNo, JSONObject.toJSONString(jsonObject)+JSONObject.toJSONString(returnMap), keyMap));
            //（9）在finally中执行以下逻辑：
            //给中控系统报工。如果"是否给中控报工"变量为"true"，遍历上面更新后的"生产任务列表"，组织报文，
            //调用分拣与中控接口"反馈钢板位置识别完成"。接口参数说明如下：
            List<Tasks> newTasksList = tasksList;

            int newEndForm = endForm;

            if (isReportToCCS == TRUE) {
                Thread thread = new Thread(() -> {
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }

                    // 遍历"生产任务列表"组织报文
                    for (Tasks task : newTasksList) {
                        sortingCompletedStationService.stationCompletionReport(task.getTask_group_no(), station_no, task.getCasing_model(), newEndForm);
                        break;
                    }
                });
                thread.start();
            }

            return returnMap;
        }
    }

}
