package com.tjpd.matching.ccs.casingdrawing;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.errorcode.CcsErrorCode;
import com.tjpd.matching.structureparts.domain.StructureParts;
import com.tjpd.matching.structureparts.service.StructurePartsService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;

import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Service
public class ReceiveCasingDrawingService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveCasingDrawingService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private StructurePartsService structurePartsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;

    /**
     * request_code	String	Y	请求码
     * request_name	String	Y	请求名称
     * request_time	DateTime	Y	请求时间戳
     * factoryId	String	Y	工厂编号
     * request_data	JSON Object	Y	请求数据
     * 	structure_model	String	Y	结构件型号
     * 	total_layers	Int	Y	总层数
     * 	casing_form	int	Y	图纸形式 1每层排版图相同 2每层排版图不同
     * 	layer_number	Int	Y	层号，从1开始
     * 	casing_url	String	Y	当前层结构件排版图下载路径
     * 	stake_height	Double	Y	工桩高度 没有工桩为0
     * 	part_models	JSON Object Array	Y	图纸的工件型号列表
     * 		part_model	String	Y	工件型号
     * 		part_model_qty	Int	Y	工件型号数量
     * request_code	string	Y	返回请求GUID
     * response_time	string	Y	应答时间
     * response_result	String	Y	返回代码
     * response_data	string	Y	返回消息或异常描述
     * @param jsonObject
     */
    public IicpResponseBody process(JSONObject jsonObject){
        String jsonValue = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        String logStationNo = "TZJX";
        IicpResponseBody responseBody = new IicpResponseBody();
        Map<String, Object> keyFieldsMap = new HashMap<>();
        JSONObject jsonMessage = new JSONObject();
        JSONObject request_data = jsonObject.getJSONObject("request_data");
        JSONArray part_models = request_data.getJSONArray("part_models");
        String casing_url = request_data.getString("casing_url");

        Double stake_height = request_data.getDouble("stake_height") == null ? 0 : request_data.getDouble("stake_height");
        //（1）根据入参组织报文：
        String requestId = jsonObject.getString("request_code");//①　“requestId”为入参jsonObject中request_code
        keyFieldsMap.put("REQUEST_ID",requestId);
        Date date = new Date();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String time = dateFormat.format(date);
        responseBody.setResponse_time(time);
        responseBody.setRequest_code(requestId);
        boolean autoSorting = true;//②　“是否自动分拣钢板”（autoSorting）为默认值“true自动分拣”
        //③　“打码处理方式”（codingMode）为“2在工件图中解析打码矩形框位置”
        int codingMode = 2;
        //④　“钢板顺时针旋转角度”（steelDegrees）为“0”
        int steelDegrees = 0;
        //⑤　“调用接口图纸来源”（source）为“200合盘图纸”
        int source = 200;
        //⑥　“工件信息列表是否工件型号级别”（partModelLevel）为“true”
        boolean partModelLevel = true;
        //⑦　套料图型号为：
        //如果入参jsonObject中的“图纸形式”为“1每层排版图相同”，套料图型号：入参jsonObject中的“结构件型号”+“$$00”。
        //如果入参jsonObject中的“图纸形式”为“2每层排版图不同”，套料图型号：入参jsonObject中的“结构件型号” + “$$” + 入参jsonObject中的“层号”（2位数字，不足2位前面补零）。
        Integer casing_form = request_data.getInteger("casing_form");//图纸形式
        if (casing_form == null){
            responseBody.setResponse_result(CcsErrorCode.LES_SEND_COMBINE_TO_ATS_CASING_FORM_EMPTY);
            responseBody.setResponse_data("图纸形式(casing_form)不能为空");
            log.error(logService.formatMap("【LES向ATS发送合盘结构件信息】图纸形式(casing_form)不能为空",logStationNo, jsonValue+JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            return responseBody;
        }
        if (casing_form != 1 && casing_form != 2) {
            responseBody.setResponse_result(CcsErrorCode.LES_SEND_COMBINE_TO_ATS_CASING_FORM_IS1OR2);
            responseBody.setResponse_data("图纸形式(casing_form)只能是1或2");
            log.error(logService.formatMap("【LES向ATS发送合盘结构件信息】图纸形式(casing_form)只能是1或2",logStationNo, jsonValue+JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            return responseBody;
        }
        String structure_model = request_data.getString("structure_model");//结构件
        keyFieldsMap.put("structure_model",structure_model);

        String totalLayer = request_data.getString("total_layers");
        if(StringUtils.isEmpty(totalLayer)){
            responseBody.setResponse_result(CcsErrorCode.LES_SEND_COMBINE_TO_ATS_TOTAL_LAYERS_EMPTY);
            responseBody.setResponse_data("总层数(total_layers)不能为空");
            log.error(logService.formatMap("【LES向ATS发送合盘结构件信息】总层数(total_layers)不能为空",logStationNo, jsonValue+JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            return responseBody;
        }
        boolean totalLayerIsInt = StringUtils.isIntegerValue(totalLayer);
        if(!totalLayerIsInt){
            responseBody.setResponse_result(CcsErrorCode.LES_SEND_COMBINE_TO_ATS_TOTAL_LAYERS_ISNUM);
            responseBody.setResponse_data("总层数(total_layers)应为大于0的正整数");
            log.error(logService.formatMap("【LES向ATS发送合盘结构件信息】总层数(total_layers)应为大于0的正整数",logStationNo, jsonValue+JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            return responseBody;
        }
        Integer total_layers = StringUtils.getIntegerValue(totalLayer);
        if (total_layers == null || total_layers <= 0){
            responseBody.setResponse_result(CcsErrorCode.LES_SEND_COMBINE_TO_ATS_TOTAL_LAYERS_ISNUM);
            responseBody.setResponse_data("总层数(total_layers)应为大于0的正整数");
            log.error(logService.formatMap("【LES向ATS发送合盘结构件信息】总层数(total_layers)应为大于0的正整数",logStationNo, jsonValue+JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            return responseBody;
        }

        String layer_number = request_data.getString("layer_number");//层号
        if (StringUtils.isEmpty(layer_number)){
            responseBody.setResponse_result(CcsErrorCode.LES_SEND_COMBINE_TO_ATS_LAYER_NUMBER_EMPTY);
            responseBody.setResponse_data("层号(layer_number)不能为空");
            log.error(logService.formatMap("【LES向ATS发送合盘结构件信息】层号(layer_number)不能为空",logStationNo, jsonValue+JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            return responseBody;
        }
        boolean layer_numberIsInt = StringUtils.isIntegerValue(layer_number);
        if(!layer_numberIsInt){
            responseBody.setResponse_result(CcsErrorCode.LES_SEND_COMBINE_TO_ATS_LAYER_NUMBER_ISNUM);
            responseBody.setResponse_data("层号(layer_number)应为大于0的正整数");
            log.error(logService.formatMap("【LES向ATS发送合盘结构件信息】层号(layer_number)应为大于0的正整数",logStationNo, jsonValue+JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            return responseBody;
        }

        if (StringUtils.getIntegerValue(layer_number) <= 0){
            responseBody.setResponse_result(CcsErrorCode.LES_SEND_COMBINE_TO_ATS_LAYER_NUMBER_ISNUM);
            responseBody.setResponse_data("层号(layer_number)应为大于0的正整数");
            log.error(logService.formatMap("【LES向ATS发送合盘结构件信息】层号(layer_number)应为大于0的正整数",logStationNo, jsonValue+JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            return responseBody;
        }
        if (StringUtils.getIntegerValue(layer_number) > total_layers) {
            responseBody.setResponse_result(CcsErrorCode.LES_SEND_COMBINE_TO_ATS_LAYER_NUMBER_TOTAL_LAYERS);
            responseBody.setResponse_data("层号(layer_number)应小于等于总层数(total_layers)");
            log.error(logService.formatMap("【LES向ATS发送合盘结构件信息】层号(layer_number)应小于等于总层数(total_layers)",logStationNo, jsonValue+JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            return responseBody;
        }

        if (layer_number.length() < 2){
            layer_number = "0"+layer_number;
        }
        String casing_model = null;
        if (casing_form == 1){
            casing_model = structure_model + "$$00";
        } else if (casing_form == 2) {
            casing_model = structure_model + "$$" + layer_number;
        }
        keyFieldsMap.put("CASING_MODEL",casing_model);
        //⑦　判断是否有进行中的任务。从“生产任务表”查询数据，查询条件：结构件型号为入参jsonObject中的“结构件型号”，任务状态小于等于“1”。
        // 如果查询结果有数据，记录错误日志“【LES向ATS发送合盘结构件信息】结构件型号(structure_model)存在执行中的任务”。
        // 向LES系统返回response_result为“41101”、response_data为“结构件型号(structure_model)存在执行中的任务”的响应报文。结束处理。
        List<Map<String, Object>> mapList = receiveTaskService.queryByStructureAndStatus(structure_model);
        if (mapList.size() > 0){
            responseBody.setResponse_result(CcsErrorCode.LES_SEND_COMBINE_TO_ATS_STRUCTURE_MODEL_ISRUNNING);
            responseBody.setResponse_data("结构件型号(structure_model)存在执行中的任务");
            log.error(logService.formatMap("【LES向ATS发送合盘结构件信息】结构件型号(structure_model)存在执行中的任务",logStationNo,jsonValue+JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            return responseBody;
        }
        //（2）调用《分拣子系统数据接口》中“2.3.下发套料图”接口，得到code和message。
        //监控中心网址前缀
        String monitorCenterUrl = receiveTaskService.getParam("monitor_center_url");
        //下发套料图路径
        String postUrl = monitorCenterUrl + "/iicp/drawing/issueCasing";
        jsonMessage.put("requestId",requestId);//requestId	请求报文ID	是	string
        jsonMessage.put("casingModel",casing_model);//casingModel	套料图型号	是	string
        jsonMessage.put("steelMaterial",null);//steelMaterial	钢板材质		string
        jsonMessage.put("steelLength",0);//steelLength	钢板长度（mm） 默认值为0		double
        jsonMessage.put("steelWidth",0);//steelWidth	钢板宽度（mm） 默认值为0		double
        jsonMessage.put("steelThickness",0);//steelThickness	钢板厚度（mm） 用于码盘策略 默认值为0		double
        jsonMessage.put("drawingDir",null);// drawingDir	本机源图纸目录 如果casingUrl或partUrl使用本机的图纸，casingUrl或partUrl可以使用相对路径，然后用drawingDir属性指定路径前缀。		string
        jsonMessage.put("casingUrl",casing_url);// casingUrl	套料图文件路径 http:// 或 ftp://文件扩展名必须为.dxf或.json。	是	string
        jsonMessage.put("refCasingDxfUrl",null);// refCasingDxfUrl	参考套料图DXF文件路径 http:// 或 ftp://文件扩展名必须为.dxf。如果casingUrl为JSON图纸时建议提供DXF图纸。		string
        jsonMessage.put("autoSorting",autoSorting);//autoSorting	是否自动分拣钢板 true：自动分拣，默认值 false：手动分拣 不需要配置特征点，不需要配置端拾器直切钢板自动分拣，正坡口切割钢板手动分拣		bool
        /**
         * codingMode	打码处理方式
         * 未提供则取配置表参数值
         * 0：不处理打码
         * 1：在套料图中解析打码矩形框位置（暂不实现）
         * 2：在工件图中解析打码矩形框位置
         * 3：为钢板工件配置打码位置
         * 4：为标准工件配置打码位置
         * 5：在套料图中解析打码字符基准点位置（暂不实现）
         * 6：在工件图中解析打码字符基准点位置		int32
         */
        jsonMessage.put("codingMode",codingMode);
        jsonMessage.put("steelDegrees",steelDegrees);//steelDegrees	钢板顺时针旋转角度，取值0°或其它角度，必须为90的倍数		int32
        jsonMessage.put("steelUseRatio",null);//steelUseRatio	钢板利用率		string
        /**
         * source	调用接口图纸来源
         * 0-99：常规的分拣用套料图图纸（默认值为0，不提供属性即为0）
         * 100-199：分拣工作站套料图图纸
         * 200：合盘图纸		int32
         */
        jsonMessage.put("source",source);
        jsonMessage.put("others",null);//others	套料图其它扩展字段		map
        jsonMessage.put("partModelLevel",partModelLevel);//partModelLevel	工件信息列表是否工件型号级别 true：parts属性为工件型号列表  false：parts属性为工件列表，默认值		bool
        JSONArray parts = new JSONArray();//parts	工件信息列表 每个工件一条		JSON array
        for (Object obj : part_models) {
            JSONObject partJson = new JSONObject();
            /**
             * part_models	JSON Object Array	Y	图纸的工件型号列表
             *      * 		part_model	String	Y	工件型号
             *      * 		part_model_qty	Int	Y	工件型号数量
             */
            JSONObject partModelJson = JSONObject.parseObject(JSON.toJSONString(obj));
            String part_model = partModelJson.getString("part_model");//工件型号
            Integer part_model_qty = partModelJson.getInteger("part_model_qty");//工件型号数量
            partJson.put("partModel",part_model);//  partModel工件型号，工件型号名称  是  string
            partJson.put("partModelNum",null);//  partModelNum 工件型号对应的数字编号 string
            /**
             *   partModelQty
             *   工件型号数量 默认值为0
             *   当PartModelLevel属性为true时，该属性为必须项，如果为-1表示根据图纸中实际解析出的工件数量确定该型号数量
             *   int32
             */
            partJson.put("partModelQty",part_model_qty);
            partJson.put("partThickness",0);
            partJson.put("partWeight",0);//  partWeight	工件重量（单位kg） 有些客户必须 默认值为0		double
            StandardParts standardPart = standardPartsService.findByField("part_model", part_model);
            if (standardPart != null){
                partJson.put("sizeType",standardPart.getSize_type_no());//  sizeType	工件尺寸类型 未提供值则取配置表参数值		int32
            }
            /**
             *   partUrl	工件图文件路径 http:// 或 ftp://
             * 文件扩展名必须为.dxf。优先考虑实现独立推送“下发工件图”接口方式，则此处无需提供该字段。如果casingUrl为JSON图纸时无需提供此参数。		string
             */
            partJson.put("partUrl",null);
            partJson.put("processRoute",null);//  processRoute	工艺路线 用于码盘策略		string
            partJson.put("machineType",null);//  machineType	机型 用于码盘策略		string
            /**
             *   autoSorting	是否自动分拣工件
             * true：自动分拣，默认值
             * false：手动分拣 不需要配置特征点，不需要配置端拾器
             * 对于过大或过小的件可以不进行机器人或桁架自动分拣		bool
             */
            partJson.put("autoSorting",autoSorting);
            partJson.put("others",null);//  others	工件其它扩展字段		map
            parts.add(partJson);
        }
        jsonMessage.put("parts",parts);
        Map<String, Object> returnMap = new HashMap<>();
        String jsonStr = JSON.toJSONString(jsonMessage);
        try {
            returnMap = PostUtil.sendPost("",postUrl, jsonStr);
        }catch (Exception e){
            keyFieldsMap.put("ERROR",e.getStackTrace());
            log.debug(logService.formatMap("【LES向ATS发送合盘结构件信息】解析时出现异常",logStationNo,jsonStr,keyFieldsMap));
        }
        JSONObject response = JSON.parseObject(StringUtils.getStringValue(returnMap.get("response")));
        Integer code = response.getInteger("code");
        String message = response.getString("message");
        //（3）如果调用结果返回code为0或1时，向LES系统返回response_result为0、response_data为“完成接收处理，等待解析”的响应报文。
        // 否则向LES系统返回response_result为code的值、response_data为message的响应报文。
        //（4）如果调用结果返回code为0或1时，向“结构件表”插入或更新数据：
        //（5）记录成功或失败日志。
        //{
        //    "code": 0,
        //    "message": "从中控子系统接收【下发套料图】接收成功，等待解析"
        //}
        if (code == 0 || code == 1){
            responseBody.setResponse_result(CcsErrorCode.LES_SEND_COMBINE_TO_ATS_SUCCESS);
            responseBody.setResponse_data("完成接收处理，等待解析");
            //根据入参jsonObject中的“结构件型号”属性值从“结构件表”查询“结构件实体”。
            StructureParts structurePart1 = structurePartsService.findByField("structure_model", structure_model);
            //如果“结构件实体”为空，根据入参jsonObject中“结构件型号”、“总层数”、“工桩高度”、“图纸形式”属性值向“结构件表”插入一条记录。
            // 否则更新“结构件实体”中“总层数”、“工桩高度”、“图纸形式”属性值并保存到数据库中。
            if (structurePart1 == null){
                StructureParts structurePart2 = new StructureParts();
                structurePart2.setStructure_model(structure_model);
                structurePart2.setTotal_layers(total_layers);
                structurePart2.setStake_height(stake_height);
                structurePart2.setCasing_form(casing_form);
                structurePartsService.create(structurePart2);
            }else {
                structurePart1.setTotal_layers(total_layers);
                structurePart1.setStake_height(stake_height);
                structurePart1.setCasing_form(casing_form);
                structurePartsService.update(structurePart1);
            }
            log.info(logService.formatMap("【LES向ATS发送合盘结构件信息】接收成功",logStationNo,jsonValue+JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue),keyFieldsMap));
        }else {
            responseBody.setResponse_result(code);
            responseBody.setResponse_data(message);
            log.error(logService.formatMap("【LES向ATS发送合盘结构件信息】接收失败",logStationNo,jsonValue+JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue),keyFieldsMap));
        }
        return responseBody;
    }
}
