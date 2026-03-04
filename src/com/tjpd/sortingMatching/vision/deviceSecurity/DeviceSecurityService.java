package com.tjpd.sortingMatching.vision.deviceSecurity;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.vision.finishmatching.ForceFinishMatchingService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.*;
import com.tjpd.setting.palletPosition.service.PalletPositionService;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.SimultaneousStepping.service.SimultaneousSteppingService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.plc.virtualSteelSortComplete.VirtualSteelSortCompleteService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletToBeChanged.service.PalletToBeChangedService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class DeviceSecurityService {

    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(DeviceSecurityService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private SortingCompletedStationService sortingCompletedStationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private PalletToBeChangedService palletToBeChangedService;
    @Autowired
    private VirtualSteelSortCompleteService virtualSteelSortCompleteService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private SimultaneousSteppingService simultaneousSteppingService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private ForceFinishMatchingService forceFinishMatchingService;

    /*
     *  接收安全标志
     * @param station_no 工位号（停靠位）
     * */
    public Map<String,Object> receiveSafetyMark(JSONObject data, String fileName, AtomicReference<String> atomicReference, LinkedHashMap<String, Object> keyFieldsMap) {
        Map<String,Object> returnMap = new HashMap<>();
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://" + localIPAndPort + "/clearResendRecord.do?id=" + ID;
        //String sendURL = "http://127.0.0.1/clearResendRecord.do?id="+ID;
        JSONObject jsonObject = data.getJSONObject("data");

        String visionInterfaceType = stationService.getParam("vision_interface_type");
        //如果不是HTTP交互
        if(!"1".equals(visionInterfaceType)) {
            keyFieldsMap.put("vision_interface_type","共享文件夹");
        }else {
            keyFieldsMap.put("vision_interface_type","HTTP");
        }


        String logStationNo = "XTJK";
        String logMsg = "";
        String station_no = "";
        String station_no3 = "";
        keyFieldsMap.put("FILE", fileName);
        data.remove("request_file_time");
        String logRequestString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        try {
            station_no = jsonObject.getString("station_no");
            station_no3 = jsonObject.getString("station_no3");
            if (station_no3 != null && !("".equals(station_no3))) {//若不为空，则调用配盘合盘中的接收安全标志方法
                forceFinishMatchingService.receiveDeviceSecurity(data, fileName);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                return returnMap;
            }
            keyFieldsMap.put("REQUEST_ID", jsonObject.getString("REQUEST_ID"));
        } catch (Exception e) {
            logMsg = "从视觉子系统接收【接收安全标志】报文内容错误";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        if (StringUtils.isEmpty(station_no)) {
            logMsg = "从视觉子系统接收【接收安全标志】工位编号（station_no）不能为空";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        log.debug(logService.formatMap("进入接收安全标志开始----。", logStationNo, null, keyFieldsMap));
        //根据入参工位号，调用“调取缓存数据通用方法”中的“getStationByNo”方法获取“是否虚拟钢板”属性
        Station paramStation = stationService.getStationByNo(station_no, "-1"); //若不存在 则认为是三级工位

        // 太重小件分拣 传进来三级停靠位不带后缀“_01”或者“_02”
        // 这里需要从任务表中获取301工位现在执行中的任务所用停靠位的后缀 作为三级工位的后缀拼接在一起
        if (paramStation == null && "tz_fj".equals(stationService.getParam("sys_code"))) {
            String productionLine = SysConfig.getString("production_line");
            String sql = "select * from tasks where task_status = 1 and station_no in ('" + productionLine + "301_01','" + productionLine + "301_02') ";
            List<Map<String, Object>> listBySql = receiveTaskService.findListBySql(sql, null);
            if (!listBySql.isEmpty()) {
                String station_no2 = listBySql.get(0).get("station_no").toString();
                String suffix = station_no2.substring(station_no2.indexOf("_"));
                paramStation = stationService.getStationByNo(station_no + suffix);
            } else {
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap("从视觉子系统接收【接收安全标志】不存在执行中的任务", logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
        }

        if (paramStation == null) {
            logMsg = "从视觉子系统接收【接收安全标志】工位编号（station_no）不存在";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        Station station3 = stationService.findStation3(paramStation);
        logStationNo = paramStation.getStationNoL1();
        atomicReference.set(logStationNo);
        int stationLevel = paramStation.getStationLevel();
        String secondLayerStationNo = paramStation.getStationNo();
        String stationShortName = paramStation.getStationShortName();
        if (3 == stationLevel) {
            keyFieldsMap.put("STATION_NO3", station_no + ", " + stationShortName);
            secondLayerStationNo = paramStation.getParentId();
            Station stationByNo = stationRunStatusService.getStationByNo(secondLayerStationNo);
            keyFieldsMap.put("STATION_NO2", secondLayerStationNo + "," + stationByNo.getStationShortName());
            StationRunStatus stationRunSta = stationRunStatusService.findByField("station_no", station_no);
            if (stationRunSta.getSafety_mark_status() == 2) {
                logMsg = "从视觉子系统接收【接收安全标志】工位已接收安全标志，无需再次发送";
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
        } else {
            keyFieldsMap.put("STATION_NO2", station_no + ", " + stationShortName);
        }


        logMsg = "从视觉子系统接收【接收安全标志】接收到" + (paramStation.getStationLevel() == 2 ? "二" : "三") + "级工位安全信号";
//        log.info(logService.formatMap(logMsg, logStationNo, logRequestString, keyFieldsMap));

        boolean isVirtualPallet = paramStation.getIsVirtualSteel();
        if (isVirtualPallet) {
            log.debug(logService.formatMap("进入接收安全标志----。虚拟钢板", logStationNo, null, keyFieldsMap));
            //如果“是否虚拟钢板”为“是”，
            //则根据工位号从“虚拟托盘基础信息表”中查询“状态”为“码盘进行中（5）”的任务。
            // 如果不存在则提示“从视觉子系统【接收安全标志】不存在执行中的任务”
            VirtualPallets virtualPallets = virtualPalletsService.findByStationNoAndStatus(secondLayerStationNo, 5);
            if (null == virtualPallets) {
                logMsg = "从视觉子系统接收【接收安全标志】不存在执行中的任务";
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            //TODO 20240307没有发finishsorting，拦截安全标志----start
            //否则如果当前虚拟钢板的“（强制）结束任务状态”为0时，则提示“从视觉子系统【接收安全标志】无需处理”
            int forceFinishStatus = virtualPallets.getForce_finish_status();
            if (0 == forceFinishStatus) {
                logMsg = "从视觉子系统【接收安全标志】分拣没有给视觉发送强制结束，所收到的安全标志无需处理";
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.info(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            //TODO 20240307没有发finishsorting，拦截安全标志----end
            keyFieldsMap.put("VIRTUAL_STEEL_NO", virtualPallets.getId());
            keyFieldsMap.put("TASK_NO", virtualPallets.getTask_no());

        } else {
            log.debug(logService.formatMap("进入接收安全标志----。实际钢板", logStationNo, null, keyFieldsMap));
            //如果“是否虚拟钢板”为“否”
            //则根据工位号从“生产任务表”中查询“任务状态”为“执行中（1）”的任务
            //如果不存在则提示“从视觉子系统【接收安全标志】不存在执行中的任务”

            List<Map<String, Object>> taskList = receiveTaskService.findTaskByStation(secondLayerStationNo);
            if (taskList.isEmpty()) {
                logMsg = "从视觉子系统接收【接收安全标志】不存在执行中的任务";
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            int count = 0;
            //TODO 20240307没有发finishsorting，拦截安全标志----start
            for (Map<String, Object> stringObjectMap : taskList) {
                //否则如果当前任务的“（强制）结束任务状态”和“暂停任务状态”都为0时，则提示“从视觉子系统【接收安全标志】无需处理”。
                int forceFinishStatus = StringUtils.getIntegerValue(stringObjectMap.get("force_finish_status"));
                int pauseStatus = StringUtils.getIntegerValue(stringObjectMap.get("pause_status"));
                if (0 == forceFinishStatus && 0 == pauseStatus) {
                    count++;
                }
            }
            if (count == taskList.size()) {
                logMsg = "从视觉子系统【接收安全标志】分拣没有给视觉发送强制结束或暂停任务，所收到的安全标志无需处理";
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.info(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }

            //TODO 20240307没有发finishsorting，拦截安全标志----end

            StringBuilder task_no = new StringBuilder();
            for (Map<String, Object> taskMap : taskList) {
                task_no.append(taskMap.get("task_no")).append(",");
            }
            if (task_no.length() > 0) {
                task_no.deleteCharAt(task_no.length() - 1);
            }
            keyFieldsMap.put("TASK_NO", task_no);
        }
        //声明变量二级停靠位
        String station2 = null;

        if (2 == stationLevel) {
            station2 = paramStation.getStationNo();
            String sql = "update station_running_status set safety_mark_status = 2 where parent_id = '" + station2 + "' and safety_mark_status in (1,3)";
            stationRunStatusService.batchUpdate(sql, null);
        } else if (3 == stationLevel) {
            //①　①　将该工位信息插入到“工位运行状态表”。根据当前工位号（三级工位）更新“安全标志状态”为“2（已接收安全标志）”。，
            StationRunStatus stationRunStatus = stationRunStatusService.findByField("station_no", paramStation.getStationNo());
            if (stationRunStatus != null) {
                stationRunStatus.setSafety_mark_status(2);
            } else {
                stationRunStatus = new StationRunStatus();
                stationRunStatus.setStation_no(paramStation.getStationNo());
                stationRunStatus.setParent_id(paramStation.getParentId());
                stationRunStatus.setSafety_mark_status(2);
            }
            stationRunStatusService.save(stationRunStatus);
            //②　根据上级工位ID调用“调取缓存数据通用方法”接口中“getStation3sByParentId”方法获取所有已启用的三级工位。
            List<Station> thirdLayerStationList = stationService.getStation3sByParentId(paramStation.getParentId());

            //②　判断所有的三级工位都收到了安全标志，根据停靠位从“工位运行状态表”获取是否存在“安全标志状态”为“1（需接收安全标志）”的数据，
            String jpql = "from StationRunStatus  where parent_id=:parent_id " +
                    " and safety_mark_status in (1,3)";
            Map<String, Object> param = new HashMap<String, Object>();
            param.put("parent_id", paramStation.getParentId());
            List<StationRunStatus> stationRunStatusList = stationRunStatusService.findAll(jpql, param);

            // 如果不存在则给“变量二级停靠位String station2”赋值上级工位ID，并执行以下逻辑,否则不做任何逻辑。
            if (stationRunStatusList == null || stationRunStatusList.size() == 0) {
                station2 = paramStation.getParentId();
            } else {
                //否则不做任何逻辑,只记录一条执行日志
                logMsg = "从视觉子系统接收【接收安全标志】接收成功";
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.info(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
        }

        //从缓存中获取停靠位对应的三级工位信息和工位类型。
        Station stationLevel2 = stationService.getStationByNo(station2);
        int stationType = stationLevel2.getStationTypeL1();//一级工位类型
        Tasks task;                      //生产任务表数据
        String pallet_position_no = null;       //托盘位置编号
        List<Map<String, Object>> palletInfo;
        String id = "";                       //主键ID

        //根据任务号和停靠位联表查询 ”分拣结果基础表“，”分拣结果工位记录表“，”分拣/码盘结果工件记录表“这个任务里边有没有强制结束的件
        List<Map<String, Object>> sortResultPartList = new ArrayList<>();
        int end_type = 1;

        //同一个二级工位的安全标志顺序执行
        String redisKey = "deviceSecuritySecondLayerStation" + ":" + secondLayerStationNo;
        try {
            boolean isRun = true;
            while (isRun) {
                isRun = redisService.synchronizedSetKey(redisKey, secondLayerStationNo);
                Thread.sleep(10);
            }

            if (stationType == 1101 || stationType == 1102 || stationType == 1202 || stationType == 1203) {
                task = receiveTaskService.findByStationNoAndStatus(secondLayerStationNo, 1);
                // 将任务编号赋值给变量“主键id”。
                id = task.getTask_no();
                String taskGroupNo = task.getTask_group_no();

                List<Tasks> tasksList = receiveTaskService.findListByField("task_group_no", taskGroupNo);

                for (Tasks tasks : tasksList) {
                    sortResultPartList = sortingResultPartsService.findByTaskAndStation(tasks.getTask_no(), station2);
                    if (!sortResultPartList.isEmpty()) {
                        end_type = 2;
                        break;
                    }
                }


//                //③更新“强制结束任务状态”或“强制报工状态”为2（已结束）或2（已报工）。
//
//                //如果第①步获取的“强制结束任务状态”为1，则修改“生产任务表”中“强制结束任务状态”为2。
//                if (1 == task.getForce_finish_status()||0 ==task.getForce_finish_status()) {
//                    //0：默认，1：需结束，2：已结束
//                    task.setForce_finish_status(2);
//                }
//                //如果第①步获取的“强制报工状态”为1，则修改“生产任务表”中“强制报工状态”为2。
//                if (1 == task.getReport_status()||0==task.getReport_status()) {
//                    task.setReport_status(2);
//                }
//                receiveTaskService.save(task);
                //调用中控的【反馈工位分拣完成】接口
                sortingCompletedStationService.stationCompletionReport(task.getTask_group_no(), station2, task.getCasing_model(), end_type);


            } else if (stationType == 1201) {
                //根据停靠位从“生产任务表”查询任务状态为1（执行中）的任务编号。
                task = receiveTaskService.findByStationNoAndStatus(station2, 1);
                sortResultPartList = sortingResultPartsService.findByTaskAndStation(task.getTask_no(), station2);
                if (!sortResultPartList.isEmpty()) {
                    end_type = 2;
                }
                // 将任务编号赋值给变量“主键id”。
                id = task.getTask_no();

                sortResultPartList = sortingResultPartsService.findByTaskAndStation(task.getTask_no(), station2);
                if (!sortResultPartList.isEmpty()) {
                    end_type = 2;
                }

                //(3)如果生产任务实体中的“结束任务后处理”属性为1（报工），则执行：
                int actionAfterFinished = task.getAction_after_finished();
                VirtualPallets virtualPallet = null;
                //获取虚拟托盘基础信息实体。根据分拣工位编号从“虚拟托盘基础信息表”获取“状态”为“1分拣进行中”的实体数据。
                List<VirtualPallets> virtualPallets = virtualPalletsService.getVirtualPallets(null, station2, null, 1);
                if (virtualPallets.size() > 0) {
                    virtualPallet = virtualPallets.get(0);
                    if (virtualPallets.size() > 1) {
                        log.debug(logService.formatMap("从视觉子系统接收【接收安全标志】 查询到“虚拟托盘基础信息表”中分拣进行中的数据超过了一条（考虑垃圾数据问题）", logStationNo, JSON.toJSONString(virtualPallets), keyFieldsMap));
                    }
                }

                if (1 == actionAfterFinished || actionAfterFinished == 0 || actionAfterFinished == 4) {
                    //①调用“插入托盘待更换表的公共方法”（初始化虚拟托盘）。按以下逻辑执行：
                    if (virtualPallet != null) {
                        PalletBasic palletBasic = palletBasicService.findByID(virtualPallet.getId());
                        if (palletBasic != null) {
                            Integer pre_qty = palletBasic.getPre_qty();
                            int palletized_qty = palletBasic.getPalletized_qty();
                            if (pre_qty == 0) { //当前盘没有放过件 直接反馈
                                sortingCompletedStationService.stationCompletionReport(task.getTask_group_no(), station2, task.getCasing_model(), end_type);
                            } else if (pre_qty == palletized_qty) {
                                //如果任务实体中的“暂停任务状态”为1或2，结束处理不插入托盘待更换公共方法
                                if (task.getPause_status() == 1 || task.getPause_status() == 2) {
                                    logMsg = "从视觉子系统接收【接收安全标志】--当前任务状态为已暂停只反馈工位分拣完成链板线不会步进";
                                    log.debug(logService.formatMap(logMsg, logStationNo, logRequestString, keyFieldsMap));
                                    sortingCompletedStationService.stationCompletionReport(task.getTask_group_no(), station2, task.getCasing_model(), end_type);
                                } else {
                                    //根据托盘编号调用“插入托盘待更换表的公共方法”。
                                    changePalletService.changePallet(virtualPallet.getPallet_position_no(), "", logStationNo, station3, false);
                                    logMsg = "从视觉子系统接收【接收安全标志】--虚拟托盘" + virtualPallet.getPallet_position_no() + "待更换";
                                    log.debug(logService.formatMap(logMsg, logStationNo, logRequestString, keyFieldsMap));
                                }
                            } else {
                                log.debug(logService.formatMap("从视觉子系统接收【接收安全标志】 托盘基础信息表中的预码放数量不等于已码放数量", logStationNo, JSON.toJSONString(palletBasic), keyFieldsMap));
                            }
                        } else {
                            log.debug(logService.formatMap("从视觉子系统接收【接收安全标志】 通过虚拟托盘ID在托盘基础信息表中未查询到数据", logStationNo, JSON.toJSONString(virtualPallets), keyFieldsMap));
                        }

                    } else {
                        //因为太重分拣时是先步进再分拣完成，所以在步进后就需要加上分拣完成的逻辑，因此需要将原本在“接受安全标志”方法中的分拣完成注释掉，
                        // 但又由于在页面点击强制报工时需要用到分拣完成，因此不能够直接注释掉，所以需要在这更改逻辑，当从虚拟基础表中查不出数据时执行分拣完成
                        //调用【反馈工位分拣完成】接口。
                        sortingCompletedStationService.stationCompletionReport(task.getTask_group_no(), station2, task.getCasing_model(), end_type);
                    }
                } else if (2 == actionAfterFinished) {
                    //(3)如果生产任务实体中的“结束任务后处理”属性为2（同时步进），则调用“反馈钢板格栅托盘和虚拟托盘同时步进”。
                    if (virtualPallet != null) {
                        simultaneousSteppingService.simultaneousStepping(station2, virtualPallet.getPallet_position_no(), task.getTask_no(), virtualPallet.getId());
                    } else {
                        simultaneousSteppingService.simultaneousStepping(station2, null, task.getTask_no(), null);
                    }
                }
            } else if (stationType == 1501) { //（桁架静止链板线码盘）
                //通过停靠位从“虚拟托盘基础信息表”查询状态为5（码盘进行中）的批次号。
                VirtualPallets virtualPallet = virtualPalletsService.findByStationNoAndStatus(station2, 5);
                // 将虚拟托盘编号赋值给变量“主键id”
                id = virtualPallet.getId();
                //调用小中控【发送虚拟钢板码盘完成】接口。
                IicpRequestBody iicpRequestBody = new IicpRequestBody();
                iicpRequestBody.setRequest_code(UUIDGenerator.getUUID());
                iicpRequestBody.setRequest_name("发送虚拟钢板码盘完成");
                iicpRequestBody.setRequest_time(DateUtils.getDate());
                JSONObject json = new JSONObject();
                json.put("station_no", station2);
                json.put("sort_batch_no", virtualPallet.getId());
                iicpRequestBody.setRequest_data(json);
                iicpRequestBody.setStationNo1(logStationNo);
                String portUrl = virtualPalletsService.getInterfaceUrl("3107");
                iicpRequestBody.setRESEND_URL(portUrl);
                iicpRequestBody.setCLEAR_URL(sendURL);
                if (StringUtils.isNotEmpty(portUrl)) {
                    IicpResponseBody iicpResponseBody = new IicpResponseBody();
                    LinkedHashMap<String, Object> keyFieldsMap2 = new LinkedHashMap<>();
                    keyFieldsMap2.put("MODULE", "中控系统");
                    keyFieldsMap2.put("STATION_NO2", station2 + ", " + stationShortName);
                    keyFieldsMap2.put("VIRTUAL_STEEL_NO", virtualPallet.getId());
                    try {
                        String s = JSON.toJSONString(iicpRequestBody);
                        iicpResponseBody = virtualPalletsService.sendMESReportPost(portUrl, iicpRequestBody, "3107");
                        String response_result = iicpResponseBody.getResponse_result();

                        if ("0".equals(response_result)) {
                            log.info(logService.formatMap("向中控子系统发送【发送虚拟钢板码盘完成】发送成功", logStationNo, JSON.toJSONString(iicpRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap2));
                        } else {
                            keyFieldsMap2.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody, portUrl));
                            log.error(logService.formatMap("向中控子系统发送【发送虚拟钢板码盘完成】发送失败", logStationNo, JSON.toJSONString(iicpRequestBody) + ("404".equals(iicpResponseBody.getResponse_result()) ? (String) iicpResponseBody.getResponse_data() : JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap2));
                            if ("404".equals(iicpResponseBody.getResponse_result())) {
                                //发送失败将当前信息存入“发送失败报文记录表”中
                                SendFailureMessages sendFailureMessages = new SendFailureMessages();
                                sendFailureMessages.setId(ID);
                                sendFailureMessages.setSend_to_system(21);
                                sendFailureMessages.setInterface_id("3107");
                                //                            sendFailureMessages.setTrigger_interface_id("startSorting");
                                sendFailureMessages.setBusiness_key(virtualPallet.getId());
                                sendFailureMessages.setPending_content(JSON.toJSONString(iicpRequestBody));
                                sendFailureMessages.setPending_url(portUrl);
                                sendFailureMessages.setNeed_send(1);
                                sendFailureMessages.setLast_sent_time(new Date());
                                sendFailureMessages.setStation_no1(logStationNo);
                                keyFieldsMap.remove("ERROR");
                                sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                                sendFailureMessagesService.save(sendFailureMessages);
                            }
                        }

                    } catch (Exception e) {
                        keyFieldsMap2.put("ERROR", e.getMessage());
                        SendFailureMessages sendFailureMessages = new SendFailureMessages();
                        sendFailureMessages.setId(ID);
                        sendFailureMessages.setSend_to_system(21);
                        sendFailureMessages.setInterface_id("3107");
//                            sendFailureMessages.setTrigger_interface_id("startSorting");
                        sendFailureMessages.setBusiness_key(virtualPallet.getId());
                        sendFailureMessages.setPending_content(JSON.toJSONString(iicpRequestBody));
                        sendFailureMessages.setPending_url(portUrl);
                        sendFailureMessages.setNeed_send(1);
                        sendFailureMessages.setLast_sent_time(new Date());
                        sendFailureMessages.setStation_no1(logStationNo);
                        keyFieldsMap.remove("ERROR");
                        sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                        sendFailureMessagesService.save(sendFailureMessages);
                        log.error(logService.formatMap("向中控子系统发送【发送虚拟钢板码盘完成】发送失败", logStationNo, JSON.toJSONString(iicpRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap2));
                    }

                }
                //②根据虚拟托盘编号，从“虚拟托盘工件表”和“虚拟托盘基础信息表”中删除相关数据。
                virtualPalletPartsService.deleteVirtualPalletId(id);
                virtualPalletsService.delete(id);

                // //④更新“强制结束任务状态”或“强制报工状态”为2（已结束）或2（已报工）。
                // //如果第①步获取的“强制结束任务状态”为1，则修改“虚拟托盘基础信息表”中“强制结束任务状态”为2。
                // if (1 == virtualPallet.getForce_finish_status()||0==virtualPallet.getForce_finish_status()) {
                //     //0：默认，1：需结束，2：已结束
                //     virtualPallet.setForce_finish_status(2);
                // }
                // //如果第①步获取的“强制报工状态”为1，则修改“虚拟托盘基础信息表”中“强制报工状态”为2。
                // if (1 == virtualPallet.getReport_status()) {
                //     virtualPallet.setReport_status(2);
                // }
                // virtualPalletsService.save(virtualPallet);

            }
            //根据停靠位更新“工位运行状态表”表中“已接收安全标志”为否
//            stationRunStatusService.updateSafetyMarkByParentId(station2, false);
            // 8.根据变量“主键id”从“发送失败报文记录表”删除。
//            sendFailureMessagesService.deleteByBusinessKey(id);//zhangyong修改bug7322 注释掉，与孙贵生讨论，发送失败的都会重新发送，不需要删除

        } catch (Exception e) {
            e.printStackTrace();
            logMsg = "从视觉子系统【接收安全标志】失败，原因为：" + e.getMessage();
            LinkedHashMap<Object, Object> hashMap = new LinkedHashMap<>();
            hashMap.put("异常堆栈", e.getStackTrace());
            log.debug(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(hashMap), keyFieldsMap));
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        } finally {
            redisService.del(redisKey);
        }
//        logMsg = "从视觉子系统接收【接收安全标志】接收成功";
        returnMap.put("response_result","0");
        returnMap.put("response_data",logMsg);
        log.info(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
        return returnMap;
    }
}
