package com.tjpd.sortingMatching.ccs.manuallySortedParts.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class ManuallySortedPartsService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ManuallySortedPartsService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletBasicService palletBasicService;
    /**
     * 获取桁架分拣二工位是否允许同时步进
     * 桁架分拣一工位每分拣完成一个工件，分拣系统通过此接口查询桁架分拣二工位是否可以移走钢板和虚拟托盘。如果后续有人工分拣工位占用钢板托盘位置，中控系统需要考虑人工分拣工位的钢板托盘是否可移走。
     * @param station_no2 二级停靠位
     * @return
     */
    public boolean getIsCanTogetherStep(String station_no2){
        /**
         * 获取发送URL。传入“1122”，调用“调取缓存数据通用方法”获取URL,没有接口URL地址无需请求,返回true。
         */
        Station stationByNo = palletBasicService.getStationByNo(station_no2);
        String portUrl = stationService.getInterfaceUrl("1122");
        if (StringUtils.isEmpty(portUrl)){
            Map<String, Object> map = new HashMap<>();
            map.put("interface_id","1122");
            log.warn(logService.formatMap("向中控子系统发送【获取桁架分拣二工位是否允许同时步进】数据接口已禁用", stationByNo.getStationNoL1(),  null, map));
            return true;
        }else{
            /**
             * 获取是否可同时步进值。通过入参的二位停靠位和url请求获取“响应”报文中的“can_step”字段属性值并返回。
             */
            JSONObject requestDataJsonObject = new JSONObject();
            requestDataJsonObject.put("station_no2",station_no2);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            IicpRequestBody sanyRequestBody = new IicpRequestBody();
            Date requestTime = new Date();
            String requestTimeStr = sdf.format(requestTime);
            String requestId = UUIDGenerator.getUUID();
            sanyRequestBody.setRequest_code(requestId);
            sanyRequestBody.setRequest_name("获取桁架分拣二工位是否允许同时步进");
            sanyRequestBody.setRequest_time(requestTimeStr);
            sanyRequestBody.setRequest_data(requestDataJsonObject);

            sanyRequestBody.setStationNo1(stationByNo.getStationNoL1());
            try {
                IicpResponseBody iicpResponseBody = stationService.sendMESReportPost(portUrl, sanyRequestBody, "1122");
                if ("0".equals(iicpResponseBody.getResponse_result())) {
                    log.info(logService.formatMap("向中控子系统发送【获取桁架分拣二工位是否允许同时步进】发送成功", stationByNo.getStationNoL1(), JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), null));
                } else {
                    Map<String, Object> map = new HashMap<String,Object>();
                    map.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
                    log.error(logService.formatMap("向中控子系统发送【获取桁架分拣二工位是否允许同时步进】通信失败", stationByNo.getStationNoL1(), JSON.toJSONString(sanyRequestBody) +  ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), null));
                }
                JSONObject jsonObject = JSON.parseObject(JSONObject.toJSONString(iicpResponseBody.getResponse_data(), SerializerFeature.WriteMapNullValue));
                boolean can_step = jsonObject.getBooleanValue("can_step");
                return can_step;
            } catch (Exception e) {
                LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
                keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                log.error(logService.formatMap("向中控子系统发送【获取桁架分拣二工位是否允许同时步进】出现异常", stationByNo.getStationNoL1(), JSON.toJSONString(sanyRequestBody), keyFieldsMap));
                e.printStackTrace();
            }
            return false;
        }
    }
}
