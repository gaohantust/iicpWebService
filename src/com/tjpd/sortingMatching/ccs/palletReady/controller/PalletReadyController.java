package com.tjpd.sortingMatching.ccs.palletReady.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.service.PalletTypeService;

import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.palletReady.service.PalletReadyService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/sortingMatching/ccs/palletReady")
public class PalletReadyController extends BaseController<BusinessEntity> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(PalletReadyController.class);
    private final LogService logService = new LogService();
    @Autowired
    private PalletReadyService palletReadyService;
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private PalletTypeService palletTypeService;

    /**
     * 接收托盘就绪
     *
     * @param data iicpResponseBody
     */
    @RequestMapping("/service.do")
    @ResponseBody
    public IicpResponseBody palletReady(@RequestBody IicpRequestBody data) {

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        String request_code = data.getRequest_code();
        if(StringUtils.isEmpty(request_code)){
            request_code = UUIDGenerator.getUUID();
        }
        Date returnDate = new Date();
        String returnDateStr = sdf.format(returnDate);
        String msg = "";
        if(data.getResend_status() == 0){
            String interfaceUrl = stationService.getInterfaceUrl("1107");
            data.setRESEND_URL(interfaceUrl);
        }
        //监控中心日志----start
        AtomicReference<String> logStationNo = new AtomicReference<>();
        logStationNo.set("XTJK");
        String requestDataStr = "";
        Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
        keyMap.put("REQUEST_ID", "");
        keyMap.put("MODULE", "");
        keyMap.put("STATION_NO3", "");
        keyMap.put("PALLET_POSITION_NO", "");
        keyMap.put("PALLET_NO", "");
        keyMap.put("CCS_PALLET_NO", "");
        keyMap.put("DETAIL", "");
        keyMap.put("ERROR", "");
        //key为托盘位置编号，value为打印日志关键字（关键字多了一个logStationNo，存储打印日志工位，打印日志时需要删除该字段）
        Map<String, LinkedHashMap<String, Object>> logMap = new HashMap<String, LinkedHashMap<String, Object>>();
        //监控中心日志----end
        IicpResponseBody returnResponseBody = new IicpResponseBody(request_code, returnDateStr, 0,logStationNo.get(), msg);
        returnResponseBody.setResponse_result(0);// 0成功  1 失败
        String dataAllObject = "";
        JSONObject jsonObjectData = null;
        JSONArray errorPalletJsonArray = new JSONArray();//错误托盘信息数组
        try {
            requestDataStr = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
            dataAllObject = JSONObject.toJSONString(data, SerializerFeature.WriteMapNullValue);
            jsonObjectData = JSON.parseObject(dataAllObject);
        } catch (Exception e) {
            msg = "从中控子系统接收【托盘就绪信号】报文内容错误";
            returnResponseBody.setResponse_data(msg);
            returnResponseBody.setResponse_result(30);// 0成功  1 失败
            logException(logStationNo.get(), e, msg,30, keyMap, requestDataStr, returnResponseBody);
            returnResponseBody.setStationNo1(logStationNo.get());
        }

        try {
            // if (jsonObjectData.get("request_name")==null&&jsonObjectData.get("request_code")==null){
            //     msg ="从中控子系统接收【托盘就绪信号】处理异常";
            //     returnResponseBody.setResponse_data(msg);
            //     returnResponseBody.setResponse_result(30);// 0成功  1 失败
            //     log.error(logService.formatMap(msg, logStationNo, requestDataStr, keyMap));
            //     return returnResponseBody;
            // }
            returnResponseBody = palletReadyService.validate(jsonObjectData, logMap, errorPalletJsonArray);
            // String result = returnResponseBody.getResponse_result();
            JSONArray jsonArray1 = jsonObjectData.getJSONObject("request_data").getJSONArray("pallets");
            Set<String> messages = new HashSet<>();
            if (jsonObjectData.getJSONObject("request_data") != null && jsonArray1 != null && jsonArray1.size() > 0) {
                //PALLET_NO关键字需要到方法内部填充,需要传递logMap参数
                palletReadyService.process(jsonObjectData, logMap,logStationNo.get(),"3");
                String s = JSON.toJSONString(jsonObjectData.get("request_data"));
                JSONObject check_data = JSON.parseObject(s);
                boolean simulatedException = isSimulatedException(check_data);
                if (simulatedException) {
                    throw new Exception("模拟异常信号");
                }
                //监控中心日志----start
                msg = "从中控子系统接收【托盘就绪信号】接收成功";
                IicpResponseBody returnResponseBody1 = new IicpResponseBody(request_code, returnDateStr, 0,logStationNo.get(), msg);
                for (Map.Entry<String, LinkedHashMap<String, Object>> entry : logMap.entrySet()) {
                    LinkedHashMap<String, Object> keyFieldsMap = entry.getValue();
                    String logStationNo2 = (String) keyFieldsMap.get("logStationNo");
                    returnResponseBody.setStationNo1(logStationNo2);
                    String pallet_position_no = (String) keyFieldsMap.get("PALLET_POSITION_NO");
                    JSONArray jsonArray = jsonObjectData.getJSONObject("request_data").getJSONArray("pallets");
                    for (int i = 0; i < jsonArray.size(); i++) {
                        JSONObject jsonObject = jsonArray.getJSONObject(i);
                        String pallet_position_no1 = jsonObject.getString("pallet_position_no");
                        if (pallet_position_no.contains(pallet_position_no1)){
                            messages.add(jsonObject.getString("msg"));
                            returnResponseBody1.setResponse_data(jsonObject.getString("msg"));
                            break;
                        }
                    }
                    String responseDataStr = JSON.toJSONString(returnResponseBody1, SerializerFeature.WriteMapNullValue);
                    keyFieldsMap.remove("logStationNo");
                    keyFieldsMap.put("MODULE", "托盘记录");
                    String detail = StringUtils.getStringValue(keyFieldsMap.get("DETAIL"));
                    keyFieldsMap.remove("DETAIL");
                    String pallet_position_no_str = pallet_position_no.split(",")[0];
                    keyFieldsMap.put("PALLET_DETAIL", palletPositionService.getPalletDetail2(pallet_position_no_str,keyFieldsMap,detail));
                    keyFieldsMap.put("ACTION_VIEW_PALLET_PART",1);
                    stationService.writeLogInfo(msg,logStationNo2,requestDataStr, responseDataStr,keyFieldsMap,0,100L);
                  //  log.info(logService.formatMap(msg, logStationNo2, requestDataStr + responseDataStr, value));
                    //虚拟盘步进或者半托拉回就绪需要填补日志
                    PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no_str);
                    if(palletBasic != null){
                        String sql = "select pallet_basic_id,part_position_no,part_model from PALLET_POST_STACK_PART where pallet_basic_id  = '"+palletBasic.getId()+"'";
                        List<Map<String, Object>> mapList =  palletPositionService.findListBySql(sql, null);
                        for(Map<String,Object> palletPostStackPartMap : mapList){
                            LinkedHashMap<String, Object> keyFieldsMap2 = new LinkedHashMap<>();
                            String part_position_no = StringUtils.getStringValue(palletPostStackPartMap.get("part_position_no"));
                            String part_model = StringUtils.getStringValue(palletPostStackPartMap.get("part_model"));
                            String pallet_no = StringUtils.getStringValue(palletPostStackPartMap.get("pallet_basic_id"));
                            keyFieldsMap2.put("MODULE", "托盘记录");
                            keyFieldsMap2.put("PART_MODEL", part_model);
                            keyFieldsMap2.put("PALLET_NO", pallet_no);
                            keyFieldsMap2.put("CCS_PALLET_NO", palletBasic.getCcs_pallet_no());
                            keyFieldsMap2.put("PALLET_PART", palletPositionService.getPalletPart(pallet_position_no_str,part_position_no,"",0));
                            stationService.writeLogInfo("从中控子系统接收【托盘就绪信号】就绪托盘已有工件",logStationNo2,requestDataStr, responseDataStr,keyFieldsMap2,0,200L);
                        }
                    }
                    errorPalletJsonArray.add(returnResponseBody.getResponse_data());
                }
                //监控中心日志----end
            }

            //有就绪失败的托盘将失败的托盘信息返回给中控
            if (messages.size() > 0) {
                returnResponseBody.setResponse_data(messages.stream().collect(Collectors.joining(", ")));
                // returnResponseBody.setResponse_result(1);// 0成功  1 失败
            }else if(errorPalletJsonArray.size()>0){
                for (int i = 0; i < errorPalletJsonArray.size(); i++) {
                    JSONObject jsonObject = errorPalletJsonArray.getJSONObject(i);
                    messages.add(jsonObject.getString("msg"));
                }
                returnResponseBody.setResponse_data(messages.stream().collect(Collectors.joining(", ")));
            }
        } catch (Exception e) {
            msg ="从中控子系统接收【托盘就绪信号】处理异常";
            returnResponseBody.setResponse_result(30);// 0成功  1 失败
            logException(logStationNo.get(), e, msg,30, keyMap, requestDataStr, returnResponseBody);
            LinkedHashMap<String, Object> logErrorMap = new LinkedHashMap<>();
            keyMap.put("异常信息",StringUtils.getExceptionInfo(e));
            log.debug(logService.formatMap(msg, logStationNo.get(), JSON.toJSONString(logErrorMap), keyMap));
            // stationService.writeLogInfo(msg,logStationNo.get(),requestDataStr, JSON.toJSONString(returnResponseBody),keyMap,2,0l,e);

        } finally {
            msg = "从中控子系统接收【托盘就绪信号】退出处理";
            log.debug(logService.formatMap(msg, logStationNo.get(),
                    requestDataStr + JSON.toJSONString(returnResponseBody), keyMap));
        }
        return returnResponseBody;
    }


    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }
}
