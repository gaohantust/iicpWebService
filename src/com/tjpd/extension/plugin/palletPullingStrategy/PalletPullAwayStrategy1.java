package com.tjpd.extension.plugin.palletPullingStrategy;

import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 拉走虚拟托盘
 * @author zhangyong
 * @date 2023/8/11 10:42
 */
@Service
public class PalletPullAwayStrategy1 {
    private final static Logger log = LoggerFactory.getLogger(PalletPullAwayStrategy1.class);
    private LogService logService = new LogService();
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;

    /**
     * 场景：适用于桁架分拣到静态链板线，分拣到虚拟托盘无可用虚拟托盘时需要拉走。
     * @param listPart 工件列表
     */
    public boolean getPallets(List<Part> listPart,  Map<String, Object> keyFieldsMapNew){
        String logStationNo =  "XTJK";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        //记录日志----start
        Part partForLog = listPart.get(0);
        String stackStationNo3ForLog = partForLog.getStackStationNo3();
        if(StringUtils.isNotEmpty(stackStationNo3ForLog)){
            Station stackStation3ForLog = changePalletService.getStationByNo(stackStationNo3ForLog);
            if(stackStation3ForLog != null){
                logStationNo = stackStation3ForLog.getStationNoL1();
            }
        }
        //记录日志----end
        //(1)获取三级工位编号。获取工件列表中索引为0的三级工位编号。
        // 获取入参工件列表的第一条数据
        Part part = listPart.get(0);
        // 获取三级码盘工位编号
        String stackStationNo3 = part.getStackStationNo3();
        //(2)获取托盘编号。根据三级工位编号从“工位托盘关系表”和“托盘基础信息表”联表查询，获取“就绪状态”为“1（已就绪）”和“是否子托盘”为“否”的托盘编号。
        List<String> stackStationNo3List = new ArrayList<>();
        stackStationNo3List.add(stackStationNo3);
        List<Map<String, Object>> listMap = stationPalletRelationService.getFormStationPalletRelationAndPalletBasic(
                stackStationNo3List,null,0+"",null,1+"",null,null,1);
        if(listMap != null && listMap.size() > 0){
            //(3)根据上一步获取的托盘编号，调用“ChangePalletService”的changePallet方法。
            String palletPositionIds = "";
            for (Map<String, Object> map : listMap) {
                palletPositionIds += StringUtils.getStringValue(map.get("pallet_position_id")) + ",";
            }
            if(StringUtils.isNotEmpty(palletPositionIds)){
                if(palletPositionIds.endsWith(",")){
                    palletPositionIds = palletPositionIds.substring(0, palletPositionIds.length()-1);
                }
                changePalletService.changePallet(palletPositionIds,3,null,keyFieldsMapNew);
            }
        }else{
            String msg = "【拉走虚拟托盘】获取的托盘位置编号列表为空";
            log.debug(logService.formatMap(msg, logStationNo, keyFieldsMap));
            log.info(logService.formatMap("【拉走虚拟托盘】机器人工位/桁架工位下正在使用的托盘已码放数量≠预码放数量", logStationNo, keyFieldsMap));
        }
        return true;
    }
}
