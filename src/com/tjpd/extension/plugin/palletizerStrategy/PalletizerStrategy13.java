package com.tjpd.extension.plugin.palletizerStrategy;

import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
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
 * 8.12.平铺混码
 *平铺混码：每层码放工件时不考虑底层工件的分布情况。如果当前层不能码放当前工件，则开始新一层的码放。
 * */
@Service
@Transactional(propagation= Propagation.REQUIRES_NEW)
public class PalletizerStrategy13 {

    private final static Logger log = LoggerFactory.getLogger(PalletizerStrategy13.class);
    private LogService logService = new LogService();

    @Autowired
    private PalletizerStrategy1 palletizerStrategy1;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletTypeService palletTypeService;


    /**
     * 8.12.1.执行码盘策略
     * @param requestId 请求id：String requestId
     * @param standardParts 标准工件实体（从链板线或传送带抓取工件码盘必填）：StandardPart standardPart
     * @param station3s 托盘所属三级工位列表：List<Station> station3s
     * @param casingPart 钢板工件实体（从实际钢板或虚拟钢板抓取工件时必填）：CasingPart casingPart
     * @param predistributionOrVirtualPalletPartId 预分配工件实时表或虚拟托盘工件表id：String predistributionOrVirtualPalletPartId
     * @param isVerifyCanStack 是否验证可码放：boolean isVerifyCanStack
     * @param planCategoryFlag 码盘规划分类：int planCategoryFlag，可传入的值包括：
     *                                      1：向同工件型号托盘规划已有位置（同型号、未满垛）
     *                                      2：向同工件型号托盘规划新位置（同型号、已满垛）
     *                                      3：向同工件流向托盘规划新位置（无同型号工件）
     *                                      4：向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）
     *                                      5：向非混码空托盘规划新位置
     *                                      6：向混码托盘规划新位置
     * @param palletBasic 托盘基础信息：PalletBasic palletBasic
     *
     * @return PalletPostStackPart 托盘已码放工件信息表实体（在实体中新加“是否第一次使用”属性，不映射到数据库）：PalletPostStackPart
     * */
    public PalletPostStackPart execute(String requestId,
                                       StandardParts standardParts,
                                       List<Station> station3s,
                                       CasingPart casingPart,
                                       String predistributionOrVirtualPalletPartId,
                                       boolean isVerifyCanStack ,
                                       int planCategoryFlag,
                                       PalletBasic palletBasic, String request_log_id){
        //（1）定义变量“托盘已码放工件信息表实体”PalletPostStackPartBasic palletPostStackPartBasic = null;
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
        //（2）如果入参“码盘规划分类”不为“6向混码托盘规划新位置”，直接返回变量“托盘已码放工件信息表实体”（当前为null），结束处理。
        if (planCategoryFlag != 6){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(),FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        //（3）取得“当前托盘所属三级工位实体列表”List<Station>。调用“获取当前托盘所属三级工位实体列表”方法。
        List<Station> station3sList = palletizerStrategy1.getStation3s(station3s, palletBasic);

        //（4）遍历“当前托盘所属三级工位实体列表”List<Station>，对于每一个“三级工位实体”：
        for (Station station : station3sList) {
            //A.获取“托盘最大区域编号”String maxAreaNo。从“托盘已码放工件信息表”中查询最大的区域编号，查询条件：“托盘基础信息表ID”为入参“托盘基础信息实体”的ID。
            List<Map<String, Object>> maxAreaNoList = palletPostStackPartService.geMaxAreaNoByPalletBasicId(palletBasic.getId());
            String maxAreaNo = null;
            if(maxAreaNoList != null && maxAreaNoList.size() >0){
                maxAreaNo = StringUtils.getStringValue(maxAreaNoList.get(0).get("max_area_no"));
            }
            //B.获取“托盘当前层号”String tierNo。如果“托盘最大区域编号”不为null，将变量“托盘当前层号”赋值为“托盘最大区域编号”，否则赋值为“01”。
            String tierNo = "01";
            if(StringUtils.isNotEmpty(maxAreaNo)){
                tierNo = maxAreaNo;
            }
            //C.尝试在当前层找新位置：调用“返回托盘新位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            palletPostStackPart = palletizerStrategy4.getNewPositionInPallet(standardParts, palletBasic, station,
                    casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,request_log_id,
                    null,null,tierNo);
            //D.如果变量“托盘已码放工件信息表实体”不为空并且该实体中ID属性不为空，返回该变量并结束处理。
            if (palletPostStackPart != null && StringUtils.isNotEmpty(palletPostStackPart.getId())) {
                return palletPostStackPart;
            }
            if(palletPostStackPart != null && palletPostStackPart.getIs_sort_eq(2)){
                return palletPostStackPart;
            }
            //E.尝试在下一层找新位置：如果“托盘最大区域编号”不为空，说明已码放过工件，执行以下逻辑：
            //a.将变量“托盘当前层号”加1。
            int tireNoInt = StringUtils.getIntegerValue(tierNo) + 1;
            tierNo = String.format("%02d", tireNoInt);
            //b.判断是否超高：
            //获取“最大码放高度”，通过“托盘类型配置表”查询，查询条件：ID为入参“托盘基础信息实体”的“托盘类型id”。
            PalletType palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());
            double maxHeight = palletType.getMax_height();
            Integer maxQty = palletType.getMax_qty();
            //获取“工件厚度”，如果入参“标准工件实体”不为空，通过入参“标准工件实体”获取。否则，通过入参“钢板工件实体获取”。
            double partThickness = 0;
            if(standardParts != null){
                partThickness = standardParts.getPart_thickness();
            }else{
                partThickness = casingPart.getPart_thickness();
            }
            //如果“工件厚度”*“托盘当前层号”大于“最大码放高度”，返回变量“托盘已码放工件信息表实体”（当前为null），结束处理。
            if(maxHeight>0&&partThickness * tireNoInt > maxHeight){
                return palletPostStackPart;
            }
            if(maxQty>0&&maxQty<tireNoInt){
                return palletPostStackPart;
            }
            //c.调用“返回托盘新位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            palletPostStackPart = palletizerStrategy4.getNewPositionInPallet(standardParts, palletBasic, station,
                    casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,request_log_id,
                    null,null,tierNo);
            //F.如果变量“托盘已码放工件信息表实体”不为空并且该实体中ID属性不为空，返回该变量并结束处理。
            if (palletPostStackPart != null) {
                return palletPostStackPart;
            }
        }
        //（5）返回变量“托盘已码放工件信息表实体”。
        return palletPostStackPart;
    }
}
