package com.tjpd.sortingMatching.ccs.changePallet;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.extension.synxfj.PrintPalletContentService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Service
public class ChangePalletPrintService {
    protected final static Logger log = LoggerFactory.getLogger(PrintPalletContentService.class);
    private LogService logService = new LogService();

    @Autowired
    private StationService stationService;

    /**
     * 打印托盘工件信息
     *
     * @param palletNo         托盘编号
     * @param palletPositionNo 托盘位置编号
     * @param station3         三级工位实体
     */
    public JSONObject printPalletParts(String palletNo, String palletPositionNo, Station station3) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        JSONObject returnJsonObject = new JSONObject();

        String stationNoL1 = station3.getStationNoL1();

        //1)获取配置参数中的打印机器信息。调用getParam，入参为“print_pallet_parts_config”。
        String print_pallet_parts_config = stationService.getParam("print_pallet_parts_config");

        //2)如果上面“获取配置参数中的打印机器信息”为空，则退出方法。
        if (StringUtils.isEmpty(print_pallet_parts_config)) {
            returnJsonObject.put("code", 0);
            returnJsonObject.put("message", "没有配置打印机信息参数，无需打印");
            return returnJsonObject;
        }

        //3)获取工位打印机列表。根据“,”拆分“获取配置参数中的打印机器信息”。
        String[] split = print_pallet_parts_config.split(",");

        //①　获取监控中心网址前缀。SystemParamManage.getMonitorCenterUrl().get(3)。
        String urlPrefix = stationService.getParam("monitor_center_url");
        String msg = "";
        //②　遍历“工位打印机列表”
        for (String str : split) {
            //A.获取工位编号和打印机名称。根据当前数据，通过“=”拆分，逗号之前的为“当前一级工位编号”和对应的“打印机名称”。
            String stationNo1 = str.split("=")[0];
            String printerName = str.split("=")[1];

            //C.调用地址为上一步“监控中心网址前缀”+“/iicp/printing/printHtml”。
            String postUrl = urlPrefix + "/iicp/printing/printHtml";

            keyFieldsMap.put("MODULE", "打印");
            keyFieldsMap.put("PALLET_NO", palletNo);
            keyFieldsMap.put("PALLET_POSITION_NO", Objects.equals(palletPositionNo, "") ? "" : palletPositionNo);
            keyFieldsMap.put("POSTURL", postUrl);
            //B.如果“三级工位实体”的“一级工位编号”属性值和“当前一级工位编号”不一致，退出当前遍历，遍历下一个工位打印信息。
            if (!stationNoL1.equals(stationNo1)) {
                log.debug(logService.formatMap("打印托盘工件信息，一级工位编号不一致，请检查系统参数配置是否正确", stationNoL1, keyFieldsMap));
                continue;
            }

            // 调用“WEB页面打印”接口进行打印并返回
            JSONObject params = new JSONObject();
            params.put("url", "http://127.0.0.1/#/matching/result/print.html?palletNo=" + palletNo+"");

            //默认设置为300ms，实际测试页面加载速度，调整具体值。
            long delayTimeMs = 300;
            params.put("delayTimeMs", delayTimeMs);
            if (!StringUtils.isEmpty(printerName)) {
                params.put("printer", printerName);
                // params.put("printer", "Microsoft Print to PDF");
            }
            Map<String, Object> map = new HashMap<>();
            try {
                map = PostUtil.sendPost("",postUrl, JSONObject.toJSONString(params));
                log.debug(logService.formatMap("获取打印机返回信息数据", stationNoL1, JSONObject.toJSONString(map), keyFieldsMap));
                if (map.isEmpty()) {
                    msg = "申请打印托盘清单返回Map数据不得为空";
                    returnJsonObject.put("code", 1);
                    returnJsonObject.put("message", msg);
                    log.debug(logService.formatMap(msg, stationNoL1, JSONObject.toJSONString(params), keyFieldsMap));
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
                            if (!Objects.equals(jsonObject.getString("code"), "0")) {
                                msg = "申请打印托盘清单响应code为错误";
                                log.debug(logService.formatMap(msg, stationNoL1, JSONObject.toJSONString(params), keyFieldsMap));
                                returnJsonObject.put("code", 1);
                                returnJsonObject.put("message", msg);
                                return returnJsonObject;
                            }
                            msg = "申请打印托盘清单成功";
                            log.debug(logService.formatMap(msg, stationNoL1, JSONObject.toJSONString(params), keyFieldsMap));
                            returnJsonObject.put("code", 0);
                            returnJsonObject.put("message", msg);
                            return returnJsonObject;
                        }
                    } else {
                        msg = "申请打印托盘清单状态码status错误";
                        keyFieldsMap.put("STATUS", statusStr);
                        log.debug(logService.formatMap(msg, stationNoL1, JSONObject.toJSONString(params), keyFieldsMap));
                        returnJsonObject.put("code", 1);
                        returnJsonObject.put("message", msg);
                        return returnJsonObject;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                linkedHashMap.put("ERROR", e.getStackTrace());
                log.debug(logService.formatMap("打印托盘清单错误！", stationNoL1, params.toJSONString()+JSONObject.toJSONString(linkedHashMap), null));
                msg = "打印托盘清单错误!";
                returnJsonObject.put("code", 1);
                returnJsonObject.put("message", msg);
                return returnJsonObject;
            }

        }
        returnJsonObject.put("code", 0);
        returnJsonObject.put("message", "申请打印托盘清单成功");
        return returnJsonObject;
    }
}
