package com.tjpd.iicp.log;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.sortingMatching.ccs.halfPallet.controller.HalfPalletPullToHousewareController;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class LogUtil {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(LogUtil.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private PalletPositionService palletPositionsService;

    /**
     * 机器人分拣关键字 TZ
     * @return
     */
    public static LinkedHashMap<String,Object> getJQRFJKeyFieldsMap(){
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        //mission_no	任务号
        keyFieldsMap.put("mission_no",null);
        //casing_model	套料图型号
        keyFieldsMap.put("casing_model",null);
        //steel_station	分拣工位
        keyFieldsMap.put("steel_station",null);
        //robot_station	机器人工位
        keyFieldsMap.put("robot_station",null);
        //sort_no	工件序号
        keyFieldsMap.put("sort_no",null);
        //part_model	工件型号
        keyFieldsMap.put("part_model",null);
        //size_type	工件尺寸类型
        keyFieldsMap.put("size_type",null);
        //sorted_status	分拣状态
        keyFieldsMap.put("sorted_status",null);
        //file_name	文件名
        keyFieldsMap.put("file",null);
        //grab_steel_x,grab_steel_y	抓取点坐标(x,y)
        keyFieldsMap.put("grab_steel_x,grab_steel_y",null);
        return keyFieldsMap;
    }

    /**
     * 桁架分拣关键字 TZ
     * @return
     */
    public static LinkedHashMap<String,Object> getHJFJKeyFieldsMap(){
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        //mission_no	任务号
        keyFieldsMap.put("mission_no",null);
        //casing_model	套料图型号
        keyFieldsMap.put("casing_model",null);
        //steel_station	分拣工位
        keyFieldsMap.put("steel_station",null);        //robot_station	桁架工位
        //sort_no	工件序号
        keyFieldsMap.put("sort_no",null);
        //part_model	工件型号
        keyFieldsMap.put("part_model",null);
        //size_type	工件尺寸类型
        keyFieldsMap.put("size_type",null);
        //pallet	托盘位置编号
        keyFieldsMap.put("pallet",null);
        //pallet_id	托盘编号
        keyFieldsMap.put("pallet_id",null);
        //pre_palletize_quantity	预码放数量
        keyFieldsMap.put("pre_palletize_quantity",null);
        //pre_predistributed_height	预码放高度
        keyFieldsMap.put("pre_predistributed_height",null);
        //palletized_quantity	已放置工件数量
        keyFieldsMap.put("palletized_quantity",null);
        //predistributed_height	已放置工件高度
        keyFieldsMap.put("predistributed_height",null);
        //pallet_area_no	托盘区域
        keyFieldsMap.put("pallet_area_no",null);
        //sorted_status	分拣状态
        keyFieldsMap.put("sorted_status",null);
        //file_name	文件名
        keyFieldsMap.put("file",null);
        //feature_steel_x,feature_steel_y	特征点坐标(x,y)
        keyFieldsMap.put("feature_steel_x,feature_steel_y",null);
        //grab_steel_x,grab_steel_y	抓取点坐标(x,y)
        keyFieldsMap.put("grab_steel_x,grab_steel_y",null);
        //put_x,put_y	放置点坐标(x,y)
        keyFieldsMap.put("put_x,put_y",null);
        return keyFieldsMap;
    }

    /**
     * 机器人打码关键字 TZ
     * @return
     */
    public static LinkedHashMap<String,Object> getJQRDMKeyFieldsMap(){
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();

        //part_model	工件型号
        keyFieldsMap.put("part_model",null);
        //size_type	工件尺寸类型
        keyFieldsMap.put("size_type",null);
        //code_status	打码状态
        keyFieldsMap.put("code_status",null);
        //打码内容
        keyFieldsMap.put("qr_code",null);
        //file_name	文件名
        keyFieldsMap.put("file",null);
        //robot_station	机器人工位
        keyFieldsMap.put("robot_station",null);
        return keyFieldsMap;
    }

    /**
     * 桁架打码 关键字 TZ
     * @return
     */
    public static LinkedHashMap<String,Object> getHJDMKeyFieldsMap(){
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        //mission_no	任务号
        keyFieldsMap.put("mission_no",null);
        //casing_model	套料图型号
        keyFieldsMap.put("casing_model",null);
        //station_no	打码工位
        keyFieldsMap.put("steel_station",null);
        //sort_no	工件序号
        keyFieldsMap.put("sort_no",null);
        //part_model	工件型号
        keyFieldsMap.put("part_model",null);
        //size_type	工件尺寸类型
        keyFieldsMap.put("size_type",null);
        //code_status	打码状态
        keyFieldsMap.put("code_status",null);
        //file_name	文件名
        keyFieldsMap.put("file",null);
        //code_x,code_y	打码坐标(x,y)
        keyFieldsMap.put("code_x,code_y",null);
        //feature_steel_x,feature_steel_y	特征点坐标(x,y)
        keyFieldsMap.put("feature_steel_x,feature_steel_y",null);
        //打码内容
        keyFieldsMap.put("qr_code",null);
        //批次号
        keyFieldsMap.put("sort_batch_no",null);
        //桁架
        keyFieldsMap.put("robot_station",null);
        return keyFieldsMap;
    }

    /**
     * 机器人码盘 关键字 TZ
     * @return
     */
    public static LinkedHashMap<String,Object> getJQRMPKeyFieldsMap(){
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        //robot_station	机器人工位
        keyFieldsMap.put("robot_station",null);
        //part_model	工件型号
        keyFieldsMap.put("part_model",null);
        //size_type	工件尺寸类型
        keyFieldsMap.put("size_type",null);
        //craft_rounting	工艺路线
        keyFieldsMap.put("craft_rounting",null);
        //machine_type	机型
        keyFieldsMap.put("machine_type",null);
        //thickness	厚度
        keyFieldsMap.put("thickness",null);
        //pallet	托盘位置编号
        keyFieldsMap.put("pallet",null);
        //pallet_id	托盘编号
        keyFieldsMap.put("pallet_id",null);
        //pre_palletize_quantity	预码放数量
        keyFieldsMap.put("pre_palletize_quantity",null);
        //pre_predistributed_height	预码放高度
        keyFieldsMap.put("pre_predistributed_height",null);
        //palletized_quantity	已放置工件数量
        keyFieldsMap.put("palletized_quantity",null);
        //predistributed_height	已放置工件高度
        keyFieldsMap.put("predistributed_height",null);
        //pallet_area_no	托盘区域
        keyFieldsMap.put("pallet_area_no",null);
        //sorted_status	分拣状态
        keyFieldsMap.put("sorted_status",null);
        //file_name	文件名
        keyFieldsMap.put("file",null);
        //put_x,put_y	放置点坐标(x,y)
        keyFieldsMap.put("put_x,put_y",null);
        //qr_code	打码内容
        keyFieldsMap.put("qr_code",null);
        return keyFieldsMap;
    }

    /**
     * 桁架码盘 关键字 TZ
     * @return
     */
    public static LinkedHashMap<String,Object> getHJMPKeyFieldsMap(){
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();

        //mission_no	任务号
        keyFieldsMap.put("mission_no",null);
        //casing_model	套料图型号
        keyFieldsMap.put("casing_model",null);
        //station_no	码盘工位
        keyFieldsMap.put("steel_station",null);
        //robot_station	桁架工位
        keyFieldsMap.put("robot_station",null);
        //sort_no	工件序号
        keyFieldsMap.put("sort_no",null);
        //part_model	工件型号
        keyFieldsMap.put("part_model",null);
        //size_type	工件尺寸类型
        keyFieldsMap.put("size_type",null);
        //craft_rounting	工艺路线
        keyFieldsMap.put("craft_rounting",null);
        //machine_type	机型
        keyFieldsMap.put("machine_type",null);
        //thickness	厚度
        keyFieldsMap.put("thickness",null);
        //pallet	托盘位置编号
        keyFieldsMap.put("pallet",null);
        //pallet_id	托盘编号
        keyFieldsMap.put("pallet_id",null);
        //pre_palletize_quantity	预码放数量
        keyFieldsMap.put("pre_palletize_quantity",null);
        //pre_predistributed_height	预码放高度
        keyFieldsMap.put("pre_predistributed_height",null);
        //palletized_quantity	已放置工件数量
        keyFieldsMap.put("palletized_quantity",null);
        //predistributed_height	已放置工件高度
        keyFieldsMap.put("predistributed_height",null);
        //pallet_area_no	托盘区域
        keyFieldsMap.put("pallet_area_no",null);
        //sorted_status	分拣状态
        keyFieldsMap.put("sorted_status",null);
        //file_name	文件名
        keyFieldsMap.put("file",null);
        //feature_steel_x,feature_steel_y	特征点坐标(x,y)
        keyFieldsMap.put("feature_steel_x,feature_steel_y",null);
        //grab_steel_x,grab_steel_y	抓取点坐标(x,y)
        keyFieldsMap.put("grab_steel_x,grab_steel_y",null);
        //put_x,put_y	放置点坐标(x,y)
        keyFieldsMap.put("put_x,put_y",null);
        //sort_batch_no	批次号
        keyFieldsMap.put("sort_batch_no",null);
        return keyFieldsMap;
    }


    /**
     * 桁架打码
     * 中大件打码 关键字
     * @return
     */
    public static LinkedHashMap<String,Object> getZDJDMKeyFieldsMap(){
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();

        //mission_no	任务号
        keyFieldsMap.put("mission_no",null);
        //casing_model	套料图型号
        keyFieldsMap.put("casing_model",null);
        //station_no	码盘工位
        keyFieldsMap.put("steel_station",null);
        //sort_no	工件序号
        keyFieldsMap.put("sort_no",null);
        //part_model	工件型号
        keyFieldsMap.put("part_model",null);
        //size_type	工件尺寸类型
        keyFieldsMap.put("size_type",null);
        //craft_rounting	打码状态
        keyFieldsMap.put("code_status",null);
        //file_name	文件名
        keyFieldsMap.put("file",null);
        //打码坐标(x,y)
        keyFieldsMap.put("code_x,code_y",null);
        //feature_steel_x,feature_steel_y	特征点坐标(x,y)
        keyFieldsMap.put("feature_steel_x,feature_steel_y",null);
        //sort_batch_no	批次号
        keyFieldsMap.put("sort_batch_no",null);
        return keyFieldsMap;
    }



    /**
     * 图纸解析关键字
     * @param productionLine
     * @param mission_list
     * @return
     */
    public static LinkedHashMap<String,Object> getDrawingAnalysisKeyFieldsMap(String productionLine,JSONArray mission_list){
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        if(mission_list.size()>0){
            String mission_no="";
            String casing_model = "";
            String[] mission_nos = new String[mission_list.size()];
            for(int j = 0; j < mission_list.size(); j++){
                JSONObject obj = JSON.parseObject(mission_list.get(j).toString());
                String mission_no_new = StringUtils.getStringValue(obj.getString("mission_no"));
                String casing_model_new = StringUtils.getStringValue(obj.getString("casing_model"));
                if(j==0) {
                    mission_no = mission_no_new;
                    casing_model = casing_model_new;
                }
                mission_nos[j]=mission_no_new;
            }
            if("B".equals(productionLine)){
                keyFieldsMap.put("TASK_NO",mission_no);
            }else{
                keyFieldsMap.put("TASK_NO",mission_list.size()>1?mission_nos:mission_no);
            }
            keyFieldsMap.put("CASING_MODEL",casing_model);
        }
        return keyFieldsMap;
    }

    /**
     * 创建钢板规整工位关键字
     * @return
     */
    public static LinkedHashMap<String, Object> createSteelArriveRegularStationKeyFieldsMap(String mission_no,String casing_model,String station_no,Integer is_manual_sort){
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        //任务号
        keyFieldsMap.put("TASK_NO",mission_no);
        //套料图型号
        keyFieldsMap.put("casing_model",casing_model);
        //工位号
        keyFieldsMap.put("steel_station",station_no);
        //是否存在人工分拣（0：没有被人工分拣，1：被人工分拣部分）
        if(is_manual_sort == 0){
            keyFieldsMap.put("is_manual_sort","否");
        }else if(is_manual_sort == 1){
            keyFieldsMap.put("is_manual_sort","是");
        }
        return keyFieldsMap;
    }
    /**
     * 创建桁架分拣工位虚拟托盘就行关键字
     * @return
     */
    public static LinkedHashMap<String, Object> createVirtualTrayReadyKeyFieldsMap(String chain_station_no){
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        //链板线编号
        keyFieldsMap.put("chain_station_no",chain_station_no);
        return keyFieldsMap;
    }

    /**
     * 创建空托盘就绪就行关键字
     * @return
     */
    public static LinkedHashMap<String, Object> createTrayReadyKeyFieldsMap(String pallet_id,String pallet_place_no){
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        //空托盘就绪
        keyFieldsMap.put("pallet",pallet_place_no);
        keyFieldsMap.put("pallet_id",pallet_id);
        return keyFieldsMap;
    }



    /**
     * 桁架分拣 关键字
     * @return
     */
    public static LinkedHashMap<String, Object> createNewSortingFieldsMap(){
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        //任务号
        keyFieldsMap.put("mission_no",null);
        //套料图型号
        keyFieldsMap.put("casing_model",null);
        //钢板工位号
        keyFieldsMap.put("steel_station",null);
        //桁架工位号
        keyFieldsMap.put("robot_station",null);
        //工件序号
        keyFieldsMap.put("sort_no",null);
        //工件型号
        keyFieldsMap.put("part_model",null);
        //请求报文ID
        keyFieldsMap.put("task_no",null);
        //请求报文时间
        keyFieldsMap.put("request_file_time",null);
        //工件尺寸类型
        keyFieldsMap.put("size_type",null);
        //托盘位置编号
        keyFieldsMap.put("pallet",null);
        //托盘区域
        keyFieldsMap.put("pallet_area_no",null);
        //分拣状态
        keyFieldsMap.put("sorted_status",null);
        //文件名
        keyFieldsMap.put("file",null);
        //钢板抓取坐标
        keyFieldsMap.put("grab_steel_x_mm,grab_steel_y_mm",null);
        //特征点坐标(x,y)
        keyFieldsMap.put("feature_steel_x,feature_steel_y",null);
        //链板线放置坐标（X，Y）
        keyFieldsMap.put("put_x,put_y",null);
        //分拣批次号
        keyFieldsMap.put("sort_batch_no",null);
        //总耗时
        keyFieldsMap.put("total_time",null);
        //预码放高度
        keyFieldsMap.put("pre_predistributed_height",null);
        //已放置工件高度
        keyFieldsMap.put("predistributed_height",null);
        //是否已满
        keyFieldsMap.put("is_full",null);
        return keyFieldsMap;
    }



    public static LinkedHashMap<String, Object> createNewEmergencySortingFieldsMap(){
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        //数量
        keyFieldsMap.put("part_num", null);
        //工件型号
        keyFieldsMap.put("part_model", null);
        //任务号
        keyFieldsMap.put("mission_group_no",null);
        //钢板工位号
        keyFieldsMap.put("steel_station_no", null);

        return keyFieldsMap;
    }

    /**
     * 获取托盘信息 "机器人/桁架AGW013，托盘位置AP01，位置编号AP01_123123"
     *
     * @param palletMapList List<Map<String, String>> 已经有了pallet与palletRFID对应关系的 [{"pallet":"AP01",
     *                            "pallet_rfid":"AP01_123456"},{"pallet":"AP02",
     *                                 "pallet_rfid":"AP02_456789"}]
     * @param palletIdList List<String>  PALLETS表ID
     * @param palletList List<String> 托盘位置
     * @param palletRFIDList  List<String> 托盘编号（RFID）
     *
     * 一、查询优先级 palletMapList > 托盘表ID > 托盘位置 > 托盘编号
     * 1、方法首先使用palletMapList中的pallet查询
     * 2、如果palletMapList为null,使用托盘表ID查询，
     * 3、如果托盘表ID为null,使用托盘位置查询
     * 4、如果托盘位置为null,托盘编号查询，
     * 5、如果都为空返回空数组
     *
     * @author zhangyong
     * @date 2023年2月28日
     */
    public String[] getPalletInfoMsg(List<Map<String, String>> palletMapList,List<String> palletIdList,
                                  List<String> palletList, List<String> palletRFIDList ){
        List<String> returnList = new ArrayList<>();
        Map<String,String> palletAndPalletRFIDMap = new HashMap<>();
        List<Map<String, Object>> dbPalletMapList = new ArrayList<>();
        if(palletMapList != null && palletMapList.size() >0){
            for(Map<String, String> map : palletMapList){
                String pallet = map.get("pallet");
                String palletRFID = map.get("pallet_rfid");
                if(StringUtils.isNotEmpty(pallet)){
                    palletAndPalletRFIDMap.put(pallet,palletRFID);
                }
            }
            Set<String> palletSet = palletAndPalletRFIDMap.keySet();
            dbPalletMapList = getPalletMapList(null,new ArrayList<>(palletSet),null);
        }else{
            dbPalletMapList = getPalletMapList(palletIdList,palletList,palletRFIDList);
        }

        for(Map<String, Object> dbMap : dbPalletMapList){
            String robotStationNo = StringUtils.getStringValue(dbMap.get("station_id"));
            String palletPosition = StringUtils.getStringValue(dbMap.get("pallet"));
            String palletRFID = StringUtils.getStringValue(dbMap.get("pallet_rfid"));
            String palletReadyState = StringUtils.getStringValue(dbMap.get("ready_state"));

            String palletMsg = "";
            if(StringUtils.isNotEmpty(robotStationNo)){
                palletMsg += "机器人/桁架" + robotStationNo + "，";
            }
            if(StringUtils.isNotEmpty(palletPosition)){
                palletMsg += "托盘位置" + palletPosition + "，";
            }
            String paramPalletRFID = palletAndPalletRFIDMap.get(palletPosition);
            if(StringUtils.isNotEmpty(paramPalletRFID)){
                palletMsg += "位置编号" + paramPalletRFID + "，";
            }else{
                if((!"0".equals(palletReadyState)) && StringUtils.isNotEmpty(palletRFID)){
                    palletMsg += "位置编号" + palletRFID + "，";
                }
            }

            palletMsg = palletMsg.replace("，，","，");

            if(palletMsg.endsWith("，")){
                palletMsg = palletMsg.substring(0,palletMsg.length()-1);
            }

            if(StringUtils.isNotEmpty(palletMsg)){
                returnList.add(palletMsg);
            }
        }
        return returnList.toArray(new String[returnList.size()]);
    }

    private List<Map<String, Object>> getPalletMapList(List<String> palletIdList,List<String> palletList,
                                                 List<String> palletRFIDList){
        List<Map<String, Object>> palletMapList = new ArrayList<>();
        String paramStr = "";
        if(palletIdList != null && palletIdList.size() > 0){
            if(palletIdList.size() > 1){
                for(String s : palletIdList){
                    paramStr += "'" + s + "',";
                }
                if(paramStr.endsWith(",")){
                    paramStr = paramStr.substring(0,paramStr.length()-1);
                }
                palletMapList = palletPositionsService.getPalletMapList(paramStr,null,null);
            }else{
                palletMapList = palletPositionsService.getPalletMapListByOneParam(palletIdList.get(0),null,null);
            }
            return palletMapList;
        }
        if(palletList != null && palletList.size() > 0){
            if(palletList.size() > 1){
                for(String s : palletList){
                    paramStr += "'" + s + "',";
                }
                if(paramStr.endsWith(",")){
                    paramStr = paramStr.substring(0,paramStr.length()-1);
                }
                palletMapList = palletPositionsService.getPalletMapList(null,paramStr,null);
            }else{
                palletMapList = palletPositionsService.getPalletMapListByOneParam(null,palletList.get(0),null);
            }
            return palletMapList;
        }
        if(palletRFIDList != null && palletRFIDList.size() > 0){
            if(palletRFIDList.size() > 1){
                for(String s : palletRFIDList){
                    paramStr += "'" + s + "',";
                }
                if(paramStr.endsWith(",")){
                    paramStr = paramStr.substring(0,paramStr.length()-1);
                }
                palletMapList = palletPositionsService.getPalletMapList(null,null,paramStr);
            }else{
                palletMapList = palletPositionsService.getPalletMapListByOneParam(null,null,palletRFIDList.get(0));
            }
            return palletMapList;
        }
        return palletMapList;
    }


    /**
     * 根据产线或者工位号或者托盘表ID获取托盘信息
     *
     * 一、查询优先级 托盘RFID > 托盘位置 > 托盘表ID > 工位号 > 产线
     * 1、方法首先使用托盘RFID查询，
     * 2、如果托盘RFID为null,使用托盘位置查询
     * 3、如果托盘位置为null,托盘表ID查询，
     * 4、如果托盘表ID为null 使用机器人/桁架工位号查询
     * 5、如果机器人/桁架工位号为null 使用产线查询
     * 6、如果都为空返回空数组
     *
     * 二、当 plcKeySuffix（PLC点位信息Key的后缀）和 plcValue（PLC点位信息的值）都不为null时，返回字符串中拼接PLC点位信息
     *
     * @param RFID 托盘RFID
     * @param pallet 托盘位置
     * @param palletId PALLETS表ID
     * @param robotStationNo 机器人/桁架工位号
     * @param productionLine 产线
     * @param isContainBox 是否包含大铁箱 说明：true：查询托盘包含大铁箱；false：查询托盘不包含大铁箱
     * @param isExistPalletDynamics  是否存在托盘动态表 说明：本项目存在,传true，代码暂时只处理为true的逻辑
     * @param isExistPalletTypes 是否存在托盘类型表 说明：本项目存在,传true，代码暂时只处理为true的逻辑
     * @param isOnlyQueryReadyState 是否已就绪 说明：true：仅查询已就绪托盘；false：查询所有托盘
     * @author zhangyong
     * @date 2022年12月8日
     */
    public String[] getPalletDetails(String RFID, String pallet, String palletId, String robotStationNo,
                                     boolean isContainBox,
                                     boolean isExistPalletDynamics, boolean isExistPalletTypes,
                                     boolean isOnlyQueryReadyState
    ) {
        return this.getPalletDetails(RFID, pallet, palletId, robotStationNo,
                isContainBox, isExistPalletDynamics, isExistPalletTypes,
                isOnlyQueryReadyState, null, null, null,0);
    }


    /**
     * 根据产线或者工位号或者托盘表ID获取托盘信息
     * <p>
     * 一、查询优先级 托盘RFID > 托盘位置 > 托盘表ID > 工位号 > 产线
     * 1、方法首先使用托盘RFID查询，
     * 2、如果托盘RFID为null,使用托盘位置查询
     * 3、如果托盘位置为null,托盘表ID查询，
     * 4、如果托盘表ID为null 使用机器人/桁架工位号查询
     * 5、如果机器人/桁架工位号为null 使用产线查询
     * 6、如果都为空返回空数组
     * <p>
     * 二、当 plcKeySuffix（PLC点位信息Key的后缀）和 plcValue（PLC点位信息的值）都不为null时，返回字符串中拼接PLC点位信息
     *
     * @param RFID                  托盘RFID
     * @param pallet                托盘位置
     * @param palletId              PALLETS表ID
     * @param robotStationNo        机器人/桁架工位号
     * @param productionLine        产线
     * @param isContainBox          是否包含大铁箱 说明：true：查询托盘包含大铁箱；false：查询托盘不包含大铁箱
     * @param isExistPalletDynamics 是否存在托盘动态表 说明：本项目存在,传true，代码暂时只处理为true的逻辑
     * @param isExistPalletTypes    是否存在托盘类型表 说明：本项目存在,传true，代码暂时只处理为true的逻辑
     * @param isOnlyQueryReadyState 是否已就绪 说明：true：仅查询已就绪托盘；false：查询所有托盘
     * @param plcKeySuffix          PLC点位信息Key的后缀
     * @param plcValue              PLC点位信息的值
     * @author zhangyong
     * @date 2022年12月7日
     */
    public String[] getPalletDetails(String RFID, String pallet, String palletId, String robotStationNo,
                                     boolean isContainBox, boolean isExistPalletDynamics, boolean isExistPalletTypes,
                                     boolean isOnlyQueryReadyState,
                                     String plcKeySuffix, String plcValue) {
        return this.getPalletDetails(RFID, pallet, palletId, robotStationNo,
                isContainBox, isExistPalletDynamics, isExistPalletTypes,
                isOnlyQueryReadyState, "ALLTYPE", plcKeySuffix, plcValue,0);
    }


    /**
     * 根据产线或者工位号或者托盘表ID获取托盘信息
     * <p>
     * 一、查询优先级 托盘RFID > 托盘位置 > 托盘表ID > 工位号 > 产线
     * 1、方法首先使用托盘RFID查询，
     * 2、如果托盘RFID为null,使用托盘位置查询
     * 3、如果托盘位置为null,托盘表ID查询，
     * 4、如果托盘表ID为null 使用机器人/桁架工位号查询
     * 5、如果机器人/桁架工位号为null 使用产线查询
     * 6、如果都为空返回空数组
     * <p>
     * 二、当 plcKeySuffix（PLC点位信息Key的后缀）和 plcValue（PLC点位信息的值）都不为null时，返回字符串中拼接PLC点位信息
     *
     * @param RFID                  托盘RFID
     * @param pallet                托盘位置
     * @param palletId              PALLETS表ID
     * @param robotStationNo        机器人/桁架工位号
     * @param productionLine        产线
     * @param isContainBox          是否包含大铁箱 说明：true：查询托盘包含大铁箱；false：查询托盘不包含大铁箱
     * @param isExistPalletDynamics 是否存在托盘动态表 说明：本项目存在,传true，代码暂时只处理为true的逻辑
     * @param isExistPalletTypes    是否存在托盘类型表 说明：本项目存在,传true，代码暂时只处理为true的逻辑
     * @param isOnlyQueryReadyState 是否已就绪 说明：true：仅查询已就绪托盘；false：查询所有托盘
     * @param materialBoxTypeParam  1、托盘编号 输出对应托盘编号的PLC点位信息
     *                              2、null 不输出PLC点位信息
     *                              3、ALLTYPE 输出所有PLC点位信息
     *                              4、VIRTUAL 输出所有虚拟托盘PLC点位信息
     * @param plcKeySuffix          PLC点位信息Key的后缀
     * @param plcValue              PLC点位信息的值
     * @author zhangyong
     * @date 2022年12月7日
     */
    public String[] getPalletDetails(String RFID, String pallet, String palletId, String robotStationNo,
                                     boolean isContainBox, boolean isExistPalletDynamics, boolean isExistPalletTypes,
                                     boolean isOnlyQueryReadyState,
                                     String materialBoxTypeParam, String plcKeySuffix, String plcValue,int is_mixed) {

        List<String> returnList = new ArrayList<>();
        //如果存在托盘动态表 并且 存在托盘类型表
        if (isExistPalletDynamics && isExistPalletTypes) {
            //获取托盘信息
            List<Map<String, Object>> dynamicsList = getDynamics(RFID, pallet, palletId, robotStationNo,
                    isContainBox, isOnlyQueryReadyState,is_mixed);

            if (dynamicsList != null && dynamicsList.size() > 0) {
                for (Map<String, Object> dm : dynamicsList) {
                    String dynamicsId = StringUtils.getStringValue(dm.get("palllet_dynamics_id"));//动态表ID
                    String pallet_rfid = StringUtils.getStringValue(dm.get("pallet_rfid"));//rfid
                    String packed_type = StringUtils.getStringValue(dm.get("packed_type"));//包装箱类型
                    String packed_quantity = StringUtils.getStringValue(dm.get("packed_quantity"));//包装箱数量
                    String palletize_status = StringUtils.getStringValue(dm.get("palletize_status"));//码放状态
                    String palletizeStatusStr = StringUtils.getStringValue(dm.get("palletizestatusstr"));//码放状态对应文字
                    String palletDB = StringUtils.getStringValue(dm.get("pallet"));//托盘位置
                    String pallet_size_type = StringUtils.getStringValue(dm.get("size_type"));//托盘类型
                    String is_virtual = StringUtils.getStringValue(dm.get("is_virtual"));//是否虚拟托盘
                    String sort_type = StringUtils.getStringValue(dm.get("sort_type"));//工艺路线
                    String machine_type = StringUtils.getStringValue(dm.get("machine_type"));//机型
                    String thickness = StringUtils.getStringValue(dm.get("thickness"));//厚度
                    String station_no = StringUtils.getStringValue(dm.get("station_id"));//工位号
                    String parent_station_no = StringUtils.getStringValue(dm.get("parent_id"));//工位号
                    String production_line = StringUtils.getStringValue(dm.get("production_line"));//产线
                    String ready_state = StringUtils.getStringValue(dm.get("ready_state"));//就绪状态
                    String readyStateStr = StringUtils.getStringValue(dm.get("readystatestr"));//就绪状态对应文字
                    String pallet_state = StringUtils.getStringValue(dm.get("pallet_state"));//托盘状态
                    String palletStateStr = StringUtils.getStringValue(dm.get("palletstatestr"));//托盘状态对应文字
                    String palletized_quantity = StringUtils.getStringValue(dm.get("palletized_quantity"));//已码放数量

                    //拼接托盘信息内容
                    String pallet_detail = "";
                    if(StringUtils.isNotEmpty(parent_station_no)){
                        pallet_detail = pallet_detail + "钢板工位号" + parent_station_no + ",";
                    }
                    if(StringUtils.isNotEmpty(station_no)){
                        pallet_detail = pallet_detail + "机器人/桁架" + station_no + ",";
                    }
                    if(StringUtils.isNotEmpty(palletDB)){
                        pallet_detail = pallet_detail + "托盘位置" + palletDB + ",";
                    }
                    if(StringUtils.isNotEmpty(pallet_rfid)){
                        pallet_detail = pallet_detail + "位置编号" + pallet_rfid + ",";
                    }

                    pallet_detail = pallet_detail + palletStateStr + ",";
                    if(StringUtils.isEmpty(ready_state) || "0".equals(ready_state)){
                        //未就绪托盘拼接
                        pallet_detail = pallet_detail + "未就绪,未码放,";
                        if(StringUtils.isNotEmpty(packed_type)){
                            pallet_detail = pallet_detail + "包装箱类型" + packed_type + ",";
                        }
                    }else{
                        //已就绪托盘拼接
                        pallet_detail = pallet_detail + readyStateStr + "," + palletizeStatusStr + ",";
                        if(StringUtils.isNotEmpty(packed_type)){
                            pallet_detail = pallet_detail + "包装箱类型" + packed_type + ",";
                        }
                        if(StringUtils.isNotEmpty(packed_quantity)){
                            pallet_detail = pallet_detail + "包装箱数量" + packed_quantity + ",";
                        }
                        if("1".equals(palletize_status)){
                            if(StringUtils.isNotEmpty(sort_type)){
                                pallet_detail = pallet_detail + "工艺路线" + sort_type + ",";
                            }
                            if(StringUtils.isNotEmpty(machine_type)){
                                pallet_detail = pallet_detail + "机型" + machine_type + ",";
                            }
                            if(StringUtils.isNotEmpty(thickness)){
                                pallet_detail = pallet_detail + "厚度" + thickness + ",";
                            }
                        }
                        if("1".equals(palletize_status) && StringUtils.isNotEmpty(palletized_quantity)) {
                            pallet_detail = pallet_detail + "已码放数量" + palletized_quantity + ",";
                        }
                    }
                    //拼接PLC信息
                    if (StringUtils.isNotEmpty(materialBoxTypeParam) && StringUtils.isNotEmpty(plcKeySuffix) && StringUtils.isNotEmpty(plcValue)) {

                        boolean isPrintBPlcMsg = false;
                        if ("ALLTYPE".equals(materialBoxTypeParam)) {
                            isPrintBPlcMsg = true;
                        } else if ("VIRTUAL".equals(materialBoxTypeParam) && "1".equals(is_virtual)) {
                            isPrintBPlcMsg = true;
                        } else if (palletDB.equals(materialBoxTypeParam)) {
                            isPrintBPlcMsg = true;
                        }

                        if (isPrintBPlcMsg) {
                            String pallet_size = "";
                            if ("2".equals(pallet_size_type)) {
                                pallet_size = "M";
                            } else if ("3".equals(pallet_size_type)) {
                                pallet_size = "B";
                            }
                            String plcString = getPlcString( palletDB, pallet_size, plcKeySuffix,
                                    plcValue);
                            pallet_detail = pallet_detail + plcString + ",";
                        }
                    }
                    if(pallet_detail.endsWith(",")){
                        pallet_detail = pallet_detail.substring(0,pallet_detail.length()-1);
                    }
                    if(pallet_detail.contains(",,")){
                        pallet_detail = pallet_detail.replace(",,",",");
                    }
                    pallet_detail = pallet_detail.replace(",","， ");
                    returnList.add(pallet_detail);
                }
            }
        }
        return returnList.toArray(new String[returnList.size()]);
    }

    /**
     * 根据托盘RFID或者托盘位置获取工件信息
     *
     *  查询优先级 托盘RFID > 托盘位置 > 托盘表ID > 工位号 > 产线
     * 1、方法首先使用托盘RFID查询，
     * 2、如果托盘RFID为null,使用托盘位置查询
     * 3、如果托盘位置为null,托盘表ID查询，
     * 4、如果托盘表ID为null 使用机器人/桁架工位号查询
     * 5、如果机器人/桁架工位号为null 使用产线查询
     * 6、如果都为空返回空数组
     *
     * @param RFID 托盘RFID
     * @param pallet 托盘位置
     * @param palletId PALLETS表ID
     * @param robotStationNo 机器人/桁架工位号
     * @param productionLine 产线
     * @param isContainBox 是否包含打铁箱 说明：true：查询托盘包含大铁箱；false：查询托盘不包含大铁箱
     * @param isExistPalletDynamics  是否存在托盘动态表 说明：本项目存在,传true，代码暂时只处理为true的逻辑
     * @param isExistPalletTypes 是否存在托盘类型表 说明：本项目存在,传true，代码暂时只处理为true的逻辑
     * @param isOnlyQueryReadyState 是否已就绪 说明：true：仅查询已就绪托盘；false：查询所有托盘
     * @author zhangyong
     * @date 2022年12月7日
     */
    public String[] getPartDetails(String RFID, String pallet,String palletId,String robotStationNo,
                                   boolean isContainBox,boolean isExistPalletDynamics, boolean isExistPalletTypes,
                                   boolean isOnlyQueryReadyState,int is_mixed){
        List<String> returnList = new ArrayList<>();
        //如果存在托盘动态表 并且 存在托盘类型表
        if(isExistPalletDynamics && isExistPalletTypes){
            //获取托盘信息
            List<Map<String, Object>> partList = getPart(RFID,pallet,palletId,robotStationNo,isContainBox,isOnlyQueryReadyState,is_mixed);

            if (partList != null && partList.size() > 0) {
                for (Map<String, Object> dm : partList) {
                    String palletDB = StringUtils.getStringValue(dm.get("pallet"));//托盘位置
                    String pallet_rfid = StringUtils.getStringValue(dm.get("pallet_rfid"));//rfid
                    String part_model = StringUtils.getStringValue(dm.get("part_model"));//part_model
                    String size_type = StringUtils.getStringValue(dm.get("size_type"));//size_type
                    String sizeTypeStr = StringUtils.getStringValue(dm.get("sizetypestr"));//size_type对应文字
                    String pre_palletize_quantity = StringUtils.getStringValue(dm.get("pre_palletize_quantity"));//预码放数量
                    String pre_predistributed_height = StringUtils.getStringValue(dm.get("pre_predistributed_height"));//预码放高度
                    String thicknessStr = StringUtils.getStringValue(dm.get("thickness"));//单个工件厚度
//                    String partcountStr = StringUtils.getStringValue(dm.get("partcount"));//已码放工件数量
                    String partcountStr = StringUtils.getStringValue(dm.get("palletized_quantity"));//已码放工件数量
                    String area_nos =  StringUtils.getStringValue(dm.get("area_nos"));//占用区域
                    String  palletize_status = StringUtils.getStringValue(dm.get("palletize_status"));//码放状态

                    if(StringUtils.isNotEmpty(palletDB) || StringUtils.isNotEmpty(pallet_rfid)){
                        //拼接工件信息内容
                        String part_detail = "";
                        if(StringUtils.isNotEmpty(palletDB)){
                            part_detail = part_detail + "托盘位置" + palletDB;
                        }

                        if(StringUtils.isNotEmpty(pallet_rfid)){
                            part_detail = part_detail + "位置编号" + pallet_rfid;
                        }
                        part_detail = part_detail+"的工件" + part_model + "," + sizeTypeStr + ",";

                        if("0".equals(palletize_status)){
                            if(StringUtils.isNotEmpty(pre_predistributed_height)){
                                part_detail = part_detail + "预码放高度" + pre_predistributed_height + ",";
                            }
                            if(StringUtils.isNotEmpty(pre_palletize_quantity)){
                                part_detail = part_detail + "预码放数量" + pre_palletize_quantity + ",";
                            }
                            if(StringUtils.isNotEmpty(area_nos)){
                                String area_nosStr = area_nos.replace(",","、");
                                part_detail = part_detail + "预码放区域" + area_nosStr + ",";
                            }
                        }else if("1".equals(palletize_status)){
                            if(StringUtils.isNotEmpty(thicknessStr) && StringUtils.isNotEmpty(partcountStr)){
                                double thickness = Double.parseDouble(thicknessStr);
                                int partcount = Integer.parseInt(partcountStr);
                                double predistributed_height = thickness * partcount;
                                part_detail = part_detail + "已码放高度" + predistributed_height + ",已码放数量" + partcountStr + ",";
                            }
                            if(StringUtils.isNotEmpty(area_nos)){
                                String area_nosStr = area_nos.replace(",","、");
                                part_detail = part_detail + "已码放区域" + area_nosStr + ",";
                            }
                        }

                        if(part_detail.endsWith(",")){
                            part_detail = part_detail.substring(0,part_detail.length()-1);
                        }
                        if(part_detail.contains(",,")){
                            part_detail = part_detail.replace(",,",",");
                        }
                        part_detail = part_detail.replace(",","， ");
                        returnList.add(part_detail);
                    }
                }
            }
        }
        return returnList.toArray(new String[returnList.size()]);
    }

    /**
     * 获取托盘信息
     *
     * @param RFID 托盘RFID
     * @param pallet 托盘位置
     * @param palletId PALLETS表ID
     * @param robotStationNo 机器人/桁架工位号
     * @param productionLine 产线
     * @param isContainBox 是否包含打铁箱 说明：true：查询托盘包含大铁箱；false：查询托盘不包含大铁箱
     * @param isOnlyQueryReadyState 是否已就绪 说明：true：仅查询已就绪托盘；false：查询所有托盘
     * @author zhangyong
     * @date 2022年12月7日
     */
    private List<Map<String, Object>> getDynamics(String RFID, String pallet,String palletId,String robotStationNo,
                                                 boolean isContainBox,boolean isOnlyQueryReadyState,int is_mixed) {
        List<Map<String, Object>> dynamicsList = new ArrayList<>();

        if(StringUtils.isNotEmpty(RFID)){
            dynamicsList = palletPositionsService.getPalletDetails(RFID,null,null,robotStationNo,
                    null,isContainBox,isOnlyQueryReadyState,is_mixed);
            return dynamicsList;
        }
        if(StringUtils.isNotEmpty(pallet)){
            dynamicsList = palletPositionsService.getPalletDetails(null,pallet,null,robotStationNo,
                    null,isContainBox,isOnlyQueryReadyState,is_mixed);
            return dynamicsList;
        }
        if(StringUtils.isNotEmpty(palletId)){
            dynamicsList = palletPositionsService.getPalletDetails(null,null,palletId,robotStationNo,
                    null,isContainBox,isOnlyQueryReadyState,is_mixed);
            return dynamicsList;
        }
        if(StringUtils.isNotEmpty(robotStationNo)){
            dynamicsList = palletPositionsService.getPalletDetails(null,null,null,robotStationNo,
                    null,isContainBox,isOnlyQueryReadyState,is_mixed);
            return dynamicsList;
        }
        return dynamicsList;
    }

    /**
     * 获取托盘信息
     *
     * @param RFID 托盘RFID
     * @param pallet 托盘位置
     * @param palletId PALLETS表ID
     * @param robotStationNo 机器人/桁架工位号
     * @param productionLine 产线
     * @param isContainBox 是否包含打铁箱 说明：true：查询托盘包含大铁箱；false：查询托盘不包含大铁箱
     * @param isOnlyQueryReadyState 是否已就绪 说明：true：仅查询已就绪托盘；false：查询所有托盘
     * @author zhangyong
     * @date 2022年12月7日
     */
    private List<Map<String, Object>> getPart(String RFID, String pallet,String palletId,String robotStationNo,
                                              boolean isContainBox,boolean isOnlyQueryReadyState,int is_mixed) {
        List<Map<String, Object>> partList = new ArrayList<>();
        if(StringUtils.isNotEmpty(RFID)){
            partList = palletPositionsService.getPartDetails(RFID,null,null,robotStationNo,
                    null,isContainBox,isOnlyQueryReadyState,is_mixed);
            return partList;
        }
        if(StringUtils.isNotEmpty(pallet)){
            partList = palletPositionsService.getPartDetails(null,pallet,null,robotStationNo,
                    null,isContainBox,isOnlyQueryReadyState,is_mixed);
            return partList;
        }
        if(StringUtils.isNotEmpty(palletId)){
            partList = palletPositionsService.getPartDetails(null,null,palletId,robotStationNo,
                    null,isContainBox,isOnlyQueryReadyState,is_mixed);
            return partList;
        }
        if(StringUtils.isNotEmpty(robotStationNo)){
            partList = palletPositionsService.getPartDetails(null,null,null,robotStationNo,
                    null,isContainBox,isOnlyQueryReadyState,is_mixed);
            return partList;
        }
        return partList;
    }

    private String getPlcString( String pallet,
                                String pallet_type, String plcKeySuffix, String plcValue) {
        String returnStr = "";
        if (plcKeySuffix.endsWith("isReady")) {
            //A_M_pallet01_isReady
            String palletNo = pallet.replace("AP", "");
            if (!palletNo.startsWith("V")) {
                returnStr =  pallet_type + "_pallet" + palletNo + "_isReady=" + plcValue;
            }
        } else if (plcKeySuffix.endsWith("RFID")) {
            //A_M_full_pallet01_RFID
            String palletNo = pallet.replace("AP", "");
            if (!palletNo.startsWith("V")) {
                returnStr =  pallet_type + "_full_pallet" + palletNo + "_RFID=" + plcValue;
            }
        } else if (plcKeySuffix.endsWith("result")) {
            //A_B_full_pallet11_result
            String palletNo = pallet.replace("AP", "");
            if (!palletNo.startsWith("V")) {
                returnStr =  pallet_type + "_full_pallet" + palletNo + "_result=" + plcValue;
            }
        } else if (plcKeySuffix.endsWith("tray_ready")) {
            //A_virtual_tray_ready
            String palletNo = pallet.replace("AP", "");
            if (palletNo.startsWith("V")) {
                String realPalletNo = palletNo.replace("V", "");
                String palletType = "";
                if ("1".equals(realPalletNo)) {
                    palletType = "A";
                } else if ("2".equals(realPalletNo)) {
                    palletType = "B";
                } else if ("3".equals(realPalletNo)) {
                    palletType = "C";
                }
                returnStr = palletType + "_virtual_tray_ready=" + plcValue;
            }
        } else if (plcKeySuffix.endsWith("tray_step")) {
            String palletNo = pallet.replace("AP", "");
            if (palletNo.startsWith("V")) {
                String realPalletNo = palletNo.replace("V", "");
                String palletType = "";
                if ("3".equals(realPalletNo)) {
                    returnStr = "C_virtual_tray_step=" + plcValue;
                } else {
                    returnStr = "AB_virtual_tray_step=" + plcValue;
                }
            }
        } else if (plcKeySuffix.endsWith("tray_order")) {
            returnStr = "virtual_tray_order" + plcValue;
        } else if (plcKeySuffix.endsWith("tray_arrive")) {
            String palletNo = pallet.replace("AP", "");
            if (palletNo.startsWith("V")) {
                String realPalletNo = palletNo.replace("V", "");
                String palletType = "";
                if ("1".equals(realPalletNo)) {
                    palletType = "A";
                } else if ("2".equals(realPalletNo)) {
                    palletType = "B";
                } else if ("3".equals(realPalletNo)) {
                    palletType = "C";
                }
                returnStr = palletType + "_virtual_tray_arrive=" + plcValue;
            }
        } else if (plcKeySuffix.endsWith("tray_finish")) {
            String palletNo = pallet.replace("AP", "");
            if (palletNo.startsWith("V")) {
                String realPalletNo = palletNo.replace("V", "");
                String palletType = "";
                if ("1".equals(realPalletNo)) {
                    palletType = "A";
                } else if ("2".equals(realPalletNo)) {
                    palletType = "B";
                } else if ("3".equals(realPalletNo)) {
                    palletType = "C";
                }
                returnStr = palletType + "_virtual_tray_finish=" + plcValue;
            }
        } else if (plcKeySuffix.endsWith("start_manual_sort")) {
            returnStr = "A_start_manual_sort=" + plcValue;
        } else if (plcKeySuffix.endsWith("end_manual_sort")) {
            returnStr = "A_end_manual_sort=" + plcValue;
        }
        return returnStr;
    }

    public void logException(String log_station, Exception e, String logMsg,Integer response_result, Map<String, Object> log_map, String requestLogString, IicpResponseBody responseBody) {
        String message = e.getMessage();
        log_map.put("ERROR",message);
        if(StringUtils.isEmpty(message)){
            log_map.put("ERROR",e.toString());
        }
        if (responseBody != null) {
            responseBody.setResponse_data(logMsg);
            if(response_result != null){
                responseBody.setResponse_result(response_result);
            }else{
                responseBody.setResponse_result(1);// 0成功  1 失败
            }
        }
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("ERROR",e.getStackTrace());
        log.error(logService.formatMap(logMsg, log_station, requestLogString + JSON.toJSONString(responseBody), log_map));
        log.debug(logService.formatMap(logMsg, log_station, JSON.toJSONString(linkedHashMap), log_map));
    }

}
