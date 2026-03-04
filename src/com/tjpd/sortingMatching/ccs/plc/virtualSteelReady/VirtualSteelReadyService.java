package com.tjpd.sortingMatching.ccs.plc.virtualSteelReady;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.ReturnVirtualSteelReady;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.VirtualSteelReady;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.virtualSteelPlateStartPallet.VirtualSteelPlateStartPalletService;
import com.tjpd.sortingMatching.ccs.virtualSteelPlateStartPallet.controller.VirtualSteelPlateStartPalletController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class VirtualSteelReadyService extends CommonMethod {

    protected final static Logger log = LoggerFactory.getLogger(VirtualSteelReadyService.class);
    private LogService logService = new LogService();

    @Autowired
    private ReadWrite readWrite;
    @Autowired
    private VirtualSteelPlateStartPalletService virtualSteelPlateStartPalletService;
    @Autowired
    private VirtualSteelPlateStartPalletController virtualSteelPlateStartPalletController;
    @Autowired
    private StationService stationService;
    /**
     *9.2.5.接收虚拟钢板就位
     * @param station_no 工位编号（二级工位）
     * @param sort_batch_no 分拣批次号
     * @param interface_en_name
     * @param connector
     * @param serializer
     */
    public void virtualSteelReady(String station_no, String sort_batch_no, String interface_en_name){
        String stationNoL1 = "XTJK";
        try {
            //（1）调用“接收虚拟钢板开始分拣信号”接口。
            JSONObject object = new JSONObject();
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("station_no",station_no);
            Station stationByNo = stationService.getStationByNo(station_no);
            if(stationByNo!=null){
                stationNoL1 = stationByNo.getStationNoL1();
            }else {
                stationNoL1 = "XTJK";
                log.error(logService.formatMap("从总线PLC接收【接收虚拟钢板就位】station_no（停靠位）不存在", stationNoL1, null, null));
            }
            jsonObject.put("sort_batch_no",sort_batch_no);
            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
            IicpRequestBody iicpRequestBody = new IicpRequestBody();
            iicpRequestBody.setRequest_code("PLC");
            iicpRequestBody.setRequest_name(interface_en_name);
            iicpRequestBody.setRequest_time(DateUtils.getCurrentYYYYMMDDHHMMSS());
            iicpRequestBody.setRequest_data(jsonObject);

            IicpResponseBody iicpResponseBody = virtualSteelPlateStartPalletController.virtualSteelPlateStartPallet(iicpRequestBody);
            String responseResult = iicpResponseBody.getResponse_result();
            LinkedHashMap<String, Object> key = new LinkedHashMap<>();
            key.put("station_no2",station_no);
            key.put("VIRTUAL_STEEL_NO",sort_batch_no);
            if ("0".equals(responseResult)){
                LinkedHashMap<String, Object> map = new LinkedHashMap<>();
                map.put("station_no",station_no);
                map.put("sort_batch_no",sort_batch_no);
                log.info(logService.formatMap("从总线PLC接收【接收虚拟钢板就位】接收成功", stationNoL1, JSON.toJSONString(map), key));
            }
//            virtualSteelPlateStartPalletService.process(object,stationByNo.getStationNoL1(),keyFieldsMap);
            //（2）组装map数据，状态改为0，工位编号置空，分拣批次号置空调用“写入PLC数据方法”复位。
            VirtualSteelReady virtualSteelReady = new VirtualSteelReady();
            virtualSteelReady.status = 0;
            virtualSteelReady.stationNo = null;
            virtualSteelReady.sortBatchNo = null;
            String toJSONString = JSON.toJSONString(virtualSteelReady, SerializerFeature.WriteMapNullValue);
            Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
            readWrite.writeS7PLC(interface_en_name,map,stationNoL1);
            //（3）调用“向PLC反馈接收虚拟钢板就位情况”
            returnVirtualSteelReady(station_no,sort_batch_no,Integer.parseInt(responseResult),interface_en_name);
        } catch (Exception e) {
            Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
            String msg = "接收虚拟钢板就位出现问题";
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap(msg, stationNoL1,"", keyFieldsMap));
            //（3）调用“向PLC反馈接收虚拟钢板就位情况”
            returnVirtualSteelReady(station_no,sort_batch_no,99,interface_en_name);
        }
    }

    /**
     *  @param station_no 工位编号（二级工位）
     * @param sort_batch_no 分拣批次号
     * @param error_code  0：默认，1：工位编号不能为空；2：分拣批次号不能为空；3：工位编号不正确；4：分拣批次号不正确；5：工位编号与分拣批次号不匹配。
     * @param interface_en_name
     */
    public void returnVirtualSteelReady(String station_no, String sort_batch_no, int error_code, String interface_en_name) {
        //组装map数据，
        // 状态为1、工位编号（二级工位）、分拣批次号、异常码，调用“写入PLC数据方法”向PLC写入数据。
        String stationNoL1 = "XTJK";
        Station stationByNo = stationService.getStationByNo(station_no);
        if(stationByNo!=null){
            stationNoL1 = stationByNo.getStationNoL1();
        }
        ReturnVirtualSteelReady returnVirtualSteelReady = new ReturnVirtualSteelReady();
        if (error_code==0){
            returnVirtualSteelReady.status = 1;
        }else{
            returnVirtualSteelReady.status = 2;
        }
        returnVirtualSteelReady.stationNo =station_no;
        returnVirtualSteelReady.sortBatchNo = sort_batch_no;
        returnVirtualSteelReady.errorCode = error_code;
        String toJSONString = JSON.toJSONString(returnVirtualSteelReady, SerializerFeature.WriteMapNullValue);
        Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
        readWrite.writeS7PLC("returnVirtualSteelReady",map,stationNoL1);
    }
}
