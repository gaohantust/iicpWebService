package com.tjpd.sortingMatching.ccs.partPalletizingResult.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.*;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PartPalletizingResultService extends CommonMethod {

    protected final static Logger log = LoggerFactory.getLogger(PartPalletizingResultService.class);
    private LogService logService = new LogService();

    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;


    /**
     * 8.3.6.反馈工件码盘结果
     * @param station_no 机器人/桁架工位号
     * @param part_model 工件型号
     * @param sort_number 工件序号
     * @param part_no 工件序号
     * @param sorted_status 分拣状态
     * @param pallet_position_no 托盘位置编号
     * @param pallet_no 托盘编号
     */
    public void partPalletizingResult(String station_no,String part_model,Integer sort_number,
                                      String part_no,int sorted_status,
                                      String pallet_position_no,String pallet_no,String steel_no,String graph_code_content,String plain_code_content ){
        //part_sort_result：如果分拣状态为5，则参数1，其他分拣状态传入2。
        int part_sort_result = sorted_status == 5 ? 1 : 2;
        String task_no = "";//任务编号
        String casing_model = "";//套料图型号（图号）
        String pallet_type_no = "";//托盘类型编号
        String process_route = "";//工艺路线编码
        String logPartNo = part_no;
        String logStation = "";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("SORT_NUMBER",sort_number);
        //①　获取工位类型。根据入参调用“调取缓存数据通用方法”接口中的getIIcpCloudStation方法，从缓存中获取三级工位信息。
        Station station = getStationByNo(station_no);
        logStation = station.getStationNoL1();
        try {
            //②　获取码盘工位工件信息。
            //a.如果第步中获取的工位类型为1401或1502，
            //TODO  这里需要获取一级停靠位的stationType
            int stationType = station.getStationTypeL1();
            if (stationType == Global.stationType_1401 || stationType==Global.stationType_1502){
                // 则根据工位号和工件型号从【托盘预分配工件实时表】、【生产任务表】和【生产任务子表】联表查询，获取码盘工位工件信息。
                //TODO 待确认
                List<Map<String, Object>> partPalletizingResultInfo = palletPreAllocatePartRealtimesService.getPartPalletizingResultInfo(station_no, part_model, part_no, pallet_position_no, pallet_no);
                if (!partPalletizingResultInfo.isEmpty()){
                    task_no = StringUtils.getStringValue(partPalletizingResultInfo.get(0).get("task_no"));
                    casing_model = StringUtils.getStringValue(partPalletizingResultInfo.get(0).get("casing_model"));
                    process_route = StringUtils.getStringValue(partPalletizingResultInfo.get(0).get("process_route"));
                    // graph_code_content = StringUtils.getStringValue(partPalletizingResultInfo.get(0).get("graph_code_content"));
                    // plain_code_content = StringUtils.getStringValue(partPalletizingResultInfo.get(0).get("plain_code_content"));
                }


            }
            //b.如果第步中获取的工位类型为1501，

            if (stationType == Global.stationType_1501){
                // 则根据工位号和工件型号从【虚拟托盘基础信息表】、【虚拟托盘工件表】、【生产任务表】和【生产任务子表】联表查询，获取码盘工位工件信息。
                List<Map<String, Object>> partPalletizingResultInfo = palletPreAllocatePartRealtimesService.getPartPalletizingResultInfo(station.getParentId(), part_model, part_no, pallet_position_no);
                if (!partPalletizingResultInfo.isEmpty()){
                    Map<String, Object> map = partPalletizingResultInfo.get(0);
                    task_no = StringUtils.getStringValue(map.get("task_no"));
                    casing_model = StringUtils.getStringValue(map.get("casing_model"));
                    process_route = StringUtils.getStringValue(map.get("process_route"));
                    part_no = StringUtils.getStringValue(map.get("part_no"));
                    station_no = StringUtils.getStringValue(map.get("station_no3"));
                    keyFieldsMap.put("SORT_NUMBER",logPartNo);
                    keyFieldsMap.put("VIRTUAL_STEEL_PALLET_NO",sort_number);
                    // graph_code_content = StringUtils.getStringValue(partPalletizingResultInfo.get(0).get("graph_code_content"));
                    // plain_code_content = StringUtils.getStringValue(partPalletizingResultInfo.get(0).get("plain_code_content"));
                   /* List<PalletPreAllocatePartRealtimes> all = palletPreAllocatePartRealtimesService.findAll("from PalletPreAllocatePartRealtimes where task_no = '" + task_no + "' and sort_number = '" + part_no + "'");
                    if (!all.isEmpty()){
                        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = all.get(0);
                        station_no = palletPreAllocatePartRealtimes.getStack_station();
                        part_no = palletPreAllocatePartRealtimes.getPart_no();
                    }*/
                }
            }

            //获取发送URL。传入“1106”，调用“调取缓存数据通用方法”获取URL,没有接口URL地址无需发送。
            String interfaceUrl = getInterfaceUrl("1106",logStation,true);
            if(StringUtils.isNotEmpty(interfaceUrl)){
                //③　组织报文，发送中控。
                //请求
                //  request_code	String		请求码 32位GUID
                //	request_name	String	Y	请求名称
                //	request_time	DateTime		请求时间戳
                //	request_data	JSON Object		请求数据
                //		task_no	String		任务编号
                //		casing_model	String		套料图型号（图号）
                //		station_no	String		工位号（机器人或桁架）
                //		part_model	String		工件型号
                //		part_no	String	Y	工件SN号
                //		part_sort_result	int	Y	分拣结果。1 成功 2失败（视觉反馈的非成功的工件）
                //		pallet_position_no	String		托盘位置编号
                //		pallet_no	String		托盘编号，每个托盘的唯一编号。
                //		process_route	String		工艺路线编码
                //应答	request_code	String		同请求中的“request_code”
                //	response_time	DateTime		应答时间戳
                //	response_result	String		0：正常，其它：异常码
                //	response_data	String	Y	应答数据
                IicpRequestBody sanyRequestBody = new IicpRequestBody();
                String uuid = UUIDGenerator.getUUID();
                sanyRequestBody.setRequest_code(uuid);
                sanyRequestBody.setRequest_name("反馈工件码盘结果");
                sanyRequestBody.setRequest_time(DateUtils.getDate());
                sanyRequestBody.setRESEND_URL(interfaceUrl);

                String localIPAndPort = PostUtil.getLocalIPAndPort();
                String ID = UUIDGenerator.getUUID();
                String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
                sanyRequestBody.setCLEAR_URL(sendURL);


                LinkedHashMap<String, Object> request_data = new LinkedHashMap<String, Object>();
                request_data.put("task_no",task_no);
                request_data.put("sort_batch_no",steel_no==null?"":steel_no);
                request_data.put("casing_model",casing_model);
                request_data.put("station_no",station_no);
                String partModel = part_model ;
                if (part_model.contains("$$")){
                    partModel = part_model.split("\\$\\$")[0];
                }
                request_data.put("part_model",partModel);
                request_data.put("part_no",part_no==null?"":part_no);
                request_data.put("graph_code_content",graph_code_content);
                request_data.put("plain_code_content",plain_code_content);
                request_data.put("part_sort_result",part_sort_result);
                request_data.put("pallet_position_no",pallet_position_no);
                PalletBasic palletBasic = palletBasicService.findByID(pallet_no);
                String ccs_pallet_no = pallet_no;
                if(palletBasic!=null){
                    ccs_pallet_no = palletBasic.getCcs_pallet_no(); //由内部托盘编号改为中控托盘编号
                    pallet_type_no = palletBasic.getPallet_type_id();
                }
                request_data.put("pallet_no",ccs_pallet_no==null?"":ccs_pallet_no);
                request_data.put("pallet_type_no",pallet_type_no==null?"":pallet_type_no);
                request_data.put("process_route",process_route==null?"":process_route);
                sanyRequestBody.setRequest_data(request_data);
                //根据第或第获取的工件信息组织报文，发送中控。注：报文内容参考接口文档。
                IicpResponseBody iicpResponseBody = receiveTaskService.sendMESReportPost(interfaceUrl, sanyRequestBody, "1106");
                keyFieldsMap.put("REQUEST_ID",uuid);
                keyFieldsMap.put("TASK_NO",task_no);
                keyFieldsMap.put("CASING_MODEL",casing_model);
                keyFieldsMap.put("STATION_NO2",station.getParentId());
                keyFieldsMap.put("STATION_NO3",station_no);
                keyFieldsMap.put("PALLET_POSITION_NO",pallet_position_no);
                keyFieldsMap.put("CCS_PALLET_NO",ccs_pallet_no);
                keyFieldsMap.put("PALLET_NO",pallet_no);
                keyFieldsMap.put("PART_MODEL",part_model);

                StandardParts standardPart = standardPartsService.findByID(part_model);
                if(standardPart!=null){
                    PartSizeType partSizeType = partSizeTypeService.findByID(standardPart.getSize_type_no() + "");
                    if(partSizeType!=null){
                        keyFieldsMap.put("SIZE_TYPE_NO",partSizeType.getSizeTypeName());
                    }
                }
                String sorted_state = "";
                switch (sorted_status){
                    case 1:
                        sorted_state = "无工件";
                        break;
                    case 2:
                        sorted_state = "未识别";
                        break;
                    case 3:
                        sorted_state = "抓取失败";
                        break;
                    case 4:
                        // sorted_state = "无法分拣（超出托盘）";
                        //由于高强钢现场机器人码盘是反馈日志中详情记录无法分拣（超出托盘）对现场人员产生歧义，所以改成与数据库中定义一致
                        sorted_state = "码盘失败";
                        break;
                    case 5:
                        sorted_state = "分拣（码盘）成功";
                        break;
                    case 6:
                        sorted_state = "行程受限无法抓取";
                        break;
                    default:
                        sorted_state = "状态待完善";
                }
                keyFieldsMap.put("SORTED_STATE",sorted_state);
                String s = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue) +  ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue));
                if (iicpResponseBody.getResponse_result().equals("0")) {
                    String msg = "向中控子系统发送【反馈工件码盘结果】发送成功";
                    log.info(logService.formatMap(msg, logStation,s , keyFieldsMap));
                } else {
                    String msg = "向中控子系统发送【反馈工件码盘结果】发送失败";
                    keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,interfaceUrl));
                    log.error(logService.formatMap(msg, logStation,s , keyFieldsMap));
                    if("404".equals(iicpResponseBody.getResponse_result())) {
                        SendFailureMessages sendFailureMessages = new SendFailureMessages();
                        sendFailureMessages.setId(ID);
                        sendFailureMessages.setSend_to_system(11);
                        sendFailureMessages.setInterface_id("1106");
                        sendFailureMessages.setBusiness_key(task_no);
                        sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                        sendFailureMessages.setPending_url(interfaceUrl);
                        sendFailureMessages.setNeed_send(1);
                        sendFailureMessages.setFirst_sent_time(new Date());
                        sendFailureMessages.setSent_times(0);
                        sendFailureMessages.setLast_sent_time(new Date());
                        sendFailureMessages.setStation_no1(logStation);
                        keyFieldsMap.remove("ERROR");
                        sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                        sendFailureMessagesService.save(sendFailureMessages);
                        log.debug(logService.formatMap("向中控子系统发送【反馈工件码盘结果】发送失败-存入异常重发表信息", logStation, JSON.toJSONString(sendFailureMessages), keyFieldsMap));
                    }
                }
            }
        } catch (Exception e) {
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            LinkedHashMap<String, Object> map = new LinkedHashMap<>();
            map.put("ERROR", e.getStackTrace());
            log.error(logService.formatMap("向中控子系统发送【反馈工件码盘结果】 异常", logStation, JSON.toJSONString(map), keyFieldsMap));
        }
    }
}
