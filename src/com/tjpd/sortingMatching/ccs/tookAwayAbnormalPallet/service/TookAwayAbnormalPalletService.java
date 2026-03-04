package com.tjpd.sortingMatching.ccs.tookAwayAbnormalPallet.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.plc.stopOrRecover.StopOrRecoverService;
import com.tjpd.sortingMatching.ccs.stopOrRecoverLine.service.StopOrRecoverLineService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletBasicHistory.domain.PalletBasicHistory;
import com.tjpd.sortingMatching.palletBasicHistory.service.PalletBasicHistoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;

@Service
public class TookAwayAbnormalPalletService {

    protected final static Logger log = LoggerFactory.getLogger(TookAwayAbnormalPalletService.class);
    private LogService logService = new LogService();

    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private StopOrRecoverLineService stopOrRecoverLineService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletBasicHistoryService palletBasicHistoryService;
    @Autowired
    private StopOrRecoverService stopOrRecoverService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    /*
     * @param  JSONObject 主方法RequestBody转换后的对象；
     *         stationNo 一级工位；
     *         keyFieldsMap 关键字
     * */
    public IicpResponseBody validate(JSONObject jsonObject, String stationNo,
                                     LinkedHashMap<String, Object> keyFieldsMap) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        JSONObject request_data = jsonObject.getJSONObject("request_data");
        String pallet_position_no;
        String logMsg = "从中控子系统成功接收【异常件料框被拉走信号】";
        String requestJSONString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(sdf.format(new Date()));
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data(logMsg);


        if (request_data != null) {
            pallet_position_no = request_data.getString("pallet_position_no");
            keyFieldsMap.put("PALLET_POSITION_NO",pallet_position_no);

            if (StringUtils.isEmpty(pallet_position_no)) {
                logMsg = "从中控子系统接收【异常件料框被拉走信号】托盘位置编号（pallet_position_no）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, stationNo, requestJSONString
                        + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
            List<StationPalletRelation> relationList = stationPalletRelationService.findByPallePositionId(pallet_position_no, 1);
            List<String> station3ListForKeyMap = new ArrayList<>();
            if(relationList != null && relationList.size() > 0){
                for(StationPalletRelation relation : relationList){
                    String stationNo3 = relation.getStationId();
                    Station station3 = stationPalletRelationService.getStationByNo(stationNo3);
                    String station3StationShortName = station3.getStationShortName();
                    station3ListForKeyMap.add(stationNo3+", "+station3StationShortName);
                }
            }
            keyFieldsMap.put("STATION_NO3",station3ListForKeyMap.toArray(new String[station3ListForKeyMap.size()]));
            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
            if (palletBasic!=null){
                keyFieldsMap.put("PALLET_NO",palletBasic.getPallet_no());
                keyFieldsMap.put("CCS_PALLET_NO",palletBasic.getCcs_pallet_no());

            }

            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
            if (palletPosition == null) {
                logMsg = "从中控子系统接收【异常件料框被拉走信号】托盘位置编号（pallet_position_no）不存在";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, stationNo, requestJSONString
                        + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
        }
        return iicpResponseBody;
    }


    /*
     * @param  JSONObject 主方法RequestBody转换后的对象；
     * */
    public IicpResponseBody process(JSONObject jsonObject) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        JSONObject request_data = jsonObject.getJSONObject("request_data");
        String pallet_position_no = request_data.getString("pallet_position_no");

        String logMsg = "从中控子系统成功接收【异常件料框被拉走信号】";
        String requestJSONString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(sdf.format(new Date()));
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data(logMsg);
        //(1)调用“启用或停用工位公共方法”公共方法进行停线。
        stopOrRecoverLineService.enableOrDisableStations(1,2,1);

        //(2)调用分拣和小中控的“发送停线或恢复信号情况”接口。
        stopOrRecoverService.stopOrRecover(1,2);

        //(3)将异常料框的基本信息从“托盘基础信息表”中拷贝到“托盘基础信息历史表”,并从“托盘基础信息表”删除该异常盘的信息。
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id",pallet_position_no);
        if (palletBasic != null) {
            PalletBasicHistory palletBasicHistory = new PalletBasicHistory();
            BeanUtils.copyProperties(palletBasic, palletBasicHistory);

            palletBasicService.delete(palletBasic.getId());
            palletBasicHistoryService.save(palletBasicHistory);
        }
        return iicpResponseBody;
    }

}
