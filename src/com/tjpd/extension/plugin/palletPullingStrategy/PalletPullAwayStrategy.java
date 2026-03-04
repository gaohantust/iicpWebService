package com.tjpd.extension.plugin.palletPullingStrategy;

import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 拉走托盘主类
 * @author zhangyong
 * @date 2023/8/11 10:25
 */
@Service
public class PalletPullAwayStrategy {
    private final static Logger log = LoggerFactory.getLogger(PalletPullAwayStrategy.class);
    private LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPullAwayStrategy1 palletPullAwayStrategy1;
    @Autowired
    private PalletPullAwayStrategy2 palletPullAwayStrategy2;
    @Autowired
    private PalletPullAwayStrategy3 palletPullAwayStrategy3;
    @Autowired
    private PalletPullAwayStrategy4 palletPullAwayStrategy4;
    @Autowired
    private PalletPullAwayStrategy5 palletPullAwayStrategy5;

    /**
     *
     * @param listPart 工件列表
     * @param palletPostStackPart 已码放工件实体
     * @return 是否找到更换的托盘（true 找到更换托盘/false 未找到更换托盘）
     * */
    public boolean getPallets(List<Part> listPart, PalletPostStackPart palletPostStackPart,Map<String, Object> keyFieldsMap){
        String logStationNo =  "XTJK";
//        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        if(listPart != null && listPart.size() > 0){
            //记录日志----start
            Part partForLog = listPart.get(0);
            String stackStationNo3ForLog = partForLog.getStackStationNo3();
            if(StringUtils.isNotEmpty(stackStationNo3ForLog)){
                Station stackStation3ForLog = stationService.getStationByNo(stackStationNo3ForLog);
                if(stackStation3ForLog != null){
                    logStationNo = stackStation3ForLog.getStationNoL1();
                }
            }
            //记录日志----end

            boolean isAllFailed = true;
            //(1)遍历工件列表，如果三级工位工件列表中“returnPartStatus”属性都为“2（失败）”，则执行第（2）步。
            for (Part part : listPart) {
                if(part.getReturnPartStatus() != 2){
                    isAllFailed = false;
                    break;
                }
            }
            if(isAllFailed){
                //(2)获取拉走托盘的拉走策略。根据入参工位实体中获取“拉走托盘策略”。
                // 获取入参工件列表的第一条数据
                Part part = listPart.get(0);
                // 获取三级码盘工位编号
                String stackStationNo3 = part.getStackStationNo3();
                // 获取三级码盘工位
                Station stackStation3 = stationService.getStationByNo(stackStationNo3);
                //获取拉走托盘的拉走策略
                int carrayAwayStrategy = stackStation3.getCarryAwayStrategy();//

                //(3)调用拉走托盘策略。
                if(1 == carrayAwayStrategy){
                    //如果第（2）步的拉走策略为1（拉走虚拟托盘），则执行“拉走虚拟托盘”实现类的方法。
                    return palletPullAwayStrategy1.getPallets(listPart,keyFieldsMap);
                }else if(2 == carrayAwayStrategy) {
                    //如果第（2）步的拉走策略为2（按重量数量占比拉走实物托盘），则执行“按重量、数量和占用区域拉走实物托盘”实现类的方法。
                    return palletPullAwayStrategy2.getPallets(listPart,palletPostStackPart,keyFieldsMap);
                }else if(3 == carrayAwayStrategy){
                    //如果第（2）步的拉走策略为3（拉走运动码盘工位托盘），则执行“拉走运动码盘工位托盘”实现类的方法，并返回是否找到拉走托盘的返回值。
                    return palletPullAwayStrategy3.getPallets(listPart,keyFieldsMap);
                }else if(4 == carrayAwayStrategy){
                    //如果第（2）步的拉走策略为4（按柔性占位拉走实物托盘），则执行“拉走按柔性占位拉走实物托盘”实现类的方法，并返回是否找到拉走托盘的返回值。
                    return palletPullAwayStrategy4.getPallets(listPart);
                }else if(5 == carrayAwayStrategy){
                    //如果第（2）步的拉走策略为4（按柔性占位拉走实物托盘），则执行“拉走按柔性占位拉走实物托盘”实现类的方法，并返回是否找到拉走托盘的返回值。
                    return palletPullAwayStrategy5.getPallets(listPart);
                }
            }else{
                // 记录日志 三级工位工件列表中“returnPartStatus”属性不是都为“2（失败）”
                String msg = "三级工位工件列表中【returnPartStatus】属性不是都为2（失败）";
                log.debug(logService.formatMap(msg, logStationNo, keyFieldsMap));
            }
        }else{
            //如果入参为空，记录日志
            String msg = "拉走托盘主类入参为空";
            log.debug(logService.formatMap(msg, logStationNo, keyFieldsMap));
        }
        return false;
    }
}
