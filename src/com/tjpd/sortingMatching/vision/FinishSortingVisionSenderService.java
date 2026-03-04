package com.tjpd.sortingMatching.vision;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.param.data_interface.domain.DataInterfaceParam;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 9.29.8.发送结束分拣钢板信号发送器实现类
 */
@Service("FinishSortingVisionSenderService")
public class FinishSortingVisionSenderService extends DefaultVisionSenderService{
    protected final static Logger log = LoggerFactory.getLogger(FinishSortingVisionSenderService.class);
    private LogService logService = new LogService();
    @Autowired
    private StationService stationService;

    @Override
    public OperationResult send(Station station3, String destDir, String jsonFileName, JSONObject jsonContent, String business_key, Map<String, Object> keyFieldsMap) {
        OperationResult operationResult = new OperationResult(0,"成功");
        //(1)记录info级别日志“向视觉子系统发送【发送结束分拣钢板】开始处理”。
        String stationNoL1 = station3.getStationNoL1();
        keyFieldsMap.put("STATION_NO2",station3.getParentId());
        jsonContent.put("station_no2",station3.getParentId());
        String requestData = JSON.toJSONString(jsonContent, SerializerFeature.WriteMapNullValue);
//        log.info(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】开始处理", stationNoL1, null,keyFieldsMap));
        //(2)获取“数据接口实体”。根据编号“2107”调用“getInterfaceData”方法从“数据接口参数表”获取数据。
        String interfaceData = stationService.getInterfaceData("2107");
        DataInterfaceParam dataInterfaceParam = JSON.parseObject(interfaceData, DataInterfaceParam.class);

        //(3)如果“数据接口实体”为空或者状态不为“已启用”或者“当前环境接口URL”为空，则提示错误日志“向视觉子系统发送【发送结束分拣钢板】数据接口参数不存在、当前环境接口URL为空或者状态未启用”，详情信息为“数据接口编号为2107”，结束处理。
        String productionEnvironment = stationService.getParam("production_environment");
        if (dataInterfaceParam == null || dataInterfaceParam.getStatus() != 1 ||("1".equals(productionEnvironment) && StringUtils.isEmpty(dataInterfaceParam.getProdUrl())|| ("0".equals(productionEnvironment)&&StringUtils.isEmpty(dataInterfaceParam.getDevUrl())))) {
            log.error(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】数据接口参数不存在、当前环境接口URL为空或者状态未启用", stationNoL1, JSON.toJSONString(jsonContent),keyFieldsMap));
            return new OperationResult(5,"接口已禁用");
        }
        String visionInterfaceType = stationService.getParam("vision_interface_type");
        if("1".equals(visionInterfaceType)){
            operationResult = sendVisionReportPost("2107",destDir,jsonContent,station3,business_key,keyFieldsMap);
        }else{
            Map<String, Object> map = new HashMap<>();
            map.put("DETAIL","共享文件夹目录为["+destDir+"]");
            log.debug(logService.formatMap("正在向视觉系统发送数据报文", stationNoL1, "", map));
            //(4)发送报文。调用“写报文和图片文件”方法，入参为：入参的三级工位实体、入参目标目录、入参的json文件名称、入参的json文件内容、空字符串。
            operationResult = writeFile(station3, destDir, jsonFileName, jsonContent, "", dataInterfaceParam,keyFieldsMap,business_key);
        }
        //如果返回值“OperationResult”的code为0，则记录info日志“向视觉子系统发送【发送结束分拣钢板】完成处理”。
        if (operationResult.getCode() == 0) {
            String responseData = JSON.toJSONString(operationResult.getResponse(), SerializerFeature.WriteMapNullValue);
            if(operationResult.getResponse()==null){
                responseData = "";
            }
            log.info(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】发送成功，等待视觉返回安全信号", stationNoL1, JSON.toJSONString(jsonContent)+responseData,keyFieldsMap));
            return operationResult;
        }else {
//            keyFieldsMap.put("error", operationResult.getMessage());
//            log.error(logService.formatMap("向视觉子系统发送【发送结束分拣钢板】失败", stationNoL1, null,keyFieldsMap));
            return operationResult;
        }
    }
}
