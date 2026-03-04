package com.tjpd.matching.ccs.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.matching.ccs.pallet.service.PalletService;
import com.tjpd.matching.ccs.task.SchedueTaskService;
import com.tjpd.matching.sourcepalletpreplan.domain.SourcePalletPreplan;
import com.tjpd.matching.sourcepalletpreplan.service.SourcePalletPreplanService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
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
import java.util.regex.Pattern;

/**
 * @author hanyubao
 */

@Controller
@RequestMapping("/matching/ccs/pallet")
public class ReceiveSourcePalletListController {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveSourcePalletListController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private RequestSourcePalletListService requestSourcePalletListService;
    @Autowired
    private SourcePalletPreplanService sourcePalletPreplanService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private RequestPalletService requestPalletService;
    @Autowired
    private SchedueTaskService schedueTaskService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletService palletService;
    @Autowired
    private LogUtil logUtil;


    /**
     * 	LES向ATS发送来料托盘清单
     */
    @RequestMapping("/receiveSourcePalletList.do")
    @ResponseBody
    public IicpResponseBody receiveSourcePalletList(@RequestBody IicpRequestBody iicpRequestBody){
        //（1）定义返回值变量responseBody，给返回值变量属性赋初始值：request_code等于入参中的request_code；
        // response_time等于当前时间；response_result等于0；response_data等于“【LES向ATS发送来料托盘清单】接收成功”。
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        Map<String, Object> keyFieldsMap = new HashMap<>();
        iicpResponseBody.setRequest_code(iicpRequestBody.getRequest_code());
        Date date = new Date();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String time = simpleDateFormat.format(date);
        iicpResponseBody.setResponse_time(time);
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data("【LES向ATS发送来料托盘清单】接收成功");
        keyFieldsMap.put("REQUEST_ID",iicpRequestBody.getRequest_code());
        String stationNameL1=null;
        try{
            //（2）将入参“requestBody”的request_data属性值转换为jsonObject。
            JSONObject jsonObject = JSONObject.parseObject(JSON.toJSONString(iicpRequestBody.getRequest_data(),SerializerFeature.WriteMapNullValue));
            //（3）从前面步骤转换后的jsonObject中获取生产任务编号task_no、三级工位编号station_no3、托盘位置编号pallet_position_no和来料托盘列表pallets。
            String task_no = jsonObject.getString("task_no");
            keyFieldsMap.put("TASK_NO",task_no);
            String station_no3 = jsonObject.getString("station_no3");
            keyFieldsMap.put("STATION_NO3",station_no3);
            String pallet_position_no = jsonObject.getString("pallet_position_no");
            keyFieldsMap.put("PALLET_POSITION_NO",pallet_position_no);
//            String pallets = jsonObject.getString("pallets");
            JSONArray pallets = jsonObject.getJSONArray("pallets");
            Station station3 = stationService.getStationByNo(station_no3);
            if (station3!=null){
                stationNameL1 = station3.getStationNoL1();
            }else {
                stationNameL1="XTJK";
            }
//            String request_data = jsonObject.getString("request_data");
            //（4）验证生产任务编号task_no是否为空。如果为空，打印日志“【LES向ATS发送来料托盘清单】生产任务编号（task_no）不能为空”，
            // 给“返回值变量”（responseBody）属性赋值：response_result等于4501；response_data与日志打印内容相同，返回responseBody。
            if (StringUtils.isEmpty(task_no)){
                iicpResponseBody.setResponse_result(4501);
                iicpResponseBody.setResponse_data("【LES向ATS发送来料托盘清单】生产任务编号（task_no）不能为空");
                log.error(logService.formatMap("【LES向ATS发送来料托盘清单】生产任务编号（task_no）不能为空",stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                return iicpResponseBody;
            }
            //（5）验证三级工位编号station_no3是否为空。如果为空，打印日志“【LES向ATS发送来料托盘清单】三级工位编号（station_no3）不能为空”，
            // 给“返回值变量”（responseBody）属性赋值：response_result等于4502；response_data与日志打印内容相同，返回responseBody。
            if (StringUtils.isEmpty(station_no3)){
                iicpResponseBody.setResponse_result(4502);
                iicpResponseBody.setResponse_data("【LES向ATS发送来料托盘清单】三级工位编号（station_no3）不能为空");
                log.error(logService.formatMap("【LES向ATS发送来料托盘清单】三级工位编号（station_no3）不能为空",stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                return iicpResponseBody;
            }
            //（6）验证生产任务。根据前面步骤获取的生产任务编号task_no，通过生产任务表（TASKS），获取生产任务实体task。
            // 如果生产任务实体task为空，打印日志“【LES向ATS发送来料托盘清单】生产任务编号（task_no）不存在”，
            // 给“返回值变量”（responseBody）属性赋值：response_result等于4503；response_data与日志打印内容相同，返回responseBody。
            Tasks tasks = receiveTaskService.findByField("task_no", task_no);
            if (tasks==null){
                iicpResponseBody.setResponse_result(4503);
                iicpResponseBody.setResponse_data("【LES向ATS发送来料托盘清单】生产任务编号（task_no）不存在");
                log.error(logService.formatMap("【LES向ATS发送来料托盘清单】生产任务编号（task_no）不存在",stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                return iicpResponseBody;
            }
            //（7）验证三级工位。
            if (station3==null){
                iicpResponseBody.setResponse_result(4504);
                iicpResponseBody.setResponse_data("【LES向ATS发送来料托盘清单】三级工位编号（station_no3）不存在");
                log.error(logService.formatMap("【LES向ATS发送来料托盘清单】三级工位编号（station_no3）不存在",stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                return iicpResponseBody;
            }else {
                int status = station3.getStatus();
                if (status!=1){
                    iicpResponseBody.setResponse_result(4505);
                    iicpResponseBody.setResponse_data("LES向ATS发送来料托盘清单】三级工位编号（station_no3）未启用");
                    log.error(logService.formatMap("LES向ATS发送来料托盘清单】三级工位编号（station_no3）未启用",stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                    return iicpResponseBody;
                }
            }
            int task_type = tasks.getTask_type();
            keyFieldsMap.put("TASK_TYPE", task_type==1?"配盘":"合盘");
            //（8）验证托盘位置是否为-3可申请。
            TaskSourcePallets taskSourcePallets = taskSourcePalletsService.findIsOrNot(task_no, station_no3, pallet_position_no, -3);
            if (taskSourcePallets==null){
                iicpResponseBody.setResponse_result(4508);
                iicpResponseBody.setResponse_data("【LES向ATS发送来料托盘清单】托盘位置编号（pallet_position_no）不存在或不是可申请状态");
                log.error(logService.formatMap("【LES向ATS发送来料托盘清单】托盘位置编号（pallet_position_no）不存在或不是可申请状态",stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                return iicpResponseBody;
            }
            //---------------------------------------2023/12/05 新增   开始-------------------------------------------------
            PalletBasic palletBasic = null;
            //（9）定义变量“托盘数据错误数量”int palletErrorQty = 0。
            int palletErrorQty = 0;
            /**
             * （10）定义变量“可使用的来料托盘列表”(usablePallets);
             */
            JSONArray usablePallets = new JSONArray();
            //（10）验证来料托盘列表 pallets 。如果“来料托盘列表”（pallets）不为空，遍历“来料托盘列表”，执行以下逻辑：
            if (null != pallets || 0 != pallets.size()) {
                for (int i=0;i<pallets.size();i++) {
                    //数组内的对象palletObj
                    JSONObject palletObj = pallets.getJSONObject(i);
                    String ccs_pallet_no = palletObj.getString("ccs_pallet_no");
                    if (StringUtils.isEmpty(ccs_pallet_no)) {
                        //【LES向ATS发送来料托盘清单】中控托盘编号（ccs_pallet_no）不能为空”，变量“托盘数据错误数量”加1，跳过本条数据。
                        //iicpResponseBody.setResponse_result();
                        String msg = "【LES向ATS发送来料托盘清单】中控托盘编号（ccs_pallet_no）不能为空";
                        iicpResponseBody.setResponse_data(msg);
                        iicpResponseBody.setResponse_result(4510);
                        log.error(logService.formatMap(msg, stationNameL1, JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                        palletErrorQty += 1;
                        continue;
                    }
                    /**
                     *判断“中控托盘编号”是否已呼叫、已就绪或执行中。
                     * 通过“生产任务来料托盘表”TASK_SOURCE_PALLETS查询，
                     * 查询条件：“来料托盘中控编号”等于当前“中控托盘编号”，
                     * 并且“来料托盘执行状态”在“-2申请中（已呼叫）、0未执行（已就绪）、1执行中（使用中）”范围内。
                     * 如果查询结果不为空，变量“托盘数据错误数量”加1，跳过本条数据。     source_ccs_pallet_no
                     */
                    TaskSourcePallets sourcePallets = taskSourcePalletsService.findByField("source_ccs_pallet_no", ccs_pallet_no);
                    if (sourcePallets!=null){
                        String msg = "【LES向ATS发送来料托盘清单】中控托盘编号（ccs_pallet_no）已存在"+ccs_pallet_no;
                        iicpResponseBody.setResponse_data(msg);
                        iicpResponseBody.setResponse_result(4510);
                        log.warn(logService.formatMap(msg, stationNameL1, JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                        palletErrorQty += 1;
                        continue;
                    }
                    String pallet_size_type = palletObj.getString("pallet_size_type");
                    if (StringUtils.isEmpty(pallet_size_type)) {
                        String msg = "【LES向ATS发送来料托盘清单】托盘尺寸类型（pallet_size_type）不能为空";
                        iicpResponseBody.setResponse_data(msg);
                        iicpResponseBody.setResponse_result(4511);
                        log.error(logService.formatMap(msg, stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue), keyFieldsMap));
                        palletErrorQty += 1;
                        continue;
                    }
                    JSONArray parts = palletObj.getJSONArray("parts");
                    if (null == parts || parts.size() == 0) {
                        String msg = "【LES向ATS发送来料托盘清单】工件型号列表（parts）不能为空";
                        iicpResponseBody.setResponse_data(msg);
                        iicpResponseBody.setResponse_result(4512);
                        log.error(logService.formatMap(msg, stationNameL1, JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                        palletErrorQty += 1;
                        continue;
                    }
                    boolean boo = true;
                    for (Object part : parts) {
                        JSONObject partObj = JSONObject.parseObject(JSON.toJSONString(part, SerializerFeature.WriteMapNullValue));
                        if (StringUtils.isEmpty(partObj.getString("part_model"))) {
                            String msg = "【LES向ATS发送来料托盘清单】工件型号（part_model）不能为空";
                            iicpResponseBody.setResponse_data(msg);
                            iicpResponseBody.setResponse_result(4513);
                            //如果“工件型号列表”中任意一条数据的“工件型号”为空，记录日志
                            log.error(logService.formatMap(msg, stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue), keyFieldsMap));
                            palletErrorQty += 1;
                            boo = false;
                            break;
                        }
                        if (StringUtils.isEmpty(partObj.getString("part_model_qty"))) {
                            //【LES向ATS发送来料托盘清单】工件型号数量（part_model_qty）不能为空
                            String msg = "【LES向ATS发送来料托盘清单】工件型号数量（part_model_qty）不能为空";
                            iicpResponseBody.setResponse_data(msg);
                            iicpResponseBody.setResponse_result(4514);
                            log.error(logService.formatMap(msg, stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue), keyFieldsMap));
                            palletErrorQty += 1;
                            boo = false;
                            break;
                        }
                        //如果“工件型号列表”中任意一条数据的“工件型号数量”不为正整数，记录日志
                        boolean flag = true;//true代表是正整数
                        Object qty = partObj.getString("part_model_qty");
                        if (qty instanceof Integer) {
                            int number = (Integer) qty;
                            flag = number > 0;
                        } else if (qty instanceof String) {
                            String str = (String) qty;
                            Pattern pattern = Pattern.compile("^[1-9]\\d*$");
                            flag = pattern.matcher(str).matches();
                        }
                        if (!flag) {//不是正整数
                            String msg = "【LES向ATS发送来料托盘清单】工件型号数量（part_model_qty）只能为正整数";
                            iicpResponseBody.setResponse_data(msg);
                            iicpResponseBody.setResponse_result(4515);
                            log.error(logService.formatMap(msg, stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue), keyFieldsMap));
                            palletErrorQty += 1;
                            boo = false;
                            break;
                        }
                    }
                    if (boo){
                        usablePallets.add(palletObj);
                    }
                }
            }

            String source_pallet_no = taskSourcePallets.getSource_pallet_no();
            palletBasic = palletBasicService.findByID(source_pallet_no);
            String pallet_type_id = palletBasic.getPallet_type_id();;//根据三级工位编号   与taskNO、source_pallet_status=-3取生产任务来料托盘表数据->托盘基础拿到pallet_type_id
            //（11）如果“来料托盘列表”为空或者变量“托盘数据错误数量”等于“来料托盘列表”的数量，
            if (pallets == null || pallets.size() == 0 || palletErrorQty == pallets.size()) {//执行以下步骤：
                //②　获取“可申请来料托盘数据集合”taskSourcePalletList。通过“生产任务来料托盘表”查询，
                // 查询条件：任务编号task_no等于前面步骤获取的任务编号；三级工位编号station_no3等于前面步骤获取的三级工位编号；来料托盘执行状态等于-3可申请。
                List<TaskSourcePallets> taskSourcePalletList = taskSourcePalletsService.queryByPalletPositionNoAndStatus(station_no3, -3);
                ////③　如果“可尝试的托盘类型编号列表”taskSourcePalletList不为空
                if (null != taskSourcePalletList || 0 != taskSourcePalletList.size()) {
                    //通过“ 获取工位可尝试托盘类型编号列表”方法获取“来料托盘类型列表”  palletTypeNoList
                    //生产任务实体：Tasks task
                    //三级工位实体：Station station3
                    //循环申请不同的托盘类型----start
                    List<String> palletTypeNoList = requestSourcePalletListService.getAttemptablePalletTypeNos(tasks, station3);
                    //遍历“需要使用的托盘类型列表  palletTypeNoList ”，获取与入参“托盘尺寸类型”相同数据的索引。
                    int sameAsIndex = -1;//这是相同数据的索引----用于下面接收   palletTypeNoList 与数据库相同内容的索引
                    String stationNo3 = station3.getStationNo();//三级工位编号   与taskNO、source_pallet_status=-3   取生产任务来料托盘表数据(上面取了而且验空了)
                    if (StringUtils.isNotEmpty(stationNo3)) {
                        for (int i = 0; i < palletTypeNoList.size(); i++) {
                            if (palletTypeNoList.get(i).equals(pallet_type_id)) {
                                sameAsIndex = i;
                            }
                        }
                        if (sameAsIndex != palletTypeNoList.size() - 1) {
                            //如果索引不是“需要使用的托盘类型列表”的最后一条，打印正常日志
                            String msg = "【LES向ATS发送来料托盘清单】没有所需类型的来料托盘,继续请求下一个类型的来料托盘清单";
                            iicpResponseBody.setResponse_result(0);
                            iicpResponseBody.setResponse_data(msg);
                            //不需要查看报文
                            //JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),
                            log.info(logService.formatMap(msg, stationNameL1, keyFieldsMap));
                            log.debug(logService.formatMap("LES向ATS发送来料托盘清单方法中调用ATS向LES请求来料托盘清单方法1",stationNameL1,null,null));
                            //启动子线程，使用索引的下一条托盘类型调用“ATS向LES请求来料托盘清单”接口
                            final int finalSameIndex = sameAsIndex;
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    try {
                                        // 调用“ATS向LES请求来料托盘清单”
                                        /**
                                         * ATS向LES请求来料托盘清单
                                         *  taskNo （生产任务编号）
                                         *  stationNo3 （三级工位编号）
                                         * String palletTypeNo（上一次尝试的托盘类型编号）
                                         */
                                        requestSourcePalletListService.requestSourcePalletList(task_no, station_no3, pallet_type_id);
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                        String msg = "启动子线程（ATS向LES请求来料托盘清单）出现异常";
                                        iicpResponseBody.setResponse_data(msg);
                                        iicpResponseBody.setResponse_result(4516);
                                        logUtil.logException("XTJK", e,msg , 1, keyFieldsMap, JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue), iicpResponseBody);
                                        //log.error(logService.formatMap("启动子线程（ATS向LES请求来料托盘清单）出现异常", "XTJK",JSON.toJSONString(iicpRequestBody)+JSON.toJSONString(iicpResponseBody),keyFieldsMap));
                                    }
                                }
                            }).start();
                        }else {//如果索引是“需要使用的托盘类型列表”的最后一条,打印正常日志
                            String msg = "【LES向ATS发送来料托盘清单】LES没有工位所需托盘类型的来料托盘,等待一分钟后重新请求来料托盘清单";
                            iicpResponseBody.setResponse_result(0);
                            iicpResponseBody.setResponse_data(msg);
                            ////不需要查看报文
                            //JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),
                            log.info(logService.formatMap(msg, stationNameL1, keyFieldsMap));
                            log.debug(logService.formatMap("LES向ATS发送来料托盘清单方法中调用ATS向LES请求来料托盘清单方法2",stationNameL1,null,null));
                            //启动子线程，在子线程内部等待一分钟后调用“ATS向LES请求来料托盘清单”接口（托盘类型编号为空）
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    try {
                                        // 调用“ATS向LES请求来料托盘清单”
                                        /**
                                         * ATS向LES请求来料托盘清单
                                         *  taskNo （生产任务编号）
                                         *  stationNo3 （三级工位编号）
                                         * String palletTypeNo（上一次尝试的托盘类型编号）
                                         */
                                        Thread.sleep(60 * 1000);
                                        requestSourcePalletListService.requestSourcePalletList(task_no, station_no3, null);
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                        String msg = "启动子线程（ATS向LES请求来料托盘清单）出现异常";
                                        iicpResponseBody.setResponse_data(msg);
                                        iicpResponseBody.setResponse_result(4516);
                                        logUtil.logException("XTJK", e,msg , 1, keyFieldsMap, JSON.toJSONString(iicpRequestBody), iicpResponseBody);
                                        //log.error(logService.formatMap("启动子线程（ATS向LES请求来料托盘清单）出现异常", "XTJK",JSON.toJSONString(iicpRequestBody)+JSON.toJSONString(iicpResponseBody),keyFieldsMap));
                                    }
                                }
                            }).start();
                        }
                    }
                    //循环申请不同的托盘类型----end
                }else {
                    //如果“可申请来料托盘数据集合”taskSourcePalletList 为空
                    if (null == taskSourcePalletList || 0 == taskSourcePalletList.size()) {
                        String msg = "【LES向ATS发送来料托盘清单】没有申请来料托盘清单";
                        iicpResponseBody.setResponse_result(4506);
                        iicpResponseBody.setResponse_data(msg);
                        log.error(logService.formatMap(msg, stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                        return iicpResponseBody;
                    }
                    String msg = "【LES向ATS发送来料托盘清单】没有可尝试的托盘类型";
                    iicpResponseBody.setResponse_result(4518);
                    iicpResponseBody.setResponse_data(msg);
                    log.error(logService.formatMap(msg, stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                    return iicpResponseBody;
                }

            }else {
                //（12）获取任务工位所需配盘合盘工件集合 partList。
                List<SourcePalletPreplan> partList = sourcePalletPreplanService.findListByField("task_no", task_no);
                if (partList==null){
                    iicpResponseBody.setResponse_result(4507);
                    iicpResponseBody.setResponse_data("【LES向ATS发送来料托盘清单】未规划需配盘/合盘工件");
                    log.error(logService.formatMap("【LES向ATS发送来料托盘清单】未规划需配盘/合盘工件",stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                    return iicpResponseBody;
                }
                //（14）获取托盘类型实体palletType。通过“托盘类型配置表”  查询条件：主键id入参获取的 托盘类型编号。

                PalletType palletType = palletTypeService.findByField("id", pallet_type_id);
                // （16）获取托 盘可放置工件尺寸类型集合 List<String> partTypeList。
                List<Integer> partTypeList = new ArrayList<>();
                if (null != palletType) {
                    //（15）获取托盘尺寸类型编号palletSizeType。为前面步骤获取的“托盘类型实体”palletType的“托盘类型编号”属性。
                    String palletSizeType = palletType.getSize_type_no();
                    //（16）获取托 盘可放置工件尺寸类型集合List<String> partTypeList。
                    String[] split = palletType.getPart_types().split(",");
                    for (String s : split) {
                        partTypeList.add(Integer.parseInt(s));
                    }
                }
                //（17）整理“托盘位置所需配盘合盘工件集合”partMap。
                HashMap<String, Integer> partMap = new HashMap<>();
                for (SourcePalletPreplan part : partList) {
                    //①　如果工件尺寸类型sizeTypeNo不在“托盘可放置工件尺寸类型集合”partTypeList中，跳过当前数据，继续遍历下一条数据。
                    if (!partTypeList.contains(part.getSize_type_no())){
                        continue;
                    }
                    //②　“托盘位置所需配盘合盘工件集合”partMap添加数据，key等于工件型号，value等于工件型号数量。
                    partMap.put(part.getPart_model(),part.getPalletized_qty());
                }
                //（18）定义变量“来料托盘可用工件数量集合” List<Object[2]> (object[0]中控托盘编号，object[1]可用工件数量)palletPartList。
                ArrayList<Object[]> palletPartList = new ArrayList<>();
                //（19）遍历前面步骤获取的“来料托盘列表”（pallets），对于每条数据执行以下逻辑：   - “可使用的来料托盘列表”
                List<String> ccsPalletNoList = new ArrayList<>();
                for(int i=0;i<usablePallets.size();i++){
                    JSONObject palletJsonObj = usablePallets.getJSONObject(i);
                    //①　获取中控托盘编号。通过ccs_pallet_no属性获取。
                    String ccs_pallet_no = palletJsonObj.getString("ccs_pallet_no");
                    ccsPalletNoList.add(ccs_pallet_no);
                    //②　定义变量可用工件数量int partQty=0.
                    int partQty=0;
                    //③　获取托盘中工件型号列表 palletPartList。通过parts属性获取。
                    JSONArray parts = palletJsonObj.getJSONArray("parts");
                    //④　遍历托盘中工件型号列表 parts，
                    for (int j = 0; j < parts.size(); j++) {
                        String part_model = parts.getJSONObject(j).getString("part_model");
                        int part_model_qty = parts.getJSONObject(j).getIntValue("part_model_qty");
                        if (partMap.keySet().contains(part_model)) {
                            Integer num = partMap.get(part_model);
                            int currentPartQty = 0;
                            if (num < part_model_qty) {
                                currentPartQty = num;
                            } else {
                                currentPartQty = part_model_qty;
                            }
                            partQty = partQty + currentPartQty;
                        }
                    }
                    //⑤　如果“可用工件数量”大于0，则向“来料托盘可用工件数量集合”palletPartList 中添加数据。object[0]等于中控托盘编号，object[1]等于可用工件数量。
                    Object[] objects = new Object[2];
                    if (partQty > 0){
                        objects[0]=ccs_pallet_no;
                        objects[1]=partQty;
                        palletPartList.add(objects);
                    }
                }
                keyFieldsMap.put("CCS_PALLET_NO", ccsPalletNoList.toArray(new String[ccsPalletNoList.size()]));

                //（20）如果变量“来料托盘可用工件数量集合” palletPartList 为空
                if (palletPartList == null || palletPartList.size() == 0) {
                    iicpResponseBody.setResponse_result(4509);
                    iicpResponseBody.setResponse_data("【LES向ATS发送来料托盘清单】来料托盘列表（pallets）中没有可以使用的工件");
                    log.error(logService.formatMap("【LES向ATS发送来料托盘清单】来料托盘列表（pallets）中没有可以使用的工件", stationNameL1, JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue) + JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue), keyFieldsMap));
                    //循环申请不同的托盘类型----start
                    List<String> palletTypeNoList = requestSourcePalletListService.getAttemptablePalletTypeNos(tasks, station3);
                    //遍历“需要使用的托盘类型列表  palletTypeNoList ”，获取与入参“托盘尺寸类型”相同数据的索引。
                    int sameAsIndex = -1;//这是相同数据的索引----用于下面接收   palletTypeNoList 与数据库相同内容的索引
                    String stationNo3 = station3.getStationNo();//三级工位编号   与taskNO、source_pallet_status=-3   取生产任务来料托盘表数据(上面取了而且验空了)
                    if (StringUtils.isNotEmpty(stationNo3)) {
                        for (int i = 0; i < palletTypeNoList.size(); i++) {
                            if (palletTypeNoList.get(i).equals(pallet_type_id)) {
                                sameAsIndex = i;
                            }
                        }
                        if (sameAsIndex != palletTypeNoList.size() - 1) {
                            //如果索引不是“需要使用的托盘类型列表”的最后一条，打印正常日志
                            String msg = "【LES向ATS发送来料托盘清单】没有所需类型的来料托盘,继续请求下一个类型的来料托盘清单";
                            iicpResponseBody.setResponse_result(0);
                            iicpResponseBody.setResponse_data(msg);
                            //不需要查看报文
                            //JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue) + JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),
                            log.info(logService.formatMap(msg, stationNameL1, keyFieldsMap));
                            log.debug(logService.formatMap("LES向ATS发送来料托盘清单方法中调用ATS向LES请求来料托盘清单方法3",stationNameL1,null,null));
                            //启动子线程，使用索引的下一条托盘类型调用“ATS向LES请求来料托盘清单”接口
                            final int finalSameIndex = sameAsIndex;
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    try {
                                        // 调用“ATS向LES请求来料托盘清单”
                                        /**
                                         * ATS向LES请求来料托盘清单
                                         *  taskNo （生产任务编号）
                                         *  stationNo3 （三级工位编号）
                                         * String palletTypeNo（上一次尝试的托盘类型编号）
                                         */
                                        Thread.sleep( 1000);
                                        requestSourcePalletListService.requestSourcePalletList(task_no, station_no3, pallet_type_id);
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                        String msg = "启动子线程（ATS向LES请求来料托盘清单）出现异常";
                                        iicpResponseBody.setResponse_data(msg);
                                        iicpResponseBody.setResponse_result(4516);
                                        logUtil.logException("XTJK", e,msg , 1, keyFieldsMap, JSON.toJSONString(iicpRequestBody), iicpResponseBody);
                                        //log.error(logService.formatMap("启动子线程（ATS向LES请求来料托盘清单）出现异常", "XTJK",JSON.toJSONString(iicpRequestBody)+JSON.toJSONString(iicpResponseBody),keyFieldsMap));
                                    }
                                }
                            }).start();
                        }else {//如果索引是“需要使用的托盘类型列表”的最后一条,打印正常日志
                            String msg = "【LES向ATS发送来料托盘清单】LES没有工位所需托盘类型的来料托盘,等待一分钟后重新请求来料托盘清单";
                            iicpResponseBody.setResponse_result(0);
                            iicpResponseBody.setResponse_data(msg);
                            // //不需要查看报文
                            //JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue) + JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),
                            log.info(logService.formatMap(msg, stationNameL1, keyFieldsMap));
                            log.debug(logService.formatMap("LES向ATS发送来料托盘清单方法中调用ATS向LES请求来料托盘清单方法4",stationNameL1,null,null));
                            //启动子线程，在子线程内部等待一分钟后调用“ATS向LES请求来料托盘清单”接口（托盘类型编号为空）
                            new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    try {
                                        // 调用“ATS向LES请求来料托盘清单”
                                        /**
                                         * ATS向LES请求来料托盘清单
                                         *  taskNo （生产任务编号）
                                         *  stationNo3 （三级工位编号）
                                         * String palletTypeNo（上一次尝试的托盘类型编号）
                                         */
                                        Thread.sleep(60 * 1000);
                                        requestSourcePalletListService.requestSourcePalletList(task_no, station_no3, null);
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                        String msg = "启动子线程（ATS向LES请求来料托盘清单）出现异常";
                                        iicpResponseBody.setResponse_data(msg);
                                        iicpResponseBody.setResponse_result(4516);
                                        logUtil.logException("XTJK", e,msg , 1, keyFieldsMap, JSON.toJSONString(iicpRequestBody), iicpResponseBody);
                                        //log.error(logService.formatMap("启动子线程（ATS向LES请求来料托盘清单）出现异常", "XTJK",JSON.toJSONString(iicpRequestBody)+JSON.toJSONString(iicpResponseBody),keyFieldsMap));
                                    }
                                }
                            }).start();
                        }
                    }
                    //循环申请不同的托盘类型----end
                    return iicpResponseBody;
                }
                //（21）获取“可就绪的空托盘位置”。调用 “获取工位现有可用的来料托盘位置编号列表”方法获取，如果“工位现有可用的来料托盘位置编号列表”不为空，获取第一条数据。
                /**
                 * 返回值	托盘位置编号列表： List<String> palletPositionNos
                 *  task         	生产任务实体（必须）
                 *  station3     	三级工位实体（必须）
                 *  palletTypeNo 	托盘类型编号（如果需要查询可用的来料托盘位置时，传null）
                 */
                List<String> palletPositionNos = palletService.getUsableSourcePalletPositionNos(tasks, station3, pallet_type_id,1);
                String canPalletPosition = "";
                if (null != palletPositionNos && 0 != palletPositionNos.size()) {
                    canPalletPosition = palletPositionNos.get(0);
                }
                //(22)如果“可就绪的空托盘位置”为空，调用“规划出空托盘位置”方法获取（入参“托盘类型编号”为必填），结束处理。
                if (StringUtils.isEmpty(canPalletPosition)) {
                    /**
                     *  task 	生产任务实体
                     *  station3 	三级工位实体
                     *  palletType 		托盘类型（可空）
                     */
                    String msg1 = "【LES向ATS发送来料托盘清单方法】调用【规划出空托盘位置】，pallet_type_id 为【"+pallet_type_id+"】";
                    schedueTaskService.planEmptyPalletPosition(tasks, station3, pallet_type_id,msg1);
                    //todo
                    String msg = "【LES向ATS发送来料托盘清单】成功接收，可就绪位置为空，已规划空托盘位置";
                    iicpResponseBody.setResponse_data(msg);
                    log.info(logService.formatMap(msg,stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
                    return iicpResponseBody;
                }
                //（23）获取需要呼叫的来料托盘中控托盘编号 needCcsPalletNo。
                // 在“来料托盘可用工件数量集合”palletPartList中找到object[1] 可用工件数量最大的中控托盘编号 object[0]。
                int currentMax = -1;
                String needCcsPalletNo = null;
                for (Object[] arr : palletPartList) {
                    int currentValue =Integer.parseInt(StringUtils.getStringValue(arr[1]));
                    if(currentMax == -1 || currentValue > currentMax){
                        currentMax = currentValue;
                        needCcsPalletNo = StringUtils.getStringValue(arr[0]);
                    }
                }
                final int palletTypeIdFinal = StringUtils.getIntegerValue(pallet_type_id);
                final String needCssPalletNoFinal = needCcsPalletNo;
                final String canPPostionfinal = canPalletPosition;
                if (palletBasic != null) {
                    PalletBasic finalPalletBasic = palletBasic;
                    log.debug(logService.formatMap("LES向ATS发送来料托盘清单方法中调用ATS向LES呼叫托盘方法", stationNameL1,"", null));
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                /**
                                 * 调用“ATS向LES呼叫托盘”接口
                                 *  pallet_position_no 托盘位置编号
                                 *  css_pallet_no      中控托盘编号
                                 *  pallet_usage       托盘用途
                                 *  pallet_type        托盘尺寸类型
                                 *  task_no            生产任务编号
                                 *  ATS向LES呼叫托盘
                                 */

                                Thread.sleep(1000);
                                requestPalletService.requestPallet(finalPalletBasic.getPallet_no(),canPPostionfinal, needCssPalletNoFinal, 1, palletTypeIdFinal,task_no,station3);
                            } catch (Exception e) {
                                e.printStackTrace();
                                String msg = "启动子线程（ATS向LES请求来料托盘清单）出现异常";
                                iicpResponseBody.setResponse_data(msg);
                                iicpResponseBody.setResponse_result(4516);
                                log.error(logService.formatMap(msg, "XTJK",keyFieldsMap));
                            }
                        }
                    }).start();
                }

                //（26）清理来料托盘预规划记录表记录。
                sourcePalletPreplanService.deleteByTaskNo(task_no);
            }
            ////---------------------------------------2023/12/05 新增   末尾-------------------------------------------------
        }catch (Exception e){
            String msg = "【LES向ATS发送来料托盘清单】处理异常";
            iicpResponseBody.setResponse_data(msg);
            iicpResponseBody.setResponse_result(4517);
            log.error(logService.formatMap(msg,stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
            e.printStackTrace();
            return iicpResponseBody;
        }
        //（27）打印成功日志
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data("【LES向ATS发送来料托盘清单】成功接收");
        log.info(logService.formatMap("【LES向ATS发送来料托盘清单】成功接收",stationNameL1,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody,SerializerFeature.WriteMapNullValue),keyFieldsMap));
        return iicpResponseBody;
    }
}
