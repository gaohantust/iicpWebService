package com.tjpd.matching.ccs.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartTempService;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.service.NotifySteelArriveCacheStationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RequestTakeAwayPalletService {
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;
    @Autowired
    private MatchingPartRealtimesService realtimesService;
    @Autowired
    private MatchingPartTempService matchingPartTempService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;

    //打印日志相关------------------------开始
    protected final static Logger log = LoggerFactory.getLogger(NotifySteelArriveCacheStationService.class);
    private LogService logService = new LogService();


    //打印日志相关------------------------结束

    /**
     * @param palletNo 托盘编号
     * @param tasks 生产任务实体
     */
    /**
     * /**
     * @author maohaiyang
     * @date 2023/11/08
     * ATS向LES申请拉走托盘
     */
    public void requestTakeAwayPallet(String palletNo,Tasks tasks) {

        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        //---托盘基础信息实体
        PalletBasic palletBasic = palletBasicService.findByID(palletNo);
        StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId",palletBasic.getPallet_position_id());
        String station_no3 = stationPalletRelation.getStationId();
        Station stationByNoL3 = stationService.getStationByNo(station_no3);
        String logStationNo = stationByNoL3.getStationNoL1();
        String taskNo = "";
        int taskType = 999;
        if(tasks != null){
            taskNo = tasks.getTask_no();
            taskType = tasks.getTask_type();
            if (StringUtils.isNotEmpty(taskNo)){
                keyFieldsMap.put("TASK_NO",taskNo);
            }
        }
        if (StringUtils.isNotEmpty(station_no3)) {
            if (null != stationByNoL3) {
                String stationShortName = stationByNoL3.getStationShortName();
                keyFieldsMap.put("STATION_NO3", station_no3+","+stationShortName);
            }
        }
        String uuid = UUIDGenerator.getUUID();
        keyFieldsMap.put("REQUEST_ID", uuid);
        if (null != palletBasic) {
            String pallet_position_id = palletBasic.getPallet_position_id();
            PalletPosition palletPosition = palletPositionService.findByID(pallet_position_id);
            if (null != palletPosition) {
                keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_id + "," + palletPosition.getPallet_short_name());
//                int palletState = palletPosition.getPallet_state();
//                String standardStatus = dictionaryService.replace("standard_status", palletState + "");
//                String pallet_state_str = dictionaryService.replace("pallet_state", palletBasic.getStatus()+"");
//                String detailForKeyMap = "托盘就绪前的状态["+standardStatus+"]"+",托盘就绪前的就绪状态[" + pallet_state_str + "] ";
//                keyFieldsMap.put("DETAIL",detailForKeyMap);
                String detail = palletPositionService.getPalletDetailPre(pallet_position_id);
                String palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_id,keyFieldsMap,detail);
                keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);
            }
            String pallet_type_id = palletBasic.getPallet_type_id();
            PalletType palletType = palletTypeService.findByID(pallet_type_id);
            if (null != palletType) {
                keyFieldsMap.put("PALLET_SIZE_TYPE", palletType.getSize_type_name());
            }
            keyFieldsMap.put("CCS_PALLET_NO",palletBasic.getCcs_pallet_no());
            keyFieldsMap.put("PALLET_USAGE",palletBasic.getPallet_usage()==1?"来料托盘":"目标托盘");
            if(taskType == 1 && palletBasic.getPallet_usage()==2){
                keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
            }
        }

        if (StringUtils.isNotEmpty(palletNo)) {
            keyFieldsMap.put("PALLET_NO",palletNo);
        }
        IicpRequestBody iicpRequestBody = new IicpRequestBody();
        iicpRequestBody.setRequest_code(uuid);
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
        iicpRequestBody.setCLEAR_URL(sendURL);
        // 根据接口id“”，调用“调取缓存数据通用方法”获取URL。
        String interfaceUrl = palletBasicService.getInterfaceUrl("6108",logStationNo,true);
        iicpRequestBody.setRESEND_URL(interfaceUrl);
        if (StringUtils.isEmpty(interfaceUrl)) {
            keyFieldsMap.put("DETAIL", "请配置中控接口地址");
            //（1）如果没有取到接口URL，记录日志“【ATS向LES申请拉走托盘】接口URL为空”，结束处理。
            String msg = "【ATS向LES申请拉走托盘】接口URL为空或接口未启用，不发送";
            log.error(logService.formatMap(msg, logStationNo,"" ,keyFieldsMap));
            return ;
        }


        // 组装“request_data”。调用组装拉走托盘数据方法
        JSONArray take_away_pallets = returnTakeAwayPalletData(palletNo, tasks,keyFieldsMap,logStationNo);
        JSONObject request_data = new JSONObject();
        iicpRequestBody.setRequest_name("ATS向LES申请拉走托盘");
        EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code",stationService.getParam("sys_code"));
        String factoryId = equipmentInfo.getFactory_no();
        iicpRequestBody.setFactoryId(factoryId);
        request_data.put("take_away_pallets",take_away_pallets);
        iicpRequestBody.setRequest_data(request_data);
        String jsonString = JSON.toJSONString(iicpRequestBody, SerializerFeature.WriteMapNullValue);
        try {
            // (3)根据该接口的请求参数组装报文并发送给中控子系统
            Map<String, Object> sendPost = PostUtil.sendPost(interfaceUrl, iicpRequestBody);
            // （4）如果给中控子系统发送报文失败，记录日志“【ATS向LES申请拉走托盘】发送失败”，
            // 将发送报文内容插入到“发送失败报文记录表”。否则，记录日志“【ATS向LES申请拉走托盘】发送成功”。
            String status = StringUtils.getStringValue(sendPost.get("status"));
            if("200".equals(status)){
                String responseStr = sendPost.get("response").toString();
                JSONObject response = JSONObject.parseObject(responseStr);
                int response_result = response.getIntValue("response_result");
                if(0 == response_result){
                    String msg = "【ATS向LES申请拉走托盘】发送成功";
                    keyFieldsMap.put("MODULE", "托盘记录");
                    log.info(logService.formatMap(msg, logStationNo, jsonString + responseStr, keyFieldsMap));

                }else{
                    String msg = "【ATS向LES申请拉走托盘】通信失败";
                    // //keyFieldsMap.put("DETAIL", "请配置中控接口地址");
                    log.error(logService.formatMap(msg, logStationNo, jsonString + responseStr, keyFieldsMap));
                    Date date = new Date();
                    sendFailureMessagesService.addFailuerMessage(ID,61, StringUtils.getStringValue(request_data),date,interfaceUrl,"6108",1,0,palletBasic.getCcs_pallet_no(),"",logStationNo,keyFieldsMap);
                }
            }else{
                String msg = "【ATS向LES申请拉走托盘】通信失败";
                //keyFieldsMap.put("DETAIL", "请配置中控接口地址");
                log.error(logService.formatMap(msg, logStationNo, jsonString , keyFieldsMap));
                Date date = new Date();
                sendFailureMessagesService.addFailuerMessage(ID,61, StringUtils.getStringValue(request_data),date,interfaceUrl,"6108",1,0,palletBasic.getCcs_pallet_no(),"",logStationNo,keyFieldsMap);
            }
            palletBasic.setStatus(8);
            palletBasicService.update(palletBasic);
        } catch (Exception e) {
            String msg = "【ATS向LES申请拉走托盘】业务处理异常";
            log.error(logService.formatMap(msg, logStationNo, jsonString, keyFieldsMap));
            stationService.writeLogInfo("【ATS向LES申请拉走托盘】业务处理异常",logStationNo,jsonString,"",keyFieldsMap,2,20l,e);

            e.printStackTrace();
        }
    }

    /**
     * @author maohaiyang
     * @desc 4.8.1.组装拉走托盘数据
     * @param palletNo 托盘位置编号
     * @param tasks 生产任务实体
     * @return JsonArray（ATS向LES申请拉走托盘接口中的需要拉走的的托盘列表结构）
     */
    public JSONArray returnTakeAwayPalletData(String palletNo, Tasks tasks,LinkedHashMap<String, Object> keyFieldsMap,String logStationNo) {
        //(1)定义变量“需要拉走的的托盘”takeAwayPalletJsonObject。
        JSONObject takeAwayPalletJsonObject = new JSONObject();
        //---托盘基础信息实体
        PalletBasic palletBasic = palletBasicService.findByID(palletNo);
        if (null == palletBasic) {
            String msg = "【ATS向LES申请拉走托盘】该托盘位置不存在托盘”";
            log.error(logService.format(msg, logStationNo, "", keyFieldsMap));
            return new JSONArray();
        }
        // 定义变量“托盘中的工件列表”palletized_parts。
        JSONArray palletized_parts = new JSONArray();
        int pallet_usage = palletBasic.getPallet_usage();
        String pallet_no = palletBasic.getPallet_no();
        if (1 == pallet_usage) {
            //来料托盘
            //来料托盘工件型号详情表  查询查询工件型号 part_model、图形码内容 graph_code_content、
            // 明码内容 plain_code_content、上一次工件总数量 last_palletized_qty

            //得到“来料托盘工件型号列表”
            List<Map<String, Object>> sourcePalletPartModelList = sourcePalletPartModelDetailService.findRelativeByPalletNo(pallet_no);
            if (!sourcePalletPartModelList.isEmpty()) {
                for (Map<String, Object> map : sourcePalletPartModelList) {
                    //获取“当前记录的上一次工件总数量”
                    int last_palletized_qty = Integer.valueOf(map.get("last_palletized_qty").toString());
                    //B.获取当前记录的图形码内容graph_code_content，如果不为空转换为数组。
                    Object graph = map.get("graph_code_content");
                    String[] graph_code_content = null;
                    if (graph != null) {
                        //B.如果不为空转换为数组。
                        graph_code_content = graph.toString().split(",");
                    }
                    //C.获取当前记录的明码内容plain_code_content，如果不为空转换为数组。
                    Object plain_code = map.get("plain_code_content");
                    String[] plain_code_content = null;
                    if (plain_code != null) {
                        plain_code_content = plain_code.toString().split(",");
                    }
                    //向“托盘中的工件列表”palletized_parts循环插入“当前记录的上一次工件总数量”条记录
                    for (int i = 0; i < last_palletized_qty; i++) {
                        JSONObject jsonObject = new JSONObject();

                        jsonObject.put("part_model", map.get("part_model").toString());
                        //D.如果“当前记录的上一次工件总数量”大于图形码内容数组长度，则超出的记录图形码内容设置为空。明码内容同理。
                        if (i < graph_code_content.length) {
                            jsonObject.put("graph_code_content", graph_code_content[i]);
                        } else {
                            jsonObject.put("graph_code_content", "");
                        }
                        if (i < plain_code_content.length) {
                            jsonObject.put("plain_code_content", plain_code_content[i]);
                        }
                        jsonObject.put("source_ccs_pallet_no","");
                        palletized_parts.add(jsonObject);
                    }
                }
            }

        }
        if (2 == pallet_usage) {
            //目标托盘
            //配盘合盘工件临时表----------工件型号 part_model、图形码内容 graph_code_content、明码内容 plain_code_content
            int status = 5; //5分拣（码盘状态）成功
            List<Map<String, Object>> palletPartRealtimeListTemp = matchingPartTempService.findByTPNAndMatchStatus(pallet_no, status);
            List<Map<String, Object>> palletPartRealtimeList = realtimesService.findByTPNAndMatchStatus(pallet_no, status);
            palletPartRealtimeList.addAll(palletPartRealtimeListTemp);
            //将每条数据插入到“托盘中的工件列表”palletized_parts。
            if (!palletPartRealtimeList.isEmpty()) {
                for (Map<String, Object> map : palletPartRealtimeList) {
                    JSONObject jsonObject = new JSONObject();
                    //B.获取当前记录的图形码内容graph_code_content，如果不为空转换为数组。
                    Object graph = map.get("graph_code_content");
                    String graph_code_content = "";
                    if (graph != null) {
                        //B.如果不为空转换为数组。
                        graph_code_content = graph.toString();
                    }
                    //C.获取当前记录的明码内容plain_code_content，如果不为空转换为数组。
                    Object plain_code = map.get("plain_code_content");
                    String plain_code_content = "";
                    if (plain_code != null) {
                        plain_code_content = plain_code.toString();
                    }
                    String source_ccs_pallet_no = StringUtils.getStringValue(map.get("source_ccs_pallet_no"));
                    String partModel = StringUtils.getStringValue(map.get("part_model"));
                    if (partModel.contains("$$")){
                        partModel = partModel.split("\\$\\$")[0];
                    }
                    jsonObject.put("part_model", partModel);
                    jsonObject.put("graph_code_content",graph_code_content);
                    jsonObject.put("plain_code_content",plain_code_content);
                    jsonObject.put("source_ccs_pallet_no",source_ccs_pallet_no);
                    palletized_parts.add(jsonObject);
                }
            }
        }
        //（5）根据“ATS向LES申请拉走托盘”接口的数据组织返回值
        takeAwayPalletJsonObject.put("pallet_position_no", palletBasic.getPallet_position_id());
        takeAwayPalletJsonObject.put("pallet_no", palletBasic.getCcs_pallet_no());
        takeAwayPalletJsonObject.put("pallet_usage", palletBasic.getPallet_usage());

        //④　任务编号task_no等于入参“生产任务实体”的任务编号。来料托盘该属性可以为空。
        if(tasks != null &&  palletBasic.getPallet_usage() == 2){
            takeAwayPalletJsonObject.put("task_no", tasks.getTask_no());
            int task_status = tasks.getTask_status();
            if (3 == task_status || 98 == task_status || 99 == task_status) {
                //⑤　则将“当前任务是否完成”（task_finished）设为true，否则设为false。
                takeAwayPalletJsonObject.put("task_finished", true);
            }
            else {
                takeAwayPalletJsonObject.put("task_finished", false);
            }
        }else{
            takeAwayPalletJsonObject.put("task_no", "");
            takeAwayPalletJsonObject.put("task_finished", false);
        }

        takeAwayPalletJsonObject.put("palletized_parts", palletized_parts);
        JSONArray takeAwayPalletJsonArray = new JSONArray();
        takeAwayPalletJsonArray.add(takeAwayPalletJsonObject);
        return takeAwayPalletJsonArray;
    }
}
