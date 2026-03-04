package com.tjpd.sortingMatching.ccs.plc.startSortTaskFromPLC;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.serotonin.modbus4j.exception.ErrorResponseException;
import com.serotonin.modbus4j.exception.ModbusInitException;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.plc.bean.ReturnStartSortTask;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.ReturnStartSortTaskS7;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.startSortTask.controller.StartSortTaskController;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 *钢板就位开始分拣（森峰）
 */
@Service
public class StartSortTaskFromPLCService {
    @Autowired
    private CasingService casingService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private StartSortTaskController startSortTaskController;
    @Autowired
    private ReadWrite readWrite;
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(StartSortTaskFromPLCService.class);
    private final LogService logService = new LogService();


    /**
     * 数据正确性验证
     * @param taskNo 任务编号
     * @param casingModel 套料图型号
     * @param stationNo2 二级分拣工位编号
     * @param steel_x_offset X方向偏移
     * @param steel_y_offset Y方向偏移
     * @param steel_angle_offset 偏移角度
     * @param plcType 
     * Ads配置	4
     * Modbus配置	3
     * S7配置	1
     * @return
     * @throws ErrorResponseException
     * @throws ModbusTransportException
     * @throws ModbusInitException
     */
    public boolean validate(String taskNo,String casingModel,String stationNo2, double steel_x_offset,double steel_y_offset,double steel_angle_offset,
          double centerReachLeft,double centerReachRight,String log_station,int plcType) throws ErrorResponseException, ModbusTransportException, ModbusInitException {
//        ReturnStartSortTask returnStartSortTask = new ReturnStartSortTask();
//        returnStartSortTask.setTaskNo(taskNo);
//        returnStartSortTask.setStationNo2(stationNo2);
//        returnStartSortTask.setCasingModel(casingModel);
//
//        ReturnStartSortTaskS7 returnStartSortTaskS7 = new ReturnStartSortTaskS7();
//        returnStartSortTaskS7.setTaskNo(taskNo);
//        returnStartSortTaskS7.setStationNo2(stationNo2);
//        returnStartSortTaskS7.setCasingModel(casingModel);
//
//        Station stationByNo = casingPartService.getStationByNo(stationNo2);
//        LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
//        logMap.put("Status","1_正常");
//        logMap.put("TASK_NO",taskNo);
//        if(centerReachLeft <= 0 && centerReachRight <= 0){
//            if (StringUtils.isNotEmpty(taskNo)){
//                String hql = "from Tasks where task_no = '"+taskNo+"' ";
//                List<Tasks> all = receiveTaskService.findAll(hql);
//                if(!all.isEmpty()){
//                    if (plcType==3){
//                        returnStartSortTask.setStatus(2);
//                        returnStartSortTask.setErrorCode(1);
//                        Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnStartSortTask), new TypeReference<Map<String, Object>>(){});
//                        log.error(logService.formatMap("【转换】从PLC接收【钢板就位开始分拣】任务编号或任务号已存在，不能重复下发", log_station, JSON.toJSONString(returnStartSortTask), logMap));
//                        readWrite.writeModbusAdsPLC("returnStartSortTask",map,log_station);
//                    }
//                    if (plcType==1){
//                        returnStartSortTaskS7.setStatus(2);
//                        returnStartSortTaskS7.setErrorCode(1);
//                        String toJSONString = JSON.toJSONString(returnStartSortTaskS7, SerializerFeature.WriteMapNullValue);
//                        Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
//                        log.error(logService.formatMap("【转换】从PLC接收【钢板就位开始分拣】任务编号或任务号已存在，不能重复下发", log_station, JSON.toJSONString(returnStartSortTask), logMap));
//                        log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】开始--任务号："+taskNo, log_station,
//                                JSON.toJSONString(JSON.toJSONString(returnStartSortTask)), null));
//                        readWrite.writeS7PLC("returnStartSortTask",map,log_station);
//                        log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】结束--任务号："+taskNo, log_station,
//                                JSON.toJSONString(JSON.toJSONString(returnStartSortTask)), null));
//                    }
//
//                    return false;
//                }
//            }
//        }
//
//        if (StringUtils.isEmpty(stationNo2)){
//            // 根据“分拣工位号”，调用“调取缓存数据通用方法”接口中的getStationByNo方法，从缓存中获取停靠位对应的工位，
//            // 如果工位不存在，则则组装map数据，状态为2、任务编号、套料图型号，二级分拣工位编号和异常码2，
//            // 调用“写入PLC数据方法”，通过“反馈钢板到达分拣工位情况”接口向PLC写入数据。
//            if (plcType==3){
//                returnStartSortTask.setStatus(2);
//                returnStartSortTask.setErrorCode(9);
//                Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnStartSortTask), new TypeReference<Map<String, Object>>(){});
//                log.error(logService.formatMap("【转换】从PLC接收【钢板就位开始分拣】分拣工位号不能为空", log_station,
//                        JSON.toJSONString(returnStartSortTask), logMap));
//                readWrite.writeModbusAdsPLC("returnStartSortTask",map,log_station);
//            }
//            if (plcType==1){
//                returnStartSortTaskS7.setStatus(2);
//                returnStartSortTaskS7.setErrorCode(9);
//                String toJSONString = JSON.toJSONString(returnStartSortTaskS7, SerializerFeature.WriteMapNullValue);
//                Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
//                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】开始--任务号："+taskNo, log_station,
//                        JSON.toJSONString(JSON.toJSONString(returnStartSortTask)), null));
//                readWrite.writeS7PLC("returnStartSortTask",map,log_station);
//                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】结束--任务号："+taskNo, log_station,
//                        JSON.toJSONString(JSON.toJSONString(returnStartSortTask)), null));
//            }
//
//            return false;
//        }
//
//        //（3）验证“分拣工位号”是否存在。
//        if (stationByNo==null){
//            // 根据“分拣工位号”，调用“调取缓存数据通用方法”接口中的getStationByNo方法，从缓存中获取停靠位对应的工位，
//            // 如果工位不存在，则则组装map数据，状态为2、任务编号、套料图型号，二级分拣工位编号和异常码2，
//            // 调用“写入PLC数据方法”，通过“反馈钢板到达分拣工位情况”接口向PLC写入数据。
//            if (plcType==3){
//                returnStartSortTask.setStatus(2);
//                returnStartSortTask.setErrorCode(2);
//                Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnStartSortTask), new TypeReference<Map<String, Object>>(){});
//                log.error(logService.formatMap("【转换】从PLC接收【钢板就位开始分拣】分拣工位号不存在", log_station,
//                        JSON.toJSONString(returnStartSortTask), logMap));
//                readWrite.writeModbusAdsPLC("returnStartSortTask",map,log_station);
//            }
//            if (plcType==1){
//                returnStartSortTaskS7.setStatus(2);
//                returnStartSortTaskS7.setErrorCode(2);
//                String toJSONString = JSON.toJSONString(returnStartSortTaskS7, SerializerFeature.WriteMapNullValue);
//                Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
//                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】开始--任务号："+taskNo, log_station,
//                        JSON.toJSONString(JSON.toJSONString(returnStartSortTask)), null));
//                readWrite.writeS7PLC("returnStartSortTask",map,log_station);
//                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】结束--任务号："+taskNo, log_station,
//                        JSON.toJSONString(JSON.toJSONString(returnStartSortTask)), null));
//            }
//
//            return false;
//        }
//        logMap.put("station_no2",stationNo2+","+stationByNo.getStationShortName());
//        //（1）验证“套料图型号”是否为空。
//        if (StringUtils.isEmpty(casingModel)) {
//            // 如果套料图型号为空，
//            // 组装map数据，状态为2、任务编号、套料图型号，二级分拣工位编号和异常码8，
//            // 调用“写入PLC数据方法”，通过“反馈钢板到达分拣工位情况”接口向PLC写入数据。 "returnStartSortTask"
//            if (plcType==3){
//                returnStartSortTask.setErrorCode(8);
//                returnStartSortTask.setStatus(2);
//                Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnStartSortTask), new TypeReference<Map<String, Object>>(){});
//                log.error(logService.formatMap("【转换】从总线PLC接收【钢板就位开始分拣】套料图型号不能为空", log_station,
//                        JSON.toJSONString(returnStartSortTask), logMap));
//                readWrite.writeModbusAdsPLC("returnStartSortTask",map,log_station);
//            }
//            if (plcType==1){
//                returnStartSortTaskS7.setStatus(8);
//                returnStartSortTaskS7.setErrorCode(2);
//                String toJSONString = JSON.toJSONString(returnStartSortTaskS7, SerializerFeature.WriteMapNullValue);
//                Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
//                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】开始--任务号："+taskNo, log_station,
//                        JSON.toJSONString(JSON.toJSONString(returnStartSortTask)), null));
//                readWrite.writeS7PLC("returnStartSortTask",map,log_station);
//                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】结束--任务号："+taskNo, log_station,
//                        JSON.toJSONString(JSON.toJSONString(returnStartSortTask)), null));
//            }
//
//            return false;
//        }
//
//        logMap.put("CASING_MODEL", casingModel);
//        //（2）验证“套料图型号”是否存在。
//        Casings casings = casingService.findByField("casing_model", casingModel);
//        if (casings==null){
//            // 根据套料图型号从“套料图表”查询数据，
//            // 如果数据不存在，则组装map数据，状态为2、任务编号、套料图型号，二级分拣工位编号和异常码3，
//            // 调用“写入PLC数据方法”，通过“反馈钢板到达分拣工位情况”接口向PLC写入数据。
//            returnStartSortTask.setStatus(2);
//            returnStartSortTask.setErrorCode(3);
//            Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnStartSortTask), new TypeReference<Map<String, Object>>(){});
//            log.error(logService.formatMap("【转换】从总线PLC接收【钢板就位开始分拣】套料图型号不存在", log_station,
//                    JSON.toJSONString(returnStartSortTask), logMap));
//            readWrite.writeModbusAdsPLC("returnStartSortTask",map,log_station);
//            return false;
//        }
//
//
//
//        // 验证“分拣工位号”对应的生产任务是否存在，
//        // 根据工位编号从“生产任务表”获取已下发和执行中的任务数据，如果存在，则组装 map 数据.状态为2、任务编号、套料图型号，二级分拣工位编号和异常码 59，
//        // 调用“写入 PLC 数据方法”，通过“反馈钢板到达分拣工位情况”接口向 PLC写入数据。
//        String hql = "from Tasks where station_no = '"+stationNo2+"' and task_status in (-1,1)";
//        List<Tasks> all = receiveTaskService.findAll(hql);
//        if(!all.isEmpty()){
//            returnStartSortTask.setStatus(2);
//            returnStartSortTask.setErrorCode(59);
//            Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnStartSortTask), new TypeReference<Map<String, Object>>(){});
//            log.error(logService.formatMap("【转换】从PLC接收【钢板就位开始分拣】已存在正在进行的任务", log_station,
//                    JSON.toJSONString(returnStartSortTask), logMap));
//            readWrite.writeModbusAdsPLC("returnStartSortTask",map,log_station);
//            return false;
//        }
//
//
//        log.debug(logService.formatMap("从PLC接收钢板就位信号-验证数据结束", log_station,
//                null, null));
        return true;
    }
    /**
     * 数据业务处理
     * @param taskNo 任务编号
     * @param casingModel 套料图型号
     * @param stationNo2 二级分拣工位编号
     * @param steel_x_offset X方向偏移
     * @param steel_y_offset Y方向偏移
     * @param steel_angle_offset 偏移角度
     * @return
     * @throws ErrorResponseException
     * @throws ModbusTransportException
     * @throws ModbusInitException
     */
    public boolean process(String taskNo,String casingModel,String stationNo2,double steel_x_offset,double steel_y_offset,double steel_angle_offset,double centerReachLeft,double centerReachRight,String log_station,int plcType) throws Exception {
        if (log_station.isEmpty()){
            log_station = "XTJK";
        }
        Station station = casingPartService.getStationByNo(stationNo2);
        String stationShortName = "";
        if (null != station) {
            stationShortName = station.getStationShortName();
        }
//        Casings casings = casingService.findByField("casing_model", casingModel);
//        int casingsStatus = casings.getStatus();
//
//        log.debug(logService.formatMap("从PLC接收钢板就位信号-业务处理开始--生产任务编号："+taskNo, log_station, null, null));
//        if(StringUtils.isNotEmpty(taskNo) && StringUtils.isNotEmpty(casingModel)){
//            List<Map<String,Object>> earliestNotProducedTask =getEarliestNotProducedTask();//获取最早未生产任务
//            if(earliestNotProducedTask.size() == 0){
//                taskNo = StringUtils.getStringValue(earliestNotProducedTask.get(0).get("task_no"));
//                casingModel = StringUtils.getStringValue(earliestNotProducedTask.get(0).get("casing_model"));
//            }
//        }
//        Tasks taskFind = receiveTaskService.findByField("task_no",taskNo);
//        if(taskFind == null){
//            //删除停靠位为空的任务
//            List<Tasks> tasksList = receiveTaskService.findAll();
//            for (Tasks tasks : tasksList) {
//                String station_no = tasks.getStation_no();
//                if (StringUtils.isEmpty(station_no)) {
//                    receiveTaskService.deleteById(tasks.getId());
//                }
//            }
//
//            if (casingsStatus!=2 && casingsStatus!=3){
//                //一、如果套料图状态不为2（解析配置成功）和3（部分解析配置成功）时：
//                //插入生产任务表。
//                //任务编号：如果入参的任务编号为空，则自动生成任务编号。自动生成任务编号规则：“T”+yyyyMMddHHmmssSSS。
//                //子任务编号：同任务编号。
//                //套料图型号：入参套料图型号。
//                //套料图状态：1。
//                //任务状态：-1（已下发）。
//                //是否自动分拣工件：1。
//                //停靠位：入参停靠位。
//                //开始时间：当前系统时间。
//                Tasks tasks = new Tasks();
//                String currentYYYYMMDDHHMMSSSSS = DateUtils.getCurrentYYYYMMDDHHMMSSSSS();
//                if (StringUtils.isEmpty(taskNo)) {
//                    taskNo = "T"+ currentYYYYMMDDHHMMSSSSS;
//                }
//                tasks.setTask_no(taskNo);
//                //  tasks.setSub_task_no(taskNo);
//                tasks.setCasing_model(casingModel);
//                tasks.setStatus(1);
//                tasks.setTask_status(-1);
//                tasks.setAuto_sorting(1);
//                tasks.setStation_no(stationNo2);
//                tasks.setStart_time(DateUtils.formatDateStr(currentYYYYMMDDHHMMSSSSS));
//                tasks.setSteel_x_offset(steel_x_offset);
//                tasks.setSteel_y_offset(steel_y_offset);
//                tasks.setSteel_angle_offset(steel_angle_offset);
//                tasks.setCenter_reach_left(centerReachLeft);
//                tasks.setCenter_reach_right(centerReachRight);
//                tasks.setTask_type(0);
//                receiveTaskService.save(tasks);
//                log.debug(logService.formatMap("从PLC接收钢板就位信号-新增任务数据1--生产任务编号："+taskNo, log_station,
//                        JSON.toJSONString(tasks), null));
//            }else {
//                //二、如果套料图状态为2（解析配置成功）和3（部分解析配置成功）时：
//                //（1）插入生产任务表。
//                //①　获取套料图信息。根据套料图型号从“套料图表”获取套料图信息。
//                //②　组织数据插入到“生产任务表”。
//                //插入表参数说明:
//                //任务编号：如果入参的任务编号为空，则自动生成任务编号。自动生成任务编号规则：“T”+yyyyMMddHHmmssSSS。
//                //子任务编号：同任务编号。
//                //套料图型号：入参套料图型号。
//                //套料图状态：从第①步中获取。
//                //任务状态：-1（已下发）。
//                //套料图文件下载路径：
//                // stationService.getParam("local_data_folder")+“\..\..\”+调用getParam("sys_code")+“casings\temp\”+第①步套料图型号+“_”+第①步套料图厚度+“.dxf”。
//                //钢板材质：从第①步中获取。
//                //钢板长度：从第①步中获取。
//                //钢板宽度：从第①步中获取。
//                //钢板厚度：从第①步中获取。
//                //是否自动分拣工件：1。
//                String localDataFolder = casingService.getParam("local_data_folder");
//                String sysCode = casingService.getParam("sys_code");
//                Tasks tasks = new Tasks();
//                String currentYYYYMMDDHHMMSSSSS = DateUtils.getCurrentYYYYMMDDHHMMSSSSS();
//                if (StringUtils.isEmpty(taskNo)) {
//                    taskNo = "T"+ currentYYYYMMDDHHMMSSSSS;
//                }
//                String task_id = taskNo;
//                tasks.setId(task_id);
//                tasks.setTask_no(taskNo);
//                //tasks.setSub_task_no(taskNo);
//                tasks.setCasing_model(casingModel);
//                tasks.setStatus(casingsStatus);
//                tasks.setTask_status(-1);
//                tasks.setCasing_url(localDataFolder+"\\..\\..\\"+sysCode+"\\casings\\temp\\"+casings.getCasing_model()+"_"+casings.getSteel_thickness()+".dxf");
//                tasks.setSteel_material(casings.getSteel_material());
//                tasks.setSteel_length(casings.getSteel_length());
//                tasks.setSteel_width(casings.getSteel_width());
//                tasks.setSteel_thickness(casings.getSteel_thickness());
//                tasks.setAuto_sorting(1);
//                tasks.setFeedback_successful(1);
//                tasks.setSteel_x_offset(steel_x_offset);
//                tasks.setSteel_y_offset(steel_y_offset);
//                tasks.setSteel_angle_offset(steel_angle_offset);
//                tasks.setCenter_reach_left(centerReachLeft);
//                tasks.setCenter_reach_right(centerReachRight);
////            tasks.setStation_no(stationNo2);
////            tasks.setStart_time(DateUtils.formatDateStr(currentYYYYMMDDHHMMSSSSS));
//                tasks.setTask_type(0);
//                receiveTaskService.save(tasks);
//                log.debug(logService.formatMap("从PLC接收钢板就位信号-新增任务数据2--任务号："+taskNo, log_station,
//                        JSON.toJSONString(tasks), null));
//                //已反馈解析成功结果：0。
//                //（2）插入生产任务子表。
//                //①　获取套料图工件列表。根据第（1）步中的①获取套料图表id，在根据套料图表id从“套料图工件表”获取工件列表。
//                List<CasingPart> casingPartList = casingPartService.findByCasingId(casings.getId());
//                ArrayList<TaskParts> taskPartsArrayList = new ArrayList<>();
//                casingPartList.forEach(casingPart -> {
//                    //②　遍历第①获取的套料图工件列表，将套料图工件插入到“生产任务子表”。
//                    TaskParts taskParts = new TaskParts();
//                    taskParts.setTask_id(task_id);
//                    taskParts.setPart_model(casingPart.getPart_model());
//                    taskParts.setPart_flow(casingPart.getPart_flow());
//                    taskParts.setPart_no(casingPart.getPart_no());
//                    taskParts.setGraph_code_content(casingPart.getGraph_code_content());
//                    taskParts.setPlain_code_content(casingPart.getPlain_code_content());
//                    taskParts.setSort_number(casingPart.getSort_number());
//                    taskParts.setPart_model_qty(casingPart.getPart_model_qty());
//                    taskParts.setPart_lenth(casingPart.getPart_length());
//                    taskParts.setPart_width(casingPart.getPart_width());
//                    taskParts.setPart_thickness(casingPart.getPart_thickness());
//                    taskParts.setPart_weight(casingPart.getPart_weight());
//                    taskParts.setSize_type_no(casingPart.getSize_type_no());
//                    taskParts.setSize_type_id(casingPart.getSize_type_id());
//                    taskParts.setProcess_route(casingPart.getProcess_route());
//                    taskParts.setMachine_type(casingPart.getMachine_type());
//                    taskParts.setAuto_sorting(casingPart.getAuto_sorting());
//                    taskParts.setCoding_result(-1);
//                    receiveTaskPartsService.save(taskParts);
//                    taskPartsArrayList.add(taskParts);
//                });
//                log.debug(logService.formatMap("从PLC接收钢板就位信号-新增任务子表数据--任务号："+taskNo, log_station,
//                        JSON.toJSONString(taskPartsArrayList), null));
//            }
//        }else{
//            taskFind.setStation_no("");
//            taskFind.setStation_no3("");
//            taskFind.setTask_status(-1);
//            taskFind.setCenter_reach_left(centerReachLeft);
//            taskFind.setCenter_reach_right(centerReachRight);
//            receiveTaskService.save(taskFind);
//        }
        //组织数据，调用核心钢板就绪
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_name("接收钢板就位");
        sanyRequestBody.setRequest_time(DateUtils.getDate());
//        sanyRequestBody.setRequest_code("接收钢板就位-"+taskNo);
        sanyRequestBody.setRequest_code(UUID.randomUUID().toString());
        JSONObject request_data = new JSONObject();
        request_data.put("task_no",taskNo);
        request_data.put("casing_model",casingModel);
        request_data.put("station_no",stationNo2);
        request_data.put("offset_x",steel_x_offset);
        request_data.put("offset_y",steel_y_offset);
        request_data.put("offset_angle",steel_angle_offset);
        request_data.put("center_reach_left",centerReachLeft);
        request_data.put("center_reach_right",centerReachRight);
        sanyRequestBody.setRequest_data(request_data);
        log.debug(logService.formatMap("从PLC接收钢板就位信号-组织数据调用开始分拣--任务号："+taskNo, log_station,
                JSON.toJSONString(sanyRequestBody), null));

        IicpResponseBody validate = startSortTaskController.startSortTask(sanyRequestBody);
        Map<String,Object> mapResponseBody = validate.getOther();
        if(null != mapResponseBody){
            if(StringUtils.isEmpty(taskNo)){
                taskNo = StringUtils.getStringValue(mapResponseBody.get("task_no"));
            }
            if(StringUtils.isEmpty(casingModel)){
                casingModel = StringUtils.getStringValue(mapResponseBody.get("casing_model"));
            }
        }

        log.debug(logService.formatMap("从PLC接收钢板就位信号-组织数据调用开始分拣结束--任务号："+taskNo, log_station, JSON.toJSONString(sanyRequestBody), null));

        LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
        logMap.put("STATUS","1_正常");
        logMap.put("STATION_NO2",stationNo2+stationShortName);
        logMap.put("TASK_NO",taskNo);
        logMap.put("CASING_MODEL",casingModel);

        log.debug(logService.formatMap("【转换】向总线PLC发送【钢板就位开始分拣】发送成功", log_station, JSON.toJSONString(sanyRequestBody), logMap));
        //（3）组织报文并调用“接收钢板就位”接口。
        //①　根据任务编号，套料图型号和工位编号组成SanyRequestBody
        //②　调用分拣系统“StartSortTaskService”类中的“validate”方法，
        // 如果返回iicpResponseBody对象的response_result不为0，
        String response_result = validate.getResponse_result();
        if (!"0".equals(response_result)){
            // 则根据返回信息调用“写入PLC数据方法”，
            // 通过“反馈钢板到达分拣工位情况”接口向PLC写入数据，执行下一步。
            if (plcType==3){
                ReturnStartSortTask returnStartSortTask = new ReturnStartSortTask();
                returnStartSortTask.setTaskNo(taskNo);
                returnStartSortTask.setStationNo2(stationNo2);
                returnStartSortTask.setCasingModel(casingModel);
                returnStartSortTask.setStatus(2);
                returnStartSortTask.setErrorCode(Integer.valueOf(response_result));
                Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnStartSortTask), new TypeReference<Map<String, Object>>(){});
                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】开始--任务号："+taskNo, log_station, JSON.toJSONString(sanyRequestBody), null));
                readWrite.writeModbusAdsPLC("returnStartSortTask",map,log_station);
                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】结束--任务号："+taskNo, log_station, JSON.toJSONString(sanyRequestBody), null));
            }
            if (plcType == 1){
                ReturnStartSortTaskS7 returnStartSortTask = new ReturnStartSortTaskS7();
                returnStartSortTask.setTaskNo(taskNo);
                returnStartSortTask.setStationNo2(stationNo2);
                returnStartSortTask.setCasingModel(casingModel);
                returnStartSortTask.setStatus(2);
                returnStartSortTask.setErrorCode(Integer.valueOf(response_result));
                String toJSONString = JSON.toJSONString(returnStartSortTask, SerializerFeature.WriteMapNullValue);
                Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】开始--任务号："+taskNo, log_station, JSON.toJSONString(sanyRequestBody), null));
                readWrite.writeS7PLC("returnStartSortTask",map,log_station);
                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】结束--任务号："+taskNo, log_station, JSON.toJSONString(sanyRequestBody), null));
            }

        }else {
            // 则根据返回信息调用“写入PLC数据方法”，
            // 通过“反馈钢板到达分拣工位情况”接口向PLC写入数据，执行下一步。
            if (plcType==3){
                ReturnStartSortTask returnStartSortTask = new ReturnStartSortTask();
                returnStartSortTask.setTaskNo(taskNo);
                returnStartSortTask.setStationNo2(stationNo2);
                returnStartSortTask.setCasingModel(casingModel);
                returnStartSortTask.setStatus(1);
                returnStartSortTask.setErrorCode(Integer.valueOf(response_result));
                Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnStartSortTask), new TypeReference<Map<String, Object>>(){});
                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】开始--任务号："+taskNo, log_station, JSON.toJSONString(sanyRequestBody), null));
                readWrite.writeModbusAdsPLC("returnStartSortTask",map,log_station);
                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】结束--任务号："+taskNo, log_station, JSON.toJSONString(sanyRequestBody), null));
            }

            if (plcType == 1){
                ReturnStartSortTaskS7 returnStartSortTask = new ReturnStartSortTaskS7();
                returnStartSortTask.setTaskNo(taskNo);
                returnStartSortTask.setStationNo2(stationNo2);
                returnStartSortTask.setCasingModel(casingModel);
                returnStartSortTask.setStatus(1);
                returnStartSortTask.setErrorCode(Integer.valueOf(response_result));
                String toJSONString = JSON.toJSONString(returnStartSortTask, SerializerFeature.WriteMapNullValue);
                Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】开始--任务号："+taskNo, log_station, JSON.toJSONString(sanyRequestBody), null));
                readWrite.writeS7PLC("returnStartSortTask",map,log_station);
                log.debug(logService.formatMap("从PLC接收钢板就位信号-向PLC写入【反馈钢板到达分拣工位情况】结束--任务号："+taskNo, log_station, JSON.toJSONString(sanyRequestBody), null));
            }

        }
        return true;
    }

//    /**
//     * 获取最早未生产任务
//     * @return
//     */
//    public List<Map<String,Object>> getEarliestNotProducedTask(){
//        String sql = "select task_no,casing_model from TASKS where task_status='-1' ORDER BY entity_createdate LIMIT 1";
//        return receiveTaskService.findListBySql(sql,null);
//    }
}
