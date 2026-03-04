package com.tjpd.extension.plugin.palletizerStrategy;

import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 8.13.按工件流向平铺混码
 * 按工件流向平铺混码：一个托盘中码放的工件，工件流向都是相同的。每层码放工件时不考虑底层工件的分布情况。如果当前层不能码放当前工件，则开始新一层的码放。
 */
@Service
@Transactional(propagation = Propagation.REQUIRES_NEW)
public class PalletizerStrategy14 extends PalletizerStrategy13 {

    private final static Logger log = LoggerFactory.getLogger(PalletizerStrategy14.class);
    private LogService logService = new LogService();
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;

    /**
     * 8.13.1.执行码盘策略
     *
     * @param requestId                            请求id：String requestId
     * @param standardParts                        标准工件实体（从链板线或传送带抓取工件码盘必填）：StandardPart standardPart
     * @param station3s                            托盘所属三级工位列表：List<Station> station3s
     * @param casingPart                           钢板工件实体（从实际钢板或虚拟钢板抓取工件时必填）：CasingPart casingPart
     * @param predistributionOrVirtualPalletPartId 预分配工件实时表或虚拟托盘工件表id：String predistributionOrVirtualPalletPartId
     * @param isVerifyCanStack                     是否验证可码放：boolean isVerifyCanStack
     * @param planCategoryFlag                     码盘规划分类：int planCategoryFlag，可传入的值包括：
     *                                             1：向同工件型号托盘规划已有位置（同型号、未满垛）
     *                                             2：向同工件型号托盘规划新位置（同型号、已满垛）
     *                                             3：向同工件流向托盘规划新位置（无同型号工件）
     *                                             4：向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）
     *                                             5：向非混码空托盘规划新位置
     *                                             6：向混码托盘规划新位置
     * @param palletBasic                          托盘基础信息：PalletBasic palletBasic
     * @return PalletPostStackPart 托盘已码放工件信息表实体（在实体中新加“是否第一次使用”属性，不映射到数据库）：PalletPostStackPart
     */
    public PalletPostStackPart execute(String requestId,
                                       StandardParts standardParts,
                                       List<Station> station3s,
                                       CasingPart casingPart,
                                       String predistributionOrVirtualPalletPartId,
                                       boolean isVerifyCanStack,
                                       int planCategoryFlag,
                                       PalletBasic palletBasic, String request_log_id) {
        //（1）如果入参“码盘规划分类”不为“6向混码托盘规划新位置”，直接返回null，结束处理。
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
        if (planCategoryFlag != 6) {
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        boolean canStack = isCanStack(palletBasic, predistributionOrVirtualPalletPartId,null);
        if (!canStack){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(),  palletBasic.getIs_mixed()==1?FindPalletPositionResultEnum.MIX_PALLET_WITHOUT_PART_FLOW
                    :FindPalletPositionResultEnum.PALLET_WITHOUT_PART_FLOW);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        //（5）调用父类“平铺混码”的execute方法（super.execute()），并返回该返回值。
        return super.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId,
                isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);

    }

    public boolean  isCanStack(PalletBasic palletBasic, String predistributionOrVirtualPalletPartId , String partFlow ) {
        //（2）定义变量“托盘工件流向”palletPartFlow，通过入参“托盘基础信息实体”获取。
        Integer palletPreQty = palletBasic.getPre_qty();
        if(StringUtils.isEmpty(palletBasic.getPart_flow())){//牛仔裤项目托盘位置配置了工艺路线，托盘就绪的时托盘基础表有工艺路线，找托盘时不判断数量
            if(palletPreQty == null || palletPreQty == 0){
                return true;
            }
        }
        String palletPartFlow = StringUtils.isEmpty(palletBasic.getPart_flow())?"":palletBasic.getPart_flow();
        //（3）定义变量“码盘工件的工件流向”partFlow。
        if(StringUtils.isNotEmpty(predistributionOrVirtualPalletPartId)){
            //获取“预分配工件实时表”实体，通过入参“预分配工件实时表或虚拟托盘工件表id”从“预分配工件实时表”获取，
            PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByID(predistributionOrVirtualPalletPartId);
            // 如果“预分配工件实时表”实体不为空，将变量“码盘工件的工件流向”partFlow赋值为“预分配工件实时表”实体的“工件流向”属性。
            if (palletPreAllocatePartRealtimes != null) {
                partFlow = palletPreAllocatePartRealtimes.getPart_flow();
            } else {
                // 否则，获取“虚拟托盘工件”实体，通过入参“预分配工件实时表或虚拟托盘工件表id”从“虚拟托盘工件表”获取，
                // 如果“虚拟托盘工件”实体不为空，将变量“码盘工件的工件流向”partFlow赋值为“虚拟托盘工件”实体的“工件流向”属性。
                VirtualPalletParts virtualPalletParts = virtualPalletPartsService.findByID(predistributionOrVirtualPalletPartId);
                if (virtualPalletParts != null) {
                    partFlow = virtualPalletParts.getPart_flow();
                }
            }
        }
        partFlow = StringUtils.isEmpty(partFlow)?"":partFlow;
        //（4）如果“托盘工件流向”palletPartFlow与“码盘工件的工件流向”partFlow不一致，直接返回null，结束处理。
        if (!palletPartFlow.equals(partFlow)) {
            return false;
        }else {
            return true;
        }
      }
}
