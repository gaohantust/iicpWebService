package com.tjpd.platform.system.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tjpd.coding.codingResultParts.service.CodingResultPartsService;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.security.NoToken;
import com.tjpd.platform.system.service.AuthorityService;
import com.tjpd.platform.system.service.SelectService;
import com.tjpd.platform.system.service.UserService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.platform.util.json.request.RequestJsonNode;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.controller.StationController;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sorting.stationPartTemplateRealtimes.service.StationPartTemplateRealtimesService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultsService;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import sun.misc.BASE64Encoder;

import javax.imageio.ImageIO;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/")
public class IndexController {
    private final static org.slf4j.Logger logger = LoggerFactory.getLogger(StationController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private SelectService selectService;
    @Autowired
    private AuthorityService authorityService;
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private SortingResultsService sortingResultsService;
    @Autowired
    private SortingCompletedStationService sortingCompletedStationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private CodingResultPartsService codingResultPartsService;
    @Autowired
    private UserService userService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private ReadWrite readWrite;
    @Autowired
    private StationPartTemplateRealtimesService stationPartTemplateRealtimesService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;


    @RequestMapping(value = "/logout.do")
    public String logout(HttpServletRequest request) {
        request.getSession().removeAttribute(Global.CUR_USER);
        return "redirect:/#login";
    }

    @RequestMapping(value = "/selectQuery.do")
    @ResponseBody
    public String query(@RequestJsonNode("table") String table, @RequestJsonNode("query") String query,
                        @RequestJsonNode("filter") List<Filter> filter, @RequestJsonNode("orderBy") String orderby) {
        return selectService.query(table, query, filter, orderby);
    }

    @RequestMapping(value = "/getMenuData.do")
    @ResponseBody
    public String getMenuData() {
        List<Map<String, Object>> list = authorityService.loadMenu();
        return JSONUtil.getJson(list);
    }

    /**
     * 获取系统代码
     * @return
     * @author zp
     */
    @RequestMapping("/getSysCode.do")
    @ResponseBody
    public String getSysCode() {
        Map<String,String> map=new HashMap<String,String>();
        map.put("sys_code", stationService.getParam("sys_code"));
        return JSONUtil.getJson(map);
    }

    /**
     *
     * @param type 1 logo 2 产线图
     * @param imagePath
     * @return
     */
    private JSONObject getImage(int type,String imagePath){
        JSONObject jsonObject = new JSONObject();
        InputStream in = null;
        byte[] data = null;
        boolean flag = true;
        try {
            in = new FileInputStream(SysConfig.getString("uploadPath") + (type==1?"\\logo\\":"\\prod_line_image\\") + imagePath);
            data = new byte[in.available()];
            in.read(data);
            in.close();
        } catch (IOException e) {
            flag = false;
            logger.error(e.getMessage());
        }
        if(flag){
            //进行Base64编码
            BASE64Encoder encoder = new BASE64Encoder();
            jsonObject.put("img", encoder.encode(data));
        }
        return jsonObject;
    }

    /**
        获取log图片
     */
    @ResponseBody
    @RequestMapping("/getImg.do")
    public String getBaseImg() {
        return JSONUtil.getJson(getImage(1,authorityService.getParam("sys_logo_path")));
    }
    /**
        获取产线图
     */
    @ResponseBody
    @RequestMapping("/getProdLineImage2.do")
    public String getProdLineImage2() {
        return JSONUtil.getJson(getImage(2,stationService.getParam("prod_line_image")));
    }

    @RequestMapping("/getProdLineImage.do")
    @ResponseBody
    public boolean get(HttpServletResponse response) {
        String imageName = stationService.getParam("prod_line_image");
        if(imageName.indexOf(".")>0){
            response.setContentType(imageName.substring(imageName.indexOf(".")));
        }
        response.setCharacterEncoding("UTF-8");
        InputStream in = null;
        try {
            OutputStream outputSream = response.getOutputStream();
           // String uploadPath = SysConfig.getString("uploadPath") + "\\prod_line_image\\" + imageName;
            in = new FileInputStream(SysConfig.getString("uploadPath") + "\\prod_line_image\\" + imageName);
            int len = 0;
            byte[] buf = new byte[1024];
            while ((len = in.read(buf, 0, 1024)) != -1) {
                outputSream.write(buf, 0, len);
            }
            outputSream.close();
            in.close();
            return true;
        } catch (Exception e) {
           // String logStation = "XTJK";
           // logger.debug(logService.formatDetail("已成功调用设备面板缓存方法",logStation,"设备面板","首页加载产线图失败。"));
            return false;
        }
    }


    /**
     * 获取首页工位类型为停靠位的工位名称（机器人码盘和异常件工位暂不显示）
     *
     * @return
     */
    @RequestMapping(value = "/getTabData.do")
    @ResponseBody
    public String getTabData() {
        JSONArray secondStations = stationService.getTabStationData();
        String imageName = stationService.getParam("prod_line_image");
        String uploadPath = SysConfig.getString("uploadPath") + "\\prod_line_image\\" + imageName;
        BufferedImage image = null;
        int width = 0;
        int height = 0;
        try {
            File file = new File(uploadPath);
            if(file.exists()){
                image = ImageIO.read(file);
                width = image.getWidth();
                height = image.getHeight();
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        Map<String, Object> map = new HashMap<String,Object>();
        map.put("secondStations",secondStations);
        map.put("width",width);
        map.put("height",height);
        map.put("sysCode",stationService.getParam("sys_code"));
        return JSONUtil.getJson(map);
    }

    /**
     * 切换页签获取界面数据
     * @return
     */
    @RequestMapping(value = "/loadTabData.do")
    @ResponseBody
    public String loadTabData(@RequestBody Map map) {
        String stationNoL1 = StringUtils.getStringValue(map.get("station_no_l1"));
        String stationNoL2 = StringUtils.getStringValue(map.get("station_no_l2")); //二级停靠位工位号
        if(!StringUtils.isEmpty(stationNoL1)){  //首页按照一级停靠位查询
            Station stationByNo = stationService.getStationByNo(stationNoL1);
            Map<String, Object> resultMap = new HashMap<String,Object>();
            if(stationByNo.getStationTypeL1() == Global.stationType_1902){ //工件上表面打磨
                String key = Global.redis_polishThicknessPolisherNo + stationNoL1;
                if(redisService.hasKey(key)){
                    resultMap.put("part_thickness",redisService.get(key));
                }
            }else{//工件边缘打磨
                resultMap.put("part_templates",stationPartTemplateRealtimesService.getPartTemplates(stationNoL1,null));
                resultMap.put("un_part_templates",stationPartTemplateRealtimesService.getUnParts(stationNoL1,null));
            }
            return JSONUtil.getJson(resultMap);
        }else if(!StringUtils.isEmpty(stationNoL2)){ //首页按照二级停靠位查询
            Station stationByNo = stationService.getStationByNo(stationNoL2);
            String current_batch = StringUtils.getStringValue(map.get("current_batch")); //批次号
            if(stationByNo.getIsSortingType()){
                return JSONUtil.getJson(sortingResultPartsService.findSortingResultData(stationNoL2));
            }else if(stationByNo.getIsStackType()||stationByNo.getIsCodingType()){
                if (stationByNo.getStationTypeL1()==Global.stationType_1601){
                    //钢板自动打码
                    Map<String, Object> mapList =  codingResultPartsService.getIndexData(stationNoL2);
                    return JSONUtil.getJson(mapList);
                }
                if(StringUtils.isNotEmpty(current_batch)){
                    return JSONUtil.getJson(sortingResultPartsService.findPalletInfors(current_batch,null,null));
                }else{
                    return JSONUtil.getJson(sortingResultPartsService.findPalletInfors(null,stationNoL2,stationByNo.getIsStackType()?"5":"3"));
                }
            }else{
                //TODO:待扩展
                return "";
            }
        }else{
            //TODO:待扩展
            return "";
        }

    }

    /**
     * 人工分拣工位加载分拣数据
     * @return
     */
    @RequestMapping(value = "/loadManualData.do")
    @ResponseBody
    public String loadManualData(@RequestBody Map<String,Object>  data){
        String station_no = StringUtils.getStringValue(data.get("station_no"));
        String task_no = StringUtils.getStringValue(data.get("task_no"));

        Map<String, Object> map = sortingResultsService.findManualResultData(station_no,task_no);
        return JSONUtil.getJson(map);

    }

    /**
     * 正在放置到虚拟托盘的工件信息
     * @param station_no
     * @return
     */
    @RequestMapping(value = "/findPalletInfors.do")
    @ResponseBody
    public String findPalletInfors(@RequestBody String station_no) {
        return JSONUtil.getJson(sortingResultPartsService.findPalletInfors(null,station_no,"1")); // 点击【虚拟托盘信息】按钮，弹出窗口，显示正在放置到虚拟托盘的工件信息
    }

    /**
     * 跳过勾选的批次
     * @param selectItems
     * @return
     */
    @RequestMapping(value = "/batchSkip/{type}/{station_no_l1}.do")
    @ResponseBody
    public String batchSkip(@RequestBody JSONObject jsonObject,@PathVariable("type") String type,@PathVariable("station_no_l1") String log_station) {
        if("mp".equals(type)){
            return JSONUtil.getJson(virtualPalletsService.batchSkip(jsonObject,log_station));
        }else{
            return JSONUtil.getJson(virtualPalletsService.batchSkipCoding(jsonObject,log_station));
        }

    }

    /**
     * 人工分拣工位 强制结束分拣
     * @param map
     * @return
     */
    @RequestMapping(value = "/stopSortingRGFJ.do")
    @ResponseBody
    public String stopSortingRGFJ(@RequestBody Map map) {
        String station_no = StringUtils.getStringValue(map.get("station_no"));
        String task_no = StringUtils.getStringValue(map.get("task_no"));
        //如果点击了【强制结束】按钮，
        // 首先删除该停靠位下“托盘预分配工件实时表”中分拣状态为“未分拣”的工件， 其次修改“分拣/码盘结果工件记录表”中“分拣状态”为“-1（未分拣）”工件的分拣状态为“99（手动强制结束）”，
        // 最后组织数据调起“反馈工位分拣完成”接口。
        Tasks task = receiveTaskService.findByField("task_no", task_no);
        sortingResultPartsService.updateStatus(task_no,station_no,-1,99);
        String sql = "delete from pallet_pre_allocate_part_realtimes where task_no = '" + task_no +
                "' and station_no = '" + station_no + "' and status = 0 ";
        palletPreAllocatePartRealtimesService.execteSql(sql, null);
        sortingCompletedStationService.stationCompletionReport(task.getTask_group_no(), station_no,  task.getCasing_model(),2);
        Station stationByNo = receiveTaskService.getStationByNo(station_no);
        LinkedHashMap<String, Object> keyMap = new LinkedHashMap<>();
        keyMap.put("TASK_NO", task_no);
        keyMap.put("CASING_MODEL", task.getCasing_model());
        keyMap.put("STATION_NO2", station_no);
        logger.info(logService.formatMap("人工点击【强制结束任务】按钮", stationByNo.getStationNoL1(), null, keyMap));
        return "";
    }

    /**
     * 人工分拣工位 加载工件列表数据
     * @param map
     * @return
     */
    @RequestMapping(value = "/loadManualStationData.do")
    @ResponseBody
    public String loadManualStationData(@RequestBody Map map) {
        String station_no = StringUtils.getStringValue(map.get("station_no"));
        String task_no = StringUtils.getStringValue(map.get("task_no"));
        String pvc_box_no = StringUtils.getStringValue(map.get("pvc_box_no"));
        String pallet_no = StringUtils.getStringValue(map.get("pallet_no"));

        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();

        List<PalletPreAllocatePartRealtimes> arrayList = palletPreAllocatePartRealtimesService.findByTaskNoAndStationL2(task_no, station_no);
        List<JSONObject> arrayList1 = new ArrayList<>();
        List<JSONObject> arrayList2 = new ArrayList<>();
        List<JSONObject> arrayList3= new ArrayList<>();
        List<JSONObject> arrayList4 = new ArrayList<>();
        List<JSONObject> partSizeTypes = palletTypeService.getPartSizeTypes();
        JSONArray jsonArray = JSON.parseArray(JSON.toJSONString(arrayList));
        for (int i = 0; i < jsonArray.size(); i++) {
            JSONObject jsonObject = jsonArray.getJSONObject(i);
            Integer size_type_no = jsonObject.getInteger("size_type_no");
            for (int k = 0; k < partSizeTypes.size(); k++) {
                JSONObject partSizeType = partSizeTypes.get(k);
                String sizeTypeName = partSizeType.getString("sizeTypeName");
                Integer sizeTypeNo = partSizeType.getInteger("sizeTypeNo");
                if (Objects.equals(sizeTypeNo, size_type_no)){
                    jsonObject.put("size_type_no",sizeTypeNo);
                    jsonObject.put("size_type_name",sizeTypeName);
                    break;
                }
            }

        }
        for (int i = 0; i < jsonArray.size(); i++) {
            JSONObject jsonObject = jsonArray.getJSONObject(i);
            Integer status = jsonObject.getInteger("status");
            String box_no = jsonObject.getString("pvc_box_no");
            String palletNo = jsonObject.getString("pallet_no");
            if (status == 0){
                JSONObject object = new JSONObject();
                object.putAll(jsonObject);
                arrayList1.add(object);
            }

            if (status==1||status==4){

                JSONObject object = new JSONObject();
                object.putAll(jsonObject);
                arrayList2.add(object);
            }
            if (status==0){
                JSONObject object = new JSONObject();

                object.putAll(jsonObject);
                arrayList3.add(object);
            }
            if (StringUtils.isNotEmpty(pallet_no)){
                if (pallet_no.equals(palletNo)){
                    JSONObject object = new JSONObject();
                    object.putAll(jsonObject);
                    arrayList4.add(object);
                }
            }

        }



        linkedHashMap.put("result1",arrayList1);//所有需分拣工件
        linkedHashMap.put("result2",arrayList2);//已分拣工件
        linkedHashMap.put("result3",arrayList3);//未分拣工件
        linkedHashMap.put("result4",arrayList4);//当前标准料箱已分拣工件】/【当前小塑箱已分拣工件
        return JSONUtil.getJson(linkedHashMap);
    }


    @RequestMapping(value = "/getTrayNo.do")
    @ResponseBody
    public String getTrayNo() {
        String sql =  "SELECT\n" +
                "\tpt.size_type_name,pb.* " +
                "FROM\n" +
                "\tpallet_basic pb\n" +
                "\tINNER JOIN pallet_types pt ON pb.pallet_type_id = pt.id\n" +
                "\tLEFT JOIN PALLET_POSITIONS pp ON pp.id = pb.pallet_position_id\n" +
                "\tAND pb.STATUS = 1 and pp.pallet_state=1\n" +
                "\tORDER BY pp.pallet_short_name";
        List<Map<String, Object>> list = palletBasicService.findListBySql(sql, null);
        return JSONUtil.getJson(list);
    }

    /**
     * 跳过当前批次
     * @param station_no
     * @return
     */
    @RequestMapping(value = "/skipCurrent.do")
    @ResponseBody
    public String skipCurrent(@RequestBody String station_no) {
       virtualPalletsService.skipCurrent(station_no);
       return "";
    }

    /**
     * 选择需要查看的批次
     * @return
     */
    @RequestMapping(value = "/findSelectBatchs/{type}.do")
    @ResponseBody
    public String findSelectBatchs(@PathVariable("type") int type) {
        return JSONUtil.getJson(sortingResultPartsService.findSelectBatchs(type));
    }

    /**
     * 删除批次
     * @return
     */
    @RequestMapping(value = "/delBatchs/{station_no2}.do")
    @ResponseBody
    public String delBatchs(@RequestBody List<String> batchNoList,@PathVariable("station_no2") String stationNo2) {
        return JSONUtil.getJson(virtualPalletsService.delBatchs(batchNoList,stationNo2));
    }

    /**
     * 通知中控重新加载“参数表（PARAMS）”、“工件尺寸类型表（PART_SIZE_TYPES）”和“工位表（STATIONS）”
     * @return
     */
    @RequestMapping(value = "/notifyConfigTableDataChanged.do")
    @ResponseBody
    public String notifyConfigTableDataChanged() {
        stationService.notifyConfigTableDataChanged();
        return "";
    }

    /**
     * 通知中控重新加载“托盘类型配置表（PALLET_TYPES）”、“托盘位置配置表（PALLET_POSITIONS）”或“工位托盘关系表（STATION_PALLET_RELATIONS）”
     * @return
     */
    @RequestMapping(value = "/notifyPalletTableDataChanged.do")
    @ResponseBody
    public String notifyPalletTableDataChanged() {
        palletPositionService.notifyPalletTableDataChanged();
        return "";
    }
    /**
     * 人工分拣工位分拣成功
     * @return
     */
    @RequestMapping(value = "/sortingSuccessfuls.do")
    @ResponseBody
    public boolean sortingSuccessfuls(@RequestBody List<Map<String,Object>> data) {
        String log_station = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        Map<String, PalletPreAllocatePartRealtimes> partRealtimesMap = new HashMap<String,PalletPreAllocatePartRealtimes>();
        if (!data.isEmpty()){
            String id = StringUtils.getStringValue(data.get(0).get("id"));
            PalletPreAllocatePartRealtimes partRealtimes = palletPreAllocatePartRealtimesService.findByID(id);
            String stationNo = partRealtimes.getStation_no();
            Station stationByNo = palletPreAllocatePartRealtimesService.getStationByNo(stationNo);
            log_station= stationByNo.getStationNoL1();

            keyFieldsMap.put("STATION_NO2", stationByNo.getStationNo()+","+stationByNo.getStationShortName());
            String taskNo = partRealtimes.getTask_no();
            keyFieldsMap.put("TASK_NO",partRealtimes.getTask_no());
            List<PalletPreAllocatePartRealtimes> byTaskNo = palletPreAllocatePartRealtimesService.findByTaskNo(taskNo);
            byTaskNo.stream().forEach(palletPreAllocatePartRealtimes -> {
                partRealtimesMap.put(palletPreAllocatePartRealtimes.getId(),palletPreAllocatePartRealtimes);
            });
            keyFieldsMap.put("CASING_MODEL",partRealtimes.getCasing_model());
            keyFieldsMap.put("PALLET_NO",partRealtimes.getPallet_no());
        }
        List<String> detailList = new ArrayList<>();

        String dataStr = JSON.toJSONString(data);
        for (Map<String, Object> map : data) {
            map.put("type",0);
            sortingSuccessful(map);

            String id = StringUtils.getStringValue(map.get("id"));
            PalletPreAllocatePartRealtimes partRealtimes = partRealtimesMap.get(id);
            if(partRealtimes!=null){
                detailList.add(partRealtimes.getPart_model()+","+partRealtimes.getSort_number());
            }
        }
        keyFieldsMap.put("detail",String.join(" ",detailList));
        logger.info(logService.formatMap("人工点击【批量分拣成功】按钮", log_station, dataStr, keyFieldsMap));
        return true;
    }

    @RequestMapping(value = "/sortingFaileds.do")
    @ResponseBody
    public boolean sortingFaileds(@RequestBody List<Map<String,Object>> data) {
        String log_station = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        Map<String, PalletPreAllocatePartRealtimes> partRealtimesMap = new HashMap<String,PalletPreAllocatePartRealtimes>();
        if (!data.isEmpty()){
            String id = StringUtils.getStringValue(data.get(0).get("id"));
            PalletPreAllocatePartRealtimes partRealtimes = palletPreAllocatePartRealtimesService.findByID(id);
            String stationNo = partRealtimes.getStation_no();
            Station stationByNo = palletPreAllocatePartRealtimesService.getStationByNo(stationNo);
            log_station= stationByNo.getStationNoL1();

            keyFieldsMap.put("STATION_NO2", stationByNo.getStationNo()+","+stationByNo.getStationShortName());
            String taskNo = partRealtimes.getTask_no();
            keyFieldsMap.put("TASK_NO",partRealtimes.getTask_no());
            List<PalletPreAllocatePartRealtimes> byTaskNo = palletPreAllocatePartRealtimesService.findByTaskNo(taskNo);
            byTaskNo.stream().forEach(palletPreAllocatePartRealtimes -> {
                partRealtimesMap.put(palletPreAllocatePartRealtimes.getId(),palletPreAllocatePartRealtimes);
            });
            keyFieldsMap.put("CASING_MODEL",partRealtimes.getCasing_model());
            keyFieldsMap.put("PALLET_NO",partRealtimes.getPallet_no());
        }
        List<String> detailList = new ArrayList<>();
        String dataStr = JSON.toJSONString(data);
        for (Map<String, Object> map : data) {
            map.put("type",0);
            sortingFailed(map);
            String id = StringUtils.getStringValue(map.get("id"));
            PalletPreAllocatePartRealtimes partRealtimes = partRealtimesMap.get(id);
            if(partRealtimes!=null){
                detailList.add(partRealtimes.getPart_model()+","+partRealtimes.getSort_number());
            }
        }
        keyFieldsMap.put("detail",String.join(" ",detailList));
        logger.info(logService.formatMap("人工点击【批量分拣失败】按钮", log_station, dataStr, keyFieldsMap));
        return true;
    }
    /**
     * 人工分拣工位分拣成功
     * @return
     */
    @RequestMapping(value = "/sortingSuccessful.do")
    @ResponseBody
    public boolean sortingSuccessful(@RequestBody Map<String,Object> data) {


        String id = StringUtils.getStringValue(data.get("id"));
        String pvc_box_no = StringUtils.getStringValue(data.get("pvc_box_no"));
        String ccs_pallet_no = StringUtils.getStringValue(data.get("ccs_pallet_no"));
        String pallet_no = StringUtils.getStringValue(data.get("pallet_no"));
        String palletPosition = StringUtils.getStringValue(data.get("std_pallet_no"));
        String station_no3 = StringUtils.getStringValue(data.get("station_no"));
        String stack_station = "";
        List<StationPalletRelation> listByField = stationPalletRelationService.findListByField("palletPositionId", palletPosition);
        for (StationPalletRelation stationPalletRelation : listByField) {
            String stationId = stationPalletRelation.getStationId();
            Station station3 = selectService.getStationByNo(stationId);
            if (station_no3.equals(station3.getParentId())){
                stack_station = stationId;
            }
        }

        PalletPreAllocatePartRealtimes partRealtimes = palletPreAllocatePartRealtimesService.findByID(id);
        partRealtimes.setPvc_box_no(pvc_box_no);
        partRealtimes.setPallet_no(pallet_no);
        partRealtimes.setCcs_pallet_no(ccs_pallet_no);
        partRealtimes.setStack_status(1);
        partRealtimes.setStatus(1);
        partRealtimes.setStack_station(stack_station);
        palletPreAllocatePartRealtimesService.save(partRealtimes);
        String task_no = partRealtimes.getTask_no();
        String station_no = partRealtimes.getStation_no();
        Station stationByNo = palletPreAllocatePartRealtimesService.getStationByNo(station_no);
        String log_station = stationByNo.getStationNoL1();

        if (!data.containsKey("type")){
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("STATION_NO2", stationByNo.getStationNo()+","+stationByNo.getStationShortName());
            map.put("TASK_NO",partRealtimes.getTask_no());
            map.put("CASING_MODEL",partRealtimes.getCasing_model());
            map.put("PART_MODEL",partRealtimes.getPart_model());
            map.put("SORT_NUMBER",partRealtimes.getSort_number());
            map.put("PALLET_NO",partRealtimes.getPallet_no());

            Integer sizeTypeNo = partRealtimes.getSize_type_no();
            PartSizeType bySizetTypeNoAndStatus = partSizeTypeService.findBySizetTypeNoAndStatus(sizeTypeNo, 1);
            if (bySizetTypeNoAndStatus != null){
                map.put("SIZE_TYPE_NAME",bySizetTypeNoAndStatus.getSizeTypeName());
            }
            logger.info(logService.formatMap("人工点击【分拣成功】按钮", log_station, "", map));
        }

        int sort_number = partRealtimes.getSort_number();
        sortingResultPartsService.updateStatusByTaskNoAndSortNo(task_no, sort_number,8,partRealtimes.getStation_no());
        List<PalletPreAllocatePartRealtimes> byTaskNoAndStatus = palletPreAllocatePartRealtimesService.findByTaskNoAndStationL2(task_no, station_no,0);
        if (byTaskNoAndStatus.isEmpty()){
            Tasks tasks = receiveTaskService.findByField("task_no", task_no);
            sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(),station_no,partRealtimes.getCasing_model(),1);
        }

        //设计人工分拣处理托盘处理的实现
        /**
         * 主要目的 更新托盘已码放工件信息表中的数据 和更新托盘基础信息表
         */

        PalletBasic palletBasic = palletBasicService.findByID(pallet_no);
        Date endTime = new Date();
        StandardParts standardParts = standardPartsService.findByField("part_model", partRealtimes.getPart_model());
        List<PalletPostStackPart> palletPostStackParts = palletPostStackPartService.findListByField("pallet_basic_id", palletBasic.getId());
        boolean isExist = false;
        for (PalletPostStackPart palletPostStackPart : palletPostStackParts) {
            String partModel = palletPostStackPart.getPart_model();
            if (partModel.equals(partRealtimes.getPart_model())) {
                isExist = true;
                palletPostStackPart.setPalletized_height(palletPostStackPart.getPalletized_height() + palletPostStackPart.getThickness());
                palletPostStackPart.setPre_palletized_height(palletPostStackPart.getPre_palletized_height() + palletPostStackPart.getThickness());
                palletPostStackPart.setPalletized_qty(palletPostStackPart.getPalletized_qty() + 1);
                palletPostStackPart.setPre_palletized_qty(palletPostStackPart.getPre_palletized_qty() + 1);
                palletPostStackPart.setPre_end_time(endTime);

                palletBasic.setPalletized_qty(palletBasic.getPalletized_qty()+1);
                palletBasic.setPre_qty(palletBasic.getPre_qty()+1);

                PalletPreStackPart pre = palletPreStackPartService.findByID(palletPostStackPart.getId());
                pre.setPut_height(palletPostStackPart.getPalletized_height());
                palletPreStackPartService.save(pre);
                palletPostStackPartService.save(palletPostStackPart);
                break;
            }
        }
        if (!isExist) {
            PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
            palletPostStackPart.setPallet_basic_id(palletBasic.getId());
            palletPostStackPart.setPart_model(partRealtimes.getPart_model());
            palletPostStackPart.setThickness(standardParts.getPart_thickness());
            palletPostStackPart.setPalletized_height(standardParts.getPart_thickness());
            palletPostStackPart.setPre_palletized_height(standardParts.getPart_thickness());
            palletPostStackPart.setWeight(standardParts.getPart_weight());
//            palletPostStackPart.setPart_position_no(0);
            palletPostStackPart.setPre_palletized_qty(1);
            palletPostStackPart.setPalletized_qty(1);
            palletPostStackPart.setPre_start_time(endTime);
            palletPostStackPart.setPre_end_time(endTime);
            palletPostStackPart.setPalletized_start_time(endTime);
            palletPostStackPart.setPalletized_end_time(endTime);
            palletPostStackPart.setPlace_angle(0.0);
            palletPostStackPart.setStatus(1);
            palletPostStackPart.setIs_pulling(false);
            palletPostStackPart.setIs_full(0);
            palletPostStackPart.setIs_pre_full(0);
            palletPostStackPart.setIs_sort(1);
            palletPostStackPart.setIs_call_pullaway_pallet_strategy(0);
            palletPostStackPart.setIs_first_use(0);

            palletBasic.setPalletized_qty(palletBasic.getPalletized_qty()+1);
            palletBasic.setPre_qty(palletBasic.getPre_qty()+1);

            palletPostStackPartService.save(palletPostStackPart);

            PalletPreStackPart palletPreStackPart = new PalletPreStackPart();
            palletPreStackPart.setId(palletPostStackPart.getId());
            palletPreStackPart.setPallet_basic_id(palletBasic.getId());
            palletPreStackPart.setPart_model(partRealtimes.getPart_model());
            palletPreStackPart.setPut_height(standardParts.getPart_thickness());
            palletPreStackPart.setPlace_angle(0.0);
            palletPreStackPartService.save(palletPreStackPart);

        }
        palletBasic.setEnd_time(endTime);
        palletBasicService.save(palletBasic);
        return true;
    }

    @RequestMapping(value = "/sortingFailed.do")
    @ResponseBody
    public boolean sortingFailed(@RequestBody Map<String,Object> data) {
        String id = StringUtils.getStringValue(data.get("id"));
        String pvc_box_no = StringUtils.getStringValue(data.get("pvc_box_no"));
        String ccs_pallet_no = StringUtils.getStringValue(data.get("ccs_pallet_no"));
        String pallet_no = StringUtils.getStringValue(data.get("pallet_no"));
        PalletPreAllocatePartRealtimes partRealtimes = palletPreAllocatePartRealtimesService.findByID(id);
        partRealtimes.setPvc_box_no(pvc_box_no);
        partRealtimes.setPallet_no(pallet_no);
        partRealtimes.setCcs_pallet_no(ccs_pallet_no);
        partRealtimes.setStack_status(2);
        partRealtimes.setStatus(4);
        palletPreAllocatePartRealtimesService.save(partRealtimes);
        String task_no = partRealtimes.getTask_no();
        String station_no = partRealtimes.getStation_no();
        Station stationByNo = palletPreAllocatePartRealtimesService.getStationByNo(station_no);
        String log_station = stationByNo.getStationNoL1();

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("STATION_NO2", stationByNo.getStationNo()+","+stationByNo.getStationShortName());
        map.put("TASK_NO",partRealtimes.getTask_no());
        map.put("CASING_MODEL",partRealtimes.getCasing_model());
        map.put("PART_MODEL",partRealtimes.getPart_model());
        map.put("SORT_NUMBER",partRealtimes.getSort_number());
        map.put("PALLET_NO",partRealtimes.getPallet_no());

        Integer sizeTypeNo = partRealtimes.getSize_type_no();
        PartSizeType bySizetTypeNoAndStatus = partSizeTypeService.findBySizetTypeNoAndStatus(sizeTypeNo, 1);
        if (bySizetTypeNoAndStatus != null){
            map.put("SIZE_TYPE_NAME",bySizetTypeNoAndStatus.getSizeTypeName());
        }

        if (!data.containsKey("type")){
            logger.info(logService.formatMap("人工点击【分拣失败】按钮", log_station, "", map));
        }
        int sort_number = partRealtimes.getSort_number();
        sortingResultPartsService.updateStatusByTaskNoAndSortNo(task_no, sort_number,9,station_no);
        List<PalletPreAllocatePartRealtimes> byTaskNoAndStatus = palletPreAllocatePartRealtimesService.findByTaskNoAndStationL2(task_no, station_no,0);
        if (byTaskNoAndStatus.isEmpty()){
            Tasks tasks = receiveTaskService.findByField("task_no", task_no);
            sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(),station_no,partRealtimes.getCasing_model(),1);
        }

        return true;
    }
    @RequestMapping(value = "/lodaPalletType.do")
    @ResponseBody
    public String lodaPalletType() {
        List<PalletType> all = palletTypeService.findAll();
        return JSONUtil.getJson(all);
    }

    @RequestMapping(value = "/changePallet.do")
    @ResponseBody
    public void changePallet(@RequestBody String pallet_no ) {
        changePalletService.changePallet(pallet_no,1,null);
    }

    @RequestMapping(value = "/artificialChangePallet.do")
    @ResponseBody
    public void artificialChangePallet(@RequestBody String pallet_no ) {
        changePalletService.changePallet(pallet_no,5,null);
    }

    /*
     * 补发视觉文件
     * */
    @RequestMapping(value = "/sendVisionFiles/{failure_msg_id}.do")
    @ResponseBody
    public String sendVisionFiles(@RequestBody Map map,@PathVariable("failure_msg_id") String failure_msg_id) {
        String s = null;
        Map<String, Object> resultMap = new HashMap<String,Object>();
        resultMap.put("code", 0);
        resultMap.put("message", "OK");
        ObjectMapper objectMapper = new ObjectMapper();
        List<Map<String,Object>> sortedKeyFields = (ArrayList)map.get("sortedKeyFields");
        //请求报文
        JSONObject data1 = JSONObject.parseObject(StringUtils.getStringValue(map.get("data1")));
        String visionShareFolder = data1.getString("vision_share_path");
        //反馈报文
        // JSONObject data2 = JSONObject.parseObject(StringUtils.getStringValue(map.get("data2")));
        String stationNoL1 = StringUtils.getStringValue(map.get("stationNo"));
        Map<String, Object> keyFieldsMap = new HashMap<String,Object>();
        String fileName = null;
        for(Map<String,Object> sortedKeyField: sortedKeyFields){
            String key = StringUtils.getStringValue(sortedKeyField.get("en"));
            String value = StringUtils.getStringValue(sortedKeyField.get("value"));
            keyFieldsMap.put(key,value);
            if("FILE".equals(key)){
                fileName = value;
            }
        }
        if(keyFieldsMap.containsKey("ERROR"))      keyFieldsMap.remove("ERROR");
        String writeStr = JSON.toJSONString(data1, SerializerFeature.WriteMapNullValue,SerializerFeature.QuoteFieldNames);
        logger.debug(logService.formatMap("人工点击【重发】按钮 向视觉子系统发送【"+(fileName.contains("finishSorting")?"发送结束分拣钢板信号":"发送钢板就位信号")+"】视觉共享路径为"+visionShareFolder + fileName, stationNoL1, writeStr, keyFieldsMap));
        File jsonFile = new File(visionShareFolder + fileName);
        try {
            String logMsg = "";
            SendFailureMessages sendFailureMessages = sendFailureMessagesService.findByID(failure_msg_id);
            if(sendFailureMessages != null){
                FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");

                if(fileName.contains("finishSorting")){
                    logMsg = "人工点击【重发】按钮 向视觉子系统发送【发送结束分拣钢板信号】发送成功，等待视觉返回安全信号";
                }else{
                    logMsg = "人工点击【重发】按钮 向视觉子系统发送【发送钢板就位信号】发送成功，等待视觉系统申请工件信息（getpart）";
                }
                logger.info(logService.formatMap(logMsg, stationNoL1, writeStr, keyFieldsMap));
                if(StringUtils.isNotEmpty(failure_msg_id)){
                    sendFailureMessagesService.delete(failure_msg_id);
                }
            }else{
                if(fileName.contains("finishSorting")){
                    logMsg = "人工点击【重发】按钮 向视觉子系统发送【发送结束分拣钢板信号】发送成功，无需重重复发送";
                }else{
                    logMsg = "人工点击【重发】按钮 向视觉子系统发送【发送钢板就位信号】发送成功，无需重重复发送";
                }
                logger.info(logService.formatMap(logMsg, stationNoL1, writeStr, keyFieldsMap));
            }
        } catch (Exception e) {
            resultMap.put("code", -1);
            resultMap.put("message", e.getMessage());
            keyFieldsMap.put("error",e.getMessage());
            String url = stationService.getParam("monitor_center_url");
            keyFieldsMap.put("ACTION_RESEND_URL", url.substring(0,url.lastIndexOf(":"))+ Global.ACTION_RESEND_URL_VISION);
            logger.error(logService.formatMap("人工点击【重发】按钮 向视觉子系统发送【"+(fileName.contains("finishSorting")?"发送结束分拣钢板信号":"发送钢板就位信号")+"】发送失败", stationNoL1, writeStr, keyFieldsMap));
        }
        try {
            s = objectMapper.writeValueAsString(resultMap);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
        return s;
    }

    /*
     * 补发PLC报文
     * */
    @RequestMapping(value = "/resendSendPlc/{plcType}.do")
    @ResponseBody
    public String resendSendPlc(@RequestBody Map map,@PathVariable("plcType") int plcType) {
        Map<String, Object> resultMap = new HashMap<String,Object>();
        resultMap.put("code", 0);
        resultMap.put("message", "OK");
        ObjectMapper objectMapper = new ObjectMapper();
        List<Map<String,Object>> sortedKeyFields = (ArrayList)map.get("sortedKeyFields");
        //请求报文
        JSONObject data1 = JSONObject.parseObject(StringUtils.getStringValue(map.get("data1")));
        String interfaceName = data1.getString("interfaceName");
        //反馈报文
        // JSONObject data2 = JSONObject.parseObject(StringUtils.getStringValue(map.get("data2")));
        String stationNoL1 = StringUtils.getStringValue(map.get("stationNo"));
        Map<String, Object> keyFieldsMap = new HashMap<String,Object>();
        for(Map<String,Object> sortedKeyField: sortedKeyFields){
            String key = StringUtils.getStringValue(sortedKeyField.get("en"));
            String value = StringUtils.getStringValue(sortedKeyField.get("value"));
            keyFieldsMap.put(key,value);
        }
        if(keyFieldsMap.containsKey("ERROR"))      keyFieldsMap.remove("ERROR");
        String writeStr = JSON.toJSONString(data1, SerializerFeature.WriteMapNullValue,SerializerFeature.QuoteFieldNames);
        logger.debug(logService.formatMap("人工点击【重发】按钮 向PLC发送【"+PLCConfigMainService.enZhData.get(interfaceName)+"】报文，PLC类型为"+ plcType, stationNoL1, writeStr, keyFieldsMap));
        boolean mark = true;
        try {
            switch (plcType){ //启用的PLC类型，默认1。 1:S7,2:Keepserver,3:ModbusTCP,4:Ads
                case 1:
                    mark = readWrite.writeS7PLC(interfaceName, data1,stationNoL1);
                    break;
                case 2:

                    break;
                case 3:
                case 4:
                    mark = readWrite.writeModbusAdsPLC(interfaceName,data1,stationNoL1);
                    break;
            }
            if(mark){
                logger.info(logService.formatMap("人工点击【重发】按钮 向PLC发送【"+ PLCConfigMainService.enZhData.get(interfaceName)+"】发送成功", stationNoL1, writeStr, keyFieldsMap));
            }else{
                resultMap.put("code", -1);
                resultMap.put("message", "写入PLC失败,请排查PLC配置和网络环境!");
            }
        } catch (Exception e) {
            String error = StringUtils.getExceptionInfo(e);
            resultMap.put("code", -1);
            resultMap.put("message", error);

            String url = stationService.getParam("monitor_center_url");
            keyFieldsMap.put("ACTION_RESEND_URL_PLC", url.substring(0,url.lastIndexOf(":"))+ Global.ACTION_RESEND_URL_PLC.replace("{plcType}",plcType+""));
            keyFieldsMap.put("error",error);
            logger.error(logService.formatMap("人工点击【重发】按钮 向PLC发送【"+PLCConfigMainService.enZhData.get(interfaceName)+"】发送失败", stationNoL1, writeStr, keyFieldsMap));
        }
        return JSONUtil.getJson(resultMap);
    }


    /**
     * 徐工人工分拣工位呼叫空托盘
     */
    @RequestMapping(value = "/xgCallingBox.do")
    @ResponseBody
    public void xgCallingBox(@RequestBody Map<String,Object> data) {
        String station_no = StringUtils.getStringValue(data.get("station_no"));
        String palletSizeTypeNo = StringUtils.getStringValue(data.get("palletSizeTypeNo"));
        Station stationByNo = sortingResultsService.getStationByNo(station_no);
        String log_station = stationByNo.getStationNoL1();
        logger.info(logService.formatMap("人工点击【呼叫空料箱】按钮", log_station, JSON.toJSONString(data), null));
        //获取当前工位下当前类型未就绪的空托盘
        List<Station> stations = sortingResultsService.cloudStations(null, station_no,null, null);
        String result = stations.stream()
                .map(Station::getStationNo)
                .map(stationNo -> "'" + stationNo + "'")
                .collect(Collectors.joining(","));
        List<Map<String,Object>> callingBoxInfo =  palletPositionService.getCallingBoxInfo(palletSizeTypeNo,result);
        logger.debug(logService.formatMap("人工点击【呼叫空料箱】按钮,获取选择类型能够呼叫的托盘数据", log_station, JSON.toJSONString(callingBoxInfo), null));
        if (callingBoxInfo.isEmpty()){
            logger.warn(logService.formatMap("人工点击【呼叫空料箱】按钮,未获取选择类型能够呼叫的托盘数据", log_station, JSON.toJSONString(callingBoxInfo), null));

        }
        for (Map<String, Object> map : callingBoxInfo) {
            String stringValue = StringUtils.getStringValue(map.get("pallet_position_no"));
            changePalletService.changePalletReport(stringValue,"2");
            logger.info(logService.formatMap("人工点击【呼叫空料箱】按钮,呼叫托盘："+stringValue+",等待托盘就绪", log_station, JSON.toJSONString(callingBoxInfo), null));
            break;
        }
    }

    @NoToken
    @GetMapping("/loginNotVerify.do")
    @ResponseBody
    public String loginNotVerify(HttpServletRequest request) {
        String code = request.getParameter("code");
        return userService.loginNotVerify(code).toJson();
    }

    /**
     * 获取人工分拣工位正在执行的任务数据
     * @return
     */
    @RequestMapping(value = "/loadTaskData.do")
    @ResponseBody
    public String loadTaskData(@RequestBody Map<String,Object>  data){
        String station_no = StringUtils.getStringValue(data.get("station_no"));
        String task_no = StringUtils.getStringValue(data.get("task_no"));

        Tasks tasks = receiveTaskService.findBySto2AndStatus(station_no,1);
        return JSONUtil.getJson(tasks);

    }
}

