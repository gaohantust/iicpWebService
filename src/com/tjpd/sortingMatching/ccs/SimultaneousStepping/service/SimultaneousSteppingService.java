package com.tjpd.sortingMatching.ccs.SimultaneousStepping.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 8.1.23.反馈钢板格栅托盘和虚拟托盘同时步进（太重）
 *
 * @author zhangyong
 * @date 2023/9/5 18:30
 */
@Service
public class SimultaneousSteppingService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(SimultaneousSteppingService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;


    public void simultaneousStepping(String station2, String pallet_position_no, String task_no, String sort_batch_no) {
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
        //String sendURL = "http://127.0.0.1/clearResendRecord.do?id="+ID;
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        //处理基本数据
        //①　获取下一个桁架分拣工位对应的托盘位置编号。
        // 根据停靠位，调用“BaseService”的“getStationByNo”方法，获取该停靠位的“trussSorting2StationNoL2”属性和三级工位id
        Station stationByNo = stationService.getStationByNo(station2);
        Map<String, Object> hashMap = new HashMap<>();
        hashMap.put("station2",station2);
        hashMap.put("pallet_position_no",pallet_position_no);
        hashMap.put("task_no",task_no);
        hashMap.put("sort_batch_no",sort_batch_no);
        log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----开始", stationByNo.getStationNoL1(), null, hashMap));

        String trussSorting2StationNoL2 = stationByNo.getTrussSorting2StationNoL2();
        // ，如果当前停靠位的“trussSorting2StationNoL2”属性不为空和三级工位id不为空，


        //①　获取当前桁架分拣工位对应的托盘位置编号。根据停靠位调用“调取缓存数据通用方法”中cloudStations方法获取三级工位列表，
        // 从三级工位列表中筛选出“是否双桁架”为true的三级工位号，根据三级工位号从“工位托盘关系表”中获取是否子托盘为否的子托盘列表。
        List<Station> beforeStation3s = stationService.cloudStations(null, station2,null, null);
        String beforeStation3Id = "";//前一个二级工位下的双桁架工位编号
        for (Station beforeStation3 : beforeStation3s) {
            if (beforeStation3.getIsDoubleTruss()) {
                beforeStation3Id = beforeStation3.getId();
                break;
            }
        }
        String beforeSql = "select * from station_pallet_relations where station_id = '" + beforeStation3Id + "' and is_sub_pallet = 1";
        List<Map<String, Object>> beforeMapList = stationService.findListBySql(beforeSql, null);

        List<Station> station3s = stationService.cloudStations(null, trussSorting2StationNoL2, null,null);
        if (StringUtils.isNotEmpty(trussSorting2StationNoL2) && !station3s.isEmpty()) {
            log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----如果桁架分拣2工位的二级工位编号不是空且三级工位列表不是空", stationByNo.getStationNoL1(), null, hashMap));
            String stationg3Id = "";
            for (Station station3 : station3s) {
                if (station3.getIsDoubleTruss()) {
                    stationg3Id = station3.getId();
                    break;
                }
            }


            String sql = "select * from station_pallet_relations where station_id = '" + stationg3Id + "' ";
            List<Map<String, Object>> mapList = stationService.findListBySql(sql, null);
            if (!mapList.isEmpty()) {
                log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----查询当前工位下的托盘，工位："+stationg3Id, stationByNo.getStationNoL1(), null, hashMap));
                //TODO： 同时步进如果2工位的虚拟托盘在同时步进之前就就绪了，那么同时步进的时候就会出现两个BPV2的数据，需要先把就位的BPV2的数据删除
                //获取桁架分拣2工位的所有托盘数据
                String sql1 = "select * from station_pallet_relations where station_id = '" + stationg3Id + "' ";
                List<Map<String, Object>> palletList = stationService.findListBySql(sql1, null);
                for (Map<String, Object> stringObjectMap : palletList) {
                    String palletPositionId = StringUtils.getStringValue(stringObjectMap.get("pallet_position_id"));
                    palletBasicService.deleteByPalletPositionId(palletPositionId);
                    log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----循环删除托盘基础信息表"+palletPositionId, stationByNo.getStationNoL1(), null, hashMap));
                }

                for (Map<String, Object> map : mapList) {
                    String pallet_position_id = StringUtils.getStringValue(map.get("pallet_position_id"));
                    int is_sub_pallet = StringUtils.getIntegerValue(map.get("is_sub_pallet"));
                    int sort_number = StringUtils.getIntegerValue(map.get("sort_number"));
                    log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----循环转换托盘位置开始----托盘："+pallet_position_id+"，是否子托盘："+is_sub_pallet+",托盘顺序号:"+sort_number,
                            stationByNo.getStationNoL1(), null, hashMap));
                    // 如果“是否子托盘”为否，执行以下逻辑：
                    if (is_sub_pallet == 0) {
                        log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----如果是否子托盘为否", stationByNo.getStationNoL1(), null, hashMap));
                        //②　根据虚拟托盘编号(入参分拣批次号)，修改“托盘位置ID”为第①步获取的位置编号。（就绪）状态为9（步进中）
                        log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----更新托盘编号pallet_no为"+sort_batch_no+"的托盘位置配置表ID为"+pallet_position_id, stationByNo.getStationNoL1(), null, hashMap));
                        sql = "update pallet_basic set pallet_position_id = '" + pallet_position_id + "',status=9 where pallet_no = '" + sort_batch_no + "'";
                        stationService.execteSql(sql, null);
                        log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----更新虚拟托盘基础信息表中ID为"+sort_batch_no+"的分拣工位编号为"+trussSorting2StationNoL2
                                +"虚拟托盘位置编号为"+pallet_position_id, stationByNo.getStationNoL1(), null, hashMap));
                        sql = "update virtual_pallets set sort_station_no = '" + trussSorting2StationNoL2 + "' , pallet_position_no = '" + pallet_position_id + "' where id = '" + sort_batch_no + "'";
                        stationService.execteSql(sql, null);
                        log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----更新虚拟托盘工件表中虚拟托盘基础信息表ID为"+sort_batch_no+"的虚拟托盘位置编号为"+pallet_position_id, stationByNo.getStationNoL1(), null, hashMap));
                        sql = "update virtual_pallet_parts set pallet_position_no = '" + pallet_position_id + "' where virtual_pallet_id = '" + sort_batch_no + "'";
                        stationService.execteSql(sql, null);
                    } else {
                        log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----如果是否子托盘为是", stationByNo.getStationNoL1(), null, hashMap));
                        // 如果“是否子托盘”为是，执行以下逻辑：
                        // 遍历上面获取的子托盘列表，如果顺序号和当前顺序号相同，修改当前托盘位置ID的“基础信息表”中托盘位置ID为下一个桁架对应的托盘数据列表中的托盘位置ID。结束当前循环。
                        if (!beforeMapList.isEmpty()) {
                            log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----如果有子托盘遍历子托盘", stationByNo.getStationNoL1(), null, hashMap));
                            for (Map<String, Object> stringObjectMap : beforeMapList) {
                                int before_sort_number = StringUtils.getIntegerValue(stringObjectMap.get("sort_number"));
                                String before_pallet_position_id = StringUtils.getStringValue(stringObjectMap.get("pallet_position_id"));
                                log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----如果前一个虚拟托盘的子托盘顺序号"+before_sort_number+"与后一个虚拟托盘的顺序号"+sort_number+"相同", stationByNo.getStationNoL1(), null, hashMap));
                                if (before_sort_number == sort_number) {
                                    log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----更新子托盘基础信息表中托盘位置号开始", stationByNo.getStationNoL1(), null, hashMap));
                                    palletBasicService.updatePalletPositionId(before_pallet_position_id, pallet_position_id);
                                    log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----更新子托盘基础信息表中托盘位置号结束", stationByNo.getStationNoL1(), null, hashMap));
                                    sql = "update virtual_pallet_parts set sub_pallet_no = '" + pallet_position_id + "' where virtual_pallet_id = '" + sort_batch_no + "' and sub_pallet_no = '" + before_pallet_position_id + "'";
                                    stationService.execteSql(sql, null);
                                    log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----更新虚拟托盘工件表子托盘托盘位置号", stationByNo.getStationNoL1(), null, hashMap));
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }
        log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----修改任务表状态为2已完成", stationByNo.getStationNoL1(), null, hashMap));
        //修改任务表状态为“2：已完成”
        String sql2 = "update TASKS set task_status = 2 where task_no = '" + task_no + "'";
        stationService.execteSql(sql2, null);
        log.debug(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】----更新“托盘预分配工件实时表”中分拣状态是未分拣的工件“机器人/桁架分拣工位编号”和“工位编号”为空", stationByNo.getStationNoL1(), null, hashMap));
        //根据任务编号和停靠位，更新“托盘预分配工件实时表”中分拣状态是未分拣的工件“机器人/桁架分拣工位编号”和“工位编号”为空。
        palletPreAllocatePartRealtimesService.updateByTaskNoAndStationNo(task_no, station2);

        //获取发送URL。传入“”，调用“调取缓存数据通用方法”获取URL,没有接口URL地址无需发送。
        String portUrl = stationService.getInterfaceUrl("1121");
        //根据入参组织上报中控。
        JSONObject requestDataJsonObject = new JSONObject();
        requestDataJsonObject.put("station_no", station2);
        requestDataJsonObject.put("pallet_position_no", pallet_position_no);
        requestDataJsonObject.put("task_no", task_no);
        requestDataJsonObject.put("sort_batch_no", sort_batch_no);

        Tasks tasks = receiveTaskService.findByField("task_no", task_no);
        keyFieldsMap.put("task_no", task_no);
        keyFieldsMap.put("casing_model", tasks.getCasing_model());
        keyFieldsMap.put("STATION_NO2", stationByNo.getStationNo() + ", " + stationByNo.getStationShortName());
        keyFieldsMap.put("pallet_position_no", pallet_position_no);

        JSONArray requestDataJsonArray = new JSONArray();
        requestDataJsonArray.add(requestDataJsonObject);

        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        Date requestTime = new Date();
        String requestTimeStr = sdf.format(requestTime);
        String requestId = UUIDGenerator.getUUID();
        sanyRequestBody.setRequest_code(requestId);
        sanyRequestBody.setRequest_name("反馈钢板格栅托盘和虚拟托盘同时步进");
        sanyRequestBody.setRequest_time(requestTimeStr);
        sanyRequestBody.setRequest_data(requestDataJsonArray);
        sanyRequestBody.setStationNo1(stationByNo.getStationNoL1());
        sanyRequestBody.setRESEND_URL(portUrl);
        sanyRequestBody.setCLEAR_URL(sendURL);
        if (StringUtils.isEmpty(portUrl)) {
            log.error(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】由于未配置中控接口地址，无法发送", stationByNo.getStationNoL1(), null, null));
        } else {
            IicpResponseBody iicpResponseBody = stationService.sendMESReportPost(portUrl, sanyRequestBody, "1121");
            if ("0".equals(iicpResponseBody.getResponse_result())) {
                log.info(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】成功", stationByNo.getStationNoL1(), JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            } else {
                if("404".equals(iicpResponseBody.getResponse_result())) {
                    //发送失败插入发送失败报文记录表
                    SendFailureMessages sendFailureMessages = new SendFailureMessages();
                    sendFailureMessages.setId(ID);
                    sendFailureMessages.setSend_to_system(11);
                    sendFailureMessages.setInterface_id("1121");
                    sendFailureMessages.setBusiness_key(task_no);
                    sendFailureMessages.setTrigger_interface_id("");
                    sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                    sendFailureMessages.setPending_url(portUrl);
                    sendFailureMessages.setNeed_send(1);
                    sendFailureMessages.setLast_sent_time(new Date());
                    if (stationByNo != null) {
                        sendFailureMessages.setStation_no1(stationByNo.getStationNoL1());
                    }
                    keyFieldsMap.remove("ERROR");
                    sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                    sendFailureMessagesService.save(sendFailureMessages);
                }
                keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
                log.error(logService.formatMap("向中控子系统发送【反馈钢板格栅托盘和虚拟托盘同时步进】失败", stationByNo.getStationNoL1(), JSON.toJSONString(sanyRequestBody) +  ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
            }
        }

    }
}
