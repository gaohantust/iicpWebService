package com.tjpd.sortingMatching.ccs.startSortTask.servive;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.startTask.servive.StartTaskCommonService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.SteelReadyVisionSenderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class RecognizeSteelPositionService {
    @Autowired
    private StationService stationService;
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private StartTaskCommonService startTaskCommonService;

    protected final static Logger log = LoggerFactory.getLogger(RecognizeSteelPositionService.class);

    private LogService logService = new LogService();
    /**
     * 8.1.4.6.识别钢板位置工位钢板就位
     * 方法名称：recognizeSteelPosition
     * 输入参数：
     * 生产任务实体列表List<Task> tasks
     * 主方法RequestBody转换后的对象 JSONObject jsonObject
     * 二级工位实体 Station station2
     * 返回值：
     * ResponseBody
     */
    public IicpResponseBody recognizeSteelPosition(List<Tasks> tasks, JSONObject jsonObject, Station station2) throws Exception {
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        //(1)获取“三级工位实体”。通过入参“二级工位实体”和工位状态（-3仅已启用和已禁用）获取子工位实体列表，设置“三级工位实体”为子工位实体列表中的第一条数据。
        List<Station> stationList = stationService.cloudStations(-3, station2.getId(), null, 3,2301);
        Station station3 = null;
        if (stationList!=null&&!stationList.isEmpty()) {
            station3 = stationList.get(0);
        }else {
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data("调用【识别钢板位置工位钢板就位】未获取到三级工位信息");

            log.error(logService.formatMap("调用【识别钢板位置工位钢板就位】未获取到三级工位信息", station2.getStationNoL1(), null,keyFieldsMap));
            return iicpResponseBody;

        }
        //(2)定义JSONArray类型变量“生产任务信息列表”。
        JSONArray productionTaskInfoList = new JSONArray();
        //获取入参“request_data”的属性值，
        // 如果为JSONObject类型，将获取的属性值添加到“生产任务信息列表”变量中。如果为JSONArray类型，设置“生产任务信息列表”变量为获取的属性值。
        Object requestData = jsonObject.get("request_data");
        if (requestData instanceof JSONObject) {
            productionTaskInfoList.add(requestData);
        }else if (requestData instanceof JSONArray) {
            productionTaskInfoList = (JSONArray) requestData;
        }
        //(3)定义变量“钢板就位报文文件名”。{yyyyMMddHHmmssSSS}_startSorting.json。
        SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        Date date = new Date();
        String fileName = sdfsss.format(date) + "_startSorting.json";
        //(4)将生产任务信息更新到数据库。遍历入参“生产任务实体列表”，对于每条生产任务执行以下逻辑：
        for (Tasks task : tasks) {
        //①　获取“生产任务信息”，通过“生产任务编号”从“生产任务信息列表”筛选。
            JSONObject productionTaskInfo = null;
            for (int i = 0; i < productionTaskInfoList.size(); i++) {
                JSONObject productionTaskInfoTemp = productionTaskInfoList.getJSONObject(i);
                if (productionTaskInfoTemp.getString("task_no").equals(task.getTask_no())) {
                    productionTaskInfo = productionTaskInfoTemp;
                    break;

                }
            }
            if (productionTaskInfo != null) {
                task.setStart_soring_filename(fileName);
                task.setStart_time(date);
                //②　调用“钢板就位初始化生产任务”方法
                startTaskCommonService.initTaskWhenSteelReady(station2, task, productionTaskInfo);
            }

        }
        //(5)根据入参“二级工位实体”的“工位编号”修改“工位运行状态表”中“工位运行状态”为“1（处理中）”、“安全标志状态”字段为0（清除）。
        StationRunStatus stationRunStatus = stationRunStatusService.findByID(station2.getStationNo());
        stationRunStatus.setRunning_status(1);
        stationRunStatus.setSafety_mark_status(0);
        stationRunStatusService.save(stationRunStatus);


        //(6)调用监控中心的“删除套料图”方法。入参说明：套料图型号为“DUMMY”+入参“生产任务实体列表”第一条数据的“任务组编号”。
        String monitorCenterUrl = stationService.getParam("monitor_center_url");
        String postUrl = monitorCenterUrl + "/iicp/drawing/deleteCasing";
        JSONObject data = new JSONObject();
        String casingModel = "DUMMY" + tasks.get(0).getTask_group_no();
        data.put("casingModel", casingModel);
        Map<String,Object> returnMap = PostUtil.sendPost("",postUrl, JSON.toJSONString( data));
        JSONObject respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
        String code = respnseObject.getString("code");
        keyFieldsMap.put("casing_model",casingModel);
        if(!"0".equals(code)){
//            keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+ respnseObject.getString("message"));
            log.error(logService.formatMap("调用【删除套料图】数据接口出现问题", station2.getStationNoL1(), JSON.toJSONString(data)+JSON.toJSONString(respnseObject),keyFieldsMap));

        }else {
            log.info(logService.formatMap("调用【删除套料图】数据接口成功", station2.getStationNoL1(), JSON.toJSONString(data)+JSON.toJSONString(respnseObject),keyFieldsMap));
        }
        //(7)向视觉发送钢板就位报文。
            //①　获取“钢板就位报文发送路径”。设置为“二级工位实体”的“视觉报文共享文件夹根目录”+“三级工位实体”的“工位简称”。
        String sendPath = "";
        if (station3 != null) {
            sendPath = station3.getVisionShareFolder();

            if (sendPath.contains("{STATION_SHORT_NAME3}")){
                sendPath = sendPath.replace("{STATION_SHORT_NAME3}",station3.getStationShortName());
            }
            if (!sendPath.endsWith("\\")) {
                sendPath = sendPath + "\\";
            }
        }
        //②　组织“钢板就位报文”。
        /**
         * status	Int	是
         * message	String	否
         * data	Json Object	是
         * 	robot_station	String	是
         * 	use_type	Int	是
         * 	notify_complete	Int	否
         * 	steel_info	JSON Array	是
         * 		model	String	是
         * 		station	String	是
         * 		station_sn	Int	是
         * 		steel_no	String	是
         * 		position_type	Int	是
         * 		offset_x	Double	是
         * 		offset_y	Double	是
         * 		offset_angle	Double	是
         * 		steel_length	Double	是
         * 		steel_width	Double	是
         * 		steel_thickness	Double	是
         * 		total_part_qty	int	是
         * 	parts	JSON Array	是
         * 		station_sn	Int	是
         * 		sort_no	Int	是
         * 		part_model	String	是
         * 	camera	JSON Object
         * 		exposure_time	int
         * web_share_path	String	是
         */
        // 按照“分拣子系统数据接口（与视觉系统）”文档的“发送钢板就位信号”接口组织，其中，字符串类型变量设置为空字符串，数字类型变量设置为0，“钢板工件信息数组”设置为空数组。

        JSONObject json = new JSONObject()   ;
        json.put("status", 0);
        json.put("message", "");

        Map <String,Object> dataMap = new LinkedHashMap<>()   ;

        data.put("robot_station", "");
        data.put("use_type", 0);
        data.put("notify_complete", 0);
        json.put("data", dataMap);
        Map <String,Object> steelInfo = new LinkedHashMap<>()   ;
        steelInfo.put("model", "");
        steelInfo.put("station", "");
        steelInfo.put("station_sn", 0);
        steelInfo.put("steel_no", "");
        steelInfo.put("position_type", 0);
        steelInfo.put("offset_x", 0.0);
        steelInfo.put("offset_y", 0.0);
        steelInfo.put("offset_angle", 0.0);
        steelInfo.put("steel_length", 0.0);
        steelInfo.put("steel_width", 0.0);
        steelInfo.put("steel_thickness", 0.0);
        steelInfo.put("total_part_qty", 0);
        steelInfo.put("parts", new ArrayList<>());
        steelInfo.put("camera", new LinkedHashMap<>());
        dataMap.put("steel_info", steelInfo);
        json.put("web_share_path", sendPath);
        //③　调用“发送钢板就位信号发送器实现类”方法。
            //三级工位实体：“三级工位实体”
            //目标目录：“钢板就位报文发送路径”
            //json文件名称：“钢板就位报文文件名”
            //json文件内容：“钢板就位报文”
            //原始图片路径：空
            //可变长度参数：[“发送成功，等待视觉系统识别钢板位置”，“发送视觉识别钢板位置报文失败”]
            //设置ResponseBody的信息为“从中控子系统接收【接收钢板就位】用于识别钢板位置，完成接收处理”，状态代码为“0”，返回ResponseBody。
        log.debug(logService.formatMap("向视觉子系统发送【发送钢板就位信号】开始处理", station2.getStationNoL1(), null,keyFieldsMap));
        String steelReadyBeanName = "SteelReadyVisionSenderService";
//        if (StringUtils.isEmpty(steelReadyBeanName)){
//            iicpResponseBody.setResponse_data("未配置【发送钢板就位信号发送器实现类】");
//            iicpResponseBody.setResponse_result(1);
//            log.error(logService.formatMap("调用【识别钢板位置工位钢板就位】未配置{发送钢板就位信号发送器实现类}", station2.getStationNoL1(), null,keyFieldsMap));
//
//            return iicpResponseBody;
//
//        }
        DefaultVisionSenderService.OperationResult send = DefaultVisionSenderService.getSender(steelReadyBeanName, SteelReadyVisionSenderService.class)
                .send(station3, sendPath, fileName, json,null,keyFieldsMap);
        log.debug(logService.formatMap("向视觉子系统发送【发送钢板就位信号】完成处理", station2.getStationNoL1(), null,keyFieldsMap));


        iicpResponseBody.setResponse_data("从中控子系统接收【接收钢板就位】用于识别钢板位置，完成接收处理");
        iicpResponseBody.setResponse_result(0);
        return iicpResponseBody;
    }
    /**
     * 8.1.4.7.组织识别钢板工件报文列表
     * 方法名称：recognizeSteelPartPosition
     * 输入参数：
     * 生产任务列表 List<Task>
     * 抓取二级工位实体 Station grabStation2
     * 识别工件二级工位实体 Station station2
     * 识别工件三级工位实体 Station station3
     * ResponseBody
     * 返回值：
     * List<JSONObject> startSorting列表
     */
    public List<JSONObject> recognizeSteelPartPosition(List<Tasks> tasksList, Station grabStation2,Station station2,Station station3, IicpResponseBody iicpResponseBody) {

        //(1)定义常量“联抓工件发送钢板就位工件数量最小值”，默认为5。
        final int minSteelPartQty = 5;
        //(2)定义变量“当前钢板信息”JSONObject
        JSONObject steelInfo = new JSONObject();
        //(3)定义返回值变量“startSorting列表”。
        List<JSONObject> startSortingList = new ArrayList<>();
        //(4)获取“需发送识别的工件信息列表”，
        // 通过“托盘预码放工件信息实时表”查询，
        // 查询条件：“二级工位编号”为入参“抓取二级工位实体”的“工位编号”、“任务组编号”为入参“生产任务列表”第一条数据的“任务组编号”，“分拣状态”为“0未分拣”、“联抓编号”不为空。
        // 按照“任务顺序号”正序、“联抓编号”倒序排序。
        String taskGroupNo = tasksList.get(0).getTask_group_no();
        String sql = "select * from pallet_pre_allocate_part_realtimes where " +
                "station_no = '"+grabStation2.getStationNo()+"' " +
                "and task_group_no = '"+taskGroupNo+"' " +
                "and status = 0 " +
                "and joint_grab_no is not null " +
                "order by task_no asc,joint_grab_no desc";
        List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.findBeanListBySql(PalletPreAllocatePartRealtimes.class, sql);
        //(5)定义变量“上一生产任务编号”String lastTaskNo，默认值为空字符串。
        String lastTaskNo = "";
        //(6)定义变量“上一联抓编号”，默认为空字符串。
//        String lastJointGrabNo = "";
        //(7)定义变量“钢板信息数组”JSONArray。
        JSONArray steelInfoArray = new JSONArray();
        //(8)定义变量“钢板工件信息数组”JSONArray
        JSONArray steelPartInfoArray = new JSONArray();
        int j=0;
        //(9)遍历“需发送识别的工件信息列表”，执行以下逻辑：
        for (int i = 0; i < palletPreAllocatePartRealtimesList.size(); i++) {
            PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesList.get(i);
            //①　如果当前工件的“生产任务编号”不为“上一生产任务编号”，执行以下逻辑：
            String taskNo = palletPreAllocatePartRealtimes.getTask_no();
            if (!taskNo.equals(lastTaskNo)) {
                //1)调用“组织钢板信息数据”方法，将方法返回值赋值给“当前钢板信息”变量。方法入参说明：
                //生产任务实体：通过入参“生产任务列表”筛选，筛选条件：“生产任务编号”为当前工件的“生产任务编号”
                Tasks task = tasksList.stream().filter(t -> t.getTask_no().equals(palletPreAllocatePartRealtimes.getTask_no())).findFirst().get();
                //二级工位实体：入参“二级工位实体”
                steelInfo = getSteelInfoJsonObject(task, station2);
                //2)将当前工件的“生产任务编号”赋值给“上一生产任务编号”。
                lastTaskNo = taskNo;
                //3)将“钢板信息”添加到“钢板信息数组”中。
                steelInfoArray.add(steelInfo);
            }
            //②　如果“钢板信息数组”为空，把“当前钢板信息”添加到“钢板信息数组”中。
            if (steelInfoArray.isEmpty()) {
                steelInfoArray.add(steelInfo);
            }
            //③　组装“钢板工件信息”。根据“分拣子系统数据接口（与视觉系统）”文档中“发送钢板就位信号”接口的“钢板工件信息数组”组装数据。属性说明：
            JSONObject steelPartInfo = new JSONObject();
            //钢板工位顺序号：“当前钢板信息”的“钢板顺序号”
            steelPartInfo.put("station_sn", steelInfo.get("station_sn"));
            //工件序号：当前工件的“工件序号”
            steelPartInfo.put("sort_no", palletPreAllocatePartRealtimes.getSort_number());
            //工件型号：当前工件的“工件型号”
            steelPartInfo.put("part_model", palletPreAllocatePartRealtimes.getPart_model());
            //④　将组装后的“钢板工件信息”添加到“钢板工件信息数组”中。
            steelPartInfoArray.add(steelPartInfo);
//            //⑤　如果当前工件的“联抓编号”不为“上一联抓编号”，
//            // 并且“钢板工件信息数组”的长度大于等于“联抓工件发送钢板就位工件数量最小值”，或者当前工件为最后一条记录，执行以下逻辑：
//            if ((!palletPreAllocatePartRealtimes.getJoint_grab_no().equals(lastJointGrabNo) && steelPartInfoArray.size() >= minSteelPartQty) || palletPreAllocatePartRealtimes.getId().equals(palletPreAllocatePartRealtimesList.get(palletPreAllocatePartRealtimesList.size() - 1).getId())) {

//            }
            //如果不存在下一条工件记录，或者（下一工件的“联抓编号”与当前工件的“联抓编号”不同，
            // 并且“钢板工件信息数组”的长度大于等于“联抓工件发送钢板就位工件数量最小值”），执行以下逻辑：
            // 如果 palletPreAllocatePartRealtimesList 为空则跳过处理
            boolean isLastElement = (palletPreAllocatePartRealtimesList.size() <= i + 1);
            boolean isNextJointGrabDifferent = false;
            String currentJointGrabNo = palletPreAllocatePartRealtimes.getJoint_grab_no();
            if (!isLastElement && currentJointGrabNo != null) {
                PalletPreAllocatePartRealtimes nextPart = palletPreAllocatePartRealtimesList.get(i + 1);
                if (nextPart != null && nextPart.getJoint_grab_no() != null) {
                    isNextJointGrabDifferent = !currentJointGrabNo.equals(nextPart.getJoint_grab_no());
                }
            }
            boolean isSteelPartCountSufficient = (steelPartInfoArray != null && steelPartInfoArray.size() >= minSteelPartQty);
            // 如果是最后一个元素 或者 下一个联抓编号不同并且满足最小钢板数量要求
            if (isLastElement || (isNextJointGrabDifferent && isSteelPartCountSufficient)) {
                j=j+1;
                // 1) 组织钢板就位报文
                JSONObject startSortingJsonObject = getStartSortingJsonObject(steelInfoArray, steelPartInfoArray, station3,j,isLastElement);

                // 2) 添加到返回结果中
                startSortingList.add(startSortingJsonObject);

                // 3) 重新初始化数组
                steelPartInfoArray = new JSONArray();
                steelInfoArray = new JSONArray();
            }




        }
        //(10)返回“startSorting列表”。
        return startSortingList;
    }
    /**
     * 8.1.4.7.1.组织钢板信息数据
     * 类路径：com.tjpd.sortingMatching.ccs.startSortTask.servive.RecognizeSteelPositionService.java
     * 方法名称：getSteelInfoJsonObject
     * 输入参数：
     * 生产任务实体
     * 二级工位实体
     * 返回值：
     * JSONObject
     */
    public JSONObject getSteelInfoJsonObject(Tasks task, Station station2) {
        //(1)根据“分拣子系统数据接口（与视觉系统）”文档中“发送钢板就位信号”接口的“钢板信息数组”组装报文并返回。报文属性说明：
            //套料图型号：入参“生产任务实体”的“套料图型号”
            //钢板工位号：入参“二级工位实体”的“工位编号”
            //钢板顺序号：入参“生产任务实体”的“任务顺序号”
            //钢板编号：入参“生产任务实体”的“任务编号”
            //钢板工件定位方式：“2单工件定位抓取”（无实际语义，给默认值）
            //X偏移量：入参“生产任务实体”的“钢板基准点X”
            //Y偏移量：入参“生产任务实体”的“钢板基准点Y”
            //角度偏移量：入参“生产任务实体”的“钢板实际角度”
            //钢板长度：入参“生产任务实体”的“钢板长度”
            //钢板宽度：入参“生产任务实体”的“钢板宽度”
            //钢板厚度：入参“生产任务实体”的“钢板厚度”
            //钢板工件总数量：0
        /**
         * steel_info	JSON Array	是	钢板信息数组
         * 	model	String	是	套料图型号
         * 	station	String	是	钢板工位号，停靠位，同（station_no）
         * 	station_sn	Int	是	从1开始编号的钢板顺序号，用于视觉分辨是哪个钢板位置 取二级工位的工位简称
         * 	steel_no	String	是	钢板编号，同任务编号（task_no）。如果是码盘区域的虚拟钢板，则为批次号。
         * 	position_type	Int	是	钢板工件定位方式。1巡边盲抓、2单工件定位抓取。
         * 注：如果中控方未提供，提供默认值2。
         * 	offset_x	Double	是	X偏移量（盲抓时使用，本项目由切割机巡边）中控系统未提供该值，则此报文中不包括该属性。
         * 	offset_y	Double	是	Y偏移量（盲抓时使用，本项目由切割机巡边）中控系统未提供该值，则此报文中不包括该属性。
         * 	offset_angle	Double	是	角度偏移量，顺时针为正，逆时针为负。（盲抓时使用本项目由切割机巡边）中控系统未提供该值，则此报文中不包括该属性。
         * 	steel_length	Double	是	钢板长度
         * 	steel_width	Double	是	钢板宽度
         * 	steel_thickness	Double	是	钢板厚度
         * 	total_part_qty	int	是	钢板工件总数量
         */
        JSONObject steelInfoJsonObject = new JSONObject();
        steelInfoJsonObject.put("model", task.getCasing_model());
        steelInfoJsonObject.put("station", station2.getStationNo());
        steelInfoJsonObject.put("station_sn", task.getTask_sort_number());
        steelInfoJsonObject.put("steel_no", task.getTask_no());
        steelInfoJsonObject.put("position_type", 2);
        steelInfoJsonObject.put("offset_x", task.getSteel_base_x());
        steelInfoJsonObject.put("offset_y", task.getSteel_base_y());
        steelInfoJsonObject.put("offset_angle", task.getSteel_actual_angle());
        steelInfoJsonObject.put("steel_length", task.getSteel_length());
        steelInfoJsonObject.put("steel_width", task.getSteel_width());
        steelInfoJsonObject.put("steel_thickness", task.getSteel_thickness());
        steelInfoJsonObject.put("total_part_qty", 0);
        return steelInfoJsonObject;


    }
    /**
     * 8.1.4.7.2.组织联抓工件钢板就位报文
     * 类路径：com.tjpd.sortingMatching.ccs.startSortTask.servive.RecognizeSteelPositionService.java
     * 方法名称：getStartSortingJsonObject
     * 输入参数：
     * 钢板信息数组JSONArray
     * 钢板工件信息数组JSONArray
     * 三级工位实体
     * 发送报文顺序号
     * 从选区创建新的临时文件 isLastElement
     * 返回值：
     * JSONOnject
     */
    public JSONObject getStartSortingJsonObject(JSONArray steelInfoArray, JSONArray steelPartArray, Station station3,int sequence_number,boolean isLastElement) {
        //(1)根据“分拣子系统数据接口（与视觉系统）”文档中“发送钢板就位信号”接口组装报文并返回。报文属性说明：
        //报文状态：0
        //请求结果描述：“成功”
        //机器人（或桁架）工位号：入参“三级工位实体”的“工位编号”
        //use_type：“11识别”
        //自动抓取完成后是否给PLC发送结束信号：“0不发送”
        //钢板信息数组：设置为入参“钢板信息数组”
        //钢板工件信息数组：设置为入参“钢板工件信息数组”
        //视觉相机参数：空对象
        //分拣系统工控机共享文件夹路径：系统“local_share_folder”参数
        JSONObject json = new JSONObject();
        /**
         * status	Int	是	报文状态。0表示请求成功，其他数字表示错误信息。
         * message	String	否	请求结果描述
         * data	Json Object	是	请求数据
         * 	robot_station	String	是	机器人（或桁架）工位号,三级工位
         * 两次停靠，对应的三级工位编号不同
         * 	use_type	Int	是	1打码，2码盘，3分拣，4分拣及码盘，5人工分拣，6人工喷码及分拣，7 中大件应急分拣，10打码+分拣，11 识别
         * 	notify_complete	Int	否	自动抓取完成后是否给PLC发送结束信号
         * 1发送，0不发送
         * 	steel_info	JSON Array	是	钢板信息数组
         * 		model	String	是	套料图型号
         * 		station	String	是	钢板工位号，停靠位，同（station_no）
         * 		station_sn	Int	是	从1开始编号的钢板顺序号，用于视觉分辨是哪个钢板位置 取二级工位的工位简称
         * 		steel_no	String	是	钢板编号，同任务编号（task_no）。如果是码盘区域的虚拟钢板，则为批次号。
         * 		position_type	Int	是	钢板工件定位方式。1巡边盲抓、2单工件定位抓取。
         * 注：如果中控方未提供，提供默认值2。
         * 		offset_x	Double	是	X偏移量（盲抓时使用，本项目由切割机巡边）中控系统未提供该值，则此报文中不包括该属性。
         * 		offset_y	Double	是	Y偏移量（盲抓时使用，本项目由切割机巡边）中控系统未提供该值，则此报文中不包括该属性。
         * 		offset_angle	Double	是	角度偏移量，顺时针为正，逆时针为负。（盲抓时使用本项目由切割机巡边）中控系统未提供该值，则此报文中不包括该属性。
         * 		steel_length	Double	是	钢板长度
         * 		steel_width	Double	是	钢板宽度
         * 		steel_thickness	Double	是	钢板厚度
         * 		total_part_qty	int	是	钢板工件总数量
         * 	parts	JSON Array	是	钢板工件信息数组
         * 		station_sn	Int	是	从1开始编号的钢板工位顺序号或码盘区域的虚拟钢板工位顺序号，用于视觉分辨是哪个钢板位置 取二级工位的工位简称
         * 		sort_no	Int	是	工件序号,可能从大于1的数字开始
         * 		part_model	String	是	工件型号
         * 	camera	JSON Object		视觉相机参数
         * 		exposure_time	int		曝光时间（微秒） 如果非空或大于0，则视觉使用此参数
         * web_share_path	String	是	分拣系统工控机共享文件夹路径
         */
        json.put("status", 0);
        json.put("message", "成功");
        String local_share_folder = stationService.getParam("local_share_folder");
        json.put("web_share_path", local_share_folder);
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("robot_station", station3.getStationNo());
        data.put("use_type", 11);
        data.put("notify_complete", isLastElement?1:0);
        data.put("sequence_number",sequence_number);
        data.put("steel_info", steelInfoArray);
        data.put("parts", steelPartArray);
        data.put("camera", new JSONObject());
        json.put("data", data);
        return json;
    }
}
