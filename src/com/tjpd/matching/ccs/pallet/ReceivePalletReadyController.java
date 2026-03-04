package com.tjpd.matching.ccs.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.mysql.cj.util.LogUtils;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.matching.ccs.schedue.ReceiveNewTaskService;
import com.tjpd.matching.ccs.schedue.ReceivePalletReadyService;
import com.tjpd.matching.errorcode.CcsErrorCode;
import com.tjpd.matching.pallettransportrecording.domain.PalletTransportRecording;
import com.tjpd.matching.pallettransportrecording.service.PalletTransportRecordingService;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.matching.sourcepalletpartmodeldetail.domain.SourcePalletPartModelDetail;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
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

/**
 * @author hanyubao
 */
@Controller
@RequestMapping("/matching/ccs/pallet")
public class ReceivePalletReadyController {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceivePalletReadyController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletTransportRecordingService palletTransportRecordingService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private ReceivePalletReadyService receivePalletReadyService;
    @Autowired
    private LogUtil logUtil;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private ReceiveTaskService receiveTaskService;

    /**
     * LES向ATS发送托盘就绪
     * @param requestBody
     * @return
     */
    @RequestMapping("/receivePalletReady.do")
    @ResponseBody
    public IicpResponseBody receivePalletReady(@RequestBody IicpRequestBody requestBody){
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String stationNameL1 = "XTJK";
        //（1）定义返回值变量responseBody，给返回值变量属性赋初始值：request_code等于入参中的request_code；response_time等于当前时间。
        IicpResponseBody responseBody = new IicpResponseBody();

        Date date = new Date();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-DD HH:mm:ss");
        String time = simpleDateFormat.format(date);

        try{
            String jsonString = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue);
            String request_code = requestBody.getRequest_code();
            responseBody.setRequest_code(request_code);
            responseBody.setResponse_time(time);
            keyFieldsMap.put("REQUEST_ID",request_code);

            //（2）将入参“requestBody”的request_data属性值转换为jsonObject。
            JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(requestBody.getRequest_data()));

            if (jsonObject == null) {
                //responseBody.setResponse_result(4702);
                responseBody.setResponse_data("【LES向ATS发送托盘就绪】请求数据（request_data）不能为空");
                responseBody.setResponse_result(1);
                log.error(logService.formatMap("【LES向ATS发送托盘就绪】请求数据（request_data）不能为空", stationNameL1, jsonString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            }
        //（3）获取就绪托盘列表pallets。从前面步骤转换后的jsonObject中获取。遍历“就绪托盘列表”（pallets）进行数据验证：
            JSONArray pallets = jsonObject.getJSONArray("pallets");
            if (pallets != null && pallets.size() > 0) {
                for (int i = 0; i < pallets.size(); i++) {
                    JSONObject palletJsonObject = pallets.getJSONObject(i);
                    String pallet_position_no = palletJsonObject.getString("pallet_position_no");
                    String pallet_usage = palletJsonObject.getString("pallet_usage");
                    if (StringUtils.isNotEmpty(pallet_position_no)) {
                        StationPalletRelation palletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_position_no);
                        if (null != palletRelation) {
                            String stationId = palletRelation.getStationId();
                            Station stationByNo = stationService.getStationByNo(stationId);
                            if (null != stationByNo) {
                                stationNameL1 = stationByNo.getStationNoL1();
                                String stationShortName = stationByNo.getStationShortName();
                                keyFieldsMap.put("STATION_NO3", stationId + ", " + stationShortName);
                            }
                        }
                        PalletPosition palletPosition = palletPositionService.findByID(pallet_position_no);
                        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
                        if (null != palletPosition) {
                            String pallet_short_name = palletPosition.getPallet_short_name();
                            keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no + ", " + pallet_short_name);
                            //----------------------------------------------------------------
                            int palletState = palletPosition.getPallet_state();
                            String standardStatus = dictionaryService.replace("standard_status", palletState + "");
                            String pallet_state_str = "";
                            if (null != palletBasic) {
                                pallet_state_str = dictionaryService.replace("pallet_state", palletBasic.getStatus() + "");
                                keyFieldsMap.put("PALLET_NO", palletBasic.getPallet_no());
                            }
                            String detailForKeyMap = "托盘就绪前的状态["+standardStatus+"]"+",托盘就绪前的就绪状态[" + pallet_state_str + "]";
                            keyFieldsMap.put("DETAIL",detailForKeyMap);
                            keyFieldsMap.put("PALLET_DETAIL", palletPositionService.getPalletDetail2(palletPosition.getId(), keyFieldsMap,detailForKeyMap));
                            //----------------------------------------------------------------
                        }
                    }
                    String pallet_no = palletJsonObject.getString("pallet_no");
                    if (StringUtils.isNotEmpty(pallet_no)) {
                        keyFieldsMap.put("CCS_PALLET_NO", palletJsonObject.getString("pallet_no"));
                    }

                    if (StringUtils.isNotEmpty(pallet_usage)) {
                        int pallet_usageInt = palletJsonObject.getInteger("pallet_usage");
                        String usageName = "";
                        if (pallet_usageInt == 0) {
                            usageName = "分拣系统托盘";
                        } else {
                            usageName = pallet_usageInt == 1 ? "来料托盘" : "目标托盘";
                        }
                        keyFieldsMap.put("PALLET_USAGE", usageName);
                    }
                    String pallet_size_type = palletJsonObject.getString("pallet_size_type");
                    if (StringUtils.isNotEmpty(pallet_size_type)) {
                        PalletType palletType = palletTypeService.findByField("size_type_no", palletJsonObject.getString("pallet_size_type"));
                        if (null != palletType)
                            keyFieldsMap.put("PALLET_SIZE_TYPE", palletType.getSize_type_name());
                    }

                    /**
                     * 判断托盘位置编号pallet_position_no是否为空。如果为空，打印错误日志“【LES向ATS发送托盘就绪】托盘位置编号pallet_position_no不能为空”，
                     * 给“返回值变量”（responseBody）属性赋值：response_result等于4701；response_data与日志打印内容相同，返回responseBody。
                     */
                    if (StringUtils.isEmpty(pallet_position_no)) {
                        responseBody.setResponse_result(4701);
                        responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘位置编号（pallet_position_no）不能为空");
                        log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘位置编号（pallet_position_no）不能为空", stationNameL1, jsonString + JSON.toJSONString(responseBody), keyFieldsMap));
                        return responseBody;
                    }
                    //①　判断中控托盘编号pallet_no是否为空。
                    if (StringUtils.isEmpty(pallet_no)) {
                        responseBody.setResponse_result(4702);
                        responseBody.setResponse_data("【LES向ATS发送托盘就绪】中控托盘编号（pallet_no）不能为空");
                        log.error(logService.formatMap("【LES向ATS发送托盘就绪】中控托盘编号（pallet_no）不能为空", stationNameL1, jsonString + JSON.toJSONString(responseBody), keyFieldsMap));
                        return responseBody;
                    }
                    /**
                     * ③　判断托盘尺寸类型pallet_size_type是否为空。如果为空，打印错误日志“【LES向ATS发送托盘就绪】托盘尺寸类型pallet_size_type不能为空”，
                     * 给“返回值变量”（responseBody）属性赋值：response_result等于4703；response_data与日志打印内容相同，返回responseBody。
                     */
                    if(StringUtils.isEmpty(pallet_size_type)){
                        responseBody.setResponse_result(4703);
                        responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘尺寸类型pallet_size_type不能为空");
                        log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘尺寸类型pallet_size_type不能为空", stationNameL1, jsonString + JSON.toJSONString(responseBody), keyFieldsMap));
                        return responseBody;
                    }

                    //②　判断托盘用途pallet_usage是否为空。
                    if (StringUtils.isEmpty(pallet_usage)) {
                        responseBody.setResponse_result(4704);
                        responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘用途（pallet_usage）不能为空");
                        log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘用途（pallet_usage）不能为空", stationNameL1, jsonString + JSON.toJSONString(responseBody), keyFieldsMap));
                        return responseBody;
                    }
                    /**
                     * ⑤　获取“托盘基础信息实体”。根据前面步骤获取的托盘位置编号pallet_position_no，在托盘基础信息表（PALLET_BASIC）中查询，
                     * 获取托盘基础信息实体palletBasic。如果托盘基础信息实体palletBasic为空，
                     * 打印错误日志“【LES向ATS发送托盘就绪】托盘位置编号（pallet_position_no）对应的托盘基础信息不存在”。
                     * 给“返回值变量”（responseBody）属性赋值：response_result等于4705；response_data与日志打印内容相同，返回responseBody。
                     */
                    PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
                    if (palletBasic==null){
                        responseBody.setResponse_result(4705);
                        responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘位置编号（pallet_position_no）对应的托盘基础信息不存在");
                        log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘位置编号（pallet_position_no）对应的托盘基础信息不存在", stationNameL1, jsonString+JSON.toJSONString(responseBody), keyFieldsMap));
                        return responseBody;
                    }
//                    StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_position_no);
//                    if (stationPalletRelation == null) {
//                        responseBody.setResponse_result(4705);
//                        responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘位置编号（pallet_position_no）不存在");
//                        log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘位置编号（pallet_position_no）不存在", stationNameL1, jsonString+JSON.toJSONString(responseBody), keyFieldsMap));
//                        return responseBody;
//                    }

                    //③　获取托盘转运记录palletTransportRecording。
                    /**
                     * ⑥　获取“托盘转运记录实体”palletTransportRecording。
                     * 如果“托盘用途”pallet_usage为“2目标托盘”，通过“转入工位托盘位置编号”从“托盘转运记录表”查询。
                     */
                    PalletTransportRecording palletTransportRecording = null;
                    if ("2".equals(pallet_usage)) {
                        palletTransportRecording = palletTransportRecordingService.findByField("pallet_position_no", pallet_position_no);
                    }
                    //④　如果托盘用途pallet_usage为1来料托盘或者托盘转运记录为空
                    /**
                     * ⑦　如果“托盘转运记录实体”为空，
                     * 调用“呼叫的托盘就绪”方法，否则调用“从其他工位转运的目标托盘就绪”方法，返回调用方法的返回值。
                     */
                    if (palletTransportRecording == null) {
                        IicpResponseBody res = receiveCallPalletReady(palletJsonObject, stationNameL1, keyFieldsMap, requestBody);
                        res.setRequest_code(request_code);
                        return res;
                    } else {
                        IicpResponseBody res = receiveTransportPalletReady(palletJsonObject,palletBasic,palletTransportRecording,stationNameL1, keyFieldsMap, requestBody);
                        res.setRequest_code(request_code);
                        return res;
                    }
                }
            }

            responseBody.setResponse_result(0);
            responseBody.setResponse_data("【LES向ATS发送托盘就绪】成功");
            keyFieldsMap.put("MODULE","托盘记录");
            log.info(logService.formatMap("【LES向ATS发送托盘就绪】成功",stationNameL1,jsonString+JSON.toJSONString(responseBody),keyFieldsMap));
            return responseBody;
        }catch (Exception e){
//            e.printStackTrace();
            //String log_station, Exception e, String logMsg,Integer response_result,
            // Map<String, Object> log_map, String requestLogString, IicpResponseBody responseBody
            responseBody.setResponse_data("【LES向ATS发送托盘就绪】出现异常");
            responseBody.setResponse_result(CcsErrorCode.LES_REQUEST_CALL_PALLET_READY_TO_ATS_FAILED);
            String reqStr = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue);
            logUtil.logException(stationNameL1, e, "【LES向ATS发送托盘就绪】出现异常", 1, keyFieldsMap, reqStr, responseBody);
            //log.error(logService.formatMap("【LES向ATS发送托盘就绪】出现异常",stationNameL1,jsonString+JSON.toJSONString(responseBody),keyFieldsMap));
            return responseBody;
        }
    }

    /**
     * 呼叫的托盘就绪
     * @param pallet
     * @return
     */
    public IicpResponseBody receiveCallPalletReady(JSONObject pallet,String stationNameL1,LinkedHashMap<String, Object> keyFieldsMap,IicpRequestBody requestBody){
        String toJSONString = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue);

        //（1）定义返回值变量responseBody，给返回值变量属性赋初始值：request_code等于入参中的request_code；response_time等于当前时间。
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setRequest_code(requestBody.getRequest_code());
        Date date = new Date();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-DD HH:mm:ss");
        String time = simpleDateFormat.format(date);
        responseBody.setResponse_time(time);

        String pallet_position_no = pallet.getString("pallet_position_no");

        //（2）判断托盘位置编号pallet_position_no是否为空。
        if (StringUtils.isEmpty(pallet_position_no)){
            responseBody.setResponse_result(4701);
            responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘位置编号（pallet_position_no）不能为空");
            String jsonString = JSON.toJSONString(responseBody);
            log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘位置编号（pallet_position_no）不能为空",stationNameL1,toJSONString+jsonString,keyFieldsMap));

            return responseBody;
        }
        //（3）判断托盘尺寸类型pallet_size_type是否为空。
        String pallet_size_type = pallet.getString("pallet_size_type");
        if (StringUtils.isEmpty(pallet_size_type)){
            responseBody.setResponse_result(4703);
            responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘尺寸类型（pallet_size_type）不能为空");
            String jsonString = JSON.toJSONString(responseBody);
            log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘尺寸类型（pallet_size_type）不能为空",stationNameL1,toJSONString+jsonString,keyFieldsMap));
            return responseBody;
        }
        //（4）验证托盘位置编号pallet_position_no是否就绪。
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
        //（5）如果托盘基础信息palletBasic为空
        if (palletBasic == null){
            responseBody.setResponse_result(4707);
            responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘位置不是已呼叫状态");
            String jsonString = JSON.toJSONString(responseBody);
            log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘位置不是已呼叫状态",stationNameL1,toJSONString+jsonString,keyFieldsMap));
            return responseBody;
        }else {
            //（6）如果托盘基础信息palletBasic为不为空
            int status = palletBasic.getStatus();
            if (status != -2){
                responseBody.setResponse_result(4707);
                responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘位置不是已呼叫状态");
                String jsonString = JSON.toJSONString(responseBody);
                log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘位置不是已呼叫状态",stationNameL1,toJSONString+jsonString,keyFieldsMap));
                return responseBody;
            }
        }
        String ccs_pallet_no = pallet.getString("pallet_no");
        if (StringUtils.isEmpty(ccs_pallet_no)){
            responseBody.setResponse_result(4712);
            responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘尺寸类型（pallet_size_type）不能为空");
            String jsonString = JSON.toJSONString(responseBody);
            log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘尺寸类型（pallet_size_type）不能为空",stationNameL1,toJSONString+jsonString,keyFieldsMap));
            return responseBody;
        }
        //（7）如果入参获取的“中控托盘编号”与“托盘基础信息实体”的中控托盘编号不一致
        if (StringUtils.isNotEmpty(palletBasic.getCcs_pallet_no())){
            if (!ccs_pallet_no.equals(palletBasic.getCcs_pallet_no())) {
                responseBody.setResponse_result(4709);
                responseBody.setResponse_data("【LES向ATS发送托盘就绪】中控托盘编号不是已呼叫的中控托盘编号");
                String jsonString = JSON.toJSONString(responseBody);
                log.error(logService.formatMap("【LES向ATS发送托盘就绪】中控托盘编号不是已呼叫的中控托盘编号", stationNameL1, toJSONString + jsonString, keyFieldsMap));
                return responseBody;
            }
        }
        //（8）如果入参获取的“托盘尺寸类型”与“托盘基础信息实体”的托盘尺寸类型不一致
        if (!pallet_size_type.equals(palletBasic.getPallet_type_id())) {
            responseBody.setResponse_result(4710);
            responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘尺寸类型不是已呼叫的托盘尺寸类型");
            String jsonString = JSON.toJSONString(responseBody);
            log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘尺寸类型不是已呼叫的托盘尺寸类型",stationNameL1,toJSONString+jsonString,keyFieldsMap));
            return responseBody;
        }
        Integer pallet_usage = pallet.getInteger("pallet_usage");
        //（9）如果入参获取的“托盘用途”与“托盘基础信息实体”的托盘用途不一致
        if (pallet_usage!= palletBasic.getPallet_usage()) {
            responseBody.setResponse_result(4711);
            responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘用途不是已呼叫的托盘用途");
            String jsonString = JSON.toJSONString(responseBody);
            log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘用途不是已呼叫的托盘用途",stationNameL1,toJSONString+jsonString,keyFieldsMap));
            return responseBody;
        }

        //（10）如果托盘用途pallet_usage为1来料托盘

        JSONArray partlist = pallet.getJSONArray("partlist");
        if (pallet_usage==1 && (partlist == null || partlist.size() == 0)){
            responseBody.setResponse_result(4708);
            responseBody.setResponse_data("【LES向ATS发送托盘就绪】来料托盘工件列表（partlist）不能为空");
            String jsonString = JSON.toJSONString(responseBody);
            log.error(logService.formatMap("【LES向ATS发送托盘就绪】来料托盘工件列表（partlist）不能为空",stationNameL1,toJSONString+jsonString,keyFieldsMap));
            return responseBody;
        }else if (pallet_usage==1){
            //①　定义变量“来料托盘工件型号详情集合”
            Map<String, SourcePalletPartModelDetail> sourcePalletPartModelDetailMap = new HashMap<>();
            //②　遍历入参中的“工件列表”（partlist），对于每一个工件part执行以下逻辑：
            if(partlist != null && !partlist.isEmpty()){
                for (int i=0;i<partlist.size();i++) {
                    //③　获取工件型号、明码内容、图形码内容。
                    JSONObject partJsonObject = partlist.getJSONObject(i);
                    String part_model = partJsonObject.getString("part_model");//工件型号（同物料编码）
                    String plain_code_content = partJsonObject.getString("plain_code_content");//明码内容
                    String graph_code_content = partJsonObject.getString("graph_code_content");//图形码内容
                    //④　如果获取的工件型号在来料托盘工件型号详情集合sourcePalletPartModelDetailMap中，则更新工件型号对应的SourcePalletPartModelDetail实体：
                    if (sourcePalletPartModelDetailMap.containsKey(part_model)){
                        SourcePalletPartModelDetail sourcePalletPartModelDetail = sourcePalletPartModelDetailMap.get(part_model);
                        if (sourcePalletPartModelDetail != null){
                            //	如果图形码内容不为空，图形码内容=SourcePalletPartModelDetail实体的图形码内容+“,”+获取的图形码内容。
                            if (sourcePalletPartModelDetail.getGraph_code_content() != null){
                                sourcePalletPartModelDetail.setGraph_code_content(sourcePalletPartModelDetail.getGraph_code_content()+","+graph_code_content);
                            }
                            //	如果明码内容不为空，明码内容=SourcePalletPartModelDetail实体的明码内容+“,”+获取的明码内容。
                            if (sourcePalletPartModelDetail.getPlain_code_content()!=null){
                                sourcePalletPartModelDetail.setPlain_code_content(sourcePalletPartModelDetail.getPlain_code_content()+","+plain_code_content);
                            }
                        }
                        //	初始工件总数量属性增加1。
                        sourcePalletPartModelDetail.setPalletized_qty(sourcePalletPartModelDetail.getPalletized_qty()+1);
                        //	上一次工件总数量属性增加1。
                        sourcePalletPartModelDetail.setLast_palletized_qty(sourcePalletPartModelDetail.getLast_palletized_qty()+1);

                        sourcePalletPartModelDetailMap.put(part_model,sourcePalletPartModelDetail);
                    }else {
                        //⑤　如果获取的工件型号不在来料托盘工件型号详情集合partModelDetailMap中，创建变量SourcePalletPartModelDetail实体并赋初始值
                        SourcePalletPartModelDetail sourcePalletPartModelDetail = new SourcePalletPartModelDetail();
                        sourcePalletPartModelDetail.setPallet_no(palletBasic.getPallet_no());
                        sourcePalletPartModelDetail.setPart_model(part_model);
                        sourcePalletPartModelDetail.setPalletized_qty(1);
                        sourcePalletPartModelDetail.setLast_palletized_qty(1);
                        sourcePalletPartModelDetail.setGraph_code_content(graph_code_content);
                        sourcePalletPartModelDetail.setPlain_code_content(plain_code_content);
                        //⑥　将组装好的SourcePalletPartModelDetail实体添加到变量“来料托盘工件型号详情集合”（sourcePalletPartModelDetailMap）中。
                        sourcePalletPartModelDetailMap.put(part_model,sourcePalletPartModelDetail);
                    }
                }
                //（11）遍历变量“来料托盘工件型号详情集合”（sourcePalletPartModelDetailMap），将来料托盘工件型号详情添加到“来料托盘工件型号详情表”中。
                for (Map.Entry<String, SourcePalletPartModelDetail> entry : sourcePalletPartModelDetailMap.entrySet()) {
                    SourcePalletPartModelDetail data = entry.getValue();
                    sourcePalletPartModelDetailService.save(data);
                }
            }
        }
        //（12）更新托盘基础信息表就绪状态为1已就绪。
        palletBasicService.updateStatusByPalletNo(palletBasic.getPallet_no(),1,ccs_pallet_no);
        // （13）如果入参中托盘用途等于1来料托盘，更新“生产任务来料托盘表”的来料托盘执行状态为0未执行，
        // 更新条件：来料托盘位置编号等于前面步骤获取的“托盘基础信息实体”palletBasic的托盘位置编号。
        if (pallet_usage==1){
            taskSourcePalletsService.updBySourcePalletPositionNo(palletBasic.getPallet_position_id(),0,ccs_pallet_no);
        }
        //（14）如果入参中托盘用途等于2目标托盘，更新“生产任务目标托盘表”的目标托盘执行状态为0未执行，
        // 更新条件：目标托盘位置编号等于前面步骤获取的“托盘基础信息实体”palletBasic的托盘位置编号。
        if (pallet_usage==2){
            taskTargetPalletsService.updBySourcePalletPositionNo(palletBasic.getPallet_position_id(),0,ccs_pallet_no,0);
        }
        //（15）异步调用“收到托盘就绪后处理”公共方法。
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    //Thread.sleep(1000);
                    //（12）调用“任务调度”公共方法。====>异步调用“收到托盘就绪后处理”公共方法
                    log.debug(logService.formatMap("LES向ATS发送托盘就绪方法中调用收到托盘就绪后处理方法",stationNameL1,null,null));
                    receivePalletReadyService.processAfterReceivePalletReady(pallet_position_no, pallet_usage);
                }catch (Exception e){
                    log.debug(logService.formatMap("调用收到托盘就绪后处理方法时出错", stationNameL1,null,keyFieldsMap));
                    e.printStackTrace();
                }
            }
        }).start();
        //（16）记录成功日志“【LES向ATS发送托盘就绪】接收成功”，给“返回值变量”（responseBody）属性赋值：response_result等于0；response_data与日志打印内容相同，返回responseBody。
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("【LES向ATS发送托盘就绪】接收成功");
        String jsonString = JSON.toJSONString(responseBody);
        keyFieldsMap.put("MODULE", "托盘记录");
        if (pallet_usage==2){
            keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
        }
        log.info(logService.formatMap("【LES向ATS发送托盘就绪】接收成功",stationNameL1,toJSONString+jsonString,keyFieldsMap));
        //（17）返回responseBody。
        return responseBody;
    }

    /**
     * 从其他工位转运的目标托盘就绪
     * 就绪托盘JSON对象（必须）：JSONObject pallet
     * 托盘基础信息实体（必须）：PalletBasic palletBasic
     * 托盘转运记录实体（必须）：PalletTransportRecording palletTransportRecording
     * @param pallet
     * @param palletBasic
     * @param palletTransportRecording
     * @return
     */
    public IicpResponseBody receiveTransportPalletReady(JSONObject pallet,PalletBasic palletBasic,PalletTransportRecording palletTransportRecording,String stationNameL1,LinkedHashMap<String, Object> keyFieldsMap,IicpRequestBody requestBody){
        String toJSONString = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue);
        /**
         * （1）定义返回值变量responseBody，给返回值变量属性赋初始值
         * ：request_code等于入参JSONObject pallet中的request_code；response_time等于当前时间。
         */
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setRequest_code(requestBody.getRequest_code());
        responseBody.setResponse_time(DateUtils.getDate2());
        /**
         * （2）验证托盘位置的就绪状态。如果托盘基础信息palletBasic的“就绪状态status”属性值不为“0未就绪”，
         * 打印错误日志“【LES向ATS发送托盘就绪】转运的托盘位置不是未就绪状态”，
         * 给“返回值变量”（responseBody）属性赋值：response_result等于4712；response_data与日志打印内容相同，返回responseBody。
         */
        Integer status = palletBasic.getStatus();
        if (status!=0){
            responseBody.setResponse_result(4712);
            responseBody.setResponse_data("LES向ATS发送托盘就绪】转运的托盘位置不是未就绪状态");
            String jsonString = JSON.toJSONString(responseBody);
            log.error(logService.formatMap("LES向ATS发送托盘就绪】转运的托盘位置不是未就绪状态",stationNameL1,toJSONString+jsonString,keyFieldsMap));
            return responseBody;
        }
        /**
         * （3）如果入参JSONObject pallet获取的“中控托盘编号”与“托盘基础信息实体”的中控托盘编号不一致，
         * 打印日志“【LES向ATS发送托盘就绪】中控托盘编号不是转运的中控托盘编号”，
         * 给“返回值变量”（responseBody）属性赋值：response_result等于4713；response_data与日志打印内容相同，返回responseBody。
         */
        String palletNo = pallet.getString("pallet_no");
        String ccsPalletNo = palletBasic.getCcs_pallet_no();
        if (!ccsPalletNo.equals(palletNo)){
            responseBody.setResponse_result(4713);
            responseBody.setResponse_data("【LES向ATS发送托盘就绪】中控托盘编号不是转运的中控托盘编号");
            String jsonString = JSON.toJSONString(responseBody);
            log.error(logService.formatMap("【LES向ATS发送托盘就绪】中控托盘编号不是转运的中控托盘编号",stationNameL1,toJSONString+jsonString,keyFieldsMap));
            return responseBody;
        }
        /**
         * （4）如果入参获取的“托盘尺寸类型”与“托盘基础信息实体”的托盘尺寸类型不一致，
         * 打印日志“【LES向ATS发送托盘就绪】托盘尺寸类型不是转运的托盘尺寸类型”，
         * 给“返回值变量”（responseBody）属性赋值：response_result等于4714；response_data与日志打印内容相同，返回responseBody。
         */
        String pallet_size_type = pallet.getString("pallet_size_type");
        String pallet_type_id = palletBasic.getPallet_type_id();
        if (!pallet_type_id.equals(pallet_size_type)){
            responseBody.setResponse_result(4714);
            responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘尺寸类型不是转运的托盘尺寸类型");
            String jsonString = JSON.toJSONString(responseBody);
            log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘尺寸类型不是转运的托盘尺寸类型",stationNameL1,toJSONString+jsonString,keyFieldsMap));
            return responseBody;
        }
        /**
         * （5）如果入参获取的“托盘用途”与“托盘基础信息实体”的托盘用途不一致，
         * 打印日志“【LES向ATS发送托盘就绪】托盘用途不是转运的托盘用途”，给“返回值变量”
         * （responseBody）属性赋值：response_result等于4715；response_data与日志打印内容相同，返回responseBody。
         */
        Integer palletUsage = pallet.getInteger("pallet_usage");
        Integer pallet_usage = palletBasic.getPallet_usage();
        if (palletUsage!=pallet_usage){
            responseBody.setResponse_result(4715);
            responseBody.setResponse_data("【LES向ATS发送托盘就绪】托盘用途不是转运的托盘用途");
            String jsonString = JSON.toJSONString(responseBody);
            log.error(logService.formatMap("【LES向ATS发送托盘就绪】托盘用途不是转运的托盘用途",stationNameL1,toJSONString+jsonString,keyFieldsMap));
            return responseBody;
        }
        /**
         * 更新“托盘基础信息表”的就绪状态为“1已就绪”。更新条件：主键id为“托盘基础信息实体”的主键id。
         */
        palletBasic.setStatus(1);
        palletBasicService.update(palletBasic);
        /**
         * （7）更新生产任务记录。更新“生产任务表”的“二级工位编号”为入参“托盘转运记录实体”的“转入二级工位编号”属性值、
         * “三级工位编号”为空。更新条件：“生产任务编号”为入参“托盘转运记录实体”的“生产任务编号”属性值。
         */
        String task_no = palletTransportRecording.getTask_no();
        Tasks task = receiveTaskService.findByField("task_no", task_no);
        task.setStation_no(palletTransportRecording.getTo_station_no2());
        task.setStation_no3(palletTransportRecording.getTo_station_no3());
        receiveTaskService.update(task);
        /**
         * （8）更新生产任务目标托盘记录。
         * 更新“生产任务目标托盘表”的“目标托盘位置编号”为入参“托盘转运记录实体”的“转入工位托盘位置编号”属性值、
         * “二级工位编号”为入参“托盘转运记录实体”的“转入二级工位编号”属性值、“三级工位编号”为空、
         * “目标托盘执行状态”为“0未执行（已就绪）”。更新条件：“目标托盘编号”为入参“托盘转运记录实体”的“托盘编号”属性值。
         */
        TaskTargetPallets taskTargetPallets = taskTargetPalletsService.findByField("target_pallet_no", palletTransportRecording.getPallet_no());
        taskTargetPallets.setTarget_pallet_position_no(palletTransportRecording.getPallet_position_no());
        taskTargetPallets.setStation_no2(palletTransportRecording.getTo_station_no2());
        taskTargetPallets.setStation_no3(palletTransportRecording.getTo_station_no3());
        taskTargetPallets.setTarget_pallet_status(0);
        taskTargetPalletsService.update(taskTargetPallets);
        /**
         * （9）删除托盘转运记录。从“托盘转运记录表”中删除记录，删除条件：id为入参“托盘转运记录实体”的“id”属性值。
         */
        palletTransportRecordingService.delete(palletTransportRecording.getId());
        /**
         * （10）异步调用“收到托盘已就绪信号后处理”公共方法。
         */
        String pallet_position_no = pallet.getString("pallet_position_no");
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    //Thread.sleep(1000);
                    //（12）调用“任务调度”公共方法。====>异步调用“收到托盘就绪后处理”公共方法
                    log.debug(logService.formatMap("从其他工位转运的目标托盘就绪方法中调用收到托盘就绪后处理方法",stationNameL1,null,null));
                    receivePalletReadyService.processAfterReceivePalletReady(pallet_position_no, pallet_usage);
                }catch (Exception e){
                    log.debug(logService.formatMap("调用收到托盘就绪后处理方法时出错", stationNameL1,null,keyFieldsMap));
                    e.printStackTrace();
                }
            }
        }).start();

        /**
         * （11）记录成功日志“【LES向ATS发送托盘就绪】接收成功”，
         * 给“返回值变量”（responseBody）属性赋值：response_result等于0；response_data与日志打印内容相同，返回responseBody。
         */
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("【LES向ATS发送托盘就绪】接收成功");
        String jsonString = JSON.toJSONString(responseBody);
        log.info(logService.formatMap("【LES向ATS发送托盘就绪】接收成功",stationNameL1,toJSONString+jsonString,keyFieldsMap));
        return responseBody;
    }
}
