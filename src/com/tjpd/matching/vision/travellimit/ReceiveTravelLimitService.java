package com.tjpd.matching.vision.travellimit;


import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.matchingpartrealtimes.dao.MatchingPartRealtimesDao;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.matchingresults.dao.MatchingResultsDao;
import com.tjpd.matching.sourcepalletpartmodeldetail.dao.SourcePalletPartModelDetailDao;
import com.tjpd.matching.tasktargetpallets.dao.ReceiveTravelLimitDao;
import com.tjpd.matching.tasktargetpallets.dao.TaskTargetPalletsDao;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.palletBasic.dao.PalletBasicDao;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author hanyubao
 */
@Service
public class ReceiveTravelLimitService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveTravelLimitService.class);//新增

    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTravelLimitDao receiveTravelLimitDao;

    @Autowired
    private MatchingPartRealtimesDao matchingPartRealtimesDao;

    @Autowired
    private MatchingResultsDao matchingResultsDao;

    @Autowired
    private TaskTargetPalletsDao taskTargetPalletsDao;

    @Autowired
    private SourcePalletPartModelDetailDao sourcePalletPartModelDetailDao;

    @Autowired
    private PalletPositionService palletPositionService;

    @Autowired
    private PalletBasicDao palletBasicDao;

    /**
     * 接收抓取行程受限信息
     * @param data     视觉文件内容
     * @param fileName 视觉文件名称
     */
    public void process(JSONObject data, String fileName) {
        String logMsg = "";
        String responseData = null;
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        HashMap<Object, Object> resultMap = new HashMap<>();//报文map
        //（1）获取“三级工位编号”（station_no3）、“托盘位置编号”（pallet_position_no）、“工件型号”（part_model）、“工件打码内容”（code_content）
        String station_no3 = data.getString("station_no3");
        String pallet_position_no = data.getString("pallet_position_no");
        String part_model = data.getString("part_model");
        String code_content = data.getString("code_content");

        resultMap.put("station_no3",station_no3);
        resultMap.put("pallet_position_no",pallet_position_no);
        resultMap.put("error_code",1);

        //（2）验证“三级工位编号”（station_no3）是否为空
        if (StringUtils.isEmpty(station_no3)) {
            logMsg = "从视觉子系统接收【抓取行程受限信息】三级工位编号（station_no3）不能为空";
            log.error(logService.formatMap(logMsg, station_no3, String.valueOf(data)+responseData,keyFieldsMap));
            return;
        }
        //（3）验证“托盘位置编号”（pallet_position_no）是否为空。
        if (StringUtils.isEmpty(pallet_position_no)) {
            logMsg = "从视觉子系统接收【抓取行程受限信息】托盘位置编号（pallet_position_no）不能为空";
            log.error(logService.formatMap(logMsg, station_no3, String.valueOf(data)+responseData,keyFieldsMap));
            return;
        } else {
            //（5）验证“托盘位置编号”（pallet_position_no）是否存在。
            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
            if (palletPosition == null) {
                logMsg = "从视觉子系统接收【抓取行程受限信息】托盘位置编号（pallet_position_no）不存在";
                log.error(logService.formatMap(logMsg, station_no3, String.valueOf(data)+responseData,keyFieldsMap));
                return;
            } else {
                //（6）验证托盘是否禁用
                if (palletPosition.getPallet_state() == 0) {
                    logMsg = "从视觉子系统接收【抓取行程受限信息】托盘位置编号（pallet_position_no）已禁用";
                    log.error(logService.formatMap(logMsg, station_no3, String.valueOf(data)+responseData,keyFieldsMap));
                    return;
                }
            }
            //（7）验证托盘位置编号pallet_position_no是否就绪。
            PalletBasic palletBasic = palletBasicDao.findByField("pallet_position_no", pallet_position_no);
            if (palletBasic==null) {
                logMsg = "从视觉子系统接收【抓取行程受限信息】托盘位置编号（pallet_position_no）未就绪";
                log.error(logService.formatMap(logMsg, station_no3, String.valueOf(data)+responseData,keyFieldsMap));
                return;
            } else {
                if (palletBasic.getStatus() != 1) {
                    logMsg = "从视觉子系统接收【抓取行程受限信息】托盘位置编号（pallet_position_no）未就绪";
                    log.error(logService.formatMap(logMsg, station_no3, String.valueOf(data)+responseData,keyFieldsMap));
                    return;
                }
                resultMap.put("ccs_pallet_no",palletBasic.getCcs_pallet_no());
            }
            //（8）验证托盘位置编号pallet_position_no是否与工位匹配。
            JSONArray palletPositionNos = stationService.getPalletPositionNos(station_no3, 1, 1, false, false,null,false);
            List<String> palletPositionNoList = new ArrayList<>();
            for (Object obj : palletPositionNos) {
                JSONObject jsonObject = (JSONObject) obj;
                palletPositionNoList.add(jsonObject.getString("palletPositionNo"));
            }
            if (!palletPositionNoList.contains(pallet_position_no)) {
                logMsg = "从视觉子系统接收【抓取行程受限信息】托盘位置编号（pallet_position_no）与工位号不匹配";
                log.error(logService.formatMap(logMsg, station_no3, String.valueOf(data)+responseData,keyFieldsMap));
                return;
            }
            //（13）获取配盘合盘工件实时表集合matchingPartRealTimeList。
            Integer pallet_usage = palletBasic.getPallet_usage();
            /*String condition="";
            String condition2="";
            if (pallet_usage==1){
                condition = "source_pallet_no = '"+ palletBasic.getPallet_no()+"'";
            }else {
                condition = "target_pallet_no = '"+ palletBasic.getPallet_no()+"'";
            }*/
            List<MatchingPartRealtimes> matchingPartRealTimeList = matchingPartRealtimesDao.findPartRemalatimes(palletBasic.getPallet_no(),pallet_usage);//配盘合盘工件实时表集合
            ArrayList<String> partModelList = new ArrayList<>();
            for (MatchingPartRealtimes matchingPartRealtimes : matchingPartRealTimeList) {
                String partModel = matchingPartRealtimes.getPart_model();
                partModelList.add(partModel);
            }
            Map<String, Long> partModelMap = partModelList.stream()
                    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
            //（14）获取托盘中工件数据partModels。
            ArrayList<Object> partModels = new ArrayList<>();
            if ("1".equals(pallet_usage)){
                partModels = (ArrayList<Object>) sourcePalletPartModelDetailDao.findPartModels(pallet_position_no, partModelMap);
            }else {
                partModels = (ArrayList<Object>) sourcePalletPartModelDetailDao.findPartModels2(partModelMap);
            }
            resultMap.put("part_models",partModels);
        }
        //（4）验证三级工位。根据前面步骤获取的“三级工位编号”（station_no3），调用“调取缓存数据通用方法”中的getStationByNo方法获取三级工位实体station3。
        Station station3 = stationService.getStationByNo(station_no3);
        if (station3 == null) {
            logMsg = "从视觉子系统接收【抓取行程受限信息】三级工位编号（station_no3）不存在";
            log.error(logService.formatMap(logMsg, station_no3, String.valueOf(data)+responseData,keyFieldsMap));
            return;
        } else {
            resultMap.put("parent_id",station3.getParentId());
            if (station3.getStatus() != 1) {
                logMsg = "从视觉子系统接收【抓取行程受限信息】三级工位编号（station_no3）未启用";
                log.error(logService.formatMap(logMsg, station_no3, String.valueOf(data)+responseData,keyFieldsMap));
                return;
            }
        }
        //（9）验证生产任务
        //①	获取生产任务
        List productTasks = taskTargetPalletsDao.findProductTasks(station_no3);
        if (productTasks.size() < 1) {
            logMsg = "从视觉子系统接收【抓取行程受限信息】三级工位编号（station_no3）不存在正在执行的任务";
            log.error(logService.formatMap(logMsg, station_no3, String.valueOf(data)+responseData,keyFieldsMap));
            return;
        }
        //（10）打印日志“从视觉子系统接收【抓取行程受限信息】成功”。
        logMsg = "从视觉子系统接收【抓取行程受限信息】成功";
        log.error(logService.formatMap(logMsg, station_no3, String.valueOf(data)+responseData,keyFieldsMap));
        //TODO （11）获取“ATS向LES上报异常信息”接口的URL。根据接口id“ ”，调用“调取缓存数据通用方法”获取URL。
        String interfaceUrl = stationService.getInterfaceUrl("6111"); //id等确认后填写


        //TODO（12）获取“建议托盘目标区域”（target_place）。

        //resultMap.put("target_place",target_place);

        //（15）组织报文。
        IicpRequestBody sanyRequestBody=new IicpRequestBody();
        sanyRequestBody.setRequest_code(UUID.randomUUID().toString());
        sanyRequestBody.setRequest_name("process");
        sanyRequestBody.setRequest_time(String.valueOf(System.currentTimeMillis()));
        sanyRequestBody.setRequest_data(resultMap);

        //（16）调用“ATS向LES上报异常信息”接口。
        IicpResponseBody responseBody = stationService.sendMESReportPost(interfaceUrl, sanyRequestBody, "6111");

    }
}
