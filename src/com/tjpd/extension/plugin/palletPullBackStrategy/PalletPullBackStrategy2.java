package com.tjpd.extension.plugin.palletPullBackStrategy;

import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletDelivered.domain.PalletDelivered;
import com.tjpd.sortingMatching.palletDelivered.service.PalletDeliveredService;
import com.tjpd.sortingMatching.palletHalfBasic.service.PalletHalfBasicService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PalletPullBackStrategy2 {
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PalletHalfBasicService palletHalfBasicService;
    @Autowired
    private PalletPullBackStrategySub palletPullBackStrategySub;
    @Autowired
    private PalletDeliveredService palletDeliveredService;


    /*
     * 拉回相同规格半托或空托盘
     * @param palletBasic
     * */
    public List<Map<String, Object>> getBackPallets(PalletBasic palletBasic, StandardParts standardParts) {
        List<Map<String, Object>> maps = new ArrayList<>();
        //可放置工件尺寸类型
        String part_types = palletBasic.getPart_types();

        String pallet_type_id = palletBasic.getPallet_type_id();

        //拉回托盘位置ID
        String back_pallet_position_id = "";
        //拉回中控托盘编号
        String back_ccs_pallet_no;
        //拉回托盘类型ID
        String back_pallet_type_id;
        //需放置工件型号列表
        List<Map<String, Object>> partModelList = new ArrayList<>();

        // 根据拉走托盘位置id，从“工位托盘关系表”获取三级工位号， 根据三级工位调用“调取缓存数据通用方法”中的getStationByNo方法
        String pallet_position_id = palletBasic.getPallet_position_id();
        List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findByPallePositionId(pallet_position_id);
        StationPalletRelation palletRelation = stationPalletRelations.get(0);
        String stationId = palletRelation.getStationId();
        Station stationByNo = stationService.getStationByNo(stationId);
        //分拣策略
        int sorting_strategy = stationByNo.getSortingStrategy();
        if (stationByNo.getIsStackType()) {
            sorting_strategy = stationByNo.getSortingStrategyOfSortingType();
        }

        // (6)如果入参标准工件实体为空，则调用公共子方法中的“拉回托盘子方法”(是否空托盘为0)并返回。
        if (standardParts == null) {
            List<PalletBasic> palletBasicList = new ArrayList<>();
            palletBasicList.add(palletBasic);
            Map<String, Object> map = palletPullBackStrategySub.palletBack(palletBasicList, 0);
            maps.add(map);
            return maps;
        }
        String part_model = standardParts.getPart_model();
        //半托工件型号列表
        List<Map<String, Object>> halfPalletPartModelList = new ArrayList<>();

        //6.获取分拣策略、分拣二级停靠位和码盘二级停靠位。


        //获取三级工位的分拣策略、码盘二级停靠位、分拣二级停靠位(多个逗号拼接)
        Integer pallet_strategy = palletBasic.getPallet_strategy();//码盘策略

        String palletNos = "";
        //从“托盘已呼叫表”中查询“托盘位置实体列表”，查询内容：托盘编号
        List<PalletDelivered> deliveredServiceAll = palletDeliveredService.findAll();
        if (!deliveredServiceAll.isEmpty()){
            for (PalletDelivered palletDelivered : deliveredServiceAll) {
                String pallet_no = palletDelivered.getPallet_no();
                palletNos += "'"+pallet_no+"',";

            }
            if (StringUtils.isNotEmpty(palletNos)){
                palletNos = palletNos.substring(0,palletNos.length()-1);
            }
        }


        for (StationPalletRelation stationPalletRelation : stationPalletRelations) {
            //三级工位ID  即三级工位编号
            String station_id = stationPalletRelation.getStationId();
            //三级工位信息
            Station levelThreeStation = stationService.getStationByNo(station_id);
            //分拣策略
            sorting_strategy = levelThreeStation.getSortingStrategy();
            if (levelThreeStation.getIsStackType()) {
                sorting_strategy = levelThreeStation.getSortingStrategyOfSortingType();
            }
            //码盘工位编号
            String stack_station_no = levelThreeStation.getStackStationNo();
            //分拣二级停靠位(多个逗号拼接)
            String sortingStationNoL2s = levelThreeStation.getSortingStationNoL2s();


            /*(7)获取需放置工件类型列表。
                1.获取已到达停靠位同工件尺寸类型工件列表。
                1)获取停靠位对应的任务信息。根据第（5）步获取的停靠位信息，逗号拆分，获取停靠位列表。
                  遍历停靠位编号列表，根据停靠位编号从“生产任务表”中任务状态为1（执行中）的任务。
                  如果未找到执行中的任务，则执行第2步，否则执行第2）和第3）步。
            */
            if (StringUtils.isNotEmpty(sortingStationNoL2s)) {
                String[] sortingStationNoArray = sortingStationNoL2s.split(",");
                for (String sortingStationNo : sortingStationNoArray) {

                    //2)如果第（6）获取的分拣策略是“按需分拣”，则执行以下逻辑：
                    //根据第1）步中的停靠位、任务编号，分配状态为“未分配”并且工件尺寸类型编号为入参可放置工件尺寸类型，
                    // 从“托盘预分配工件实时表”查询，按工件型号分组，按数量倒序排序。如果没有找到工件列表则执行第2步，
                    // 否则首先将工件列表赋值给“需放置工件型号列表”变量，并且执行第（8）步。
                    if (sorting_strategy >= 50) {
                        Tasks task = receiveTaskService.findByStationNoAndStatus(sortingStationNo, 1);
                        if (task != null) {
                            List<Map<String, Object>> returnList = palletPreAllocatePartRealtimesService.
                                    findArriveStationParts(sortingStationNo, task.getTask_no(), 0, part_types);

                            if (returnList.isEmpty()) {
                                //获取未到达停靠位的同工件尺寸类型工件列表。

                                //从“托盘预分配工件实时表”查询工件尺寸类型编号为入参可放置工件尺寸类型的工件型号列表，
                                // 按工件型号分组，按数量倒序排序。如果工件列表不为空，则将工件列表赋值给“需放置工件型号列表”变量。
                                returnList = palletPreAllocatePartRealtimesService.findNotArriveStationParts(part_types);
                                if (!returnList.isEmpty()) {
                                    partModelList = returnList;
                                }

                            } else {
                                //(8)托盘已有工件型号列表(获取同规格半托料框列表)。
                                //根据工件尺寸类型编号为入参可放置工件尺寸类型，从“托盘半托基础信息”和“托盘半托已码放工件信息表”联表查询，如果“码盘策略”为4（按工件流向码盘），工件流向为上面获取的工件流向
                                // 按已码放工件数量（托盘基础表中）倒序排序，获取半托信息（中控托盘编号，托盘编号，可放置工件尺寸类型，
                                // 已码放工件数量，工件型号，工件型号对应已码放数量）存储到变量半托工件型号列表中。
                                partModelList = returnList;

                                halfPalletPartModelList = palletHalfBasicService.getHalfPalletInfo(part_types, pallet_type_id,palletNos);

                            }
                        }
                    } else {//如果第（6）获取的分拣策略不是“按需分拣”，则执行以下逻辑：
                        //a.根据第1）步中的停靠位、任务编号，分拣状态为“已分拣”，码盘状态为“未码盘”，工件型号为入参标准工件实体中的工件型号
                        // 从“托盘预分配工件实时表”查询，按工件型号分组，按数量倒序排序。如果工件列表不为空，
                        // 则首先将工件列表赋值给“需放置工件型号列表”变量并且执行第（8）步；如果工件列表为空，执行b步骤。

                        List<Map<String, Object>> returnList = palletPreAllocatePartRealtimesService.
                                findArriveStationParts(sortingStationNo, part_model);
                        // findArriveStationParts(sortingStationNo, task.getTask_no(), 1, part_types);


                        if (!returnList.isEmpty()) {
                            partModelList = returnList;
                            //(8)托盘已有工件型号列表(获取同规格半托料框列表)。
                            //根据工件尺寸类型编号为入参可放置工件尺寸类型，从“托盘半托基础信息”和“托盘半托已码放工件信息表”联表查询，
                            // 按已码放工件数量（托盘基础表中）倒序排序，获取半托信息（中控托盘编号，托盘编号，可放置工件尺寸类型，
                            // 已码放工件数量，工件型号，工件型号对应已码放数量）存储到变量半托工件型号列表中。

                            halfPalletPartModelList = palletHalfBasicService.getHalfPalletInfo(part_types, pallet_type_id,palletNos);
                        } else {
                            //b.根据第1）步中的停靠位、任务编号，分拣状态为“未分拣”,码盘状态为“未码盘”，工件型号为入参标准工件实体中的工件型号
                            // 从“托盘预分配工件实时表”查询，按工件型号分组，按数量倒序排序。如果没有找到工件列表则执行第2步，
                            // 否则首先将工件列表赋值给“需放置工件型号列表”变量并且执行第（8）步。
                            returnList = palletPreAllocatePartRealtimesService.
                                    findArriveStationParts(sortingStationNo, part_model);

                            if (returnList.isEmpty()) {
                                //2.获取未到达停靠位的同工件尺寸类型工件列表。
                                // returnList = palletPreAllocatePartRealtimesService.findNotArriveStationParts(part_types);
                                // if (!returnList.isEmpty()) {
                                //     partModelList = returnList;
                                // }
                                List<PalletBasic> palletBasicList = new ArrayList<>();
                                palletBasicList.add(palletBasic);
                                Map<String, Object> map = palletPullBackStrategySub.palletBack(palletBasicList, 0);
                                maps.add(map);
                                return maps;
                            } else {
                                partModelList = returnList;
                                //(8)托盘已有工件型号列表(获取同规格半托料框列表)。
                                //根据工件尺寸类型编号为入参可放置工件尺寸类型，从“托盘半托基础信息”和“托盘半托已码放工件信息表”联表查询，
                                // 按已码放工件数量（托盘基础表中）倒序排序，获取半托信息（中控托盘编号，托盘编号，可放置工件尺寸类型，
                                // 已码放工件数量，工件型号，工件型号对应已码放数量）存储到变量半托工件型号列表中。

                                halfPalletPartModelList = palletHalfBasicService.getHalfPalletInfo(part_types, pallet_type_id,palletNos);
                            }

                        }

                    }
                    // } else {
                    //     // //2.获取未到达停靠位的同工件尺寸类型工件列表。
                    //     // List<Map<String, Object>> returnList = palletPreAllocatePartRealtimesService.findNotArriveStationParts(part_types);
                    //     // if (!returnList.isEmpty()) {
                    //     //     partModelList = returnList;
                    //     // }
                    //
                    //     List<PalletBasic> palletBasicList = new ArrayList<>();
                    //     palletBasicList.add(palletBasic);
                    //     Map<String, Object> map = palletPullBackStrategySub.palletBack(palletBasicList, 0);
                    //     maps.add(map);
                    //     return maps;
                    // }

                }
            }


            //(9)如果需放置工件型号列表为空，或者托盘已有工件型号列表为空，
            // 则调用公共子方法中的“拉回相同规格托盘子方法”(是否空托盘为0)并返回，否则执行第（10）以后逻辑。
            if (partModelList.isEmpty() || halfPalletPartModelList.isEmpty()) {
                List<PalletBasic> palletBasicList = new ArrayList<>();
                palletBasicList.add(palletBasic);
                Map<String, Object> map =  palletPullBackStrategySub.palletBack(palletBasicList, 0);
                maps.add(map);
                return maps;
            } else {
                //(10)托盘已有工件型号列表中查找获取需放置工件型号列表中对应的托盘。
                //外部遍历托盘已有工件型号列表，获取工件型号，内部遍历需放置工件型号列表。
                String halfPalletPartModel = "";
                String partModel = "";
                String ccs_pallet_no;
                String part_flow;
                String part_flow1;
                List<PalletBasic> palletBasicList;

                //①　声明变量“相同工件流向托盘列表”List<Map<String,Object>>。
                List<Map<String, Object>> list = new ArrayList<>();

                //1)如果“码盘策略”是4（按工件流向码盘）：
                if (pallet_strategy == 4) {
                    for (Map<String, Object> halfPalletPartModelMap : halfPalletPartModelList) {
                        halfPalletPartModel = StringUtils.getStringValue(halfPalletPartModelMap.get("part_model"));
                        ccs_pallet_no = StringUtils.getStringValue(halfPalletPartModelMap.get("ccs_pallet_no"));
                        part_flow = StringUtils.getStringValue(halfPalletPartModelMap.get("part_flow"));
                        //①　遍历当前托盘已有工件型号是否在需放置工件型号列表存在
                        //②　如果不存在继续下一个半框的循环。
                        for (Map<String, Object> partModelMap : partModelList) {
                            partModel = StringUtils.getStringValue(partModelMap.get("part_model"));
                            part_flow1 = StringUtils.getStringValue(partModelMap.get("part_flow"));

                            //如果托盘已有工件型号列表中工件流向与需放置工件型号列表中工件流向相同，将当前托盘数据存入变量“相同工件流向托盘列表”中。执行以下逻辑：
                            if (part_flow.equals(part_flow1)) {
                                list.add(halfPalletPartModelMap);
                            }

                            if (part_flow.equals(part_flow1) && halfPalletPartModel.equals(partModel)) {
                                //    如果当前托盘已有工件型号在需放置工件型号列表存在。组织对象数据，拉回中控托盘编号等于当前托盘的中控托盘编号，
                                // 将组织的对象放到List<PalletBasic >变量中，调用“拉回托盘子方法”(是否空托盘为1)并返回。
                                PalletBasic palletBasicNew = new PalletBasic();
                                palletBasicNew.setId(UUIDGenerator.getUUID());
                                palletBasicNew.setPallet_position_id(palletBasic.getPallet_position_id());
                                palletBasicNew.setCcs_pallet_no(ccs_pallet_no);
                                palletBasicNew.setPallet_type_id(palletBasic.getPallet_type_id());

                                //b.声明List<PalletBasic >变量，将a步组织的对象放到声明列表中，
                                // 调用“拉回相同规格托盘子方法”(是否空托盘为1)并返回；
                                palletBasicList = new ArrayList<>();
                                palletBasicList.add(palletBasicNew);
                                Map<String, Object> map = palletPullBackStrategySub.palletBack(palletBasicList, 1);
                                maps.add(map);
                                return maps;
                            }
                        }
                    }

                    //如果变量“相同工件流向托盘列表”为空，调用公共子方法中的“拉回托盘子方法”(是否空托盘为0)并返回。
                    if (list.isEmpty()) {
                        palletBasicList = new ArrayList<>();
                        palletBasicList.add(palletBasic);
                        Map<String, Object> map = palletPullBackStrategySub.palletBack(palletBasicList, 0);
                        maps.add(map);
                        return maps;
                    } else {
                        //否则获取变量“相同工件流向托盘列表”中0索引数据，组织对象数据，拉回中控托盘编号等于当前托盘的中控托盘编号，将组织的对象放到List<PalletBasic >变量中，调用“拉回托盘子方法”(是否空托盘为1)并返回。
                        Map<String, Object> map1 = list.get(0);
                        ccs_pallet_no = StringUtils.getStringValue(map1.get("ccs_pallet_no"));
                        PalletBasic palletBasicNew = new PalletBasic();
                        palletBasicNew.setId(UUIDGenerator.getUUID());
                        palletBasicNew.setPallet_position_id(palletBasic.getPallet_position_id());
                        palletBasicNew.setCcs_pallet_no(ccs_pallet_no);
                        palletBasicNew.setPallet_type_id(palletBasic.getPallet_type_id());

                        //b.声明List<PalletBasic >变量，将a步组织的对象放到声明列表中，
                        // 调用“拉回相同规格托盘子方法”(是否空托盘为1)并返回；
                        palletBasicList = new ArrayList<>();
                        palletBasicList.add(palletBasicNew);
                        Map<String, Object> map = palletPullBackStrategySub.palletBack(palletBasicList, 1);
                        maps.add(map);
                        return maps;
                    }


                } else {
                    for (Map<String, Object> halfPalletPartModelMap : halfPalletPartModelList) {
                        halfPalletPartModel = StringUtils.getStringValue(halfPalletPartModelMap.get("part_model"));
                        ccs_pallet_no = StringUtils.getStringValue(halfPalletPartModelMap.get("ccs_pallet_no"));
                        //①　遍历当前托盘已有工件型号是否在需放置工件型号列表存在
                        //②　如果不存在继续下一个半框的循环。
                        for (Map<String, Object> partModelMap : partModelList) {
                            partModel = StringUtils.getStringValue(partModelMap.get("part_model"));

                            if (halfPalletPartModel.equals(partModel)) {
                                //a.声明托盘基础信息表实体对象，组织对象数据（托盘位置编号等于入参“拉回托盘基础信息”中位置id；
                                // 拉回中控托盘编号等于当前托盘的中控托盘编号；拉回托盘类型ID等于入参“拉回托盘基础信息”中位置托盘类型id）。
                                PalletBasic palletBasicNew = new PalletBasic();
                                palletBasicNew.setId(UUIDGenerator.getUUID());
                                palletBasicNew.setPallet_position_id(palletBasic.getPallet_position_id());
                                palletBasicNew.setCcs_pallet_no(ccs_pallet_no);
                                palletBasicNew.setPallet_type_id(palletBasic.getPallet_type_id());

                                //b.声明List<PalletBasic >变量，将a步组织的对象放到声明列表中，
                                // 调用“拉回相同规格托盘子方法”(是否空托盘为1)并返回；
                                palletBasicList = new ArrayList<>();
                                palletBasicList.add(palletBasicNew);
                                Map<String, Object> map = palletPullBackStrategySub.palletBack(palletBasicList, 1);
                                maps.add(map);
                                return maps;
                            }
                        }
                    }
                }
                // ③　如果所有的半框在已到达停靠位工件列表中不存在，则调用公共子方法中的“拉回相同规格托盘子方法”(是否空托盘为0)并返回。
                palletBasicList = new ArrayList<>();
                Map<String, Object> map1 = halfPalletPartModelList.get(0);
                ccs_pallet_no = StringUtils.getStringValue(map1.get("ccs_pallet_no"));
                PalletBasic palletBasicNew = new PalletBasic();
                palletBasicNew.setId(UUIDGenerator.getUUID());
                palletBasicNew.setPallet_position_id(palletBasic.getPallet_position_id());
                palletBasicNew.setCcs_pallet_no(ccs_pallet_no);
                palletBasicNew.setPallet_type_id(palletBasic.getPallet_type_id());
                palletBasicList.add(palletBasicNew);
                Map<String, Object> map = palletPullBackStrategySub.palletBack(palletBasicList, 1);
                maps.add(map);
                return maps;
            }
        }
        return new ArrayList<Map<String, Object>>();
    }
}
