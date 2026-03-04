package com.tjpd.sortingMatching.vision.finishSorting;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy1;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.controller.ReceiveTaskController;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultStations;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultStationsService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.FinishSortingVisionSenderService;
import com.tjpd.sortingMatching.vision.deviceSecurity.DeviceSecurityService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class FinishSortingService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveTaskController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private SortingResultStationsService sortingResultStationsService;
    @Autowired
    private DeviceSecurityService deviceSecurityService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private IicpLock iicpLock;
    @Autowired
    private PalletizerStrategy1 palletizerStrategy1;

    /**
     * 发送结束分拣钢板信号
     *
     * @param station_no             工位号（停靠位）
     * @param finish_way             结束方式（默认为99）
     * @param virtual_pallet_id      批次号/虚拟托盘编号
     * @param sub_pallet_no          子托盘顺序号
     * @param sub_pallet_sort_number 子托盘顺序号
     * @param endSortingType         任务结束方式  （1：自动分拣结束，2：自动强制结束（任务超时），0：手动强制结束（页面点击））  98 自动强制结束，99手动强制结束 4手动确认最后一个工件分拣结果
     * @return
     */
    public boolean sendFinishSorting(String station_no, int finish_way, String virtual_pallet_id, String sub_pallet_no, Integer sub_pallet_sort_number, int endSortingType) {
        /**
         * 20240830 新增列表存储共享根目录
         */
        ArrayList<String> rootList = new ArrayList<>();
        String visionInterfaceType = stationService.getParam("vision_interface_type");

        Station secondLayerStation = stationService.getStationByNo(station_no);
        String logStationNo = secondLayerStation.getStationNoL1();
        int stationTypeL1 = secondLayerStation.getStationTypeL1();
        String logMsg = "";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
//        log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】开始处理", logStationNo, null,keyFieldsMap));

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String doubleTruss = "";
        //1)获取三级工位信息。根据工位号（停靠位）“调取缓存数据通用方法”中getStation3sByParentId方法，获取已启用和已禁用的三级工位、是否虚拟钢板和视觉报文共享文件夹根目录。
        List<Station> thirdStations = stationService.cloudStations(-3, station_no, null, null);
        log.debug(logService.formatMap("进入发送结束分拣钢板信号----获取三级工位信息", logStationNo, null, keyFieldsMap));
        if (!thirdStations.isEmpty()) {
            for (Station thirdStation : thirdStations) {
                if (thirdStation.getIsDoubleTruss()) {
                    doubleTruss = thirdStation.getStationNo();
                    break;
                }
            }

            boolean isVirtualSteel = secondLayerStation.getIsVirtualSteel();//是否虚拟钢板
            String nextStationNoL2 = secondLayerStation.getNextStationNoL2();
            String visionShareFolder;            //视觉报文共享文件夹根目录
            String start_sorting_filename = "";   //钢板就位报文文件名
            String taskNo = "";                  //任务编号。
            List<String> taskNos = new ArrayList<>();
            String virtualPalletPositionNo = null;
            String station_short_name;           //三级工位简称
            Map<String, Object> map;
            Map<String, Object> dataMap;
            String writePath;
            String virtualPalletId = "";
            String casingModel = "";
            //2)获取钢板就位报文文件名和任务编号/虚拟托盘编号。

            if (isVirtualSteel) {
                log.debug(logService.formatMap("进入发送结束分拣钢板信号----是否虚拟钢板为是", logStationNo, null, keyFieldsMap));
                //②　如果第①步中获取的是虚拟钢板并且工位实体中“是否（自动）码盘工位”为“true(是)”，
                // 则根据工位号（停靠位）从“虚拟托盘基础信息表”中获取状态为码盘进行中的虚拟钢板的“钢板就位报文文件名”字段和虚拟托盘编号。
                // 根据虚拟托盘编号修改“虚拟托盘基础信息表”中“钢板就位报文文件名”为null。
                if (secondLayerStation.getIsStackType()) {
                    log.debug(logService.formatMap("进入发送结束分拣钢板信号----是否自动码盘工位为是", logStationNo, null, keyFieldsMap));
                    VirtualPallets virtualPallet = virtualPalletsService.findByStationNoAndStatus(station_no, 5);
                    if (virtualPallet != null) {
                        virtualPalletId = virtualPallet.getId();
                        start_sorting_filename = virtualPallet.getStart_soring_filename();
                        taskNo = virtualPallet.getId();
                        casingModel = virtualPallet.getCasing_model();
                        virtualPalletPositionNo = virtualPallet.getPallet_position_no();
                        //b.根据虚拟托盘编号修改“虚拟托盘基础信息表”中“钢板就位报文文件名”为null。
                        virtualPallet.setStart_soring_filename(null);
                        virtualPalletsService.save(virtualPallet);
                    }
                    //③　如果第①步中获取的是虚拟钢板并且工位实体中“是否打码工位”为“true（是）”，执行以下逻辑：
                } else if (secondLayerStation.getIsCodingType()) {
                    log.debug(logService.formatMap("进入发送结束分拣钢板信号----是否自动打码工位为是", logStationNo, null, keyFieldsMap));
                    VirtualPallets virtualPallet = virtualPalletsService.findByID(virtual_pallet_id);
                    if (virtualPallet != null) {
                        start_sorting_filename = virtualPallet.getStart_soring_filename();
                        virtualPallet.setStart_soring_filename(null);
                        virtualPallet.setStatus(4);
                        virtualPalletsService.save(virtualPallet);
                    }

                    String sql = "update coding_results a join coding_result_parts b on a.id =b.coding_result_id set b.coding_result = " + finish_way +
                            " where a.task_no = '" + virtual_pallet_id + "' and b.coding_result = -1 ";
                    virtualPalletsService.batchUpdate(sql, null);

                    sql = "update virtual_pallet_parts set coding_status = 0 where virtual_pallet_id = '" + virtual_pallet_id + "' and coding_status = -1 ";
                    if (StringUtils.isNotEmpty(sub_pallet_no)) {
                        sql += " and sub_pallet_no = '" + sub_pallet_no + "'";
                    }
                    virtualPalletsService.batchUpdate(sql, null);
                   /* //a.根据入参的批次号，从“虚拟托盘工件表”按子托盘编号和子托盘顺序号分组，按顺序号排序。
                    String sql = "select sub_pallet_no,sub_pallet_sort_number from virtual_pallet_parts where virtual_pallet_id =:virtual_pallet_id group by sub_pallet_no,sub_pallet_sort_number  order by sub_pallet_sort_number ";
                    Map<String, Object> queryMap = new HashMap<String,Object>();
                    queryMap.put("virtual_pallet_id",virtual_pallet_id);
                    List<Map<String, Object>> mapList =  virtualPalletsService.findListBySql(sql, queryMap);
                    //b.如果只有1条数据说明只有一个子托盘，根据虚拟托盘编号修改“虚拟托盘基础信息表”中“钢板就位报文文件名”为null。
                    if(mapList.size()==1){
                        sql = "update virtual_pallets set start_soring_filename = null where id = '"+virtual_pallet_id+"' ";
                        virtualPalletsService.batchUpdate(sql,null);
                    //c.如果有多条数据，说明有多个子托盘。首先根据入参的“子托盘顺序号”确定是a步中的第几条数据，如果是第二条数据，
                    // 则通过批次号号修改“虚拟托盘基础信息表”中“钢板就位报文文件名”字段值只保留逗号之前的文件名。
                    // 如果是第一条数据，则通过批次号修改“虚拟托盘基础信息表”中“钢板就位报文文件名”字段值只保留逗号之后的文件名。
                    }else if(mapList.size()>1){
                        int temp = 1; // 1保留左，-1保留右
                        if(StringUtils.getIntegerValue(mapList.get(0).get("sub_pallet_sort_number")) == sub_pallet_sort_number){
                            temp = -1;
                        }
                        sql = "update virtual_pallets set start_soring_filename = substring_index(start_soring_filename, ',', "+temp+") where id = '"+virtual_pallet_id+"' ";
                        virtualPalletsService.batchUpdate(sql,null);
                    }*/
                }
                //①　如果第①步中获取的不是虚拟钢板，则根据工位号（停靠位）从“生产任务表”中获取任务状态为执行中的任务的钢板就位报文文件名”字段和任务编号。
                // 根据任务编号修改“生产任务表”中“开始时间”为null，“钢板就位报文文件名”为null。
            } else {
                log.debug(logService.formatMap("进入发送结束分拣钢板信号----不是码盘工位也不是打码工位", logStationNo, null, keyFieldsMap));
                /*
                 * 根据工位号（停靠位）从“生产任务表”中获取   任务状态为执行中的任务
                 * 的钢板就位报文文件名”字段和任务编号。
                 * */
//                Tasks task = receiveTaskService.findByStationNoAndStatus(station_no, 1);
                List<Tasks> byStationNoAndStatus = receiveTaskService.getByStationNoAndStatus(station_no, 1);
                Tasks tasks = byStationNoAndStatus.get(0);
                Integer force_finish_status = tasks.getForce_finish_status();
                Integer pause_status = tasks.getPause_status();

                String sql = "update tasks set start_soring_filename = '' ";
                if (force_finish_status == 1) {
                    sql += " ,force_finish_status =2 ";
                }
                if (pause_status == 1) {
                    sql += " ,pause_status =2 ";
                }
                sql += " where task_group_no = '" + byStationNoAndStatus.get(0).getTask_group_no() + "' ";
                receiveTaskService.batchUpdate(sql, null);
                for (Tasks task : byStationNoAndStatus) {
                    String taskKey = task.getId();
                    start_sorting_filename = task.getStart_soring_filename();
                    taskNo = task.getTask_no();
                    taskNos.add(taskNo);
                    casingModel = task.getCasing_model();

                    // task.setStart_soring_filename("");
                    // receiveTaskService.save(task);

                }
//                if (task != null) {
//                    String taskKey = task.getId();
//                    start_sorting_filename = task.getStart_soring_filename();
//                    taskNo = task.getTask_no();
//                    casingModel = task.getCasing_model();
//                    String sql = "update tasks set start_soring_filename = null where id = '" + taskKey + "' ";
//                    receiveTaskService.batchUpdate(sql,null);
//                }
            }
            //①　如果第①步中获取的是虚拟钢板并且工位实体中“是否打码工位”为“true（是）”,则执行以下逻辑：
            //根据虚拟托盘编号，通过“打码结果基础表”和“打码结果工件表”联表查询获取“打码结果”为“-1（未打码）”的工件，修改“打码结果”为入参结束方式。
            //根据虚拟托盘编号和子托盘编号修改“虚拟托盘工件表”中打码状态为“-1（未打码）”修改为”0（打码失败）“。
            //根据虚拟托盘编号修改“虚拟托盘基础信息表”中状态为“4（打码已完成）”。
            if (isVirtualSteel && secondLayerStation.getIsCodingType()) {

            } else if (isVirtualSteel && secondLayerStation.getIsStackType()) {//③　如果“二级工位信息”中获取的“是虚拟钢板”为“true(是)”并且工位实体中“是否（自动）码盘工位”为“true(是)”，则
                log.debug(logService.formatMap("进入发送结束分拣钢板信号----虚拟钢板并且是码盘工位", logStationNo, null, keyFieldsMap));
                //    获取“未分拣的虚拟钢板工件列表”。根据虚拟托盘编号和停靠位，从“虚拟托盘工件表”查询“码盘工位码盘状态”为“0（未码盘）”的工件列表。
                List<VirtualPalletParts> list = virtualPalletPartsService.findByVirtualPalletIdAndStation(virtual_pallet_id, station_no);
                //遍历“未分拣的虚拟钢板工件列表”，将工件插入到“分拣/码盘结果工件记录表”，
                // 其中“数据类型（data_type）”为“3（码盘记录）”，“分拣结果工位记录ID”字段为固定值为“STOCK”，分拣状态为“99（手动强制结束）”，
                // 开始时间为当前系统时间，结束时间为当前系统时间，工件序号为原钢板工件序号，工件型号为“未分拣的虚拟钢板工件列表”中工件型号，
                // 工件尺寸类型编号“未分拣的虚拟钢板工件列表”中工件尺寸类型编号,分拣工位为“二级工位信息”中的上级工位，停靠位为入参二级工位，机器人/桁架为“三级工位信息”第一个工位。
                SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                Date parse = null;
                try {
                    parse = dateFormat.parse(dateFormat.format(new Date()));
                } catch (ParseException e) {
                    e.printStackTrace();
                }
                for (VirtualPalletParts virtualPalletParts : list) {
                    int sort_number = virtualPalletParts.getSort_number();
                    String task_no = virtualPalletParts.getTask_no();
                    PalletPreAllocatePartRealtimes byTaskNoAndSortNumber = palletPreAllocatePartRealtimesService.findByTaskNoAndSortNumber(task_no, sort_number);
                    int size_type_no = virtualPalletParts.getSize_type_no();
                    //根据任务号和工件序号从结果工件表里查询是否已存在，如果不存在，向结果工件表里存入一条数据
                    SortingResultParts sortingResultParts = sortingResultPartsService.findByResultStationIdAndTaskNoAndSortNumber("STOCK", sort_number, task_no);
                    if (sortingResultParts == null) {
                        SortingResultParts resultParts = new SortingResultParts();
                        resultParts.setSorting_result_station_id("STOCK");
                        resultParts.setData_type(3);
                        resultParts.setStation_no(logStationNo);
                        resultParts.setStation_no2(station_no);
                        resultParts.setStart_time(parse);
                        resultParts.setEnd_time(parse);
                        resultParts.setSort_number(sort_number);
                        resultParts.setPart_model(virtualPalletParts.getPart_model());
                        resultParts.setPart_no(byTaskNoAndSortNumber == null ? "" : byTaskNoAndSortNumber.getPart_no());
                        resultParts.setSorted_state(99);
                        resultParts.setSize_type_no(size_type_no);
                        resultParts.setSize_type_id(StringUtils.getStringValue(size_type_no));
                        resultParts.setTask_no(task_no);
                        sortingResultPartsService.save(resultParts);
                    }
                }


            } else {
                //修改当前工位未分拣的工件状态为“手动强制结束”,结束时间为当前时间，开始时间如果为空，也更新为当前时间
                //根据任务编号/虚拟托盘编号和当前停靠位，通过【分拣/码盘结果工件记录表】、【分拣结果工位记录表】和【分拣结果基础表】联表查询获取分拣状态为未分拣（1）的工件列表，遍历列表，修改工件分拣状态为“手动强制结束（99）”
                Date endTime = new Date();
                String end_time_str = "";
                //在下面更新“分拣结果工位记录表”时更新“分拣/码盘结果工件记录表”
//            List<Map<String, Object>> sortingResultPartList = sortingResultPartsService.getSortingResultParts(taskNo, virtualPalletPositionNo, station_no, -1);
//            for (Map<String, Object> sortingResultPart : sortingResultPartList) {
//                end_time_str = sdf.format(endTime);
//                String sortingResultPartId = StringUtils.getStringValue(sortingResultPart.get("id"));
//                sortingResultPartsService.updateSortedStateById(sortingResultPartId, finish_way, end_time_str);
//            }

                //根据任务号和停靠位查询分拣结果工位记录表当前任务信息
                for (String task : taskNos) {
                    List<Map<String, Object>> sortingResultStationList = sortingResultStationsService.findByTaskAndStation(task, station_no);
                    if (!sortingResultStationList.isEmpty()) {
                        String result_station_id = StringUtils.getStringValue(sortingResultStationList.get(0).get("result_station_id"));
                        //修改分拣结果工位记录表结束时间为当前时间
                        SortingResultStations sortingResultStations = sortingResultStationsService.findByID(result_station_id);
                        sortingResultStations.setEnd_time(endTime);
                        sortingResultStationsService.save(sortingResultStations);
                        List<SortingResultParts> sortingResultParts = sortingResultPartsService.findListByField("sorting_result_station_id", sortingResultStations.getId());
                        for (SortingResultParts sortingResultPart : sortingResultParts) {
                            if (sortingResultPart.getSorted_state() == -1) {
                                sortingResultPart.setSorted_state(finish_way);
                            } else if (sortingResultPart.getSorted_state() == 4) {
                                sortingResultPart.setSorted_state(3);
                            }
//                       if (sortingResultPart.getEnd_time()==null) {
//                            sortingResultPart.setEnd_time(endTime);
//                        }
                            sortingResultPartsService.save(sortingResultPart);
                        }
                    }
                    // sortingResultPartsService.updateSortedStateBySortingResultStationId(result_station_id,-1,finish_way,end_time_str);
                    // sortingResultPartsService.updateSortedStateBySortingResultStationId(result_station_id,4,3,end_time_str);
                }
            }
            log.debug(logService.formatMap("进入发送结束分拣钢板信号----是否（自动）码盘工位”为“true(是)”或是不是虚拟钢板，则执行以下逻辑", logStationNo, null, keyFieldsMap));
            //如果第①步中获取的是虚拟钢板并且工位实体中“是否（自动）码盘工位”为“true(是)”或是不是虚拟钢板，则执行以下逻辑：
            if (!isVirtualSteel || secondLayerStation.getIsStackType()) {
                log.debug(logService.formatMap("进入发送结束分拣钢板信号----进入判断逻辑中", logStationNo, null, keyFieldsMap));
                //④修改“托盘预分配工件实时表”中未分拣工件分拣状态。
                //根据第①步获取的“nextStationNoL2”属性。
                //如果属性为空，则根据停靠位、任务编号从“托盘预分配工件实时表”删除分拣状态不为1（已分拣）工件信息。
                //如果属性不为空，则根据停靠位、任务编号从“托盘预分配工件实时表”删除分拣状态不为1（已分拣）、
                // 5（托盘无法放置该工件）和6（行程受限无法抓取的）工件信息。
                if (StringUtils.isEmpty(nextStationNoL2)) {
                    log.debug(logService.formatMap("进入发送结束分拣钢板信号----如果nextStationNoL2工位为空", logStationNo, null, keyFieldsMap));
//                palletPreAllocatePartRealtimesService.deleteByTaskNoAndStationAndAllocated(taskNo, station_no, "(1)");

                    String sql = "delete from pallet_pre_allocate_part_realtimes where task_no = '" + taskNo +
                            "' and station_no = '" + station_no + "' and status = 0";
                    palletPreAllocatePartRealtimesService.execteSql(sql, null);
                    log.debug(logService.formatMap("进入发送结束分拣钢板信号----删除实时表中当前任务当前工位状态是未分拣的工件", logStationNo, null, keyFieldsMap));
                } else {
                    log.debug(logService.formatMap("进入发送结束分拣钢板信号----如果nextStationNoL2工位不为空", logStationNo, null, keyFieldsMap));
                    if (Global.stationType_1101 != stationTypeL1) {
                        log.debug(logService.formatMap("进入发送结束分拣钢板信号----如果不是1101工位类型，删除实时表里当前任务当前工位状态是1,5,6的数据", logStationNo, null, keyFieldsMap));
                        palletPreAllocatePartRealtimesService.deleteByTaskNoAndStationAndAllocated(taskNo, station_no, "(1,5,6)");
                    }
                }
            }
            log.debug(logService.formatMap("进入发送结束分拣钢板信号----如果nextStationNoL2工位不为空", logStationNo, null, keyFieldsMap));
            String isSendAutoFinishSorting = stationService.getParam("is_send_auto_finish_sorting");//是否发送自动结束分拣钢板信号
            boolean is_send_finish = true;//是否发送finish文件

//            palletPreAllocatePartRealtimesService.updateStatusTo4(station_no,taskNo,0);
            if (isVirtualSteel && secondLayerStation.getIsCodingType()) {
                log.debug(logService.formatMap("进入发送结束分拣钢板信号----是桁架大件打码", logStationNo, null, keyFieldsMap));
                List<Station> stations = stationService.cloudStations(1, station_no, null, 3);
                //获取三级工位当前任务分拣成功的工件成功数量。
                //根据入参批次号和子托盘编号从“虚拟托盘工件表”获取打码成功的数量。
                String sql = "select sub_pallet_no,sub_pallet_sort_number,sum(case when coding_status = 1 then 1 else 0 end) as sort_success_qty from virtual_pallet_parts where virtual_pallet_id = '" + virtual_pallet_id + "' " +
                        " GROUP BY sub_pallet_no,sub_pallet_sort_number" +
                        " ORDER BY sub_pallet_sort_number asc";
                List<Map<String, Object>> mapList = sortingResultPartsService.findListBySql(sql, null);
                log.debug(logService.formatMap("进入发送结束分拣钢板信号----查询sql=====" + sql, logStationNo, null, keyFieldsMap));
                if (StringUtils.isNotEmpty(start_sorting_filename)) {
                    log.debug(logService.formatMap("进入发送结束分拣钢板信号----发送打码finish开始", logStationNo, null, keyFieldsMap));
                    String[] start_sorting_filenames = start_sorting_filename.split(",");
                    int total = 0;
                    for (Station thirdStation : stations) {
                        station_short_name = thirdStation.getStationShortName();
                        visionShareFolder = thirdStation.getVisionShareFolder();
                        if (StringUtils.isEmpty(visionShareFolder)) {
                            Station stationByNo = stationService.getStationByNo(logStationNo);
                            visionShareFolder = stationByNo.getVisionShareFolder();
                        }
                        //替换{STATION_SHORT_NAME3}
                        visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", thirdStation.getStationShortName());
                        if (!visionShareFolder.endsWith("\\")) {
                            visionShareFolder = visionShareFolder + "\\";
                        }
                        for (int i = 0; i < mapList.size(); i++) {
                            Map<String, Object> qtyMap = mapList.get(i);
                            int sort_success_qty = StringUtils.getIntegerValue(qtyMap.get("sort_success_qty"));
                            try {
                                Thread.sleep(100);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                            SimpleDateFormat sdfTemp = new SimpleDateFormat("yyyyMMddHHmmssSSS");

                            String finishFileName = sdfTemp.format(new Date()) + "_finishSorting.json";
                            writePath = visionShareFolder + finishFileName;
//                            if (StringUtils.isNotEmpty(visionShareFolder)){
//                                writePath = visionShareFolder;
//                            }
                            dataMap = new HashMap<>();
                            dataMap.put("start_sorting_filename", (i <= start_sorting_filenames.length - 1) ? start_sorting_filenames[i] : "");
                            dataMap.put("sort_success_qty", sort_success_qty);
                            /**
                             * b.其中“是否给PLC发送结束信号”为1。
                             */
                            dataMap.put("notify_complete", 1);


                            map = new HashMap<>();
                            map.put("status", 0);
                            map.put("message", "OK");
                            map.put("data", dataMap);
                            keyFieldsMap.put("STATION_NO2", station_no);
                            keyFieldsMap.put("STATION_NO3", thirdStation.getStationNo());
                            keyFieldsMap.put("TASK_NO", taskNo);
                            keyFieldsMap.put("VIRTUAL_STEEL_NO", virtualPalletId);
                            keyFieldsMap.put("CASING_MODEL", casingModel);
                            keyFieldsMap.put("FILE", finishFileName);
                            keyFieldsMap.put("total", ++total);
                            String visionSenderName = secondLayerStation.getFinishSortingBeanName();
                            if (StringUtils.isNotEmpty(visionSenderName)) {
//                                DefaultVisionSenderService visionSender = BeanUtil.getBeanByName(visionSenderName);
                                JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(map));
//                                Map<String, Object> stringObjectMap = visionSender.finishSorting(thirdStation, jsonObject, finishFileName, visionShareFolder, keyFieldsMap);
//                                String mark = StringUtils.getStringValue(stringObjectMap.get("mark"));
//                                if ("0".equals(mark)){
//                                    logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】发送成功";
//                                    log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//
//                                }else {
//                                    logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】发送失败";
//                                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                    return false;
//                                }

                                log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】开始处理", logStationNo, null, keyFieldsMap));
                                DefaultVisionSenderService.getSender(thirdStation.getFinishSortingBeanName(), FinishSortingVisionSenderService.class)
                                        .send(thirdStation, visionShareFolder, finishFileName, jsonObject, taskNo, keyFieldsMap);

                                log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】完成处理", logStationNo, null, keyFieldsMap));
                                rootList.add(visionShareFolder);


                            } else {
                                // try {
                                //     FileUtils.writeStringToFile(new File(writePath), JSONUtil.getJson(map));
                                //     logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送成功";
                                //     log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                                //
                                // } catch (IOException e) {
                                //     e.printStackTrace();
                                //     logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送失败";
                                //     log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                                //     return false;
                                // }
                                log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】开始处理", logStationNo, null, keyFieldsMap));

                                try {
                                    if ((isSendAutoFinishSorting.equals("0") && endSortingType == 1) || endSortingType == 3) {
                                        is_send_finish = false;
                                    } else {
                                        JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(map));
                                        DefaultVisionSenderService.getSender(thirdStation.getFinishSortingBeanName(), FinishSortingVisionSenderService.class)
                                                .send(thirdStation, visionShareFolder, finishFileName, jsonObject, taskNo, keyFieldsMap);
//                                        FileUtils.writeStringToFile(new File(writePath), JSONUtil.getJson(map));
//                                        logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送成功，等待视觉返回安全信号";
//                                        log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                                    }
                                } catch (Exception e) {
                                    e.printStackTrace();
                                    keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                                    logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送失败";
                                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                    log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】完成处理", logStationNo, null,keyFieldsMap));
                                    return false;
                                }
                                log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】完成处理", logStationNo, null, keyFieldsMap));

                                log.debug(logService.formatMap("进入发送结束分拣钢板信号----发送打码finish结束", logStationNo, null, keyFieldsMap));
                            }
                        }
                        //如果是自动分拣完成结束并且不能是打码工位，直接调用“接受安全标志”接口
                        if (!is_send_finish && !secondLayerStation.getIsCodingType()) {
                            JSONObject dataMaps = new JSONObject();
                            Map<String, Object> stationMap = new HashMap<>();
                            stationMap.put("station_no", station_no);
                            dataMaps.put("data", stationMap);
                            dataMaps.put("status", 0);
                            dataMaps.put("message", "强制报工");
                            deviceSecurityService.receiveSafetyMark(dataMaps, "",new AtomicReference<>(),new LinkedHashMap<>());
                        }
                    }
                    /**
                     * 20240830 清理缓存的根目录记录
                     */
                    if (!"1".equals(visionInterfaceType)){
                        for (String filePath : rootList) {
                            String[] rootSplit = filePath.split("\\\\");
                            String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                            DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                        }
                    }
//                    log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】完成处理", logStationNo, null,keyFieldsMap));
                    return true;
                } else {
//                    log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】完成处理", logStationNo, null,keyFieldsMap));
                    return false;
                }

            } else {
                log.debug(logService.formatMap("进入发送结束分拣钢板信号----不是打码工位或不是虚拟钢板", logStationNo, null, keyFieldsMap));
                //获取需要发送结束列表。根据停靠位从“工位运行状态表”查询安全标志状态为3（有分拣任务）的三级工位列表。 1：需接收安全标志，2：已接收安全标志，3：有分拣任务，0：清除
                List<StationRunStatus> runStationList = stationRunStatusService.findByStationL2AndStatus(station_no, endSortingType == 3 ? null : 3); //强制报工 不区分状态

                // 遍历三级工位列表，发送报文。
                Station thirdStation;
                for (StationRunStatus stationRunStatus : runStationList) {
                    thirdStation = stationService.getStationByNo(stationRunStatus.getStation_no());
                    isVirtualSteel = thirdStation.getIsVirtualSteel();
                    visionShareFolder = thirdStation.getVisionShareFolder();
                    if (StringUtils.isEmpty(visionShareFolder)) {
                        Station stationByNo = stationService.getStationByNo(logStationNo);
                        visionShareFolder = stationByNo.getVisionShareFolder();
                    }

                    //替换{STATION_SHORT_NAME3}
                    visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", thirdStation.getStationShortName());
                    if (!visionShareFolder.endsWith("\\")) {
                        visionShareFolder = visionShareFolder + "\\";
                    }

                    station_short_name = thirdStation.getStationShortName();
                    SimpleDateFormat sdfTemp = new SimpleDateFormat("yyyyMMddHHmmssSSS");
                    String finishFileName = sdfTemp.format(new Date()) + "_finishSorting.json";
                    writePath = visionShareFolder + finishFileName;
//                    if (StringUtils.isNotEmpty(visionShareFolder)){
//                        writePath = visionShareFolder;
//                    }
                    // String doubleTrussStation = "";
                    // List<Station> station3sByParentId = stationService.getStation3sByParentId(station_no);
                    // for (int i = 0; i < station3sByParentId.size(); i++) {
                    //     Station station = station3sByParentId.get(i);
                    //     String stationNo = station.getStationNo();
                    //     boolean isDoubleTruss = station.getIsDoubleTruss();
                    //     if (isDoubleTruss){
                    //         doubleTrussStation = stationNo;
                    //     }
                    // }

                    //获取三级工位当前任务分拣成功的工件成功数量。
                    //如果第①步中获取的是虚拟钢板并且工位实体中“是否（自动）码盘工位”为“true(是)”或是不是虚拟钢板，则执行以下逻辑：
                    dataMap = new HashMap<>();
                    for (String taskNoNew : taskNos) {
                        int sort_success_qty = 0;
                        List<Map<String, Object>> successInfo = sortingResultPartsService.findSortingSuccessNum(taskNoNew, station_no, thirdStation.getStationNo(), 5);
                        if (!successInfo.isEmpty()) {
                            sort_success_qty = successInfo.size();
                        }
                        if (StringUtils.isNotEmpty(doubleTruss)) {
                            List<Map<String, Object>> successInfo2 = sortingResultPartsService.findSortingSuccessNum(taskNoNew, station_no, doubleTruss, 5);
                            sort_success_qty = sort_success_qty + successInfo2.size();
                        }
                        dataMap.put("start_sorting_filename", start_sorting_filename);
                        if (dataMap.get("sort_success_qty") != null) {
                            dataMap.put("sort_success_qty", StringUtils.getIntegerValue(dataMap.get("sort_success_qty")) + sort_success_qty);
                        } else {
                            dataMap.put("sort_success_qty", sort_success_qty);
                        }
                        dataMap.put("notify_complete", 1);
                    }


                    map = new HashMap<>();
                    map.put("status", 0);
                    map.put("message", "OK");
                    map.put("data", dataMap);
                    map.put("vision_share_path", visionShareFolder);
                    keyFieldsMap.put("STATION_NO2", station_no);
                    keyFieldsMap.put("STATION_NO3", thirdStation.getStationNo());
                    keyFieldsMap.put("TASK_NO", taskNo);
                    keyFieldsMap.put("VIRTUAL_STEEL_NO", virtualPalletId);
                    keyFieldsMap.put("CASING_MODEL", casingModel);
                    keyFieldsMap.put("FILE", finishFileName);

                    if (!isVirtualSteel || secondLayerStation.getIsStackType()) {
                        log.debug(logService.formatMap("进入发送结束分拣钢板信号----如果不是虚拟钢板或者当前工位为码盘工位修改工位运行状态表”数据。", logStationNo, null, keyFieldsMap));
                        //e.修改“工位运行状态表”数据。
                        //根据当前“工位运行状态表”中的id，修改“工位运行状态表”中“安全标志状态”字段为1（需接收安全标志）。
                        stationRunStatus.setSafety_mark_status(1);
                        stationRunStatusService.save(stationRunStatus);
                    }

                    String visionSenderName = secondLayerStation.getFinishSortingBeanName();
                    if (StringUtils.isNotEmpty(visionSenderName)) {
                        log.debug(logService.formatMap("进入发送结束分拣钢板信号----如果外挂有类名称。", logStationNo, null, keyFieldsMap));
                        if ((isSendAutoFinishSorting.equals("0") && endSortingType == 1) || endSortingType == 3) {
                            log.debug(logService.formatMap("进入发送结束分拣钢板信号开始----。入口1：isSendAutoFinishSorting=" + isSendAutoFinishSorting + ",endSortingType=" + endSortingType, logStationNo, null, keyFieldsMap));
                            is_send_finish = false;

                        } else {

//                            DefaultVisionSenderService visionSender = BeanUtil.getBeanByName(visionSenderName);
//                            JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(map));
//                            Map<String, Object> stringObjectMap = visionSender.finishSorting(thirdStation, jsonObject, finishFileName, visionShareFolder, keyFieldsMap);
//                            String mark = StringUtils.getStringValue(stringObjectMap.get("mark"));
//                                log.debug(logService.formatMap("进入发送结束分拣钢板信号----。向视觉发送finish++++mark="+mark, logStationNo, null, keyFieldsMap));
//                            if ("2".equals(mark)) {
//                                boolean isException = false;
//                                logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送成功，等待视觉返回安全信号";
//                                try {
//                                    FileUtils.writeStringToFile(new File(writePath), JSONUtil.getJson(map));
//                                } catch (Exception e) {
//                                    isException = true;
//                                    logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送失败";
//                                    keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
//                                }
//                                if(isException){
//                                    String url = stationService.getParam("monitor_center_url");
//                                    keyFieldsMap.put("ACTION_RESEND_URL", url.substring(0,url.lastIndexOf(":"))+ Global.ACTION_RESEND_URL_VISION);
//                                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                    keyFieldsMap.remove("ERROR");
//                                }else{
//                                    log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }
//                            }

                            log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】开始处理", logStationNo, null, keyFieldsMap));
                            String url = stationService.getParam("monitor_center_url");
                            keyFieldsMap.put("ACTION_RESEND_URL", url.substring(0, url.lastIndexOf(":")) + Global.ACTION_RESEND_URL_VISION);
                            JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(map));
                            DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(thirdStation.getFinishSortingBeanName(), FinishSortingVisionSenderService.class)
                                    .send(thirdStation, visionShareFolder, finishFileName, jsonObject, taskNo, keyFieldsMap);
                            log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】完成处理", logStationNo, null, keyFieldsMap));
                            rootList.add(visionShareFolder);
                            //                            if(isSend.getCode()==0){
//                                logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送成功，等待视觉返回安全信号";
//                                log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                            }else {
////                                logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送失败";
//
////                                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
////                                keyFieldsMap.remove("ERROR");
//                            }


                        }
                    } else {
                        log.debug(logService.formatMap("进入发送结束分拣钢板信号----如果外挂没有类名称。", logStationNo, null, keyFieldsMap));
                        // try {
                        //     FileUtils.writeStringToFile(new File(writePath), JSONUtil.getJson(map));
                        //     logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送成功";
                        //     log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                        // } catch (IOException e) {
                        //     e.printStackTrace();
                        //     logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送失败";
                        //     log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                        //     return false;
                        // }
                        try {
                            if ((isSendAutoFinishSorting.equals("0") && endSortingType == 1) || endSortingType == 3) {
                                log.debug(logService.formatMap("进入发送结束分拣钢板信号----。入口2：isSendAutoFinishSorting=" + isSendAutoFinishSorting + ",endSortingType=" + endSortingType, logStationNo, null, keyFieldsMap));
                                is_send_finish = false;

                            } else {
                                log.debug(logService.formatMap("进入发送结束分拣钢板信号----。向视觉发送finish", logStationNo, null, keyFieldsMap));
//                                FileUtils.writeStringToFile(new File(writePath), JSONUtil.getJson(map));
                                JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(map));
                                String url = stationService.getParam("monitor_center_url");
                                log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】开始处理", logStationNo, null, keyFieldsMap));
                                keyFieldsMap.put("ACTION_RESEND_URL", url.substring(0, url.lastIndexOf(":")) + Global.ACTION_RESEND_URL_VISION);
                                DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(thirdStation.getFinishSortingBeanName(), FinishSortingVisionSenderService.class)
                                        .send(thirdStation, visionShareFolder, finishFileName, jsonObject, taskNo, keyFieldsMap);
//                                if(isSend.getCode()==0){
//                                    logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送成功，等待视觉返回安全信号";
//                                    log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }else {
//                                    logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送失败";
//                                    String url = stationService.getParam("monitor_center_url");
//
//                                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                    keyFieldsMap.remove("ERROR");
//                                }
                                if (isSend.getCode() == 0&&endSortingType==4){
                                    //手动确认最后一个工件 需要给视觉下发finish 但是接收安全标志的时候需要强制结束或者暂停任务才会处理，在这里把任务强制结束状态改为2
                                    Tasks tasks = receiveTaskService.findByID(taskNo);
                                    tasks.setForce_finish_status(2);
                                    tasks.setStart_soring_filename("");
                                    receiveTaskService.save(tasks);
                                }
                                rootList.add(visionShareFolder);
                                log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】完成处理", logStationNo, null, keyFieldsMap));
                            }
                        } catch (Exception e) {
                            logMsg = "向视觉子系统发送【发送结束分拣钢板信号】发送失败";
                            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                            log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】处理完成", logStationNo, null,keyFieldsMap));
                            return false;
                        }


                    }
                    log.debug(logService.formatMap("进入发送结束分拣钢板信号----。是否直接调用安全标志+++++is_send_finish=" + is_send_finish, logStationNo, null, keyFieldsMap));
                    if (!is_send_finish) {
                        JSONObject dataMaps = new JSONObject();
                        Map<String, Object> stationMap = new HashMap<>();
                        stationMap.put("station_no", station_no);
                        dataMaps.put("data", stationMap);
                        dataMaps.put("status", 0);
                        dataMaps.put("message", "强制报工");
                        deviceSecurityService.receiveSafetyMark(dataMaps, "",new AtomicReference<>(),new LinkedHashMap<>());
                        if (secondLayerStation.getStationTypeL1() == Global.stationType_1601) {
                            //如果是打码工位，模拟安全标志后需要调用报工接口
                            stationService.forcedEndOfWorkReportingCode(station_no, endSortingType == 1 ? 3 : 2);
                        }
                        break;
                    }
                    if (secondLayerStation.getStationTypeL1() == Global.stationType_1601) {
                        //如果是打码工位，需要调用报工接口
                        stationService.forcedEndOfWorkReportingCode(station_no, endSortingType == 1 ? 3 : 2);
                    }

                    log.debug(logService.formatMap("进入发送结束分拣钢板信号结束", logStationNo, null, keyFieldsMap));
                }
                if (!"1".equals(visionInterfaceType)){
                    for (String filePath : rootList) {
                        String[] rootSplit = filePath.split("\\\\");
                        String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                        DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                    }
                }
            }

        }
//        log.debug(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】处理完成", logStationNo, null,keyFieldsMap));
        return true;
    }
}
