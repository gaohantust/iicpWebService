package com.tjpd.sortingMatching.vision.task;

import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.vision.finishSorting.FinishSortingService;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.support.WebApplicationObjectSupport;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

@Component
public class CheckSortingStationTimeout extends WebApplicationObjectSupport implements Job {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(CheckSortingStationTimeout.class);//新增
    private final LogService logService = new LogService();

    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        checkSortingStationTimeout();
    }

    /*
     * 定时检查每个分拣工位是否超出最长停靠时间
     * */
    public synchronized void checkSortingStationTimeout() {
        StationService stationService = BeanUtil.getBean(StationService.class);
        ReceiveTaskService receiveTaskService = BeanUtil.getBean(ReceiveTaskService.class);
        PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService = BeanUtil.getBean(PalletPreAllocatePartRealtimesService.class);
        PalletPostStackPartService palletPostStackPartService = BeanUtil.getBean(PalletPostStackPartService.class);
        PalletPreStackPartService palletPreStackPartService = BeanUtil.getBean(PalletPreStackPartService.class);
        FinishSortingService finishSortingService = BeanUtil.getBean(FinishSortingService.class);
        PalletBasicService palletBasicService = BeanUtil.getBean(PalletBasicService.class);
        GotPositionNotReturnResultService gotPositionNotReturnResultService = BeanUtil.getBean(GotPositionNotReturnResultService.class);
        SortingResultPartsService sortingResultPartsService = BeanUtil.getBean(SortingResultPartsService.class);
        SendFailureMessagesService sendFailureMessagesService = BeanUtil.getBean(SendFailureMessagesService.class);


        //(1)获取工位级别为2的所有已启用工位数据。
        List<Station> stationList = stationService.cloudStations(null, null, null,2);

        //(2)创建set集合，用来存储托盘编号。Set<String> palletIds
        Set<String> palletNos = new HashSet<>();

        //(3)遍历第（1）步获取的二级工位列表，取为分拣工位、最大停靠时间大于0的，得到一个新列表。
        stationList.removeIf(station -> !station.getIsSortingType() && station.getMaximumStopDuration() <= 0);


        //        上边的 stationList.removeIf()不好使就用下面这个
        //        for (Station station : stationList) {
        //            if (station.getStationLevel()!=2&& !station.isSortingType()&&station.getSupportOnDemand()==0&&station.getMaximumStopDuration()<0){
        //                stationList.remove(station);
        //            }
        //        }

        //(3)遍历第（2）步列表，根据工位编号查询“生产任务表”中状态是分拣中的数据。如果为空，进入下一个循环，
        //如果不为空且（当前时间-开始时间）/1000s>最长停靠时间s，执行以下逻辑：
        Tasks task;
        int maximumStopDuration = 0;            //最长停靠时间  单位：秒
        String pallet_no;                   //分配托盘id
        String pallet_pre_stack_part_id;    //托盘预码放工件信息表ID  与托盘预已放工件信息表ID相同

        int num;                            //预码放数量
        double thickness = 0.0;                   //单个工件厚度
        String pallet_basic_id = "";             //托盘基础信息表ID


        //(4)遍历第（2）步列表，根据工位编号查询“生产任务表”中状态是分拣中的数据。
        // 如果为空，进入下一个循环，如果不为空且（当前时间-开始时间）/1000s>=最长停靠时间s，执行以下逻辑：
        for (Station station : stationList) {
            if (station.getMaximumStopDuration() == 0) continue;
            String nextStationNoL2 = station.getNextStationNoL2();
            maximumStopDuration = station.getMaximumStopDuration();
            String stationNo2 = station.getStationNo();
            String stationNoL1 = station.getStationNoL1();
            int stationTypeL1 = station.getStationTypeL1();
            int sortingStrategy = station.getSortingStrategy();//分拣策略
            //根据工位编号查询“生产任务表”中状态是分拣中的数据。
            task = receiveTaskService.findByStationNoAndStatus(stationNo2, 1);
            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();

            if (task == null) {
                continue;
            }
            Integer force_finish_status = task.getForce_finish_status();//强制结束任务状态
            //当前时间
            long nowTime = new Date().getTime();
            //任务开始时间
            long startTime = task.getStart_time().getTime();

            //
            if (maximumStopDuration != 0 && (nowTime - startTime) / 1000 > maximumStopDuration && force_finish_status == 0) {

                //①　获取已分配未分拣工件列表。查询“托盘预分配工件实时表”中，当前任务编号，当前停靠位，
                // 状态为未分拣，是否已分配为1已分配，托盘预码放工件信息表ID分组，查询同一托盘中同一区域同一型号工件数量等信息。
                int allocated = 0;//分配状态
                if (sortingStrategy >= 50) {
                    allocated = 1;
                }
                List<Map<String, Object>> list = palletPreAllocatePartRealtimesService.findListByParams(task.getTask_no(), station.getStationNo(), 0, allocated);

                //⑦　“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，根据任务编号和停靠位查询分拣状态为-1（未分拣）的数据修改为98（自动强制结束）。
                // （注，“托盘预分配工件实时表”中入参二级工位为“工位编号”的分拣状态为2（分拣中）的工件不修改“分拣/码盘结果工件记录表”状态。）
                // if (!task.getTask_no().equals("")) {
                //     Tasks tasks = receiveTaskService.findByField("task_no", task.getTask_no());
                //     List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findDataByTaskAndStation2(tasks.getTask_no(), station.getStationNo(), -1);
                //     //查询当前任务已请求未返回的结果信息
                //     List<GotPositionNotReturnResult> gotPositionNotReturnResultList = gotPositionNotReturnResultService.findByTaskNumberAndStation2(tasks.getTask_no(), tasks.getStation_no());
                //     sortingResultPartsList.forEach(sortingResultPart -> {
                //         int sort_number_result = sortingResultPart.getSort_number();
                //         AtomicBoolean atomicBoolean = new AtomicBoolean(false);
                //         gotPositionNotReturnResultList.forEach(item -> {
                //             int sort_number = item.getSort_number();
                //             if (sort_number_result == sort_number) {
                //                 atomicBoolean.set(true);
                //             }
                //         });
                //         if (!atomicBoolean.get()) {
                //             sortingResultPart.setSorted_state(98);
                //             sortingResultPartsService.save(sortingResultPart);
                //         }
                //     });
                // }

                sortingResultPartsService.updateSortedStatus(task.getTask_no(),stationNo2,-1,98);


                //②　遍历第①步，判断“托盘已码放工件信息表”中已码放数量是否为0。
                // 根据第一步获取的托盘预码放工件信息表ID从“托盘已码放工件信息表”中获取已码放工件数量。
                for (Map<String, Object> partRealtimes : list) {
                    // if (Global.stationType_1201 == stationTypeL1){
                    // //   获取二级工位下的虚拟托盘
                    //     List<Station> stations = stationPalletRelationService.cloudStations(-3, stationNo2, null);
                    //     String stationNo3 = stations.get(0).getStationNo();
                    //     JSONArray palletPositionNos = stationPalletRelationService.getPalletPositionNos(stationNo3, 1, 1, false, false);
                    //     if (palletPositionNos!=null && palletPositionNos.size()>0) {
                    //         String palletPositionNo = palletPositionNos.getJSONObject(0).getJSONObject("data").getString("palletPositionNo");
                    //         PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPositionNo);
                    //
                    //     }
                    //
                    // }else {
                    pallet_no = partRealtimes.get("pallet_no") == null ? "" : StringUtils.getStringValue(partRealtimes.get("pallet_no"));
                    pallet_pre_stack_part_id = partRealtimes.get("pallet_pre_stack_part_id") == null ? "" : StringUtils.getStringValue(partRealtimes.get("pallet_pre_stack_part_id"));
                    // }
                    num = StringUtils.getIntegerValue(partRealtimes.get("num"));

                    //将当前托盘编号存入set集合。
                    if (!StringUtils.isEmpty(pallet_no)) {
                        palletNos.add(pallet_no);
                    }

                    //判断“托盘已码放工件信息表”中已码放数量是否为0.
                    PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(pallet_pre_stack_part_id);

                    //预码放信息
                    PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByID(pallet_pre_stack_part_id);

                    if (palletPostStackPart != null) {
                        pallet_basic_id = palletPostStackPart.getPallet_basic_id();  //托盘基础信息表ID
                        if (palletPostStackPart.getPalletized_qty() == 0) {
                            //如果已码放数量是0，根据托盘预码放工件信息表ID删除“托盘已码放工件信息表”、“托盘预码放工件信息表”
                            palletPostStackPartService.delete(pallet_pre_stack_part_id);
                            palletPreStackPartService.delete(pallet_pre_stack_part_id);
                        } else {
                            palletPostStackPart.setPre_palletized_qty(palletPostStackPart.getPre_palletized_qty() - num);
                            palletPostStackPart.setPre_palletized_height(palletPostStackPart.getPre_palletized_qty() - (num * palletPostStackPart.getThickness()));

                            palletPostStackPartService.save(palletPostStackPart);
                        }
                    }


                }

                List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findDataByTaskAndStation2(task.getTask_no(), stationNo2, -1);

                //④　根据任务号和停靠位从“已请求托盘位置未返回码盘结果表”查询数据。
                Set<String> detailPalletOrStationL3 = new HashSet<>();
                AtomicBoolean hasPallet = new AtomicBoolean(true);
                List<GotPositionNotReturnResult> gotPositionNotReturnResultServiceByTaskNumberAndStation2 = gotPositionNotReturnResultService.findByTaskNumberAndStation2(task.getTask_no(), stationNo2);
                sortingResultPartsList.forEach(sortingResultPart -> {
                    gotPositionNotReturnResultServiceByTaskNumberAndStation2.forEach(item -> {
                        int sort_number = item.getSort_number();
                        String palletPositionNo = item.getPallet_position_no();
                        String palletNo = item.getPallet_no();
                        String stationNo3 = item.getStation_no3();
                        if(StringUtils.isNotEmpty(palletPositionNo)){
                            detailPalletOrStationL3.add(palletPositionNo+"（"+palletNo+"）");
                        }else{
                            hasPallet.set(false);
                            detailPalletOrStationL3.add(stationNo3);
                        }
                    });
                });

                //(5)获取“已请求工件信息（托盘位置）未返回码盘结果表”中当前停靠位的数据，
                // 如果不存在，调用“发送结束分拣钢板信号”接口。其中入参“结束方式”为98。
                // 否则将“生产任务表”中当前停靠位的状态为1（执行中）的数据的“强制结束状态”改为1（需结束）。
                List<Map<String, Object>> gotPositionNoList = gotPositionNotReturnResultService.findByTaskNoAndStation2(task.getTask_no(), stationNo2);
                if (gotPositionNoList != null && gotPositionNoList.size() > 0) {
                    task.setForce_finish_status(1);
                    receiveTaskService.save(task);
                    keyFieldsMap.put("STATION_NO2", stationNo2);
                    keyFieldsMap.put("TASK_NO", task.getTask_no());
                    String detailPalletOrStationL3Str = detailPalletOrStationL3.stream().collect(Collectors.joining(", "));
                    keyFieldsMap.put("DETAIL", "请耐心等待，工件码放完成后，自动发送结束信号。若长时间未更换托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。"
                    +"涉及到的"+(hasPallet.get() ?"托盘":"三级工位")+"："+detailPalletOrStationL3Str);
                    log.info(logService.formatMap("超时：托盘已码放数量≠预码放数量，当前停靠位任务超时无法强制结束钢板分拣", stationNoL1, keyFieldsMap));
                } else {
                    //如果工位实体中一级工位类型为1101（机器人分拣到运动传送带），且“后一个二级工位编号”为空时，删除“托盘预分配工件实时表”中，
                    // 当前任务编号，当前停靠位，状态为未分拣，是否已分配为1已分配的工件数据。如果工位实体中一级工位类型不是1101（机器人分拣到运动传送带），
                    // 直接删除“托盘预分配工件实时表”中，当前任务编号，当前停靠位，状态为未分拣，是否已分配为1已分配的工件数据。
                    if (stationTypeL1 == Global.stationType_1101){
                        if (StringUtils.isEmpty(nextStationNoL2)){
                            palletPreAllocatePartRealtimesService.deleteByParams(task.getTask_no(), station.getStationNo(), 0, allocated);
                        }else {
                            palletPreAllocatePartRealtimesService.updateStatus(task.getTask_no(),station.getStationNo(),4);
                        }

                    }else {
                        palletPreAllocatePartRealtimesService.deleteByParams(task.getTask_no(), station.getStationNo(), 0, allocated);
                    }
                    //bug8633-超时结束任务未修改结束状态为2 修改--start
                    task.setForce_finish_status(2);
                    receiveTaskService.save(task);
                    //bug8633-超时结束任务未修改结束状态为2 修改--end

                    //⑤据业务主键（任务编号）删除“异常重发表”所有的报文
                    sendFailureMessagesService.deleteByBusinessKey(task.getTask_no());

                    finishSortingService.sendFinishSorting(station.getStationNo(), 98,task.getTask_no(),null,null,98);

                }


                //5.判断是否回退“托盘基础信息表”。
                for (String palletNo : palletNos) {
                    PalletBasic palletBasic = palletBasicService.findByField("pallet_no", palletNo);

                    // 遍历set集合，查询“托盘预码放工件信息表”中没有当前托盘的数据
                    // 那么更新“托盘基础信息表”中工件流向为空，是否已预码放为否。
                    List<PalletPreStackPart> listByField = palletPreStackPartService.findListByField("pallet_basic_id", palletBasic.getId());
                    if (listByField.isEmpty()) {
                        palletBasic.setPart_flow(null);
                        palletBasic.setIs_pre_palletized(0);
                        palletBasicService.save(palletBasic);
                    }
                }

            }
        }

    }


}
