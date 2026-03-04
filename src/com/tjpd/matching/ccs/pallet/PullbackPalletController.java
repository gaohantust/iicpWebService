package com.tjpd.matching.ccs.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallettransport.service.RequestPalletTransportService;
import com.tjpd.matching.errorcode.CcsErrorCode;
import com.tjpd.matching.pallettransportrecording.domain.PalletTransportRecording;
import com.tjpd.matching.pallettransportrecording.service.PalletTransportRecordingService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/matching/ccs/pallet")
public class PullbackPalletController {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(PullbackPalletController.class);
    private final LogService logService = new LogService();
    @Autowired
    private PalletTransportRecordingService palletTransportRecordingService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private RequestPalletTransportService requestPalletTransportService;

    /**
     *4.15.LES向ATS发送目标托盘从人工区拉回
     * */
    @RequestMapping("/pullbackPalletFromManualArea.do")
    @ResponseBody
    public IicpResponseBody pullbackPalletFromManualArea(@RequestBody IicpRequestBody iicpRequestBody){

        //日志
        String logStationNo = "XTJK";
        Map<String, Object> keyFieldsMap = new HashMap<>();
        keyFieldsMap.put("REQUEST_ID",iicpRequestBody.getRequest_code());
        String logMsg = "已收到，即将尝试从人工区拉回";
        String requestBodyStr = JSON.toJSONString(iicpRequestBody, SerializerFeature.WriteMapNullValue);

        //（1）定义返回值变量IicpResponseBody responseBody。
        // 给返回值变量属性赋初始值：request_code等于入参requestBody中的request_code；response_time等于当前时间。
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        Date now = new Date();
        String nowStr = simpleDateFormat.format(now);

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(iicpRequestBody.getRequest_code());
        iicpResponseBody.setResponse_time(nowStr);

        try {
            //（2）将入参“requestBody”的request_data属性值转换为jsonObject。
            String requestDataStr = JSON.toJSONString(iicpRequestBody.getRequest_data(), SerializerFeature.WriteMapNullValue);
            JSONObject requestBodyJsonObject = JSONObject.parseObject(requestDataStr);

            //（3）取得“中控托盘编号”。从jsonObject中取得“中控托盘编号（ccs_pallet_no）”属性值。
            String ccsPalletNo = requestBodyJsonObject.getString("ccs_pallet_no");
            keyFieldsMap.put("ccs_pallet_no",ccsPalletNo);

            //（4）取得“托盘转运记录实体”。从“托盘转运记录表”查询数据，查询条件：“托盘中控编号”为上一步取得的“中控托盘编号”。
            PalletTransportRecording palletTransportRecording = palletTransportRecordingService.findByField("ccs_pallet_no",ccsPalletNo);

            //（5）如果“托盘转运记录实体”为空：记录错误日志“【LES向ATS发送目标托盘从人工区拉回】没有中控托盘编号的转运记录”；
            // 将返回值变量responseBody中response_result属性赋值为“41501”、response_data属性赋值为“没有中控托盘编号的转运记录”；
            // 使用返回值变量responseBody响应LES，结束处理。
            if(palletTransportRecording == null){
                logMsg = "【LES向ATS发送目标托盘从人工区拉回】没有中控托盘编号的转运记录";
                iicpResponseBody.setResponse_result(CcsErrorCode.LES_SEND_PALLET_FROM_ARTIFICIAL_TO_ATS_NO_RECORDING);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg,logStationNo,requestBodyStr+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                return iicpResponseBody;
            }
            keyFieldsMap.put("task_no",palletTransportRecording.getTask_no());
            keyFieldsMap.put("pallet_no",palletTransportRecording.getPallet_no());
            keyFieldsMap.put("from_station_no2",palletTransportRecording.getFrom_station_no2());
            keyFieldsMap.put("to_station_no2",palletTransportRecording.getTo_station_no2());
            keyFieldsMap.put("pallet_position_no",palletTransportRecording.getPallet_position_no());
            keyFieldsMap.put("status",palletTransportRecording.getStatus());

            //（6）如果“托盘转运记录实体”的“托盘转运状态”不为“6人工工位转运中”：
            // 记录错误日志“【LES向ATS发送目标托盘从人工区拉回】托盘转运记录的状态不为[6人工工位转运中]，不能从人工区拉回”；
            // 将返回值变量responseBody中response_result属性赋值为“41502”、response_data属性赋值为“托盘转运记录的状态不为[6人工工位转运中]，不能从人工区拉回”；
            // 使用返回值变量responseBody响应LES，结束处理。
            if(palletTransportRecording.getStatus() != 6){
                logMsg = "【LES向ATS发送目标托盘从人工区拉回】托盘转运记录的状态不为[6人工工位转运中]，不能从人工区拉回";
                iicpResponseBody.setResponse_result(CcsErrorCode.LES_SEND_PALLET_FROM_ARTIFICIAL_TO_ATS_ERROR_STATUS);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg,logStationNo,requestBodyStr+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                return iicpResponseBody;
            }

            //（7）取得“生产任务实体”。
            // 从“生产任务表”查询数据，查询条件：“目标托盘中控编号”为上面取得的“中控托盘编号”。
            // 如果“生产任务实体”为空：记录错误日志“【LES向ATS发送目标托盘从人工区拉回】没有中控托盘编号的生产任务，不能从人工区拉回”；
            // 将返回值变量responseBody中response_result属性赋值为“41503”、response_data属性赋值为“没有中控托盘编号的生产任务，不能从人工区拉回”；
            // 使用返回值变量responseBody响应LES，结束处理。
            Tasks tasks = receiveTaskService.findByField("task_no",palletTransportRecording.getTask_no());
            if(tasks == null){
                logMsg = "【LES向ATS发送目标托盘从人工区拉回】没有中控托盘编号的生产任务，不能从人工区拉回";
                iicpResponseBody.setResponse_result(CcsErrorCode.LES_SEND_PALLET_FROM_ARTIFICIAL_TO_ATS_NO_TASK);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg,logStationNo,requestBodyStr+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                return iicpResponseBody;
            }

            //（8）将返回值变量responseBody中response_result属性赋值为“0”、response_data属性赋值为“已收到，即将尝试从人工区拉回”；使用返回值变量responseBody响应LES。
            iicpResponseBody.setResponse_result(0);
            iicpResponseBody.setResponse_data(logMsg);

            //（9）新启动一个线程，异步调用“ATS向LES申请托盘转运”接口。接口入参赋值如下：
            //转运类型：5目标托盘从人工区转运到配盘合盘区。
            //生产任务实体：上面取得的“生产任务实体”。
            //目标托盘中控编号：上面取得的“中控托盘编号”。
            //托盘转运记录实体：上面取得的“托盘转运记录实体”。
            Thread thread = new Thread(()->{
                log.debug(logService.formatMap("【LES向ATS发送目标托盘从人工区拉回】-【调用ATS向LES申请托盘转运】", logStationNo,"", null));
                requestPalletTransportService.reqPalletTransport(5,tasks,ccsPalletNo,palletTransportRecording);
            });
            thread.start();
            return iicpResponseBody;
        }catch (Exception e){
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            logMsg = "【LES向ATS发送目标托盘从人工区拉回】处理异常";
            iicpResponseBody.setResponse_result(CcsErrorCode.LES_SEND_PALLET_FROM_ARTIFICIAL_TO_ATS_EXCEPTION);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg,logStationNo,requestBodyStr+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
            e.printStackTrace();
            return iicpResponseBody;
        }
    }

}
