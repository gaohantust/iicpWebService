package com.tjpd.matching.ccs.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartTemp;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartTempService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @author hanyubao
 */
@Service
public class ReportSourcePalletUsageService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReportSourcePalletUsageService.class);
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private MatchingPartTempService matchingPartTempService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private ReceiveTaskService taskService;
    /**
     * 4.17.	ATS向LES上报来料托盘使用情况
     * @param completedSourcePallet 已分拣完成的生产任务来料托盘实体（必须）
     */
    public void reportSourcePalletUsage(TaskSourcePallets completedSourcePallet){
        String logStationNo = "XTJK";
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        String taskNo = completedSourcePallet.getTask_no();
        String stationNo3 = completedSourcePallet.getStation_no3();
        String sourcePalletNo = completedSourcePallet.getSource_pallet_no();
        String sourcePalletPositionNo = completedSourcePallet.getSource_pallet_position_no();
        String sourceCcsPalletNo = completedSourcePallet.getSource_ccs_pallet_no();
        if (StringUtils.isNotEmpty(stationNo3)){
            Station stationByNo = stationService.getStationByNo(stationNo3);
            logStationNo = stationByNo.getStationNoL1();
        }
        Tasks tasks = taskService.findByID(taskNo);
        int task_type = tasks.getTask_type();
        keyFieldsMap.put("TASK_TYPE", task_type==1?"配盘":"合盘");
        keyFieldsMap.put("SOURCE_PALLET_NO", sourcePalletNo);
        keyFieldsMap.put("SOURCE_PALLET_POSITION_NO", sourcePalletPositionNo);
        keyFieldsMap.put("SOURCE_CCS_PALLET_NO", sourceCcsPalletNo);
        //（1）获取“ATS向LES上报来料托盘使用情况”接口的URL和状态。根据接口id“6117”，
        // 调用“调取缓存数据通用方法”获取接口URL和状态。如果没有取到接口URL，
        // 记录信息日志“【ATS向LES上报来料托盘使用情况】接口URL为空，不发送”，结束处理。如果状态为“0未启用”，
        // 记录信息日志“【ATS向LES上报来料托盘使用情况】接口未启用，不发送”，结束处理。 todo 该日志暂且不记
        String interfaceUrl = stationService.getInterfaceUrl("6117",logStationNo,true);
        if (StringUtils.isEmpty(interfaceUrl)){
            log.error(logService.formatMap("【ATS向LES上报来料托盘使用情况】接口URL为空或接口未启用，不发送",logStationNo,null,keyFieldsMap));
            return;
        }
        //（2）取得“工厂编号”。从“设备表”查询“设备编码（equipment_code）”为系统参数中“系统代码”参数值的记录，然后取得该记录的“工厂编号”属性值。
        EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code",equipmentInfoService.getParam("sys_code"));
        String factoryId = equipmentInfo.getFactory_no();

        //如果配盘合盘工件实时表和配盘合盘工件临时表中都没有此托盘的数据，不发送，直接返回，结束处理
        List<MatchingPartRealtimes> matchingPartRealtimesList = matchingPartRealtimesService.queryListByTaskNoAndStationNoAndStatus(taskNo, stationNo3, sourcePalletNo,null);
        List<MatchingPartTemp> matchingPartTemps = new ArrayList<>();
        if (matchingPartRealtimesList.isEmpty()){
            matchingPartTemps = matchingPartTempService.queryListByTaskNoAndStationNoAndStatus(taskNo, stationNo3, sourcePalletNo,null);
            if (matchingPartTemps.isEmpty()){
                log.info(logService.formatMap("【ATS向LES上报来料托盘使用情况】该来料托盘有可抓取的工件但无法抓取，不发送",logStationNo,null,keyFieldsMap));
                return;
            }
        }

        //（3）取得当前任务、当前工位、当前来料托盘“码盘成功的工件列表”。
        //从“配盘合盘工件实时表”查询“id”、“工件型号”、“目标托盘位置编号”、“目标托盘中控编号”。
        // 查询条件：“任务编号”为入参“已分拣完成的生产任务来料托盘实体”的“任务编号”属性值，
        // “三级工位编号”为入参“已分拣完成的生产任务来料托盘实体”的“三级工位编号”属性值，
        // “来料托盘编号”为入参“已分拣完成的生产任务来料托盘实体”的“来料托盘编号”属性值，“码盘状态”为“5分拣（码盘）成功”。
        matchingPartRealtimesList = matchingPartRealtimesService.queryListByTaskNoAndStationNoAndStatus(taskNo, stationNo3, sourcePalletNo,5);
        //如果上面查询结果为空，再用同样的查询条件从“配盘合盘工件临时表”查询“码盘成功的工件列表”。

        if (matchingPartRealtimesList.isEmpty()){
            matchingPartTemps = matchingPartTempService.queryListByTaskNoAndStationNoAndStatus(taskNo, stationNo3, sourcePalletNo,5);
            //（4）如果“码盘成功的工件列表”中没有数据，则记录信息日志“【ATS向LES上报来料托盘使用情况】该来料托盘有可抓取的工件但无法抓取，不发送”，结束处理。
            if (matchingPartTemps.isEmpty()){
                log.info(logService.formatMap("【ATS向LES上报来料托盘使用情况】该来料托盘有可抓取的工件但无法抓取，不发送",logStationNo,null,keyFieldsMap));
                return;
            }
        }
        //（5）根据“工厂编号”、入参“已分拣完成的生产任务来料托盘实体”、“码盘成功的工件列表”，组织“ATS向LES上报来料托盘使用情况”的接口报文发送给LES系统。
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpRequestBody iicpRequestBody = new IicpRequestBody();
        iicpRequestBody.setRequest_code(UUIDGenerator.getUUID());
        iicpRequestBody.setRequest_name("ATS向LES上报来料托盘使用情况");
        iicpRequestBody.setRequest_time(sdf.format(new Date()));
        iicpRequestBody.setFactoryId(factoryId);
        iicpRequestBody.setStationNo1(logStationNo);
        iicpRequestBody.setRESEND_URL(interfaceUrl);
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
        iicpRequestBody.setCLEAR_URL(sendURL);
        iicpRequestBody.setRESEND_URL(interfaceUrl);
        JSONObject requestData = new JSONObject();
        requestData.put("source_pallet_position_no",sourcePalletPositionNo);
        requestData.put("source_ccs_pallet_no",sourceCcsPalletNo);
        requestData.put("task_no",taskNo);
        JSONArray palletized_parts = new JSONArray();
        if (matchingPartRealtimesList.isEmpty()){
            for (MatchingPartTemp matchingPartRealtimes : matchingPartTemps) {
                String partModel = matchingPartRealtimes.getPart_model();
                if (partModel.contains("$$")){
                    partModel = partModel.split("\\$\\$")[0];
                }
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("id",matchingPartRealtimes.getId());
                jsonObject.put("part_model",partModel);
                jsonObject.put("target_pallet_position_no",matchingPartRealtimes.getTarget_pallet_position_no());
                jsonObject.put("target_ccs_pallet_no",matchingPartRealtimes.getTarget_ccs_pallet_no());
                palletized_parts.add(jsonObject);
            }
            matchingPartTempService.updateIsUsedByTaskNoAndSourcePalletNo(taskNo,sourcePalletNo,null,"2");
        }else{
            for (MatchingPartRealtimes matchingPartRealtimes : matchingPartRealtimesList) {
                String partModel = matchingPartRealtimes.getPart_model();
                if (partModel.contains("$$")){
                    partModel = partModel.split("\\$\\$")[0];
                }
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("id",matchingPartRealtimes.getId());
                jsonObject.put("part_model",partModel);
                jsonObject.put("target_pallet_position_no",matchingPartRealtimes.getTarget_pallet_position_no());
                jsonObject.put("target_ccs_pallet_no",matchingPartRealtimes.getTarget_ccs_pallet_no());
                palletized_parts.add(jsonObject);
            }
            matchingPartRealtimesService.updateIsUsedByTaskNoAndSourcePalletNo(taskNo,sourcePalletNo,null,"2");
        }
        requestData.put("palletized_parts",palletized_parts);
        iicpRequestBody.setRequest_data(requestData);
//        Map<String, Object> returnMap = null;
        String requestStr = JSON.toJSONString(iicpRequestBody);
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        try {
//            returnMap = PostUtil.sendPost(interfaceUrl, iicpRequestBody);
            iicpResponseBody = sendFailureMessagesService.sendMESReportPost(interfaceUrl, iicpRequestBody, "6117");
        } catch (Exception e) {
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_time(StringUtils.getStringValue(System.currentTimeMillis()));
            iicpResponseBody.setResponse_data("【ATS向LES上报来料托盘使用情况】通信失败");
            iicpResponseBody.setRequest_code(iicpRequestBody.getRequest_code());
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("【ATS向LES上报来料托盘使用情况】通信失败",logStationNo,requestStr+JSON.toJSONString(iicpResponseBody),keyFieldsMap));
            sendFailureMessagesService.addFailuerMessage(ID,61,JSON.toJSONString(iicpRequestBody),new Date(),interfaceUrl,"6117",1,0,null,"",logStationNo,keyFieldsMap);

            throw new RuntimeException(e);
        }
        //（6）如果给LES系统发送报文失败，将发送报文内容插入到“发送失败报文记录表”一分钟尝试一次，无限尝试；
        // 记录日志“【ATS向LES上报来料托盘使用情况】通信失败。否则，记录成功日志“【ATS向LES上报来料托盘使用情况】请求成功”。



        String code = iicpResponseBody.getResponse_result()+"";
        if ("0".equals(code)){
            log.info(logService.formatMap("【ATS向LES上报来料托盘使用情况】发送成功",logStationNo,requestStr+JSON.toJSONString(iicpResponseBody),keyFieldsMap));
        }else {
            keyFieldsMap.put("ERROR",iicpResponseBody.getResponse_data());
            log.error(logService.formatMap("【ATS向LES上报来料托盘使用情况】通信失败",logStationNo,requestStr+JSON.toJSONString(iicpResponseBody),keyFieldsMap));
            sendFailureMessagesService.addFailuerMessage(ID,61,JSON.toJSONString(iicpRequestBody),new Date(),interfaceUrl,"6117",1,0,null,"",logStationNo,keyFieldsMap);
        }
    }
}
