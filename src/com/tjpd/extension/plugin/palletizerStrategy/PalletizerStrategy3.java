package com.tjpd.extension.plugin.palletizerStrategy;

import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 8.3.单型号堆垛码盘实现类
 * 单型号堆垛码盘：一个托盘只能码放一种型号工件，按摞码。
 */
@Service
public class PalletizerStrategy3 {
    @Autowired
    private PalletizerStrategy1 palletizerStrategy1;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    /**
     * 8.3.1.执行码盘策略
     * @param requestId 请求id
     * @param standardParts 标准工件实体（从链板线或传送带抓取工件码盘必填）
     * @param station3s 托盘所属三级工位列表
     * @param casingPart 钢板工件实体（从实际钢板或虚拟钢板抓取工件时必填）
     * @param predistributionOrVirtualPalletPartId 预分配工件实时表或虚拟托盘工件表id
     * @param isVerifyCanStack 是否验证可码放
     * @param planCategoryFlag 码盘规划分类
     *                          可传入的值包括：
     *                              1：向同工件型号托盘规划已有位置（同型号、未满垛）
     *                              2：向同工件型号托盘规划新位置（同型号、已满垛）
     *                              3：向同工件流向托盘规划新位置（无同型号工件）
     *                              4：向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）
     *                              5：向空托盘规划新位置
     * @param palletBasic 托盘基础信息
     * @return 托盘已码放工件信息表实体
     */
    public PalletPostStackPart execute(String requestId,
                                       StandardParts standardParts,
                                       List<Station> station3s,
                                       CasingPart casingPart,
                                       String predistributionOrVirtualPalletPartId,
                                       boolean isVerifyCanStack ,
                                       int planCategoryFlag,
                                       PalletBasic palletBasic,String request_log_id){

        //（1）定义变量“托盘已码放工件信息表实体”
        // PalletPostStackPartBasic palletPostStackPartBasic = null;
        PalletPostStackPart palletPostStackPart =  new PalletPostStackPart();
        //（2）如果入参“码盘规划分类”为“3向同工件流向托盘规划新位置（无同型号工件）”或“4向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）”，
        // 直接返回变量“托盘已码放工件信息表实体”（当前为null），结束处理.
        if (planCategoryFlag==3||planCategoryFlag==4){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(),FindPalletPositionResultEnum.PALLET_WITHOUT_PART_MODEL);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        //（3）取得“当前托盘所属三级工位实体列表”List<Station>。调用“获取当前托盘所属三级工位实体列表”方法。
        List<Station> station3sList = palletizerStrategy1.getStation3s(station3s, palletBasic);
        //（4）遍历“当前托盘所属三级工位实体列表”List<Station>，对于每一个“三级工位实体”：
        for (int i = 0; i < station3sList.size(); i++) {
            Station station = station3sList.get(i);
            if (planCategoryFlag==1){
                //①　如果入参“码盘规划分类”为“1向同工件型号托盘规划已有位置（同型号、未满垛）”，
                // 调用“返回托盘已有位置”方法（工件位置号传null），并将方法返回值赋给变量“托盘已码放工件信息表实体”。
                palletPostStackPart = palletizerStrategy4.getExistingPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,null);
                //①　如果变量“托盘已码放工件信息表实体”为空，
                // 再调用“返回托盘新位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
                if (palletPostStackPart==null){
                    palletPostStackPart = palletizerStrategy4.getNewPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,request_log_id);
                }
            }
            if (planCategoryFlag == 2 || planCategoryFlag == 5){
                //②　如果入参“码盘规划分类”为“2向同工件型号托盘规划新位置（同型号、已满垛）”或“5向空托盘规划新位置”，调用“返回托盘新位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
                palletPostStackPart = palletizerStrategy4.getNewPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,request_log_id);
            }
            //③　如果变量“托盘已码放工件信息表实体”不为空并且该实体中ID属性不为空，返回该变量并结束处理。
//            if (palletPostStackPart!=null&& !StringUtils.isEmpty(palletPostStackPart.getId())){
//                return palletPostStackPart;
//            }

            if (palletPostStackPart!=null){
                return palletPostStackPart;
            }
        }

        //返回变量“托盘已码放工件信息表实体”
        return palletPostStackPart;
    }
}
