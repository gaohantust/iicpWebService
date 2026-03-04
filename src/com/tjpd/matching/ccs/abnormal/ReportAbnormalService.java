package com.tjpd.matching.ccs.abnormal;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallet.RequestTakeAwayPalletService;
import com.tjpd.matching.ccs.pallettransport.service.RequestPalletTransportService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * @author hanyubao
 */
@Service
public class ReportAbnormalService extends BaseService<BusinessEntity> {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReportAbnormalService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private RequestPalletTransportService requestPalletTransportService;
    @Autowired
    private RequestTakeAwayPalletService requestTakeAwayPalletService;

    /**
     * 4.10.	ATS向LES上报异常信息
     *
     * @param jsonObject
     * @return int code （0发送成功；1获取URL失败；2发送失败）
     */
    public int reportAbnormal(JSONObject jsonObject) {
        try {
            HashMap<String, Object> keyFieldsMap = new HashMap<>();
            IicpRequestBody iicpRequestBody = new IicpRequestBody();
            JSONObject request_data = new JSONObject();
            String logStationNo = "XTJK";
            String request_code = jsonObject.getString("request_code");
            JSONObject requestData = jsonObject.getJSONObject("request_data");
            String error_message = requestData.getString("error_message");
            JSONArray part_models = requestData.getJSONArray("part_models");
            String part_model = requestData.getString("part_model");
            String ccs_pallet_no = requestData.getString("ccs_pallet_no");
            String pallet_no = requestData.getString("pallet_no");
            String station_no2 = requestData.getString("station_no2");
            String station_no3 = requestData.getString("station_no3");
            int error_code = requestData.getInteger("error_code");
            String pallet_position_no = requestData.getString("pallet_position_no");
            String task_no = requestData.getString("task_no");
            int target_place = requestData.getInteger("target_place");

            Station station3 = stationService.getStationByNo(station_no3);
            if (station3 != null) {
                logStationNo = station3.getStationNoL1();
            }
            PalletBasic palletBasic = palletBasicService.findByField("pallet_no", pallet_no);
            if (palletBasic != null){
                Integer pallet_usage = palletBasic.getPallet_usage();
                keyFieldsMap.put("PALLET_USAGE",pallet_usage == 1?"来料托盘" : "目标托盘");
                keyFieldsMap.put("PALLET_NO",palletBasic.getPallet_no());
            }

            keyFieldsMap.put("TASK_NO",task_no);
            keyFieldsMap.put("STATION_NO2",station_no2);
            keyFieldsMap.put("STATION_NO3",station_no3);
            keyFieldsMap.put("PALLET_POSITION_NO",pallet_position_no);
            keyFieldsMap.put("CCS_PALLET_NO",ccs_pallet_no);

            //（1）托盘转运处理。如果入参jsonObject中“建议托盘目标区域”属性值不为“0无建议区域”，执行以下逻辑：
            if(0 != target_place){
                //①　取得“托盘基础信息实体”。
                // 根据入参jsonObject中“托盘位置编号”和“中控托盘编号”属性值，从“托盘基础信息表”中查询数据。
                // 如果没有取到数据，记录错误日志“【ATS向LES上报异常信息】没有取到异常托盘基础信息。托盘位置编号为<托盘位置编号>，中控托盘编号为<中控托盘编号>”。返回”2发送失败“，结束处理。
                if(palletBasic == null){
                    log.error(logService.formatMap("【ATS向LES上报异常信息】没有取到异常托盘基础信息", logStationNo, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                    return 2;
                }

                //②　取得“生产任务实体”。
                // 从“生产任务表”中查询数据。查询条件：“目标托盘中控编号”为入参jsonObject中“中控托盘编号”属性值；
                // 如果“二级工位编号”不为空，“二级工位编号”为入参jsonObject中“二级工位编号”属性值；
                // 如果“三级工位编号”不为空，“三级工位编号”为入参jsonObject中“机器人或桁架工位编号”属性值。
                Tasks tasks = receiveTaskService.findByField("task_no",task_no);

                //③　取得“生产任务目标托盘实体”。
                // 从“生产任务目标托盘表”查询数据，查询条件：“目标托盘编号”为“托盘基础信息实体”的“托盘编号”属性值，“任务编号”为入参“生产任务实体”的“任务编号”属性值。
                TaskTargetPallets taskTargetPallets = taskTargetPalletsService.findByField("target_pallet_no",palletBasic.getPallet_no());

                //如果入参jsonObject中“建议托盘目标区域”属性值为“1拉到人工区域”并且“托盘基础信息实体”的“托盘用途”属性值为“2目标托盘”，
                // 根据“转运类型”（值为“3目标托盘从当前配盘合盘区转运到人工区”）、生产任务实体、“托盘基础信息实体”的“中控托盘编号”、“托盘转运记录实体（值为null）”调用“ATS向LES申请托盘转运”接口方法；否则：
                //A.更新托盘基础信息状态。更新“托盘基础信息表”的“（就绪）状态”为“8待拉走”，更新条件：ID为“托盘基础信息实体”的ID属性值。
                //B.根据“生产任务实体”、“托盘基础信息实体”的“托盘编号”属性值调用“ATS向LES申请拉走托盘”接口方法。
                if(1 == target_place && palletBasic.getPallet_usage() == 2){
                    log.debug(logService.formatMap("【ATS向LES上报异常信息】-【调用ATS向LES申请托盘转运】", logStationNo,"", null));
                    requestPalletTransportService.reqPalletTransport(3,tasks,palletBasic.getCcs_pallet_no(),null);
                }else{
                    palletBasicService.updateStatus(palletBasic.getPallet_position_id(),8);
                    log.debug(logService.formatMap("【ATS向LES上报异常信息】-【ATS向LES申请拉走托盘】", logStationNo,"", null));
                    requestTakeAwayPalletService.requestTakeAwayPallet(palletBasic.getPallet_no(), tasks);
                }
            }

            //（1）定义变量 int code = 0;
            int code = 0;
            //（2） 获取“ATS向LES上报异常信息”接口的URL。根据接口id“6110 ”，
            // 调用“调取缓存数据通用方法”获取URL。如果没有取到接口URL，返回“1获取URL失败”，记录警告日志“【ATS向LES上报异常信息】获取URL失败。”，结束处理。
            String interfaceUrl = this.getInterfaceUrl("6110",logStationNo,true);
            if (interfaceUrl == null || "".equals(interfaceUrl)) {
                log.error(logService.formatMap("【ATS向LES上报异常信息】失败URL为空或接口未启用，不发送", logStationNo, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return 1;
            }
            //（3）取得“工厂编号”factoryId。即系统参数中“系统代码”参数值。
            EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code",getParam("sys_code"));
            String factoryId = equipmentInfo.getFactory_no();
            //（4）取得“源系统简称”source_system。即“ATS”。
            String source_system = getParam("sys_code");
            //（5）取得“异常描述”desc。即入参JSONObject中“error_message”。
            //（6）“故障地点”tion_uloc、“诊断信息”dias_desc都为空字符串。
            //（7）根据“工厂编号”、“源系统简称”、“异常描述”、“故障地点”、“诊断信息”、入参JSONObject组织报文发送给lES系统。
            iicpRequestBody.setRequest_code(request_code);
            iicpRequestBody.setRequest_name("ATS向LES上报异常信息");
            iicpRequestBody.setRequest_time(String.valueOf(System.currentTimeMillis()));
            iicpRequestBody.setFactoryId(factoryId);
            request_data.put("task_no", task_no);
            request_data.put("station_no2", station_no2);
            request_data.put("station_no3", station_no3);
            request_data.put("pallet_position_no", pallet_position_no);
            request_data.put("ccs_pallet_no", ccs_pallet_no);
            request_data.put("part_model", part_model);
            request_data.put("error_code", error_code);
            request_data.put("target_place", target_place);
            request_data.put("source_system", source_system);
            request_data.put("desc", error_message);
            request_data.put("tion_uloc", "");
            request_data.put("dias_desc", "");
            request_data.put("part_models", part_models);
            iicpRequestBody.setRequest_data(request_data);
            String localIPAndPort = PostUtil.getLocalIPAndPort();
            String ID = UUIDGenerator.getUUID();
            String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
            iicpRequestBody.setCLEAR_URL(sendURL);
            iicpRequestBody.setRESEND_URL(interfaceUrl);
            String iicpReqJsonStr = JSON.toJSONString(iicpRequestBody, SerializerFeature.WriteMapNullValue);
            //（8）如果给中控子系统发送报文失败，继续尝试2次，如果最终结果为失败，
            // 将发送报文内容插入到“发送失败报文记录表”。记录日志“【ATS向LES上报异常信息】发送失败。”，返回“2发送失败”，结束方法。
            Map<String, Object> returnMap = null;
            JSONObject response = null;
            try {
                returnMap = PostUtil.sendPost("6110",interfaceUrl, iicpReqJsonStr);
                response = JSONObject.parseObject(returnMap.get("response").toString());
                String response_result = response.getString("response_result");
                String status = StringUtils.getStringValue(returnMap.get("status"));
                if ("200".equals(status) && response_result.equals("0")){
                }else {
                    log.error(logService.formatMap("【ATS向LES上报异常信息】通信失败", logStationNo, iicpReqJsonStr + response, keyFieldsMap));
                    sendFailureMessagesService.addFailuerMessage(ID,61, iicpReqJsonStr,new Date(),interfaceUrl,"6110",1,0,"","",logStationNo,keyFieldsMap);
                    return 2;
                }
            } catch (Exception e) {
                e.printStackTrace();
                keyFieldsMap.put("ERROR", e.getMessage());
                log.error(logService.formatMap("【ATS向LES上报异常信息】出现异常1", logStationNo, iicpReqJsonStr, keyFieldsMap));

            }
            //（9）记录日志“【ATS向LES上报异常信息】发送成功。”返回“0发送成功”。
            String[] value = new String[2];
            value[0]="分拣码盘记录";
            value[1]="托盘记录";
            keyFieldsMap.put("MODULE", value);
            log.info(logService.formatMap("【ATS向LES上报异常信息】发送成功", logStationNo, iicpReqJsonStr + response, keyFieldsMap));
            return code;
        } catch (Exception e) {
            e.printStackTrace();
            HashMap<String, Object> hashMap = new HashMap<>();
            hashMap.put("ERROR", e.getMessage());
            log.error(logService.formatMap("【ATS向LES上报异常信息】出现异常2", "XTJK", JSON.toJSONString(jsonObject,SerializerFeature.WriteMapNullValue), hashMap));
            return 2;
        }
    }

    @Override
    public BaseDao<BusinessEntity> getDao() {
        return null;
    }
}
