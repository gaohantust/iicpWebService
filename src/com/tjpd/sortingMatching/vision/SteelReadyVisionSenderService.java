package com.tjpd.sortingMatching.vision;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.param.data_interface.domain.DataInterfaceParam;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 9.29.3.发送钢板就位信号发送器实现类
 */
@Service("SteelReadyVisionSenderService")
public class SteelReadyVisionSenderService extends DefaultVisionSenderService{
    protected final static Logger log = LoggerFactory.getLogger(SteelReadyVisionSenderService.class);
    private LogService logService = new LogService();
    @Autowired
    private StationService stationService;

    @Override
    public OperationResult send(Station station3, String destDir, String jsonFileName, JSONObject jsonContent, String business_key, Map<String, Object> keyFieldsMap) {
        //(1)记录info级别日志“向视觉子系统发送【发送钢板就位信号】开始处理”。
        OperationResult operationResult = new OperationResult(0,"成功");
        String stationNoL1 = station3.getStationNoL1();
        String requestData = JSON.toJSONString(jsonContent, SerializerFeature.WriteMapNullValue);
        Map<String, Object> map = new LinkedHashMap<>();
        map.putAll(keyFieldsMap);
//        log.info(logService.formatMap("向视觉子系统发送【发送钢板就位信号】开始处理", stationNoL1, null,keyFieldsMap));


        //(2)获取“数据接口实体”。根据编号“2101”调用“getInterfaceData”方法从“数据接口参数表”获取数据。
        String interfaceData = stationService.getInterfaceData("2101");
        DataInterfaceParam dataInterfaceParam = JSON.parseObject(interfaceData, DataInterfaceParam.class);
        //(3)如果“数据接口实体”为空或者状态不为“已启用”或者“当前环境接口URL”为空，
        // 则提示错误日志“向视觉子系统发送【发送钢板就位信号】数据接口参数不存在、当前环境接口URL为空或者状态未启用”，详情信息为“数据接口编号为2101”，结束处理。
        String productionEnvironment = stationService.getParam("production_environment");
        if (dataInterfaceParam == null || dataInterfaceParam.getStatus() != 1 ||("1".equals(productionEnvironment) && StringUtils.isEmpty(dataInterfaceParam.getProdUrl())|| ("0".equals(productionEnvironment)&&StringUtils.isEmpty(dataInterfaceParam.getDevUrl())))) {
            log.error(logService.formatMap("向视觉子系统发送【发送钢板就位信号】数据接口参数不存在、当前环境接口URL为空或者状态未启用", stationNoL1, requestData,map));
            return new OperationResult(5,"接口已禁用");
        }

        String visionInterfaceType = stationService.getParam("vision_interface_type");
        if("1".equals(visionInterfaceType)){
            jsonContent.remove("vision_share_path");
            JSONObject data = jsonContent.getJSONObject("data");
            data.put("start_sorting_filename",jsonFileName);
            jsonContent.put("data",data);
            operationResult = sendVisionReportPost("2101",destDir,jsonContent,station3,business_key,keyFieldsMap);
        }else{
            Map<String, Object> logMap = new HashMap<>();
            logMap.put("DETAIL","共享文件夹目录为["+destDir+"]");
            log.debug(logService.formatMap("正在向视觉系统发送数据报文", stationNoL1, "", logMap));
            //(4)发送报文。调用“写报文和图片文件”方法，入参为：入参的三级工位实体、入参目标目录、入参的json文件名称、入参的json文件内容、空字符串。
            operationResult = writeFile(station3, destDir, jsonFileName, jsonContent, "", dataInterfaceParam,map,business_key);
        }
        //如果返回值“OperationResult”的code为0，则记录info日志“向视觉子系统发送【发送钢板就位信号】完成处理”。
        if (operationResult.code == 0) {
            //log.info(logService.formatMap("向视觉子系统发送【发送钢板就位信号】发送成功，等待视觉系统申请工件信息（getpart）", stationNoL1, requestData,keyFieldsMap));
            String responseData = JSON.toJSONString(operationResult.getResponse(), SerializerFeature.WriteMapNullValue);
            if(operationResult.getResponse()==null){
                responseData = "";
            }
            requestData = JSON.toJSONString(jsonContent, SerializerFeature.WriteMapNullValue);
            stationService.writeLogInfo("向视觉子系统发送【发送钢板就位信号】发送成功，等待视觉系统申请工件信息（getpart）",stationNoL1,requestData, responseData,map,0,100L);
            return operationResult;
        }else {
//            keyFieldsMap.put("error", operationResult.message);
//            log.error(logService.formatMap("向视觉子系统发送【发送钢板就位信号】失败", stationNoL1, null,keyFieldsMap));
            return operationResult;
        }

    }
}
