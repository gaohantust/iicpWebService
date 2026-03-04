package com.tjpd.sortingMatching.vision.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.extension.tzfj.SortingSystemDataInterfaceTransitionController;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service.PalletPreAllocatePartHistoriesService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletPrintService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.plc.virtualPalletStep.controller.VirtualPalletStepController;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletBasicHistory.domain.PalletBasicHistory;
import com.tjpd.sortingMatching.palletBasicHistory.service.PalletBasicHistoryService;
import com.tjpd.sortingMatching.palletHalfBasic.domain.PalletHalfBasic;
import com.tjpd.sortingMatching.palletHalfBasic.service.PalletHalfBasicService;
import com.tjpd.sortingMatching.palletHalfPostStackPart.domain.PalletHalfPostStackPart;
import com.tjpd.sortingMatching.palletHalfPostStackPart.service.PalletHalfPostStackPartService;
import com.tjpd.sortingMatching.palletHalfPreStackPart.domain.PalletHalfPreStackPart;
import com.tjpd.sortingMatching.palletHalfPreStackPart.service.PalletHalfPreStackPartService;
import com.tjpd.sortingMatching.palletPostPtackPartHistory.domain.PalletPostStackPartHistory;
import com.tjpd.sortingMatching.palletPostPtackPartHistory.service.PalletPostStackPartHistoryService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.palletToBeChanged.service.PalletToBeChangedService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.context.support.WebApplicationObjectSupport;

import java.text.SimpleDateFormat;
import java.util.*;

@Component
public class PalletToBeChanged extends WebApplicationObjectSupport implements Job {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(PalletToBeChanged.class);//新增
    private final LogService logService = new LogService();
    private static boolean isRunning = false;

    public static boolean isIsRunning() {
        return isRunning;
    }

    public static synchronized void setIsRunning(boolean isRunning) {
        PalletToBeChanged.isRunning = isRunning;
    }


    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        ChangePalletService changePalletService = BeanUtil.getBean(ChangePalletService.class);
        if (isIsRunning()) {
            return;
        }
        setIsRunning(true);
        try{
            changePalletService.palletToBeChangedTiming();
        }catch (Exception e){
            e.printStackTrace();
        } finally {
            setIsRunning(false);
        }

    }

    private static <T> T getPalletType(String stringValue) {
        StationService stationService = BeanUtil.getBean(StationService.class);
        String systemCode = stationService.getParam("sys_code");
        if ("synx_fj".equals(systemCode) || "tz_fj".equals(systemCode) || "xgxf_fj".equals(systemCode) || "zlzkgqg_fj".equals(systemCode)) {
            return (T) StringUtils.getIntegerValue(stringValue);
        } else {
            return (T) stringValue;
        }
    }


}
