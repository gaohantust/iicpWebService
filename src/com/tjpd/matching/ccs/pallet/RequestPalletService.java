package com.tjpd.matching.ccs.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.matching.vision.pallet.TargetPalletService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;


/**
 * @author maohaiyang
 * @date 2023/11/06
 */
@Service
public class RequestPalletService {
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private ReceiveTaskService taskService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;

    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(TargetPalletService.class);//新增
    private final LogService logService = new LogService();
    String logStation = "XTJK";

    /**
     * @param pallet_no            托盘  编号
     * @param pallet_position_no 托盘位置编号
     * @param css_pallet_no      中控托盘编号
     * @param pallet_usage       托盘用途
     * @param pallet_type        托盘尺寸类型
     * @param task_no            生产任务编号
     * @desc ATS向LES呼叫托盘
     */
    public void requestPallet(String pallet_no,String pallet_position_no, String css_pallet_no, int pallet_usage, int pallet_type, String task_no,Station station3) {
        Map<String, Object> keyFieldsMap = new HashMap<>();
        //根据托盘位置编号获取托盘位置简称
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
        String pallet_short_name = palletPosition.getPallet_short_name();
        keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no+","+pallet_short_name);
        keyFieldsMap.put("CCS_PALLET_NO", css_pallet_no);
        keyFieldsMap.put("PALLET_USAGE", pallet_usage==1?"来料托盘":"目标托盘");
        String REQUEST_ID = UUIDGenerator.getUUID();
        keyFieldsMap.put("REQUEST_ID", REQUEST_ID);
        if (null != station3) {
            String stationNoL1 = station3.getStationNoL1();
            if (StringUtils.isNotEmpty(stationNoL1)) {
                logStation = stationNoL1;
            }
        }
        //    获取“ATS向LES呼叫托盘”接口的URL
        String url = palletPositionService.getInterfaceUrl("6106",logStation,true);
        if (StringUtils.isEmpty(url)) {
            String msg = "【ATS向LES呼叫托盘】接口URL为空或接口未启用，不发送”";
            log.error(logService.formatMap(msg, logStation, "", keyFieldsMap));
            return;
        }
        //获取托盘位置实体palletPosition
       /* PalletPosition palletPosition = palletPositionService.findByID(pallet_position_no);*/
        //获取托盘类型实体palletType
        PalletType palletType = palletTypeService.findByID(String.valueOf(pallet_type));
        if (pallet_usage == 1) {
            //更新“托盘基础信息表”  并获取托盘基础信息实体
            PalletBasic palletBasic = palletBasicService.findByID(pallet_no);
            palletBasic.setCcs_pallet_no(css_pallet_no);
            palletBasic.setPallet_position_id(pallet_position_no);
            palletBasic.setPart_types(palletType.getPart_types());
            palletBasic.setPut_part_type(palletPosition.getPut_part_type());
            int safe = Integer.valueOf(palletTypeService.getParam("part_interval"));
            // 工件间安全距离等于系统参数“实物托盘工件间安全距离
            palletBasic.setPart_interval(safe);
            //⑧　托盘网格行数等于  托盘宽/ 工件安全距离，向下取整；
            palletBasic.setPallet_grid_rows((int) Math.floor(palletType.getWidth() / safe));
            //⑨　托盘网格列数等于  托盘长/工件安全距离，向下取整；
            palletBasic.setPallet_grid_columns((int) Math.floor(palletType.getLength() / safe));
            palletBasic.setStatus(-2);
            palletBasicService.save(palletBasic);
            //更新“生产任务来料托盘表
            if (null != palletBasic) {
                taskSourcePalletsService.updateByParamPalletNo(pallet_no,palletBasic.getPallet_no(), css_pallet_no, pallet_position_no, task_no);
            }
        } else if (pallet_usage == 2) {
            //（4）插入托盘基础信息数据。
            PalletBasic palletBasic = new PalletBasic();
            // ①　托盘编号根据托盘编号生成规则生成，生成托盘编号规则与分拣系统托盘编号生成规则相同。
            SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
            String palletNo = "PA2" + sdfsss.format(new Date(System.currentTimeMillis()));
            palletBasic.setPallet_no(palletNo);
            // ②　主键id和托盘编号属性相同。
            palletBasic.setPallet_position_id(palletPosition.getId());
            palletBasic.setPut_part_type(palletPosition.getPut_part_type());
            palletBasic.setId(palletNo);
            palletBasic.setCcs_pallet_no(css_pallet_no);
            palletBasic.setPart_types(palletType.getPart_types());
            palletBasic.setPallet_type_id(palletType.getId());
            palletBasic.setPallet_position_id(palletPosition.getPallet_position_no());
            palletBasic.setPart_flow(palletPosition.getPart_flow());
            palletBasic.setSucker_fixed_height(palletPosition.getSucker_fixed_height());
            palletBasic.setSucker_max_height(palletPosition.getSucker_max_height());
            palletBasic.setPre_qty(0);
            palletBasic.setPre_weight(0);
            palletBasic.setPalletized_weight(0);
            palletBasic.setPalletized_qty(0);
            palletBasic.setIs_pre_palletized(0);
            palletBasic.setIs_mixed(0);
            palletBasic.setIs_full(0);
            //系统参数“实物托盘工件间安全距离”
            int safe = Integer.valueOf(taskSourcePalletsService.getParam("part_interval"));
            // 工件间安全距离等于系统参数“实物托盘工件间安全距离
            palletBasic.setPart_interval(safe);
            //⑧　托盘网格行数等于  托盘宽/ 工件安全距离，向下取整；
            palletBasic.setPallet_grid_rows((int) Math.floor(palletType.getWidth() / safe));
            //⑨　托盘网格列数等于  托盘长/工件安全距离，向下取整；
            palletBasic.setPallet_grid_columns((int) Math.floor(palletType.getLength() / safe));
            palletBasic.setStatus(-2);
            palletBasic.setEmpty_grid_rate(1);
            palletBasic.setPallet_usage(pallet_usage);
            palletBasic.setIs_first_use(1);
            palletBasic.setPallet_strategy(1);
            palletBasicService.create(palletBasic);
            //②　向“生产任务目标托盘表”插入数据。
            TaskTargetPallets taskTargetPallets = new TaskTargetPallets();
            taskTargetPallets.setTarget_pallet_no(palletBasic.getPallet_no());
            taskTargetPallets.setTarget_ccs_pallet_no(css_pallet_no);
            taskTargetPallets.setTarget_pallet_status(-2);
            taskTargetPallets.setTarget_pallet_position_no(pallet_position_no);
            taskTargetPallets.setTask_no(task_no);
            taskTargetPallets.setStation_no3(station3.getStationNo());
            taskTargetPallets.setStation_no2(station3.getParentId());
            taskTargetPalletsService.create(taskTargetPallets);
//            //③更新生产任务实体。根据入参“生产任务编号”，更新“生产任务表”中相应记录的“任务状态”为“0已分配”
//            Tasks task = taskService.findByID(task_no);
//            task.setTask_status(0);
//            taskService.update(task);
        }
        Tasks tasks = taskService.findByID(task_no);
        int task_type = tasks.getTask_type();
        keyFieldsMap.put("TASK_TYPE", task_type==1?"配盘":"合盘");
        // 根据接口文档组装  JSON报文  并发送给     中控子系统。
        Date date = new Date();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String time = simpleDateFormat.format(date);
        IicpRequestBody iicpRequestBody = new IicpRequestBody();
        /*iicpRequestBody.setRequest_code(UUIDGenerator.getUUID());*/
        iicpRequestBody.setRequest_code(REQUEST_ID);
        iicpRequestBody.setRequest_name("ATS向LES呼叫托盘");
        iicpRequestBody.setRequest_time(time);
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
        iicpRequestBody.setCLEAR_URL(sendURL);
        iicpRequestBody.setRESEND_URL(url);
        EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code",palletPositionService.getParam("sys_code"));
        String factoryId = equipmentInfo.getFactory_no();
        iicpRequestBody.setFactoryId(factoryId);
        JSONArray back_pallets = new JSONArray();
        JSONObject object = new JSONObject();
        object.put("back_pallet_position_no", pallet_position_no);
        object.put("back_pallet_no", css_pallet_no);
        object.put("pallet_usage", pallet_usage);
        object.put("pallet_type", pallet_type);
        if (pallet_usage == 1){
            object.put("task_no", task_no);
        }else{
            object.put("task_no", "");
        }
        back_pallets.add(object);
        JSONObject backObj = new JSONObject();
        backObj.put("back_pallets", back_pallets);
        iicpRequestBody.setRequest_data(backObj);
        String jsonString = JSON.toJSONString(iicpRequestBody);

        try {
            Map<String, Object> map = PostUtil.sendPost(url, iicpRequestBody);
            String status = StringUtils.getStringValue(map.get("status"));
            String response = "";
            if ("200".equals(status)) {
                response = StringUtils.getStringValue(map.get("response"));
            }
            if (StringUtils.isNotEmpty(response)) {
                JSONObject responseJson = JSONObject.parseObject(response);
                String respJsonString = JSON.toJSONString(responseJson);
                int response_result = StringUtils.getIntegerValue(responseJson.get("response_result"));
                if (0 != response_result) {
                    //发送失败
                    String msg = "【ATS向LES呼叫托盘】通信失败";
                    log.error(logService.formatMap(msg, logStation, jsonString+respJsonString, keyFieldsMap));
                    sendFailureMessagesService.addFailuerMessage(ID,61, JSON.toJSONString(iicpRequestBody), date, url, "6106", 1, 0, task_no, "",logStation,keyFieldsMap);
                } else {
                    String msg = "【ATS向LES呼叫托盘】请求成功";
                    log.info(logService.formatMap(msg, logStation, jsonString + respJsonString, keyFieldsMap));
                }
            }
        } catch (Exception e) {
//            e.printStackTrace();
            String msg = "向LES系统发送【ATS向LES呼叫托盘】信号："+e.getMessage();
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
        }
    }
}
