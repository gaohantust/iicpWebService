package com.tjpd.sortingMatching.ccs.startSortTask.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.CodingTaskService;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.ManualStartSortTaskService;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.RecognizeSteelPositionService;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.StartSortTaskService;
import com.tjpd.sortingMatching.ccs.startTask.servive.StartTaskCommonService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Controller
@RequestMapping("/sortingMatching/ccs/receiveSteelReady")
public class StartSortTaskController extends BaseController<BusinessEntity> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(StartSortTaskController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private StartSortTaskService startSortTaskService;
    @Autowired
    private StationService stationService;//工位表
    @Autowired
    private ManualStartSortTaskService manualStartSortTaskService;
    @Autowired
    private CodingTaskService codingTaskService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private StartTaskCommonService startTaskCommonService;
    @Autowired
    private RecognizeSteelPositionService recognizeSteelPositionService;

    /**
     * 接收中控下发开始分拣任务
     * 接收钢板就位
     */
    @RequestMapping("/service.do")
    @ResponseBody
    public IicpResponseBody startSortTask(@RequestBody IicpRequestBody data) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();

        JSONObject jsonObject = null;
        AtomicReference<String> atomicReference = new AtomicReference<>();
        atomicReference.set("XTJK");

        String logStationNo = atomicReference.get();
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logMsg = "";
        if(data.getResend_status() == 0){
            String interfaceUrl = stationService.getInterfaceUrl("1104");
            data.setRESEND_URL(interfaceUrl);
        }
        try {
            jsonObject = JSON.parseObject(JSON.toJSONString(data, SerializerFeature.WriteMapNullValue));
        } catch (Exception e) {
            logMsg = "从中控子系统接收【接收钢板就位】报文格式错误";
            keyFieldsMap.put("ERROR", e.getStackTrace());
            log.error(logService.formatMap(logMsg, logStationNo, "", keyFieldsMap));
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setStationNo1(atomicReference.get());
            return iicpResponseBody;
        }
        //(一)定义“生产任务列表”变量List<Task>。
        LinkedList<Tasks> taskList = new LinkedList<>();
        //(二)定义“接口任务信息列表 List<Map<String,Object>>”。
        LinkedList<Map<String, Object>> interfaceTaskInfoList = new LinkedList<>();

        //查看任务是否存在delete_steel_plate_data_time天之前的任务--仅仅查看任务情况，与业务逻辑无关----start
        try {
            //获取delete_steel_plate_data_time参数
            String delete_steel_plate_data_time = receiveTaskService.getParam("delete_steel_plate_data_time");
            //如果delete_steel_plate_data_time存在，获取delete_steel_plate_data_time天之前的日期
            if (StringUtils.isNotEmpty(delete_steel_plate_data_time)) {
                int deleteSteelPlateDataTime = Integer.parseInt(delete_steel_plate_data_time);
                Date deleteDate = DateUtils.getDayBeforeDate(deleteSteelPlateDataTime+1);
                Tasks tasks = receiveTaskService.getFirstTaskBeforeDate(deleteDate);
                if(tasks != null){
                    //获取打印日志的工位号
                    JSONObject request_data = jsonObject.getJSONObject("request_data");
                    if(request_data != null && !request_data.isEmpty()){
                        String station_no = request_data.getString("station_no");
                        if (StringUtils.isNotEmpty(station_no)) {
                            Station secondLayerStation = stationService.getStationByNo(station_no);
                            if(secondLayerStation != null){
                                atomicReference.set(secondLayerStation.getStationNoL1());
                            }
                        }
                    }
                    String logMsgForTask = "历史生产任务数据未定时清理，这将影响系统处理速度。请尽快检查数据清理程序和配置";
                    LinkedHashMap<String, Object> keyFieldsMapForTask = new LinkedHashMap<>();
                    String earliestTaskDate = DateUtils.getCurrentYYYYMMDDHHMMSS(tasks.getEntity_createdate());
                    keyFieldsMapForTask.put("DETAIL", "最早的生产任务下发时间为[" + earliestTaskDate + "],请检查数据清理程序和配置");
                    log.warn(logService.formatMap(logMsgForTask, atomicReference.get(), "", keyFieldsMapForTask));
                }
            }
        } catch (Exception e){
            String logMsgForTask = "从中控子系统接收【接收钢板就位】获取历史生产任务数据异常，不影响正常业务逻辑";
            LinkedHashMap<String, Object> keyFieldsMapForTask = new LinkedHashMap<>();
            keyFieldsMapForTask.put("ERROR", StringUtils.getExceptionInfo(e));
            log.debug(logService.formatMap(logMsgForTask, atomicReference.get(), "", keyFieldsMapForTask));
        }
        //查看任务是否存在delete_steel_plate_data_time天之前的任务--仅仅查看任务情况，与业务逻辑无关----end

        //数据正确性验证方法
        String requestStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        try {
            //(三)调用“数据验证方法”“多任务数据验证”方法。
            Object[] obj = startSortTaskService.multiTaskValidate(taskList, jsonObject, interfaceTaskInfoList, atomicReference, keyFieldsMap);
            Station station2 = (Station) obj[0];//工位编号
            iicpResponseBody = (IicpResponseBody)obj[1];//响应报文
            iicpResponseBody.setStationNo1(atomicReference.get());
            if (iicpResponseBody.getResponse_result() != null && !"0".equals(iicpResponseBody.getResponse_result())) {
                return iicpResponseBody;
            }

            String unFinishTasNo = receiveTaskService.getUnFinishTasNo(station2.getStationNo());
            if(StringUtils.isNotEmpty(unFinishTasNo)){
                String detail = "上一个任务["+unFinishTasNo+"]还未成功发送强制结束信号";
                logMsg = "从中控子系统接收【接收钢板就位】当前工位上一个任务还未成功发送强制结束信号，不能开始新任务";
                keyFieldsMap.put("DETAIL",detail);
                iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
                iicpResponseBody.setResponse_result(2);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, atomicReference.get(),
                        requestStr+JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }

            //(四)调用“钢板就位公共处理”方法。
            iicpResponseBody = startSortTaskService.commonPreProcess(taskList, jsonObject, station2.getStationNo(), keyFieldsMap);
            //(五)如果上面获取的二级工位实体的“工位类型”为“2301识别钢板位置工位”，调用“识别钢板位置工位钢板就位”，返回ResponseBody，结束处理。
            if (Global.stationType_2301==station2.getStationType()){
                log.info(logService.formatMap("从中控系统接收【接收钢板就位】钢板识别工位，开始处理", atomicReference.get(), "", keyFieldsMap));
                iicpResponseBody = recognizeSteelPositionService.recognizeSteelPosition(taskList, jsonObject, station2);
                return iicpResponseBody;
            }
            if (iicpResponseBody.getResponse_result().equals("0")) {
//                String s = JSON.toJSONString(jsonObject.get("request_data"));
//                JSONObject check_data = JSON.parseObject(s);
//                boolean simulatedException = isSimulatedException(check_data);
//                if (simulatedException) {
//                    throw new Exception("模拟异常信号");
//                }
                boolean isSortingType = station2.getIsSortingType();
                boolean isManualSortingType = station2.getIsManualSortingType();
                boolean isCodingType = station2.getIsCodingType();
                if(isSortingType || isManualSortingType || isCodingType){
//                    Map<String,Object> detail = new LinkedHashMap<>();
//                    if(StringUtils.getDoubleValue(check_data.getDouble("center_reach_left")) > 0 || StringUtils.getDoubleValue(check_data.getDouble("center_reach_right")) > 0){
//                        detail.put("center_reach_left",StringUtils.getDoubleValue(check_data.getDouble("center_reach_left")));
//                        detail.put("center_reach_right",StringUtils.getDoubleValue(check_data.getDouble("center_reach_right")));
//                    }
//                    keyFieldsMap.put("DETAIL",detail);
                    log.info(logService.formatMap("从中控子系统接收【接收钢板就位】开始处理", atomicReference.get(), "", keyFieldsMap));
                }
                if (isSortingType) {
                    //(二)如果上面获取的二级工位实体中“是否（自动）分拣工位”为“true（是）”，调用“多任务自动分拣工位钢板就位”。
                    log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】--自动分拣开始", atomicReference.get(), null, keyFieldsMap));
//                    iicpResponseBody = startSortTaskService.singleTaskProcess(jsonObject, atomicReference, keyFieldsMap,station2);
                    startSortTaskService.multiTaskProcess(taskList, interfaceTaskInfoList, atomicReference, keyFieldsMap, station2, iicpResponseBody);
                    log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】--自动分拣结束", atomicReference.get(), null, keyFieldsMap));
                }
                //(七)如果上面获取的二级工位实体中“是否人工分拣工位”为“true（是）”，调用“人工分拣工位钢板就位”。
                if (isManualSortingType) {
                    log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】--人工分拣开始", atomicReference.get(), null, keyFieldsMap));
                    iicpResponseBody = manualStartSortTaskService.process(jsonObject, atomicReference, keyFieldsMap,station2);
                    log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】--人工分拣结束", atomicReference.get(), null, keyFieldsMap));
                }
                //(八)如果工位信息的“是否打码工位”为“true”,调用“自动打码工位钢板就位”。
                if (isCodingType) {
                    log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】--自动打码开始", atomicReference.get(), null, keyFieldsMap));
                    iicpResponseBody = codingTaskService.process(jsonObject, atomicReference, keyFieldsMap,station2);
                    log.debug(logService.formatMap("从中控子系统接收【接收钢板就位】--自动打码结束", atomicReference.get(), null, keyFieldsMap));
                }

                if(!"0".equals(iicpResponseBody.getResponse_result())){
                    logMsg = StringUtils.getStringValue(iicpResponseBody.getResponse_data());
                    log.error(logService.formatMap(logMsg, atomicReference.get(),
                            requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                }else{
                    logMsg = "从中控子系统接收【接收钢板就位】完成处理";
                    log.info(logService.formatMap(logMsg, atomicReference.get(),
                            requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                }

                iicpResponseBody.setStationNo1(atomicReference.get());
            }

        } catch (Exception e) {
            logMsg = "从中控子系统接收【接收钢板就位】完成处理，出现错误";
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap(logMsg, atomicReference.get(),requestStr, keyFieldsMap));
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setStationNo1(atomicReference.get());
        } finally {
            logMsg = "从中控子系统接收【接收钢板就位】完成处理，退出处理";
            log.debug(logService.formatMap(logMsg, atomicReference.get(),
                    requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
        }
        return iicpResponseBody;
    }

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }

}
