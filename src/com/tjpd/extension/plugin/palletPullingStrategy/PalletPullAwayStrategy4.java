package com.tjpd.extension.plugin.palletPullingStrategy;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.palletDelivered.domain.PalletDelivered;
import com.tjpd.sortingMatching.palletDelivered.service.PalletDeliveredService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;


/**
 * 1.2.4.按柔性占位拉走实物托盘，优先拉回大规格
 * 场景：适用于桁架静止板链线码盘和分拣立即码盘工位存在柔性托盘点位的实物托盘。
 * */
@Service
public class PalletPullAwayStrategy4 {

    private final static Logger log = LoggerFactory.getLogger(PalletPullAwayStrategy4.class);
    private LogService logService = new LogService();
    @Autowired
    private PalletDeliveredService palletDeliveredService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private RedisService redisService;



    /**
     *（1）PalletPullAwayStrategy4中业务处理方法名：
     * 方法名称：getPallets(List<Part> listPart)
     * @param listPart 工件列表
     *
     * @return 是否找到更换的托盘（true 找到更换托盘/false 未找到更换托盘）
     * */
    public boolean getPallets(List<Part> listPart){
        //(1)创建变量“最终拉回托盘列表”，List<String>。
        List<String> returnPalletList = new ArrayList<>();

        //(1)获取三级工位实体。根据工件列表中索引为0的三级工位编号，调用“BaseService”类中的“getStationByNo”方法，获取三级工位实体。
        Station stationByNoL3 = palletDeliveredService.getStationByNo(listPart.get(0).getSortStationNo3());

        //(2)获取工件型号和工件尺寸类型。获取工件列表中索引为0的工件型号和工件尺寸类型。
        String partModel = listPart.get(0).getPartModel();
        int partSizeTypeNo = listPart.get(0).getSizeTypeNo();

        //记录日志填充关键字-----------start
        String logStationNo = stationByNoL3.getStationNoL1();
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        List<Map<String, Object>> sizeTypeNames = partSizeTypeService.findByPartSizeTypeNos(partSizeTypeNo + "");
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> sizeTypeName : sizeTypeNames) {
            sb.append(StringUtils.getStringValue(sizeTypeName.get("size_type_name"))).append(",");
        }
        sb.append(partSizeTypeNo);
        keyFieldsMap.put("SIZE_TYPE_NO", sb.toString());
        keyFieldsMap.put("PART_MODEL",partModel);
        //记录日志填充关键字-----------end

        //(3)创建变量“是否从大到小查找托盘位置” boolean fromBigToSmaill = false。判断如果为当前拉走策略类，赋值为true，代码如下：
        boolean fromBigToSmaill = false;
        if(this.getClass() == PalletPullAwayStrategy4.class){
            fromBigToSmaill = true;
        }
        //(4)获取“三级工位下已启用的托盘位置列表”。
        //调用“返回工位下的托盘位置信息”接口，入参：工位编号为三级工位实体id，是否返回托盘基础信息为“true”。
        JSONArray palletPositionJsonArray = palletDeliveredService.getPalletPositionNos(stationByNoL3.getParentId(),null,1,null,null,null,true);
        if(palletPositionJsonArray == null || palletPositionJsonArray.isEmpty()){
            log.info(logService.formatMap("【按柔性占位拉走实物托盘】未获取到工位下已启用的托盘位置列表", logStationNo, keyFieldsMap));
            return false;
        }
        //如果“是否从大到小查找托盘位置”变量为“true”,通过比较器将“三级工位下已启用的托盘位置列表”按照托盘类型从大到小排序，否则按照托盘类型从小到大排序。
        if(fromBigToSmaill){
            palletPositionJsonArray.sort(Comparator.comparing(obj -> ((JSONObject) obj).getString("palletTypeNo")).reversed());
        }else{
            palletPositionJsonArray.sort(Comparator.comparing(obj -> ((JSONObject) obj).getString("palletTypeNo")));
        }
        //(6)有呼叫中并且可放置该工件尺寸类型的托盘判断处理。
        // 遍历“三级工位下已启用的托盘位置列表”，
        for(int i=0;i<palletPositionJsonArray.size();i++){
            JSONObject palletPositionJsonObject = palletPositionJsonArray.getJSONObject(i);
            String palletStationNo3 = palletPositionJsonObject.getString("stationNo3");
            if(!stationByNoL3.getStationNo().equals(palletStationNo3)){
                continue;
            }
            String palletPositionNo = palletPositionJsonObject.getString("palletPositionNo");
            boolean isDelivered = palletPositionJsonObject.getBoolean("isDelivered");
            int palletStatus = palletPositionJsonObject.getIntValue("status");
            String partTypes = palletPositionJsonObject.getString("partTypes");
            String[] partTypeArray = partTypes.split(",");
            List<String> partTypeList = Arrays.asList(partTypeArray);
            //TODO 1、如果已呼叫的托盘可放置工件尺寸类型包含需要放置的工件的工件类型，不在处理，等待已呼叫托盘就绪
            // 2、如果需更换的托盘可放置工件尺寸类型包含需要放置的工件的工件类型，不在处理，等待需更换托盘更换后，拉回同规格托盘
            // （需更换状态只有手动点击更换托盘并且托盘预码放不等于已码放时会产生，则需更换托盘更换后会拉回同规格托盘）
            // 3、如果需初始化的托盘可放置工件尺寸类型包含需要放置的工件的工件类型，不在处理，等待需初始化托盘初始化后继续放置工件
            if(partTypeList.contains(partSizeTypeNo+"") && (isDelivered || palletStatus == 5 || palletStatus == 6)){
                //如果有一个托盘位置实体的“是否呼叫中”属性为“1是”并且“可放置工件尺寸类型”属性值包含当前工件尺寸类型，则无需再拉走托盘，退出处理，记录日志。
                String detail = "需更换/需初始化/已呼叫的托盘【"+palletPositionNo+"】";
                keyFieldsMap.put("DETAIL", detail);
                log.info(logService.formatMap("【按柔性占位拉走实物托盘】当前存在需更换/需初始化/已呼叫的托盘，可放置当前请求的工件，无需拉走托盘", logStationNo, keyFieldsMap));
                return false;
            }

        }
        //(6)获取“可放置该工件的拉回托盘位置列表”。
        List<JSONObject> backPalletPositionList = new ArrayList<>();
        //遍历“三级工位下已启用的托盘位置列表”，对于每一个托盘位置实体：
        for(int i=0;i<palletPositionJsonArray.size();i++){
            JSONObject palletPositionJsonObject = palletPositionJsonArray.getJSONObject(i);
            String palletStationNo3 = palletPositionJsonObject.getString("stationNo3");
            if(!stationByNoL3.getStationNo().equals(palletStationNo3)){
                continue;
            }
            String partTypes = palletPositionJsonObject.getString("partTypes");
            String[] partTypeArray = partTypes.split(",");
            List<String> partTypeList = Arrays.asList(partTypeArray);
            int preQty = palletPositionJsonObject.getIntValue("preQty");
            int palletizedQty = palletPositionJsonObject.getIntValue("palletizedQty");
            int palletStatus = palletPositionJsonObject.getIntValue("status");

            //②　如果“可放置工件尺寸类型”属性值包含当前工件尺寸类型
            // ，则将该托盘位置实体添加到“可放置该工件的拉回托盘位置列表”。
            if(partTypeList.contains(partSizeTypeNo+"") && preQty == palletizedQty && palletStatus != 2){
                backPalletPositionList.add(palletPositionJsonObject);
            }
        }
        if(backPalletPositionList == null || backPalletPositionList.size() == 0){
            log.info(logService.formatMap("【按柔性占位拉走实物托盘】无可用托盘。不拉走托盘", logStationNo, keyFieldsMap));
            return false;
        }

        //(7)声明“可拉回托盘排序列表”List<Map<String 拉回托盘位置编号palletPositionNo/排序值orderValue,Object>> backPallets = new ArrayList<>()。
        List<Map<String,Object>> backPallets = new ArrayList<>();

        //(8)获取“拉回托盘对应拉走托盘集合”。Map<String　拉回托盘位置编号,List<String 拉走托盘位置编号>> pullAwayPalletsMap = Map<String,List<Map<String,Object>>>()。
        Map<String,List<String>> pullAwayPalletsMap = new HashMap<>();

        Map<String,List<JSONObject>> deliveredPalletsMap = new HashMap<>();//记录日志使用，没有逻辑作用

        //遍历“可放置该工件的拉回托盘位置列表”:
        for(JSONObject ppjo : backPalletPositionList){

            List<JSONObject> deliveredPalletsList = new ArrayList<>();//记录日志使用，没有逻辑作用

            //①　声明“需拉走托盘列表”。List<String> pullAwayPallets = new AyyayList<>()。
            List<String> pullAwayPallets = new ArrayList<>();

            //②　声明“工件数量”partQty，默认值为0。
            int partQty = 0;
            //③　声明“是否取消当前拉回托盘”，默认值为false。
            boolean isCancelBackPallet = false;
            String flexiblePositionGroup = ppjo.getString("flexiblePositionGroup");
            String palletPositionNo = ppjo.getString("palletPositionNo");
            String palletTypeNo = ppjo.getString("palletTypeNo");
            int palletizedQty = ppjo.getIntValue("palletizedQty");

            //③　如果“柔性托盘位置组”为空，表示拉回托盘不是柔性托盘，则按以下处理 ；
            if(StringUtils.isEmpty(flexiblePositionGroup)){
                partQty += palletizedQty;
                pullAwayPallets.add(palletPositionNo);
            }else{
                //④　如果“柔性托盘位置组”不为空，表示拉回托盘是柔性托盘，则按以下处理：
                //A.获取“拉回托盘占用情况”。将当前托盘的“柔性托盘位置组”根据“:”拆分，获取“:”之前的柔性点位组和“:”之后的柔性点位占位情况。
                String[] flexiblePositionGroupArray = flexiblePositionGroup.split(":");
                String flexiblePositionGroupPrefix = flexiblePositionGroupArray[0];
                String flexiblePositionGroupSuffix = flexiblePositionGroupArray[1];

                //B.遍历“三级工位下已启用的托盘位置列表”。
                for(int i=0;i<palletPositionJsonArray.size();i++){

                    JSONObject palletPositionJsonObject = palletPositionJsonArray.getJSONObject(i);
                    String valueFlexiblePositionGroup = palletPositionJsonObject.getString("flexiblePositionGroup");
                    String valuePalletNo = palletPositionJsonObject.getString("palletNo");
                    int valuePalletizedQty = palletPositionJsonObject.getIntValue("palletizedQty");
                    int valuePreQty = palletPositionJsonObject.getIntValue("preQty");
                    String valuePalletPositionNo = palletPositionJsonObject.getString("palletPositionNo");
                    boolean valueIsDelivered = palletPositionJsonObject.getBoolean("isDelivered");
                    int valuePalletStatus = palletPositionJsonObject.getIntValue("status");

                    //a.如果当前托盘位置的“柔性托盘位置组”属性为空字符串或者当前托盘位置的“托盘编号”为空字符串，跳出当前循环，遍历下一个位置。
                    if(StringUtils.isEmpty(valuePalletNo) && !valueIsDelivered) continue;
                    if(StringUtils.isEmpty(valueFlexiblePositionGroup)) continue;
                    if(pullAwayPallets.contains(valuePalletPositionNo)) continue;
                    //b.获取“当前位置的托盘占用情况”。根据“:”拆分，获取“:”之前的柔性点位组和“:”之后的柔性点位占位情况。
                    String[] valueFlexiblePositionGroupArray = valueFlexiblePositionGroup.split(":");
                    String valueFlexiblePositionGroupPrefix = valueFlexiblePositionGroupArray[0];
                    String valueFlexiblePositionGroupSuffix = valueFlexiblePositionGroupArray[1];

                    //d.如果“柔性点位组”与拉回托盘的“柔性点位组”不同，则跳出当前循环，继续遍历下一个位置。
                    if(!flexiblePositionGroupPrefix.equals(valueFlexiblePositionGroupPrefix)) continue;

                    //e.“拉回托盘位置的柔性点位占位情况”和“当前托盘位置的柔性点位占位情况”做“与”运算。如果运算结果为“0”，说明当前托盘位置与拉回托盘位置不冲突，则跳出当前循环，继续遍历下一个位置。
                    long valueFlexiblePositionGroupSuffixL = Long.parseLong(valueFlexiblePositionGroupSuffix, 2);
                    long flexiblePositionGroupSuffixL = Long.parseLong(flexiblePositionGroupSuffix, 2);
                    if ((flexiblePositionGroupSuffixL&valueFlexiblePositionGroupSuffixL) == 0) continue;

                    //f.如果当前拉走托盘为“是否呼叫中”为“1是”，则设置“是否取消当前拉回托盘”为true。
                    if(valueIsDelivered || valuePreQty != valuePalletizedQty || valuePalletStatus == 2) {
                        isCancelBackPallet = true;
                        deliveredPalletsList.add(palletPositionJsonObject);
                    }

                    //给“工件数量”累加当前拉走托盘记录的“已码放数量”。
                    partQty += valuePalletizedQty;

                    //g.如果当前记录“托盘编号”不为空，将当前托盘的“托盘位置编号”添加到“需拉走托盘列表”。
                    if(StringUtils.isNotEmpty(valuePalletNo)) {
                        pullAwayPallets.add(valuePalletPositionNo);
                    }
                }
            }

            deliveredPalletsMap.put(palletPositionNo,deliveredPalletsList);//记录日志使用，不做逻辑使用

            if(isCancelBackPallet) continue;

            //⑤　给“拉回托盘对应拉走托盘集合”添加key为“拉回托盘位置编号”，值为“需拉走托盘列表”。
            pullAwayPalletsMap.put(palletPositionNo,pullAwayPallets);

            //⑥　“可拉回托盘排序列表”插入key为palletPositionNo、值为“拉回托盘位置编号”,key为orderValue，值为“工件数量”的一条map记录。
            String stringValue = StringUtils.getStringValue(palletTypeNo);
            Integer palletTypeNo1=0;

            if (stringValue.equals("A")){
                palletTypeNo1 = 100;
            }else if (stringValue.equals("B")){
                palletTypeNo1 = 200;
            }else if (stringValue.equals("C")){
                palletTypeNo1 = 400;
            }else if (stringValue.equals("D")){
                palletTypeNo1 = 500;
            }else {
                palletTypeNo1 = StringUtils.getIntegerValue(palletTypeNo);
            }

            int palletTypeIdInt = fromBigToSmaill ?palletTypeNo1 :(10000 - palletTypeNo1);

            int orderValue = palletTypeIdInt * 100000 + partQty;
            Map<String,Object> map = new HashMap<>();
            map.put("palletPositionNo",palletPositionNo);
            map.put("orderValue",orderValue);
            backPallets.add(map);
        }

        //(9)获取“拉回托盘位置编号”。
        if(backPallets == null || backPallets.size() == 0){
            String[] detail = getDetailForDeliveredPallets(deliveredPalletsMap);
            keyFieldsMap.put("DETAIL", detail);
            log.info(logService.formatMap("【按柔性占位拉走实物托盘】当前存在需更换/需初始化/已呼叫/预码放数量≠已码放数量的托盘，与拉回的托盘是柔性关系，不可拉走", logStationNo, keyFieldsMap));
            return false;
        }

        //给“可拉回托盘排序列表”排序，调用该列表的sort方法进行，按照列表中每个map的“排序值”属性值倒序排序。
        //测试提出：如果拉回托盘类型相同，数量相同，要先拉回托盘位置编号小的托盘
        Comparator<Map> palletPositionNoComparator = Comparator.comparing(obj -> StringUtils.getStringValue(obj.get("palletPositionNo")));
        Comparator<Map> orderValueComparator = Comparator.comparing(obj -> (Integer)obj.get("orderValue"),Comparator.reverseOrder());
        backPallets.sort(orderValueComparator.thenComparing(palletPositionNoComparator));

        //“拉回托盘位置编号”为“可拉回托盘排序列表”中索引为0的记录中的“托盘位置编号”属性值。
        String backPalletPositionNo = StringUtils.getStringValue(backPallets.get(0).get("palletPositionNo"));

        //将“拉回托盘位置编号”存入“最终拉回托盘列表”。
        returnPalletList.add(backPalletPositionNo);

        //(10)获取拉回托盘位置对应的拉走托盘位置编号列表
        //根据“拉回托盘位置编号”从“拉回托盘对应拉走托盘集合”找到对应的拉走托盘位置编号列表。
        List<String> pullAwayPallets = pullAwayPalletsMap.get(backPalletPositionNo);

        //2)声明当前“托盘柔性点位组的占位情况”，int flexible_position_ready = 0。
        int flexible_position_ready = 0;
        //(14)对剩余空位置进行补充拉回。
        //①　获取“柔性点位组”和“柔性点位位置数”。根据“拉走托盘位置编号列表”中0索引数据的托盘位置编号，从“托盘位置配置表”中获取柔性托盘位置组信息。
        // 如果“柔性托盘位置组”为空，表示拉走托盘不是柔性点位托盘，直接执行第（15）步。否则根据“:”拆分，获取“:”之前的柔性点位组和“:”之后的柔性点位占位情况。
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", backPalletPositionNo);
        String flexible_position_group = palletPosition.getFlexible_position_group();
        if (StringUtils.isNotEmpty(flexible_position_group)) {
            String flexiblePositionGroup = flexible_position_group.substring(0, flexible_position_group.indexOf(":"));//柔性点位组
            String flexiblePositionNum = flexible_position_group.substring(flexiblePositionGroup.length() + 1, flexible_position_group.length());//柔性点位位置数

            //获取“托盘柔性点位组的占位情况”。
            //2)“柔性点位占用个数”= “:”之后的柔性点位占位情况.length。
            int flexibility_pointPosition_occupation_num = flexiblePositionNum.length();

            flexible_position_ready = Integer.parseInt(flexiblePositionNum, 2);
            //3)为“托盘柔性点位组的占位情况”赋值。
            //筛选同组的托盘位置。遍历“三级工位下已启用的托盘位置列表”，如果是相同柔性点位组且（就绪状态为已就绪或“是否呼叫中”为是）且托盘位置编号不在“拉走托盘位置编号列表”中，
            // 将“柔性托盘位置组”根据“:”拆分，获取“:”之后的柔性点位占位情况，按二进制转换为数字。将“柔性点位占位情况”和“托盘柔性点位组的占位情况”做“或”运算，
            // 将结果赋值给“托盘柔性点位组的占位情况”。
            // 遍历“三级工位下已启用的托盘位置列表”，
            for(int i=0;i<palletPositionJsonArray.size();i++) {
                JSONObject palletPositionJsonObject = palletPositionJsonArray.getJSONObject(i);
                String palletPositionNo = palletPositionJsonObject.getString("palletPositionNo");
                String positionGroup = palletPositionJsonObject.getString("flexiblePositionGroup");
                if (StringUtils.isEmpty(positionGroup)){
                    continue;
                }
                String flexiblePositionGroup1 = positionGroup.substring(0, positionGroup.indexOf(":"));//柔性点位组
                Integer status = palletPositionJsonObject.getInteger("status");
                boolean isDelivered = palletPositionJsonObject.getBoolean("isDelivered");
                int palletizedQty = palletPositionJsonObject.getIntValue("palletizedQty");
                int valuePreQty = palletPositionJsonObject.getIntValue("preQty");

                if (flexiblePositionGroup1.equals(flexiblePositionGroup) && (palletizedQty != valuePreQty || status == 1 || status == 2 || isDelivered) && !pullAwayPallets.contains(palletPositionNo)){
                    int positionNum = Integer.parseInt(positionGroup.substring(positionGroup.indexOf(":") + 1, positionGroup.length()), 2);
                    flexible_position_ready = flexible_position_ready | positionNum;
                }
            }

            //4)对空闲位置进行补位。
            //遍历“三级工位下已启用的托盘位置列表”，如果“托盘柔性点位组的占位情况”= = 2“柔性点位占用个数”-1，结束循环。
            // 根据“:”拆分“柔性托盘位置组”，获取“:”之后的柔性点位占位情况，按二进制转换为数字。将“柔性点位占位情况”和“托盘柔性点位组的占位情况”做“与”运算，
            // 如果结果为0，将该条数据存入“最终拉回托盘列表”，并更新“托盘柔性点位组的占位情况”。
            for(int i=0;i<palletPositionJsonArray.size();i++) {
                JSONObject palletPositionJsonObject = palletPositionJsonArray.getJSONObject(i);
                String palletPositionNo = palletPositionJsonObject.getString("palletPositionNo");
                String positionGroup = palletPositionJsonObject.getString("flexiblePositionGroup");
                //上面已经把拉回托盘加进最终拉回托盘列表了，所以这里不用再加
                if (palletPositionNo.equals(backPalletPositionNo)){
                    continue;
                }

                if (StringUtils.isEmpty(positionGroup)){
                    continue;
                }

                if (flexible_position_ready == Math.pow(2, flexibility_pointPosition_occupation_num) - 1) {
                    break;
                }
                int positionNum = Integer.parseInt(positionGroup.substring(positionGroup.indexOf(":") + 1, positionGroup.length()), 2);
                if ((positionNum & flexible_position_ready) == 0){
                    flexible_position_ready = flexible_position_ready | positionNum;
                    returnPalletList.add(palletPositionNo);
                }
            }
        }

        String[] detail = getDetailForReturnPallets(pullAwayPallets,returnPalletList,backPalletPositionNo);
        keyFieldsMap.put("DETAIL", detail);
        log.debug(logService.formatMap("【按柔性占位拉走实物托盘】拉回与拉走托盘列表", logStationNo, keyFieldsMap));
        //(11)调用更换托盘逻辑。
        //①　如果“获取拉回托盘位置对应的拉走托盘位置编号列表”不为空，则调用“ChangePalletService”的“changePallet”方法（入参为：“拉走托盘列表”，工件型号为入参的工件型号，目的地为０，拉回托盘位置编号）。返回“true”
        if(pullAwayPallets != null && pullAwayPallets.size() > 0){
            changePalletService.changePallet(pullAwayPallets,partModel,0,returnPalletList,stationByNoL3);
            return true;
        }

        //②　如果“拉走托盘列表”为空，则返回false。
        return false;
    }


    private String[] getDetailForDeliveredPallets(Map<String,List<JSONObject>> deliveredPalletsMap){
        List<String> resultList = new ArrayList<>();
        for(Map.Entry<String,List<JSONObject>> entry : deliveredPalletsMap.entrySet()){
            String palletPositionNo = entry.getKey();
            List<JSONObject> deliveredPalletsList = entry.getValue();
            String detail = "需拉回托盘【"+palletPositionNo+"】";
            Set<String> valuePalletPositionNoSet = new HashSet<>();
            if(deliveredPalletsList != null && deliveredPalletsList.size() > 0){
                detail += "，需更换/需初始化/已呼叫/预码放数量≠已码放数量的托盘【";
                for(JSONObject jo : deliveredPalletsList){
                    String valuePalletPositionNo = jo.getString("palletPositionNo");
                    if(valuePalletPositionNoSet.contains(valuePalletPositionNo)){
                        continue;
                    }
                    valuePalletPositionNoSet.add(valuePalletPositionNo);
                    detail += valuePalletPositionNo + "，";
                }
                if(detail.endsWith("，")){
                    detail = detail.substring(0,detail.length()-1);
                }
                detail += "】";
            }

            resultList.add(detail);
        }
        String[] resultArray = resultList.toArray(new String[resultList.size()]);
        return  resultArray;
    }

    private String[] getDetailForReturnPallets(List<String> pullAwayPallets,List<String> returnPalletList,String backPalletPositionNo){
        List<String> resultList = new ArrayList<>();
        //拼接拉走托盘字符串
        String pullAwayPalletDetail = "待拉走托盘位置编号：";
        Set<String> pullAwayPalletsNoSet = new HashSet<>();
        for(String ps : pullAwayPallets){
            if(pullAwayPalletsNoSet.contains(ps)){
                continue;
            }
            String msg = "待拉回托盘位置编号" + backPalletPositionNo + "与需拉走托盘位置编号" + ps + "柔性干涉";//托盘更换时的详细信息
            redisService.set(Global.redis_pullAwayPallet+ps,msg,30);
            pullAwayPalletsNoSet.add(ps);
            pullAwayPalletDetail += ps + ", ";
        }
        pullAwayPalletDetail = pullAwayPalletDetail.trim();
        if(pullAwayPalletDetail.endsWith(",")){
            pullAwayPalletDetail = pullAwayPalletDetail.substring(0,pullAwayPalletDetail.length()-1);
        }
        resultList.add(pullAwayPalletDetail);

        //拼接拉回托盘字符串
        String rsDetail = "";
        Set<String> backPalletPositionNoSet = new HashSet<>();
        for(String rs : returnPalletList){
            if(backPalletPositionNoSet.contains(rs)){
                continue;
            }
            backPalletPositionNoSet.add(rs);
            if(rs.equals(backPalletPositionNo)){
                rsDetail = rs +", " + rsDetail;
            }else{
                rsDetail = rsDetail + rs + "(补位托盘), ";
            }
        }
        rsDetail = rsDetail.trim();
        if(rsDetail.endsWith(",")){
            rsDetail = rsDetail.substring(0,rsDetail.length()-1);
        }
        String returnPalletDetail = "待拉回托盘位置编号："+rsDetail;
        resultList.add(returnPalletDetail);

        String[] resultArray = resultList.toArray(new String[resultList.size()]);
        return  resultArray;
    }
}
