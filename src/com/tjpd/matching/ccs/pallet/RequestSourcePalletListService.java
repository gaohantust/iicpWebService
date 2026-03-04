package com.tjpd.matching.ccs.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallet.service.PalletService;
import com.tjpd.matching.sourcepalletpreplan.domain.SourcePalletPreplan;
import com.tjpd.matching.sourcepalletpreplan.service.SourcePalletPreplanService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author hanyubao
 */
@Service
public class RequestSourcePalletListService {

    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(RequestSourcePalletListService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private SourcePalletPreplanService sourcePalletPreplanService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletService palletService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;


    /**
     * ATS向LES请求来料托盘清单
     * @param taskNo （生产任务编号）
     * @param stationNo3 （三级工位编号）
     * @param palletTypeNo （上一次尝试的托盘类型编号）
     */
    public void requestSourcePalletList(String taskNo,String stationNo3,String palletTypeNo){
        String REQUEST_CODE = UUIDGenerator.getUUID();
        try {
            Station station = stationService.getStationByNo(stationNo3);
            String stationNameL1 = station.getStationNoL1();//1级工位名称
            Map<String, Object> keyFieldsMap = new HashMap<>();
            keyFieldsMap.put("TASK_NO",taskNo);
            if (StringUtils.isNotEmpty(stationNo3)) {
                Station stationByNo = stationService.getStationByNo(stationNo3);
                if (null != stationByNo) {
                    String stationShortName = stationByNo.getStationShortName();
                    keyFieldsMap.put("STATION_NO3", stationNo3 + "," + stationShortName);
                }
            }
//            PalletPosition position = palletPositionService.findByID(palletPositionNo);
//            String pallet_short_name = position.getPallet_short_name();
//            keyFieldsMap.put("PALLET_POSITION_NO", palletPositionNo + "," + pallet_short_name);
            keyFieldsMap.put("REQUEST_ID",REQUEST_CODE);
            //（1）获取“ATS向LES请求来料托盘清单”接口的URL。根据接口id“” ，调用“调取缓存数据通用方法”获取URL。
            // 如果没有取到接口URL，记录日志“【ATS向LES请求来料托盘清单】接口URL为空”，结束处理。
//            String interfaceUrl = stationService.getInterfaceUrl("6108",stationNameL1,true);
//            if (interfaceUrl.isEmpty()){
//                keyFieldsMap.put("ERROR","【ATS向LES请求来料托盘清单】接口URL为空或接口未启用，不发送");
//                log.error(logService.formatMap("【ATS向LES请求来料托盘清单】接口URL为空或接口未启用，不发送",stationNameL1,"",keyFieldsMap));
//                return;
//            }else {
////                Map<String, Object> responseMap = PostUtil.sendPost(interfaceUrl, "");
//            }
            //（2）获取“预规划工件列表”partList。通过“来料托盘预规划记录表”（SOURCE_PALLET_PREPLAN）查询，
            // 查询条件：任务编号task_no等于入参生产任务编号taskNo，排序规则：按照需规划工件数量倒序排序。
            List<SourcePalletPreplan> partList = sourcePalletPreplanService.queryListByTaskNo(taskNo);
            //（3）获取托盘位置实体palletPosition。通过入参“托盘位置编号”palletPositionNo从“托盘位置配置表”PALLET_POSITIONS获取。
//            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", palletPositionNo);
            //（4）获取托盘类型实体palletType。通过“托盘类型配置表”PALLET_TYPES表查询，
            // 查询条件：主键id等于前面步骤获取的“托盘位置实体”palletPosition的托盘类型ID（pallet_type_id）。
//            PalletType palletType = palletTypeService.findByField("id", palletPosition.getPallet_type_id());
            //（5）获取托盘尺寸类型编号palletSizeType。为前面步骤获取的“托盘类型实体”palletType的“托盘类型编号”属性。
//            String palletSizeType = palletType.getSize_type_no();


            //（4）获取“尝试托盘类型编号列表”。调用“获取工位可尝试托盘类型编号列表”方法获取。
            Tasks tasks = receiveTaskService.findByID(taskNo);
            List<String> palletTypeList = getAttemptablePalletTypeNos(tasks,station);
            int task_type = tasks.getTask_type();
            keyFieldsMap.put("TASK_TYPE", task_type==1?"配盘":"合盘");
            //（5）获取托盘尺寸类型编号palletSizeType。
            String palletSizeType = "";
            //①　如果入参“上一次尝试的托盘类型编号”为空，托盘尺寸类型编号赋值为“尝试托盘类型编号列表”的第一条数据。
            //②　如果入参“上一次尝试的托盘类型编号”不为空，遍历“尝试托盘类型编号列表”，获取与入参“托盘尺寸类型”相同数据的索引。
            //如果索引不是“尝试托盘类型编号列表”的最后一条，托盘尺寸类型编号赋值为索引的下一条托盘类型编号。
            //如果索引是“需要使用的托盘类型列表”的最后一条。托盘尺寸类型编号赋值为“尝试托盘类型编号列表”的第一条托盘类型编号。
            if(StringUtils.isEmpty(palletTypeNo)){
                palletSizeType = palletTypeList.get(0);
            }else{
                for(int i=0;i<palletTypeList.size();i++){
                    String needPalletTypeNo = palletTypeList.get(i);
                    if(palletTypeNo.equals(needPalletTypeNo)){
                        if(i == palletTypeList.size()-1){
                            palletSizeType = palletTypeList.get(0);
                        }else{
                            palletSizeType = palletTypeList.get(i+1);
                        }
                    }
                }
            }
            PalletType palletType = palletTypeService.findByID(palletSizeType);
            //（6）获取托盘可放置工件尺寸类型集合List<String> partTypeList。
            // 将前面步骤获取的“托盘类型实体”palletType的“可放置工件尺寸类型”属性转换为“托盘可放置工件尺寸类型集合”partTypeList数组列表中。
            String part_types = palletType.getPart_types();
            String[] split = part_types.split(",");
            ArrayList<Integer> partTypeList = new ArrayList<>();
            for (String s : split) {
                partTypeList.add(Integer.parseInt(s));
            }
            //（7）准备任务所需工件列表parts。遍历前面步骤获取的“预规划工件列表”（partList），对于每条数据执行以下逻辑：
            ArrayList<Object> parts = new ArrayList<>();
            for (SourcePalletPreplan sourcePalletPreplan : partList) {
                Integer sizeTypeNo = sourcePalletPreplan.getSize_type_no();//工件尺寸类型
                //①　如果工件尺寸类型sizeTypeNo不在“托盘可放置工件尺寸类型集合”partTypeList中，跳过当前数据，继续遍历下一条数据。
                if (!partTypeList.contains(sizeTypeNo)){
                    continue;
                }
                //②　创建变量“工件型号数量”JSONObject partJsonObject。添加part_model属性和part_model_qty属性，并对应赋值。
                JSONObject partJsonObject = new JSONObject();//工件型号数量
                partJsonObject.put("part_model",sourcePalletPreplan.getPart_model());
                partJsonObject.put("part_model_qty",sourcePalletPreplan.getPalletized_qty());
                //③　将变量“工件型号数量”（partJsonObject）添加到“任务所需工件列表”（parts）中。
                parts.add(partJsonObject);
            }

            //更新托盘基础信息表的托盘类型ID字段使用
            List<TaskSourcePallets> taskSourcePalletsList = taskSourcePalletsService.queryByTaskNoAndStationNoAndStatus(taskNo,stationNo3,-3);
            PalletBasic palletBasic = null;
            TaskSourcePallets taskSourcePallets = null;
            if(taskSourcePalletsList != null && taskSourcePalletsList.size() > 0){
                taskSourcePallets = taskSourcePalletsList.get(0);
                palletBasic = palletBasicService.findByID(taskSourcePallets.getSource_pallet_no());
            }

            //（8）根据该接口的请求参数组装报文并发送给中控子系统。
            Date date = new Date();
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String time = simpleDateFormat.format(date);
            IicpRequestBody iicpRequestBody = new IicpRequestBody();
            //UUIDGenerator.getUUID()
            iicpRequestBody.setRequest_code(REQUEST_CODE);
            iicpRequestBody.setRequest_name("ATS向LES请求来料托盘清单");
            iicpRequestBody.setRequest_time(time);
            EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code",stationService.getParam("sys_code"));
            String factoryId = equipmentInfo.getFactory_no();
            iicpRequestBody.setFactoryId(factoryId);
            JSONObject request_data = new JSONObject();
            request_data.put("task_no",taskNo);
            request_data.put("station_no3",stationNo3);
            request_data.put("pallet_position_no",taskSourcePallets.getSource_pallet_position_no());
            request_data.put("pallet_size_type", Integer.valueOf(palletSizeType));
            request_data.put("parts",parts);
            iicpRequestBody.setRequest_data(request_data);
            String localIPAndPort = PostUtil.getLocalIPAndPort();
            String ID = UUIDGenerator.getUUID();
            String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
            iicpRequestBody.setCLEAR_URL(sendURL);
            String url = stationService.getInterfaceUrl("6104",stationNameL1,true);// 中控子系统url
            iicpRequestBody.setRESEND_URL(url);
            if (StringUtils.isEmpty(url)){
                log.error(logService.formatMap("【ATS向LES请求来料托盘清单】接口URL为空或者接口未启用，不发送",stationNameL1,JSON.toJSONString(request_data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return;
            }
            Map<String, Object> map = PostUtil.sendPost(url, iicpRequestBody);
            //（9）如果给中控子系统发送报文失败，将发送报文内容插入到“发送失败报文记录表”一分钟尝试一次，无限尝试；
            // 记录日志“【ATS向LES请求来料托盘清单】通信失败”。否则，记录成功日志“【ATS向LES请求来料托盘清单】请求成功”。
            //todo 将发送报文内容插入到“发送失败报文记录表”一分钟尝试一次，无限尝试     可能需要更改数据库，数据库表中没有与重新发送有关的字段
            JSONObject response = JSONObject.parseObject(map.get("response").toString());
            String response_result = response.getString("response_result");
            String status = StringUtils.getStringValue(map.get("status"));
            if ("200".equals(status) && response_result.equals("0")){
                log.info(logService.formatMap("【ATS向LES请求来料托盘清单】请求成功",stationNameL1, JSON.toJSONString(iicpRequestBody),keyFieldsMap));
            }else {
                sendFailureMessagesService.addFailuerMessage(ID,61, JSON.toJSONString(iicpRequestBody),date,url,"6104",1,0,"","",stationNameL1,keyFieldsMap);//TODO urlId确认后填写上
                log.error(logService.formatMap("【ATS向LES请求来料托盘清单】通信失败",stationNameL1, JSON.toJSONString(iicpRequestBody),keyFieldsMap));
            }
            palletBasic.setPallet_type_id(palletSizeType);
            palletBasicService.save(palletBasic);
        }catch (Exception e){
            Station station = stationService.getStationByNo(stationNo3);
            String stationNameL1 = station.getStationNoL1();//1级工位名称
            e.printStackTrace();
            LinkedHashMap<String, Object> errorMap = new LinkedHashMap<String, Object>();
            errorMap.put("error", e.getStackTrace());
            log.error(logService.formatMap("ATS向LES请求来料托盘清单异常",stationNameL1,null,errorMap));
            e.printStackTrace();
        }
    }

    /**
     * 4.4.1.获取工位可尝试托盘类型编号列表
     * @param tasks 生产任务实体
     * @param station3 三级工位实体
     * @return  List<String>  可尝试的托盘类型编号列表
     *
    * */
    public List<String> getAttemptablePalletTypeNos(Tasks tasks,Station station3){
        //1、获取生产任务未规划的工件尺寸类型编号列表。
        //(1)通过“来料托盘预规划记录表”查询工件尺寸类型编号，
        // 查询条件：生产任务编号为入参“生产任务实体”的生产任务编号，分组条件：按“工件尺寸类型编号”分组。
        List<String> partSizeList = sourcePalletPreplanService.getPartTypeByTaskNo(tasks.getTask_no());
        //2、获取工位下的可用托盘类型列表。
        //(2)获取“工位下的可用托盘类型列表”。
        // “工位托盘关系表”、“托盘位置配置表”和“托盘类型配置表”内关联
        // （“工位托盘关系表”的“托盘位置ID”=“托盘位置配置表”的“ID”，
        // “托盘位置配置表”的“托盘类型ID”=“托盘类型配置表”的“ID”），
        // 查询“托盘类型配置表”的“托盘类型编号”、“托盘类型配置表”的“可放置工件尺寸类型”、“是否存在托盘”(值为1存在)。
        // 查询条件：“工位托盘关系表”的“三级工位ID”为入参“三级工位实体”的ID属性值、“托盘位置状态”为“1已启用”、
        // “是否子托盘”为“0否”、“是否备用工位”为“0否”，“托盘位置配置表”的“托盘状态”为“1已启用”，
        // 分组条件：按“托盘类型编号”、“是否存在托盘”分组。
        List<Map<String, Object>> stationPalletTypeList = stationPalletRelationService.getPalletByStationNo(station3.getStationNo());
        //(3)获取“空托盘位置列表”。调用“获取工位现有可用的来料托盘位置编号列表”方法获取
        List<String> emptyPalletPositionNoList = palletService.getUsableSourcePalletPositionNos(tasks,station3,null,1);
        //(4)获取“空托盘类型列表”。通过“托盘位置配置表”查询“托盘类型ID”（去重），查询条件：ID在“空托盘位置列表”范围内。
        List<String> emptyPalletTypeNoList = palletPositionService.getPalletTypeByPalletPositionNos(emptyPalletPositionNoList);
        //(5)遍历“工位下的可用托盘类型列表”，对于每条“工位下的可用托盘类型”执行以下逻辑：
        // 如果“工位下的可用托盘类型”的“托盘类型”在“空托盘类型列表”中，将“工位下的可用托盘类型”的“是否存在托盘”设置为0不存在。
        if(stationPalletTypeList != null && stationPalletTypeList.size() > 0){
            for(Map<String, Object> map : stationPalletTypeList){
                String palletTypeNo = StringUtils.getStringValue(map.get("size_type_no"));
                if(emptyPalletTypeNoList.contains(palletTypeNo)){
                    map.put("is_exist_pallet",0);
                }
            }
        }
        //(6)对“工位下的可用托盘类型列表”进行排序，
        // 排序规则:先按照“是否存在托盘”字段正序、如果“是否存在托盘”字段相同再按照“托盘类型编号”倒序排序。
        Comparator<Map<String, Object>> existComparator = (s1, s2) -> StringUtils.getIntegerValue(s1.get("is_exist_pallet")) - StringUtils.getIntegerValue(s2.get("is_exist_pallet"));
        Comparator<Map<String, Object>> typeComparator = (s1, s2) -> StringUtils.getIntegerValue(s1.get("size_type_no")) - StringUtils.getIntegerValue(s2.get("size_type_no"));
        stationPalletTypeList = stationPalletTypeList.parallelStream().sorted(
                existComparator.thenComparing(typeComparator)
        ).collect(Collectors.toList());
        //3、确定工位可尝试托盘类型编号列表。
        //(7)定义变量“工位可尝试托盘类型编号列表”List<String> palletTypeList。
        List<String> palletTypeList = new ArrayList<>();
        //(8)遍历“工位下的可用托盘类型列表”。
        // 对于每条数据，如果“可放置工件尺寸类型”与“生产任务未规划的工件尺寸类型编号列表”有交集，将“托盘类型编号”添加到“工位可尝试托盘类型编号列表”中。
        if(stationPalletTypeList != null && stationPalletTypeList.size() > 0){
            for(Map<String, Object> map : stationPalletTypeList){
                String palletTypeNo = StringUtils.getStringValue(map.get("size_type_no"));
                String palletPartTypes = StringUtils.getStringValue(map.get("part_types"));
                String[] palletPartTypesArray = palletPartTypes.split(",");
                List<String> palletPartTypesList =  Arrays.asList(palletPartTypesArray);
                boolean disjoint = Collections.disjoint(palletPartTypesList, partSizeList);
                if(!disjoint){
                    palletTypeList.add(palletTypeNo);
                }
            }
        }
        //(9)返回“工位可尝试托盘类型编号列表”。
        return palletTypeList;
    }
}
