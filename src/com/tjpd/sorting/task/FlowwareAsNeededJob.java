package com.tjpd.sorting.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy1;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.flowPart.service.FlowPartService;
import com.tjpd.sortingMatching.ccs.partDistance.service.PartDistanceService;
import com.tjpd.sortingMatching.ccs.singleTaskPalletizingComplete.service.SingleTaskPalletizingCompleteService;
import com.tjpd.sortingMatching.ccs.stopOrRecoverLine.service.StopOrRecoverLineService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.support.WebApplicationObjectSupport;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 定时处理流件
 **/
@Component
public class FlowwareAsNeededJob extends WebApplicationObjectSupport implements Job {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(FlowwareAsNeededJob.class);//新增
    private final LogService logService = new LogService();
    private static boolean isRunning = false;

    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        clockingDisposeFlowware();
    }

    public static boolean isIsRunning() {
        return isRunning;
    }

    public static synchronized void setIsRunning(boolean isRunning) {
        FlowwareAsNeededJob.isRunning = isRunning;
    }

    public void clockingDisposeFlowware() {
        PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService = BeanUtil.getBean(PalletPreAllocatePartRealtimesService.class);
        StationService stationService = BeanUtil.getBean(StationService.class);
        FlowPartService flowPartService = BeanUtil.getBean(FlowPartService.class);
        SingleTaskPalletizingCompleteService singleTaskPalletizingCompleteService = BeanUtil.getBean(SingleTaskPalletizingCompleteService.class);
        PartDistanceService partDistanceService = BeanUtil.getBean(PartDistanceService.class);
        StopOrRecoverLineService stopOrRecoverLineService = BeanUtil.getBean(StopOrRecoverLineService.class);
        IicpLock iicpLock = BeanUtil.getBean(IicpLock.class);
        PalletizerStrategy1 palletizerStrategy1 = BeanUtil.getBean(PalletizerStrategy1.class);
        SendFailureMessagesService sendFailureMessagesService = BeanUtil.getBean(SendFailureMessagesService.class);


        if (isIsRunning()) {
            return;
        }
        setIsRunning(true);
        try {
            //声明变量Map<String,Object> stationMap ,表示三级码盘工位信息。
            Map<String, Station> stationMap = new HashMap<>();


            //声明变量Set<String> stationL2,表示所有流件的停靠位。
            Set<String> stationL2 = new HashSet<>();

            //声明变量Set<String> stationType,表示码盘三级工位对应一级工位类型。
            Set<Integer> stationType = new HashSet<>();

            Set<String> taskNos = new HashSet<>();

            //（1）获取所有三级工位。调用“调取缓存数据通用方法”接口中的getStation3sByParentId方法，
            // 从缓存中获取所有三级分拣工位信息。遍历工位信息，筛选出分拣策略是按需分拣的，
            // 一级工位类型为1101（机器人分拣到运动传送带）或1202（桁架分拣到运动链板线）或1401（机器人运动传送带码盘）
            // 或1502（桁架运动链板线码盘的工位）的工位，将数据存入Map<String,Object>，其中key为三级工位号。
            List<Station> cloudStations = stationService.cloudStations(null, null, null, 3);
            boolean supportOnDemand;            //是否支持按需分拣   0:否，1：是
            Integer stationTypeL1;              //一级工位类型
            String stationNo;               //三级工位号
            String sortingStationNoL2;      //码盘工位对应的二级分拣工位编号（分拣停靠位编号）
            String parentId;                //三级工位的父工位

            for (Station cloudStation : cloudStations) {
                supportOnDemand = cloudStation.getSupportOnDemand();
                int sortingStrategy = cloudStation.getSortingStrategy();
                boolean isSortingType = cloudStation.getIsSortingType();
                boolean isStackType = cloudStation.getIsStackType();
                int sortingStrategyOfSortingType = cloudStation.getSortingStrategyOfSortingType();
                stationTypeL1 = cloudStation.getStationTypeL1();
                stationNo = cloudStation.getStationNo();
                sortingStationNoL2 = cloudStation.getSortingStationNoL2s();
                parentId = cloudStation.getParentId();

                if (((isSortingType && sortingStrategy >= 50) || (isStackType && sortingStrategyOfSortingType >= 50))
                        && (stationTypeL1 == 1101 || stationTypeL1 == 1201
                        || stationTypeL1 == 1401 || stationTypeL1 == 1502)) {
                    stationMap.put(stationNo, cloudStation);
                }
                if (StringUtils.isNotEmpty(sortingStationNoL2)) {
                    String[] split = sortingStationNoL2.split(",");
                    for (String station2 : split) {
                        stationL2.add(station2);
                    }
                } else {
                    stationL2.add(parentId);
                }
            }

            if (stationL2.isEmpty()) {
                setIsRunning(false);
                return;
            }

            //获取参数“判定流件最小超出距离”。从缓存中获取参数“判定流件最小超出距离”。
            int missPartMinOverDistance = StringUtils.getIntegerValue(stationService.getParam("miss_part_min_over_distance"));

            //从缓存中获取参数“编码器单位距离”。
            int coderUnitDistance = StringUtils.getIntegerValue(stationService.getParam("coder_unit_distance"));

            //从“托盘预分配工件实时表”中获取状态为已分拣的Set<String> stationL2 中的工件列表
//        List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByStatus(1);
            List<Map<String, Object>> palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByStationL2AndStatus(new ArrayList<>(stationL2), 1);

            //（5）筛选工件列表。遍历列表，根据机器人/桁架分拣工位号查询stationMap 中key是当前工位号的数据，
            // 如果stationMap 没有，那么从列表中删除当前工件，获的一个新工件列表。

            String sort_station;            // //机器人/桁架分拣工位号
//            for (Map<String, Object> palletPreAllocatePartRealtime : palletPreAllocatePartRealtimes) {
//                sort_station = StringUtils.getStringValue(palletPreAllocatePartRealtime.get("sort_station"));
//                if (!stationMap.containsKey(sort_station)) {
//                    palletPreAllocatePartRealtimes.remove(palletPreAllocatePartRealtime);
//                }
//            }

            Iterator<Map<String, Object>> iterator = palletPreAllocatePartRealtimes.iterator();
            while (iterator.hasNext()) {
                Map<String, Object> palletPreAllocatePartRealtime = iterator.next();
                 sort_station = StringUtils.getStringValue(palletPreAllocatePartRealtime.get("sort_station"));
                if (!stationMap.containsKey(sort_station)) {
                    iterator.remove(); // 使用迭代器的 remove 方法
                }
            }

            String stackStationL1 = "";               //分配码盘机器人
            String stationNoL1 = "";                 //一级工位号
            String task_no = "";                     //任务号
            if (!palletPreAllocatePartRealtimes.isEmpty()){
                for (Map<String, Object> palletPreAllocatePartRealtime : palletPreAllocatePartRealtimes) {
                    Map<String, Object> map = palletPreAllocatePartRealtime;
                    //任务号
                    task_no = StringUtils.getStringValue(map.get("task_no"));

                    sort_station = StringUtils.getStringValue(map.get("sort_station"));
                    Station station = stationService.getStationByNo(sort_station);
                    String stack_station = StringUtils.getStringValue(map.get("stack_station"));
                    Station stackStation = stationService.getStationByNo(stack_station);
                    stackStationL1 = stackStation.getStationNoL1();
                    stationNoL1 = station.getStationNoL1();
                    stationTypeL1 = stackStation.getStationTypeL1(); //一级工位类型
                    stationType.add(stationTypeL1);//一级工位号
                }
            }


            IicpResponseBody iicpResponseBody = new IicpResponseBody();

            //（8）判断异常件料框是否就绪。遍历stationType，
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            IicpRequestBody iicpRequestBody = new IicpRequestBody();
            iicpRequestBody.setRequest_code(UUIDGenerator.getUUID());
            iicpRequestBody.setRequest_name("向PLC发送停线或恢复信号");
            iicpRequestBody.setRequest_time(sdf.format(new Date()));
            Map<String, Object> dataMap = new HashMap<>();
            Map<String, Object> keyFieldsMap = new HashMap<>();
            String url = "http://127.0.0.1:80/plcStopOrRecoverLine.do";

            for (Integer type : stationType) {
                //①　如果工位类型为1401（机器人运动传送带码盘）调用“向PLC发送停线或恢复信号”，
                // 入参停线或恢复为1停线，范围为2机器人小件输送线。
                if (type == 1401) {
                    keyFieldsMap.put("stop_or_recover", 1);
                    keyFieldsMap.put("scope", 2);
                    dataMap.put("stop_or_recover", 1);
                    dataMap.put("scope", 2);
                    iicpRequestBody.setRequest_data(dataMap);

                    //调用“启用或停用工位公共方法”，其中入参调用方为3。
                    stopOrRecoverLineService.enableOrDisableStations(1, 2, 3);
                    log.info(logService.formatMap("定时处理流件--机器人小件输送线禁用", stackStationL1, JSON.toJSONString(iicpRequestBody)
                            + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                } else if (type == 1502) {
                    //②　如果工位类型为1502（桁架运动链板线码盘的工位）调用“向PLC发送停线或恢复信号”，
                    // 入参停线或恢复为1停线，范围为3桁架中大件输送线。
                    dataMap.put("stop_or_recover", 1);
                    dataMap.put("scope", 3);
                    iicpRequestBody.setRequest_data(dataMap);

                    //调用“启用或停用工位公共方法”，其中入参调用方为3。
                    stopOrRecoverLineService.enableOrDisableStations(1, 3, 3);
                    log.info(logService.formatMap("定时处理流件--桁架中大件输送线禁用", stackStationL1, JSON.toJSONString(iicpRequestBody)
                            + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                }

                try {
                    iicpResponseBody = palletPreAllocatePartRealtimesService.sendMESReportPost(url, iicpRequestBody, "");
                    String response_result = iicpResponseBody.getResponse_result();
                    if ("0".equals(response_result)) {
                        log.info(logService.formatMap("调用【PLC发送停线或恢复信号】发送成功", stackStationL1, JSON.toJSONString(iicpRequestBody)
                                + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    } else {
                        keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody, url));
                        log.error(logService.formatMap("调用【PLC发送停线或恢复信号】发送失败", stackStationL1, JSON.toJSONString(iicpRequestBody) +
                                ("404".equals(iicpResponseBody.getResponse_result()) ? (String) iicpResponseBody.getResponse_data() :
                                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
                        if ("404".equals(iicpResponseBody.getResponse_result())) {
                            //发送失败将当前信息存入“发送失败报文记录表”中
                            SendFailureMessages sendFailureMessages = new SendFailureMessages();
                            sendFailureMessages.setId(UUIDGenerator.getUUID());
                            sendFailureMessages.setSend_to_system(51);
                            sendFailureMessages.setInterface_id("3110");
                            sendFailureMessages.setBusiness_key(task_no);
                            sendFailureMessages.setPending_content(JSON.toJSONString(iicpRequestBody));
                            sendFailureMessages.setPending_url(url);
                            sendFailureMessages.setNeed_send(1);
                            sendFailureMessages.setLast_sent_time(new Date());
                            sendFailureMessages.setStation_no1(stationNoL1);
                            keyFieldsMap.remove("ERROR");
                            sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                            sendFailureMessagesService.save(sendFailureMessages);
                        }
                    }

                } catch (Exception e) {
                    //发送失败将当前信息存入“发送失败报文记录表”中
                    SendFailureMessages sendFailureMessages = new SendFailureMessages();
                    sendFailureMessages.setId(UUIDGenerator.getUUID());
                    sendFailureMessages.setSend_to_system(51);
                    sendFailureMessages.setInterface_id("3110");
                    sendFailureMessages.setBusiness_key(task_no);
                    sendFailureMessages.setPending_content(JSON.toJSONString(iicpRequestBody));
                    sendFailureMessages.setPending_url(url);
                    sendFailureMessages.setNeed_send(1);
                    sendFailureMessages.setLast_sent_time(new Date());
                    sendFailureMessages.setStation_no1(stationNoL1);
                    keyFieldsMap.remove("ERROR");
                    sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                    sendFailureMessagesService.save(sendFailureMessages);
                    log.error(logService.formatMap("调用【PLC发送停线或恢复信号】异常", stackStationL1, JSON.toJSONString(iicpRequestBody) , keyFieldsMap));
                }

            }







            //（6）获取工件实时位置编码器值。调用“接收读取编码器值信号”，获取工件实时位置编码器值。
            long part_distance = partDistanceService.dataProcessing();

            long start_position;                //已分拣工件的工件放置编码器值
            Station station;                    //机器人/桁架分拣工位工位信息
            int put_part_dist;                  //放置工件点与分拣工位出口距离
            int grab_part_distance;             //抓取工件点与分拣工位出口距离
            long part_real_time_position;       //工件实时位置


            int sort_number;                    //工件序号
            String part_model;                  //工件型号
            String pallet_position_no;          //分配托盘位置编号
            String pallet_no;                   //分配托盘id
            int sorting_strategy;               //分拣策略
            String stack_station;               //分配码盘机器人

            int partShouldDistance;             //工件应走距离
            //（（7）遍历第（5）步工件列表执行以下逻辑：
            for (Map<String, Object> palletPreAllocatePartRealtime : palletPreAllocatePartRealtimes) {

                //①　获取工件实时位置。
                //如果工件实时位置编码器值>已分拣工件的工件放置编码器值,
                // 那么工件实时位置=（工件实时位置编码器值-已分拣工件的工件放置编码器值）*第（2）步获取的编码器单位距离。


                start_position = StringUtils.getIntegerValue(palletPreAllocatePartRealtime.get("start_position"));
//            if (part_distance > start_position) {
//                part_real_time_position = (part_distance - start_position) * coderUnitDistance;
//            } else {
//                part_real_time_position = (4294967295L + part_distance - start_position) * coderUnitDistance;
//            }


                //②　获取工件应走距离。根据机器人/桁架分拣工位号从stationMap 获取放置工件点与分拣工位出口距离，
                // 根据分配码盘机器人从stationMap 获取抓取工件点与分拣工位出口距离，工件应走距离=两个字段相加之和。
                sort_station = StringUtils.getStringValue(palletPreAllocatePartRealtime.get("sort_station"));
                stack_station = StringUtils.getStringValue(palletPreAllocatePartRealtime.get("stack_station"));

                put_part_dist = stationMap.get(sort_station).getPutPartDistance();
                grab_part_distance = stationMap.get(stack_station).getGrabPartDistance();
                partShouldDistance = put_part_dist + grab_part_distance;            //工件应走距离

                //任务号
                task_no = StringUtils.getStringValue(palletPreAllocatePartRealtime.get("task_no"));
                //	工件序号
                sort_number = StringUtils.getIntegerValue(palletPreAllocatePartRealtime.get("sort_number"));
                String request_id = StringUtils.getStringValue(palletPreAllocatePartRealtime.get("request_id"));

                //工件型号
                part_model = StringUtils.getStringValue(palletPreAllocatePartRealtime.get("part_model"));

                //分配托盘位置编号
                pallet_position_no = StringUtils.getStringValue(palletPreAllocatePartRealtime.get("pallet_position_no"));

                //分配托盘id
                pallet_no = StringUtils.getStringValue(palletPreAllocatePartRealtime.get("pallet_no"));
                station = stationService.getStationByNo(sort_station);
                Station stackStation = stationService.getStationByNo(stack_station);
                stackStationL1 = stackStation.getStationNoL1();
                stationNoL1 = station.getStationNoL1();    //一级工位号
                stationTypeL1 = stackStation.getStationTypeL1(); //一级工位类型

                part_real_time_position = getPartRealTimePosition(part_distance, start_position, stackStationL1) * coderUnitDistance;

                //分拣策略
                sorting_strategy = station.getSortingStrategy();

                //③　判断工件是否流件。判断工件实时距离+判定流件最小超出距离大于工件分拣到码盘的距离值，
                // 则表示流件，调用“反馈工件流件异常信息”接口，将当前码盘三级工位对应一级工位类型存入stationType中。
                if (part_real_time_position + missPartMinOverDistance > partShouldDistance) {
                    //调用“反馈工件流件异常信息”
                    flowPartService.dataProcessing(stack_station, task_no, String.valueOf(sort_number), part_model);

                    // stationType.add(stationTypeL1);
                    taskNos.add(task_no);

                    //④　调用“单个工件托盘数据回退”。
                    try {
                        iicpLock.palletLock(pallet_position_no);
                        palletizerStrategy1.singlePartPredistributionRollback(task_no, stackStationL1, part_model,
                                sort_number, sorting_strategy, stationTypeL1, pallet_position_no, pallet_no, 0, request_id, null,null,null);
                    } finally {
                        iicpLock.unPalletLock(pallet_position_no);
                    }
                }

            }


            //TODO:现场不使用
            // //（9）调用“反馈单张钢板码盘完成报工”接口。根据第（9）步获取的任务编号，调用“反馈单张钢板码盘完成报工”接口。
            // for (String taskNo : taskNos) {
            //     singleTaskPalletizingCompleteService.singleTaskPalletizingComplete(taskNo);
            // }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            setIsRunning(false);
        }
    }

    /*
     *获取工件实时位置
     * @param 	part_distance:工件实时位置编码器值(新值)
     * 			start_position:已分拣工件的工件放置编码器值（旧值）
     * */
    public Long getPartRealTimePosition(Long part_distance, Long start_position, String stationNoL1) {
        StationService stationService = BeanUtil.getBean(StationService.class);
        int coderUnitDistance = StringUtils.getIntegerValue(stationService.getParam("coder_unit_distance"));
        //（1）获取“编码器最大值”、“编码器最小值”。从缓存中获取。
        Long coderMaxValue = Long.valueOf(stationService.getParam("coder_max_value"));
        Long coderMinValue = Long.valueOf(stationService.getParam("coder_min_value"));

        //（2）如果已分工件的工件放置编码器值大于等于0且工件实时位置编码器值小于0时，
        // 工件实时位置=（“编码器最大值”-已分工件的工件放置编码器值）+（工件实时位置编码器值-“编码器最小值”）。
        long part_real_time_position;
        if (start_position >= 0 && part_distance < 0) {
            part_real_time_position = (coderMaxValue - start_position) + (part_distance - coderMinValue);
        } else {
            //（3）否则工件实时位置=工件实时位置编码器值-已分工件的工件放置编码器值。
            part_real_time_position = part_distance - start_position;
        }
        LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getJQRDMKeyFieldsMap();
        keyFieldsMap.put("STATUS", 1);
        keyFieldsMap.put("DETAIL", "编码器值[" + part_real_time_position + "],编码器单位距离[" + coderUnitDistance + "]mm");
        log.debug(logService.formatMap("从总线PLC接收【接收工件实时位置】接收成功", stationNoL1, keyFieldsMap));
        return part_real_time_position;
    }

}
