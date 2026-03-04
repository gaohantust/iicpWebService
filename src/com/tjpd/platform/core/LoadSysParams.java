package com.tjpd.platform.core;

import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.param.data_interface.service.DataInterfaceParamService;
import com.tjpd.setting.param.system.service.ParamsService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;

/**
 * @author wMeng
 * @ClassName LoadSysParams
 * @Description  启动完成加载内存
 * @date 2021/4/20 15:56
 * @Version 1.0
 */
public class LoadSysParams implements ApplicationListener<ContextRefreshedEvent> {
    private static final Logger logger = Logger.getLogger(LoadSysParams.class);
    private static boolean isRunning = true;
    @Autowired
    ParamsService paramsService;
    @Autowired
    DataInterfaceParamService dataInterfaceParamService;
    @Autowired
    PalletPositionService palletPositionService;
    @Autowired
    StationService stationService;
    @Autowired
    PLCConfigMainService pLCConfigMainService;

    @Override
    public void onApplicationEvent(ContextRefreshedEvent contextRefreshedEvent) {
        if(isRunning){
            logger.info("------------------系统内存变量开始更新------------------");
            //更新中控集成参数
            paramsService.updateCcsParams(paramsService.getParams("ccs"),false);
            logger.info("=====中控集成参数更新完成=====");

            //更新打码参数
            paramsService.updateCodeParams(paramsService.getParams("code"),false);
            logger.info("=====打码配置参数更新完成=====");

            //更新图纸解析参数
            paramsService.updateDrawingParams(paramsService.getParams("drawing"),false);
            logger.info("=====图纸解析参数更新完成=====");

            //更新端拾器参数
            paramsService.updateSuckerParams(paramsService.getParams("sucker"),false);
            logger.info("=====端拾器配置参数更新完成=====");

            //更新系统参数
            paramsService.updateSystemParams(paramsService.getParams("system"),false);
            logger.info("=====系统参数更新完成=====");

            //更新视觉参数
            paramsService.updateVisionParams(paramsService.getParams("vision"),false);
            logger.info("=====视觉参数更新完成=====");

            //更新数据接口参数
            dataInterfaceParamService.updateDataInterfaceParams();
            logger.info("=====数据接口参数更新完成=====");

            logger.info("------------------系统内存变量更新完成------------------");

            // 刷新数据库中工位等数据到缓存中
            stationService.notifyConfigTableDataChanged();

            //更新“系统工位锁”集合
            stationService.updateStationLocksOfSortingStrategyLocks();
           // palletPositionService.updatePalletPositionLocksLocks();


            pLCConfigMainService.updatePLCConfigInfo();


        }
        isRunning = false;
    }
}
