package com.tjpd.sortingMatching.ccs.plc.palletReadyFromPLCService;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.serotonin.modbus4j.exception.ErrorResponseException;
import com.serotonin.modbus4j.exception.ModbusInitException;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.palletReady.controller.PalletReadyController;
import com.tjpd.sortingMatching.ccs.plc.bean.ReturnPalletReady;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.ReturnPalletReadyS7;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.plc.task.ModbusTCPJob;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 1.19.托盘就绪（森峰）
 */
@Service
public class PalletReadyFromPLCService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ModbusTCPJob.class);
    private final LogService logService = new LogService();

    @Autowired
    private PalletReadyController palletReadyController;

    @Autowired
    private ReadWrite readWrite;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletPositionService palletPositionService;

    /**
     *
     * @param palletPositionNo 托盘位置编号
     * @param ccsPalletNo 中控托盘编号
     */
    public void process(String palletPositionNo,String ccsPalletNo,int plcType) throws ErrorResponseException, ModbusTransportException, ModbusInitException {
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(UUIDGenerator.getUUID());
        sanyRequestBody.setRequest_time(DateUtils.getDate());
        sanyRequestBody.setRequest_name("接收托盘就绪");
        //pallets	JSON Array		已就绪的托盘列表
        //	pallet_position_no	String		托盘位置编号
        //	pallet_no	String	Y	托盘编号，每个托盘的唯一编号
        //	pallet_status	int		料框标识 0-空托 1-半托
        //	partlist	JSON Array
        //		graph_code_content	String	Y	图形码内容(例如二维码打码内容)
        //		plain_code_content	String	Y	明码内容
        //		part_model	String		工件型号（同物料编码）
        //		part_no	String		工件SN号
        //		quantity	String	Y	零件数量

        JSONObject jsonObject1 = new JSONObject();
        JSONArray pallets = new JSONArray();
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("pallet_position_no",palletPositionNo);
        jsonObject.put("pallet_no",ccsPalletNo);
        jsonObject.put("pallet_status",0);
        jsonObject.put("partlist",new ArrayList<String>());
        pallets.add(jsonObject);
        jsonObject1.put("pallets",pallets);

        sanyRequestBody.setRequest_data(jsonObject1);
        //（1）组织报文并调用“接收托盘就绪”接口。
        //①　根据托盘位置编号，托盘编号,料框标识为0（空托）组成RequestBody
        //②　调用分拣系统“PalletReadyService”中的“validate”方法,
        JSONArray errorPalletJsonArray = new JSONArray();//错误托盘信息数组
        IicpResponseBody iicpResponseBody = palletReadyController.palletReady(sanyRequestBody);

        String response_result = iicpResponseBody.getResponse_result();
        // 当返回iicpResponseBody的response_result为0表示正常，不为0表示异常，

        if (response_result.equals("0")) {
            //③　调用分拣系统“PalletReadyService”中的“process”方法。
            String stationL1 = "XTJK";
            LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
            logMap.put("MODULE","托盘记录");
            logMap.put("STATUS","1_正常");
            String[] palletPositionNos = palletPositionNo.split(";");
            String[] strings = new String[palletPositionNos.length];
            for (int i = 0; i < palletPositionNos.length; i++) {
                String positionNo = palletPositionNos[i];
                PalletPosition palletPosition = palletPositionService.findByID(positionNo);
                String pallet_short_name = palletPosition.getPallet_short_name();
                strings[i] = positionNo+","+pallet_short_name;
                StationPalletRelation palletRelation = stationPalletRelationService.findByField("palletPositionId", positionNo);
                if (palletRelation != null) {
                    String stationId = palletRelation.getStationId();
                    Station stationByNo = stationPalletRelationService.getStationByNo(stationId);
                    stationL1 = stationByNo.getStationNoL1();
                }
            }
            logMap.put("PALLET_POSITION_NO",strings);
            // 组织报文调用“写入PLC数据方法”，通过“反馈托盘就绪信号”接口向PLC写入数据。
            if (plcType == 1){
                ReturnPalletReadyS7 returnPalletReady = new ReturnPalletReadyS7();
                returnPalletReady.setCcsPalletNo(ccsPalletNo);
                returnPalletReady.setPalletPositionNo(palletPositionNo);
                returnPalletReady.setStatus(1);
                returnPalletReady.setErrorCode(Integer.valueOf(response_result));
                Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnPalletReady), new TypeReference<Map<String, Object>>(){});
                readWrite.writeS7PLC("returnPalletReady",map,stationL1);
                log.debug(logService.formatMap("【转换】向总线PLC发送【反馈托盘就绪信号】发送成功", stationL1,
                        JSON.toJSONString(returnPalletReady), logMap));
            }

            if (plcType==3){
                ReturnPalletReady returnPalletReady = new ReturnPalletReady();
                returnPalletReady.setCcsPalletNo(ccsPalletNo);
                returnPalletReady.setPalletPositionNo(palletPositionNo);
                returnPalletReady.setStatus(1);
                returnPalletReady.setErrorCode(Integer.valueOf(response_result));
                Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnPalletReady), new TypeReference<Map<String, Object>>(){});
                readWrite.writeModbusAdsPLC("returnPalletReady",map,stationL1);
                log.debug(logService.formatMap("【转换】向总线PLC发送【反馈托盘就绪信号】发送成功", stationL1,
                        JSON.toJSONString(returnPalletReady), logMap));
            }

        }else {
            //③　调用分拣系统“PalletReadyService”中的“process”方法。
            String stationL1 = "";
            LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
            logMap.put("MODULE","托盘记录");
            logMap.put("STATUS","2_异常");
            String[] strings = new String[0];
            try {
                String[] palletPositionNos = palletPositionNo.split(";");
                strings = new String[palletPositionNos.length];
                for (int i = 0; i < palletPositionNos.length; i++) {
                    String positionNo = palletPositionNos[i];
                    PalletPosition palletPosition = palletPositionService.findByID(positionNo);
                    String pallet_short_name = palletPosition.getPallet_short_name();
                    strings[i] = positionNo+","+pallet_short_name;
                    if (stationL1.equals("")) {
                        StationPalletRelation palletRelation = stationPalletRelationService.findByField("palletPositionId", positionNo);
                        if (palletRelation != null) {
                            String stationId = palletRelation.getStationId();
                            Station stationByNo = stationPalletRelationService.getStationByNo(stationId);
                            stationL1 = stationByNo.getStationNoL1();
                        }
                    }
                }
            } catch (Exception e) {
                stationL1 = "XTJK";
            }
            logMap.put("PALLET_POSITION_NO",strings);
            // 组织报文调用“写入PLC数据方法”，通过“反馈托盘就绪信号”接口向PLC写入数据。
            if (plcType == 1){
                ReturnPalletReadyS7 returnPalletReady = new ReturnPalletReadyS7();
                returnPalletReady.setCcsPalletNo(ccsPalletNo);
                returnPalletReady.setPalletPositionNo(palletPositionNo);
                returnPalletReady.setStatus(2);
                returnPalletReady.setErrorCode(Integer.valueOf(response_result));
                Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnPalletReady), new TypeReference<Map<String, Object>>(){});
                readWrite.writeS7PLC("returnPalletReady",map,stationL1);
                log.debug(logService.formatMap("【转换】向总线PLC发送【反馈托盘就绪信号】发送成功", stationL1,
                        JSON.toJSONString(returnPalletReady), logMap));
            }

            if (plcType==3){
                ReturnPalletReady returnPalletReady = new ReturnPalletReady();
                returnPalletReady.setCcsPalletNo(ccsPalletNo);
                returnPalletReady.setPalletPositionNo(palletPositionNo);
                returnPalletReady.setStatus(2);
                returnPalletReady.setErrorCode(Integer.valueOf(response_result));
                Map<String, Object> map = JSON.parseObject(JSON.toJSONString(returnPalletReady), new TypeReference<Map<String, Object>>(){});
                readWrite.writeModbusAdsPLC("returnPalletReady",map,stationL1);
                log.debug(logService.formatMap("【转换】向总线PLC发送【反馈托盘就绪信号】发送成功", stationL1,
                        JSON.toJSONString(returnPalletReady), logMap));
            }

        }
    }
}
