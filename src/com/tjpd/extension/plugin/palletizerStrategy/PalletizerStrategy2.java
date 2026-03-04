package com.tjpd.extension.plugin.palletizerStrategy;

import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 8.2.单型号平铺码盘实现类
 * 单型号平铺码盘：一个托盘只能码放一种型号工件，按层码
 */
@Service
public class PalletizerStrategy2 {
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletizerStrategy1 palletizerStrategy1;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    /**
     * 8.2.1.执行码盘策略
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
        //（2）如果入参“码盘规划分类”为“3向同工件流向托盘规划新位置（无同型号工件）”
        // 或“4向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）”，
        // 直接返回变量“托盘已码放工件信息表实体”（当前为null），结束处理。
        if (planCategoryFlag==3||planCategoryFlag==4){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(),FindPalletPositionResultEnum.PALLET_WITHOUT_PART_MODEL);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        //（3）如果入参“码盘规划分类”为“1向同工件型号托盘规划已有位置（同型号、未满垛）”：
        String part_model = "";
        int min_pre_palletized_qty = 0;//最小预码放工件数量
        int min_pre_part_position_no = 0;//最小预码放工件数量的最小工件位置号
        int max_pre_palletized_qty = 0;//最小预码放工件数量的最小工件位置号
        if (planCategoryFlag==1){
            //①　取得“工件型号”。
            // 如果入参“标准工件实体”不为空，// 为“标准工件实体”的“工件型号”属性值；
            if (standardParts!=null){
                part_model= standardParts.getPart_model();
            }
            // 如果入参“钢板工件实体”不为空，为“钢板工件实体”的“工件型号”属性值。
            if (casingPart!=null){
                part_model = casingPart.getPart_model();
            }
            //②　取得该工件型号在该托盘中的“最小预码放工件数量”、“最小预码放工件数量的最小工件位置号”、“最大预码放工件数量”。

            //A.从“托盘已码放工件信息表”查询
            // “预码放工件数量”、“工件位置号”。
            // 查询条件：“托盘基础信息表id”为入参“托盘基础信息”的id
            // 、“放置工件型号”为上一步取得的“工件型号”、“是否预码满”为否。排序规则
            // ：按“预码放工件数量”正序排序、按“工件位置号”正序排序。
            List<PalletPostStackPart> palletPostStackPartInfos = palletPostStackPartService.getPalletPostStackPartInfo2(palletBasic.getId(), part_model);
            if (palletPostStackPartInfos.size()>0){
                PalletPostStackPart postStackPart = palletPostStackPartInfos.get(0);
                min_pre_palletized_qty = postStackPart.getPre_palletized_qty();
                min_pre_part_position_no = postStackPart.getPart_position_no();
                //B.从上一步“查询结果列表”的第一条记录中取得“预码放工件数量”、
                // “工件位置号”属性值赋给变量“最小预码放工件数量”和“最小预码放工件数量的最小工件位置号”。
                //C.从上一步“查询结果列表”的最后一条记录中取得“预码放工件数量”属性值赋给变量“最大预码放工件数量”。
               max_pre_palletized_qty = palletPostStackPartInfos.get(palletPostStackPartInfos.size() - 1).getPre_palletized_qty();
            }
        }

        //（4）取得“当前托盘所属三级工位实体列表”List<Station>。调用“获取当前托盘所属三级工位实体列表”方法。
        List<Station> station3sList = palletizerStrategy1.getStation3s(station3s, palletBasic);
        //（5）遍历“当前托盘所属三级工位实体列表”List<Station>，对于每一个“三级工位实体”：
        for (int i = 0; i < station3sList.size(); i++) {
            Station station = station3sList.get(i);
            //①　如果入参“码盘规划分类”为“2向同工件型号托盘规划新位置（同型号、已满垛）”
            // 或“5向空托盘规划新位置”，调用“返回托盘新位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            if (planCategoryFlag==2||planCategoryFlag==5){
                palletPostStackPart = palletizerStrategy4.getNewPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,request_log_id);
            }
            //②　如果入参“码盘规划分类”为“1向同工件型号托盘规划已有位置（同型号、未满垛）”：
            if (planCategoryFlag==1){
                if (max_pre_palletized_qty==1){
                    //A.如果变量“最大预码放工件数量”等于1（只有一层）
                    // ：先调用“返回托盘新位置”方法，
                    // 将方法返回值赋给变量“托盘已码放工件信息表实体”
                    // ；如果变量“托盘已码放工件信息表实体”不为空并且该实体的ID属性也不为空，直接返回该变量并结束处理。
                    palletPostStackPart = palletizerStrategy4.getNewPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,request_log_id);
                    if (palletPostStackPart!=null&& !StringUtils.isEmpty(palletPostStackPart.getId())){
                        return palletPostStackPart;
                    }
                }
                //B.调用“返回托盘已有位置”方法【工件位置号传变量“最小预码放工件数量的最小工件位置号”】，
                // 将方法返回值赋给变量“托盘已码放工件信息表实体”。
                palletPostStackPart = palletizerStrategy4.getExistingPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,min_pre_part_position_no);

            }
            //③　如果变量“托盘已码放工件信息表实体”不为空并且该实体中ID属性不为空，返回该变量并结束处理。
//            if (palletPostStackPart!=null&& !StringUtils.isEmpty(palletPostStackPart.getId())){
//                return palletPostStackPart;
//            }

            if (palletPostStackPart!=null){
                return palletPostStackPart;
            }
        }
        //（6）返回变量“托盘已码放工件信息表实体”。
        return palletPostStackPart;
    }
}
