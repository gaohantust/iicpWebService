package com.tjpd.sortingMatching.vision.stackTransfer;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.palletStackTransfer.service.PalletStackTransferService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class StackTransferService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(StackTransferService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletStackTransferService palletStackTransferService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private PalletBasicService palletBasicService;
    /*
    *  接收桁架或机器人故障
    * 入参：jsonObject  视觉发送文件内容，file_name 视觉发送文件名称
    */

    public Map<String,Object> stackTransfer(JSONObject jsonObject, String file_name, AtomicReference<String> atomicReference, LinkedHashMap<String, Object> keyFieldsMap){
        Map<String,Object> returnMap = new HashMap<>();
        String logStationNo = "XTJK";
        String logMsg = "";
//        keyFieldsMap.put("file",file_name);
        String logRequestString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);

        String visionInterfaceType = stationService.getParam("vision_interface_type");
        //如果不是HTTP交互
        if(!"1".equals(visionInterfaceType)) {
            keyFieldsMap.put("vision_interface_type","共享文件夹");
        }else {
            keyFieldsMap.put("vision_interface_type","HTTP");
        }

        //机器人或桁架工位号，三级工位
        String robot_station = jsonObject.getString("robot_station");
        if (StringUtils.isEmpty(robot_station)){
            logMsg = "从视觉子系统接收【接收桁架或机器人故障】三级工位编号（station）不能为空";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        //托盘位置编号，分拣系统内部托盘位置唯一标识，用于调试，即pallet_position_no
        String pallet_position_id = jsonObject.getString("pallet");


//        String request_id = jsonObject.getString("request_id");
//        if (StringUtils.isEmpty(request_id)) {
//            keyFieldsMap.put("REQUEST_ID", UUIDGenerator.getUUID());
//        }else {
//            keyFieldsMap.put("REQUEST_ID", request_id);
//        }

        keyFieldsMap.put("STATION_NO3", robot_station);
        keyFieldsMap.put("pallet_position_no", pallet_position_id);
        keyFieldsMap.put("FILE", file_name);

        if (StringUtils.isEmpty(robot_station)){
            logMsg = "从视觉子系统接收【接收桁架或机器人故障】三级工位编号（robot_station）不能为空";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        if (StringUtils.isEmpty(pallet_position_id)){
            logMsg = "从视觉子系统接收【接收桁架或机器人故障】托盘位置编号（pallet）不能为空";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }


        Station stationByNo = stationService.getStationByNo(robot_station);
        Station station3 = stationService.findStation3(stationByNo);
        if (stationByNo==null){
            logMsg = "从视觉子系统接收【接收桁架或机器人故障】三级工位编号（robot_station）不存在";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        logStationNo = palletBasicService.getStationByNo(robot_station).getStationNoL1();
        atomicReference.set(logStationNo);
        if (stationByNo.getStatus()==0){
            logMsg = "从视觉子系统接收【接收桁架或机器人故障】三级工位编号（robot_station）已禁用";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_id);
        if (palletPosition==null){
            logMsg = "从视觉子系统【接收桁架或机器人故障】托盘位置编号（pallet）不存在";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        //查询托盘基础信息表数据
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_id);
        if (palletBasic!=null){
            keyFieldsMap.put("PALLET_NO", palletBasic.getPallet_no());
        }


        //拉走倒垛托盘。调用“插入托盘待更换表的公共方法”。
        changePalletService.changePallet(pallet_position_id,null, logStationNo,station3,true,"1");

        //调用中控“反馈托盘倒跺信号”
        palletStackTransferService.palletStackTransfer(pallet_position_id,null);
        keyFieldsMap.put("MODULE", "托盘记录");
        logMsg = "从视觉子系统接收【接收桁架或机器人故障】接收成功";
        returnMap.put("response_result","0");
        returnMap.put("response_data",logMsg);
        log.info(logService.formatMap(logMsg, logStationNo, logRequestString+JSONObject.toJSONString(returnMap), keyFieldsMap));
        return returnMap;
    }
}
