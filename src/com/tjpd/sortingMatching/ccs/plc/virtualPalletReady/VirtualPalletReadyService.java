package com.tjpd.sortingMatching.ccs.plc.virtualPalletReady;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.sortingMatching.ccs.palletReady.controller.PalletReadyController;
import com.tjpd.sortingMatching.ccs.palletReady.service.PalletReadyService;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.ReturnVirtualPalletReady;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.VirtualPalletReady;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class VirtualPalletReadyService extends BaseService<BusinessEntity> {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(VirtualPalletReadyService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private PalletReadyService palletReadyService;
    @Autowired
    private PalletReadyController palletReadyController;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private ReadWrite readWrite;

    /**
     * 从PLC接收虚拟托盘就绪
     * @param pallet_position_no
     */
    public void virtualPalletReady(String pallet_position_no) {
        //（1）调用“”接口,获取发送 URL。传入“1107”，调用“调取缓存数据通用方法”获取URL,没有接口URL 地址无需调用。生成错误日志。
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no);
        String url =  getInterfaceUrl("1107");
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(UUIDGenerator.getUUID());
        sanyRequestBody.setRequest_time(DateUtils.getDate());
        sanyRequestBody.setRequest_name("从总线PLC接收【接收虚拟托盘就绪】");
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
        jsonObject.put("pallet_position_no",pallet_position_no);
//        jsonObject.put("pallet_no",pallet_position_no+"_"+DateUtils.getCurrentYYYYMMDDHHMMSSSSS());
        jsonObject.put("pallet_status",0);
        jsonObject.put("partlist",null);
        pallets.add(jsonObject);
        jsonObject1.put("pallets",pallets);
        sanyRequestBody.setRequest_data(jsonObject1);
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        String logStationNo = "A21000";
        String toJSONString="";
        keyFieldsMap.put("STATUS",1);
        keyFieldsMap.put("PALLET_POSITION_NO",pallet_position_no);
        try {
            boolean isExist = false;
            if (StringUtils.isEmpty(pallet_position_no)){
                log.error(logService.formatMap("从总线PLC接收【接收虚拟托盘就绪】托盘位置编号（pallet_position_no）不能为空", logStationNo, toJSONString+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue), keyFieldsMap));
                returnVirtualPalletReady(pallet_position_no,1);
                isExist = true;
            }else {
                PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
                if (palletPosition == null){
                    log.error(logService.formatMap("从总线PLC接收【接收虚拟托盘就绪】托盘位置编号（pallet_position_no）不存在", logStationNo, toJSONString+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue), keyFieldsMap));
                    returnVirtualPalletReady(pallet_position_no,2);
                    isExist = true;
                }
            }

//            iicpResponseBody = sendMESReportPost(url, sanyRequestBody, "virtualPalletReady");
            iicpResponseBody = palletReadyController.palletReady(sanyRequestBody);
            //（2）组装map数据,状态改为0，托盘编号置空调用“写入PLC数据方法”复位。
            VirtualPalletReady virtualPalletReady = new VirtualPalletReady();
            virtualPalletReady.status = 0;
            virtualPalletReady.palletPositionNo = null;
            toJSONString = JSON.toJSONString(virtualPalletReady, SerializerFeature.WriteMapNullValue);
            Map<String, Object> map = JSON.parseObject(toJSONString, new TypeReference<Map<String, Object>>(){});
            readWrite.writeS7PLC("virtualPalletReady",map,logStationNo);
            //调用“向PLC反馈接收虚拟托盘就绪情况”
            String responseResult = iicpResponseBody.getResponse_result();

            if (responseResult.equals("0")){
                log.info(logService.formatMap("从总线PLC接收【接收虚拟托盘就绪】接收成功", logStationNo, toJSONString+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue), keyFieldsMap));
                returnVirtualPalletReady(pallet_position_no,0);
            }else {
                log.debug(logService.formatMap("从总线PLC接收【接收虚拟托盘就绪】接收成功,就绪失败", logStationNo, toJSONString+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue), keyFieldsMap));
                if (!isExist){
                    returnVirtualPalletReady(pallet_position_no,Integer.parseInt(responseResult));
                }
            }
        } catch (Exception e) {
            log.error(logService.formatMap("从总线PLC接收【接收虚拟托盘就绪】接收成功,就绪异常", logStationNo, toJSONString+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue), keyFieldsMap));
            returnVirtualPalletReady(pallet_position_no,1);
            //（2）组装map数据,状态改为0，托盘编号置空调用“写入PLC数据方法”复位。
            VirtualPalletReady virtualPalletReady = new VirtualPalletReady();
            virtualPalletReady.status = 0;
//            virtualPalletReady.palletPositionNo = null;
            toJSONString = JSON.toJSONString(virtualPalletReady, SerializerFeature.WriteMapNullValue);
            Map<String, Object> map = JSON.parseObject(toJSONString, new TypeReference<Map<String, Object>>(){});
            readWrite.writeS7PLC("virtualPalletReady",map,logStationNo);
        }

    }

    /**
     * 向PLC反馈接收虚拟托盘就绪情况
     * @param pallet_position_no
     * @param error_code
     */
    public void returnVirtualPalletReady(String pallet_position_no, int error_code) {
        //（1）组装map数据，状态为1、托盘位置编号、异常码，调用“写入PLC数据方法”向PLC写入数据。
        String logStationNo = "A21000";
        String toJSONString="";
        String logMsg = "";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("STATUS",1);
        keyFieldsMap.put("PALLET_POSITION_NO",pallet_position_no);
        keyFieldsMap.put("ERRORCODE",error_code);
        try {
            ReturnVirtualPalletReady returnVirtualPalletReady = new ReturnVirtualPalletReady();
            if (error_code==0){
                returnVirtualPalletReady.status = 1;
            }else{
                returnVirtualPalletReady.status = 2;
            }
            returnVirtualPalletReady.errorCode = error_code;
            returnVirtualPalletReady.palletPositionNo = pallet_position_no;
            toJSONString = JSON.toJSONString(returnVirtualPalletReady, SerializerFeature.WriteMapNullValue);
            Map<String, Object> map = JSON.parseObject(toJSONString, new TypeReference<Map<String, Object>>(){});
            readWrite.writeS7PLC("returnVirtualPalletReady",map,logStationNo);
            logMsg = "向总线PLC发送【反馈接收虚拟托盘就绪情况】发送成功";
            log.info(logService.formatMap(logMsg, logStationNo, toJSONString, null));
        } catch (Exception e) {
            logMsg = "向总线PLC发送【反馈接收虚拟托盘就绪情况】发送失败";
            log.info(logService.formatMap(logMsg, logStationNo, toJSONString, null));
        }
        //根据写入结果生成日志。
    }

    @Override
    public BaseDao<BusinessEntity> getDao() {
        return null;
    }
}
