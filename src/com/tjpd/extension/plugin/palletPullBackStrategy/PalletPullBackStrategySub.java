package com.tjpd.extension.plugin.palletPullBackStrategy;

import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PalletPullBackStrategySub {
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    /*
     * 拉回相同规格托盘子方法
     *
     * @param    palletBasicList拉回托盘基础信息列表,
     *           isEmptyPallet 是否空托盘（0：空托盘，1半托）
     * */
    public Map<String, Object> palletBack(List<PalletBasic> palletBasicList, int isEmptyPallet) {

        //(1)创建变量拉回托盘位置ID，默认为空字符串。
        String back_pallet_position_id = "";

        //(2)创建变量拉回中控托盘编号，默认为空字符串。
        String back_ccs_pallet_no = "";

        //(3)创建变量拉回托盘类型ID，默认为空字符串。
        String back_pallet_type_id = "";

        //(4)遍历拉回托盘基础信息列表，将拉走托盘信息逗号拼接到拉回托盘位置ID变量、
        // 如果入参“是否空托盘”为是，则拉回中控托盘编号为空字符串，如果入参“是否空托盘”为否从拉走托盘信息逗号拼接中控托盘编号，
        // 从拉走托盘信息逗号拼接到拉回托盘类型ID。
        for (PalletBasic palletBasic : palletBasicList) {
            back_pallet_position_id += palletBasic.getPallet_position_id() + ",";
            if (isEmptyPallet == 1) {
                back_ccs_pallet_no += palletBasic.getCcs_pallet_no() + ",";
            }
            back_pallet_type_id += palletBasic.getPallet_type_id() + ",";
        }
        back_pallet_position_id = back_pallet_position_id.substring(0, back_pallet_position_id.length() - 1);
        if(StringUtils.isNotEmpty(back_ccs_pallet_no)){
            back_ccs_pallet_no = back_ccs_pallet_no.substring(0, back_ccs_pallet_no.length() - 1);
        }
        back_pallet_type_id = back_pallet_type_id.substring(0, back_pallet_type_id.length() - 1);


        //(5)组织map数据进行返回。
        Map<String, Object> dataMap = new HashMap<>();
        dataMap.put("back_pallet_position_id", back_pallet_position_id);
        dataMap.put("back_ccs_pallet_no", back_ccs_pallet_no);
        dataMap.put("back_pallet_type_id", back_pallet_type_id);


        return dataMap;
    }

    /**
     * 2.2.获取需放置工件尺寸列表
     * @param standardPart 需要拉回托盘的工件信息
     * @param station3 三级工位实体
     * */
    public List<String> getPartSzieType(StandardParts standardPart, Station station3){
        //(1)声明“需放置工件尺寸列表”。
        // 如果入参“需要拉回托盘的工件信息”不为空，则从入参“需要拉回托盘的工件信息”获取工件尺寸类型，并添加到“需放置工件尺寸列表”返回，结束处理。
        List<String> needPutPartSizeTypeNo = new ArrayList<>();
        if(standardPart != null){
            needPutPartSizeTypeNo.add(standardPart.getSize_type_no()+"");
            return needPutPartSizeTypeNo;
        }
        //(2)获取已到达停靠位工件尺寸列表。
        //1)获取停靠位对应的任务信息。
        Tasks task = null;
        //①　如果入参“三级工位实体”中的“是否使用虚拟钢板”为“true”，则执行以下逻辑：
        if(station3.getIsVirtualSteel()){
            //获取“虚拟托盘基础信息”数据。取根据入参“三级工位实体”中的“停靠位”从“虚拟托盘基础信息表”获取“状态”为“5（码盘进行中）”的虚拟钢板数据。
            VirtualPallets virtualPallets = virtualPalletsService.findByStationNoAndStatus(station3.getParentId(),5);
            //如果“虚拟托盘基础信息”数据不为空，根据“虚拟托盘基础信息”获取分拣工位编号和任务编号，从“生产任务表”获取任务数据。
            if(virtualPallets != null){
                task = receiveTaskService.getByTaskNoAndStationNo2(virtualPallets.getSort_station_no(),virtualPallets.getTask_no());
            }
        }else{
            //②　如果入参“三级工位实体”中的“是否使用虚拟钢板”不为“true”，则根据入参“三级工位实体”中的“停靠位”从“生产任务表”中任务状态为1（执行中）的任务。
            task = receiveTaskService.findBySto2AndStatus(station3.getParentId(),1);
        }
        //2)如果上一步获取的任务信息不为空则执行以下逻辑：
        String canUseSizeTypeNoStr = station3.getPartSizeTypeNos();
        String[] canUseSizeTypeNoArray = canUseSizeTypeNoStr.split(",");
        if(task != null){
            //①　如果入参“三级工位实体”中的“分拣策略”为“按需分拣”，则执行以下逻辑：
            if(station3.getSortingStrategy() == 10){
                //根据上面获取的停靠位、任务编号，分配状态为“未分配”，从“托盘预分配工件实时表”查询去重工件尺寸类型，按工件尺寸类型倒序排序。
                List<Map<String, Object>> partSizeTypeNoList = palletPreAllocatePartRealtimesService.getSizeTypeNo(
                        task.getTask_no(),station3.getParentId(),0,null,null);
                // 如果工件尺寸类型列表不为空，则将工件尺寸类型列表赋值给“需放置工件尺寸列表”变量并返回。
                if(partSizeTypeNoList != null && partSizeTypeNoList.size() > 0){
                    for(Map<String, Object> map : partSizeTypeNoList){
                        String partSizeTypeNo = StringUtils.getStringValue(map.get("size_type_no"));
                        if(StringUtils.isNotEmpty(partSizeTypeNo)){
                            needPutPartSizeTypeNo.add(partSizeTypeNo);
                        }
                    }
                   return needPutPartSizeTypeNo;
                }
                // 如果工件尺寸类型列表为空，则执行第（3）步。
            }else{ //②　如果入参“三级工位实体”中的“分拣策略”不为“按需分拣”，则执行以下逻辑：
                //a.如果入参“三级工位实体”中的“是否使用虚拟钢板”为“true”
                if(station3.getIsVirtualSteel()){
                    //根据上面获取的停靠位、任务编号，分拣状态为“已分拣”和“未分拣”，工件尺寸类型编号包含三级工位实体中“可分拣/码盘工件尺寸类型”属性值，
                    // 从“托盘预分配工件实时表”查询去重后的工件尺寸类型和分拣状态，按分拣状态倒序、工件尺寸类型倒序排序。
                    Integer[] statusArray = new Integer[]{0,1};
                    List<Map<String, Object>> partSizeTypeNoList = palletPreAllocatePartRealtimesService.getSizeTypeNo(
                            task.getTask_no(),station3.getParentId(),null,Arrays.asList(statusArray),Arrays.asList(canUseSizeTypeNoArray));
                    // 如果工件尺寸类型列表不为空，则将工件尺寸类型列表赋值给“需放置工件尺寸列表”变量并返回，结束处理。
                    if(partSizeTypeNoList != null && partSizeTypeNoList.size() > 0){
                        for(Map<String, Object> map : partSizeTypeNoList){
                            String partSizeTypeNo = StringUtils.getStringValue(map.get("size_type_no"));
                            if(StringUtils.isNotEmpty(partSizeTypeNo)){
                                needPutPartSizeTypeNo.add(partSizeTypeNo);
                            }
                        }
                        return needPutPartSizeTypeNo;
                    }
                    // 如果工件尺寸类型列表为空，执行第（3）步。
                }else{  //b.如果入参“三级工位实体”中的“是否使用虚拟钢板”为“false”
                    //根据上面获取的停靠位、任务编号，分拣状态为“未分拣”，工件尺寸类型编号包含三级工位实体中“可分拣/码盘工件尺寸类型”属性值，
                    // 从“托盘预分配工件实时表”查询去重后的工件尺寸类型，按工件尺寸类型倒序排序。
                    Integer[] statusArray = new Integer[]{0};
                    List<Map<String, Object>> partSizeTypeNoList = palletPreAllocatePartRealtimesService.getSizeTypeNo(
                            task.getTask_no(),station3.getParentId(),null,Arrays.asList(statusArray),Arrays.asList(canUseSizeTypeNoArray));
                    // 如果工件尺寸类型列表不为空，则将工件尺寸类型列表赋值给“需放置工件尺寸列表”变量并返回，结束处理。
                    if(partSizeTypeNoList != null && partSizeTypeNoList.size() > 0){
                        for(Map<String, Object> map : partSizeTypeNoList){
                            String partSizeTypeNo = StringUtils.getStringValue(map.get("size_type_no"));
                            if(StringUtils.isNotEmpty(partSizeTypeNo)){
                                needPutPartSizeTypeNo.add(partSizeTypeNo);
                            }
                        }
                        return needPutPartSizeTypeNo;
                    }
                }
            }
        }
        //(3)获取未到达停靠位的工件尺寸列表。
        //从“托盘预分配工件实时表”查询时间最早任务，“任务状态”为“-1（已下发）“的第一个任务，
        // 工件尺寸类型编号包含三级工位实体中“可分拣/码盘工件尺寸类型”属性值，按工件尺寸类型倒序排序，
        List<Map<String, Object>> partSizeTypeNoList = palletPreAllocatePartRealtimesService.getSizeTypeNoByFirstTask(Arrays.asList(canUseSizeTypeNoArray));
        //则将工件列表赋值给“需放置工件尺寸列表”并返回。
        if(partSizeTypeNoList != null && partSizeTypeNoList.size() > 0){
            for(Map<String, Object> map : partSizeTypeNoList){
                String partSizeTypeNo = StringUtils.getStringValue(map.get("size_type_no"));
                if(StringUtils.isNotEmpty(partSizeTypeNo)){
                    needPutPartSizeTypeNo.add(partSizeTypeNo);
                }
            }
        }
        return needPutPartSizeTypeNo;
    }
}
