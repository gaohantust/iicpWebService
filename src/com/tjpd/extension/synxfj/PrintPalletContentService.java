package com.tjpd.extension.synxfj;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.PostUtil;

import com.tjpd.sortingMatching.palletBasicHistory.service.PalletBasicHistoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * @author maohaiyang
 * @date 2023/11/17
 */
@Service
public class PrintPalletContentService {
    //打印日志相关------------------------开始
    protected final static Logger log = LoggerFactory.getLogger(PrintPalletContentService.class);
    private LogService logService = new LogService();
    private LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
    String logStationNo = "XTJK";
    //打印日志相关------------------------结束

    @Autowired
    private PalletBasicHistoryService palletBasicHistoryService;

    /**
     * @param palletNo 托盘编号
     * @return 返回值：JSONObject 包含code（0正常，1异常）和message
     * @author maohaiyang
     * @date 2023/11/06
     */
    public JSONObject printPalletContent(String palletNo) {
        //根据托盘编号从托盘基础信息表和托盘基础信息历史表查询对应的托盘位置编号
        String positionId = palletBasicHistoryService.getPositionIdByPalletId(palletNo);
        //获取监控中心网址前缀
        String monitorSuffix = palletBasicHistoryService.getParam("monitor_center_url");
        //调用地址
        String postUrl = monitorSuffix + "/iicp/printing/printHtml";
        //实际参数
//        String url = "http://127.0.0.1/\\#/extension/synxfj/print.html?palletNo=" + palletNo;
        String url = "http://127.0.0.1/#/extension/synxfj/print.html?palletNo=" + palletNo;
        // 调用“WEB页面打印”接口进行打印并返回
        JSONObject params = new JSONObject();
        JSONObject returnJsonObject = new JSONObject();
        params.put("url", url);

        keyFieldsMap.put("MODULE", "打印");
        keyFieldsMap.put("PALLET_NO", palletNo);
        keyFieldsMap.put("PALLET_POSITION_NO", Objects.equals(positionId, "") ? "" : positionId);
        keyFieldsMap.put("POSTURL", postUrl);

        if (Objects.equals(positionId, "")) {
            String msg = "打印托盘清单获取托盘位置编号为空";
            returnJsonObject.put("code", 1);
            returnJsonObject.put("message", msg);
            log.debug(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(params), keyFieldsMap));
            return returnJsonObject;
        }
        String printer = "";
        if (positionId.contains("PAL12")) {
            //小件线小件码盘工位的托盘
            printer = "12StackPrint";
        }
        if (positionId.contains("PAL13")) {
            //小件线中件码盘工位的托盘
            printer = "13StackPrint";
        }
        if (positionId.contains("PAL22")) {
            //大件线小件码盘工位的托盘
            printer = "22StackPrint";
        }
        if ("".equals(printer)) {
            String msg = "打印托盘清单获取打印机为空";
            returnJsonObject.put("code", 1);
            returnJsonObject.put("message", msg);
            log.debug(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(params), keyFieldsMap));
            return returnJsonObject;
        }
        //默认设置为300ms，实际测试页面加载速度，调整具体值。
        long delayTimeMs = 1000;
        params.put("printer", printer);
        params.put("delayTimeMs", delayTimeMs);
        Map<String, Object> map = new HashMap<>();
        try {
            map = PostUtil.sendPost("",postUrl, JSONObject.toJSONString(params));
            log.debug(logService.formatMap("获取打印机返回信息数据", logStationNo, JSONObject.toJSONString(map), keyFieldsMap));
            if (map.isEmpty()){
                String msg = "申请打印托盘清单返回Map数据不得为空";
                returnJsonObject.put("code", 1);
                returnJsonObject.put("message", msg);
                log.debug(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(params), keyFieldsMap));
                return returnJsonObject;
            }
            Object status = map.get("status");
            if (null != status) {
                String statusStr = status.toString();
                keyFieldsMap.put("STATUS", statusStr);
                if (statusStr.equals("200")) {
                    Object response = map.get("response");
                    if (null != response) {
                        JSONObject jsonObject = JSONObject.parseObject(response.toString());
                        keyFieldsMap.put("CODE", jsonObject.getString("code"));
                        if (!Objects.equals(jsonObject.getString("code"), "0")){
                            String msg = "申请打印托盘清单响应code为错误";
                            log.debug(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(params), keyFieldsMap));
                            returnJsonObject.put("code", 1);
                            returnJsonObject.put("message", msg);
                            return returnJsonObject;
                        }
                        returnJsonObject.put("code", 0);
                        String msg = "申请打印托盘清单成功";
                        returnJsonObject.put("message", msg);
                        log.debug(logService.formatMap(msg, logStationNo,JSONObject.toJSONString(params) , keyFieldsMap));
                        return returnJsonObject;
                    }
                }else{
                    String msg = "申请打印托盘清单状态码status错误";
                    keyFieldsMap.put("STATUS", statusStr);
                    returnJsonObject.put("code", 1);
                    returnJsonObject.put("message", msg);
                    log.debug(logService.formatMap(msg, logStationNo, JSONObject.toJSONString(params), keyFieldsMap));
                    return returnJsonObject;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("ERROR",e.getStackTrace());
            log.debug(logService.formatMap("打印托盘清单错误！", logStationNo, JSONObject.toJSONString(linkedHashMap), null));
        }

        //*********************************************************************************************************************
        return returnJsonObject;
    }
}
