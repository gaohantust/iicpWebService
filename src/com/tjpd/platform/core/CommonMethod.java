package com.tjpd.platform.core;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.extension.plugin.sortingStrategy.bean.MultiGrabPart;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.param.data_interface.domain.DataInterfaceParam;
import com.tjpd.setting.param.data_interface.service.DataInterfaceParamService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import org.slf4j.LoggerFactory;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 封装通用方法
 */
public class CommonMethod {

    private final static org.slf4j.Logger logger = LoggerFactory.getLogger(CommonMethod.class);
    private LogService logService = new LogService();
    private final static String logStation = "XTJK";
    private static volatile JSONObject permissions = null;

    /**
     * 根据停靠位获取三级工位集合数据
     * @param parentId
     * @return
     */
    public List<Station> getStation3sByParentId(String parentId) {
        return cloudStations(null,parentId,null,null);
    }

    /**
     * 获取一级工位集合数据
     * @return
     */
    public List<Station> getFirstStations() {
        return cloudStations(-3,null,null,1);
    }

    /**
     * 根据停靠位获取所有三级工位集合数据
     * @return
     */
    public List<Station> getAllStation3sByParentId(String parentId) {
        return cloudStations(-3,parentId,null,null);
    }

    /**
     *  返回所有工位配置参数
     * @param status 工位状态 -3：仅已启用和已禁用，-2：全部状态，-1：已删除，0：已禁用，1：已启用（默认值）。如果提供该参数时可查询该状态的所有工位信息。
     * @param parentId 上级工位ID，与上级工位编号相同。如果提供该参数时可查询所有子工位信息。
     * @param topStationNo 顶级工位编号 如果提供该参数时可查询所有子级工位信息
     * @param stationLevel 工位级别。如果提供该参数时可查询该级别的所有工位信息。
     * @return
     */
    public List<Station> cloudStations(Integer status, String parentId, String topStationNo,Integer stationLevel) {
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        List<Station> stations =  new ArrayList<>();
        String portUrl = getParam("monitor_center_url")+"/iicp/cloud/stations";
        JSONObject json = new JSONObject();
        if(status != null){
            json.put("status",status); //工位状态 -3：仅已启用和已禁用，-2：全部状态，-1：已删除，0：已禁用，1：已启用（默认值）。如果提供该参数时可查询该状态的所有工位信息。
        }
        if(StringUtils.isNotEmpty(parentId)){
            json.put("parentId",parentId);
        }
        if(StringUtils.isNotEmpty(topStationNo)){
            json.put("topStationNo",topStationNo);
        }
        if(stationLevel != null ){
            json.put("stationLevel",stationLevel);
        }
        JSONObject respnseObject = null;
        RedisService redisService = BeanUtil.getBean(RedisService.class);
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            String code = respnseObject.getString("code");
            if("0".equals(code)){
                stations = JSON.parseArray(respnseObject.getString("data"),Station.class);
            }else{
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+ respnseObject.getString("message"));
                logger.warn(logService.formatMap("调用【返回所有工位配置参数】数据接口出现问题", logStation, JSON.toJSONString(json)+JSON.toJSONString(respnseObject),keyFieldsMap));
                return stations;
            }
            synchronized(this){
                Object inflectionLogFlag = redisService.get(Global.redis_inflectionLogFlag_cloudStations);
                if( inflectionLogFlag!=null ){
                    keyFieldsMap.put("detail","拐点日志开始时间为"+inflectionLogFlag.toString());
                    logger.debug(logService.formatMap("调用【返回所有工位配置参数】数据接口异常(拐点日志结束)", logStation, JSON.toJSONString(json) + JSON.toJSONString(respnseObject), keyFieldsMap));
                    redisService.del(Global.redis_inflectionLogFlag_cloudStations);
                }
            }
        } catch (Exception e) {
            synchronized(this){
                if(!redisService.hasKey(Global.redis_inflectionLogFlag_cloudStations)){
                    keyFieldsMap.put("ERROR",e.getMessage());
                    logger.error(logService.formatMap("调用【返回所有工位配置参数】数据接口异常(拐点日志开始)",logStation,JSON.toJSONString(json)+JSON.toJSONString(respnseObject),keyFieldsMap));
                    redisService.set(Global.redis_inflectionLogFlag_cloudStations,StringUtils.getDateStr("yyyy-MM-dd HH:mm:ss.SSS",0));
                }
            }
        }
        return stations;
    }
    /**
     *  返回所有工位配置参数
     * @param status 工位状态 -3：仅已启用和已禁用，-2：全部状态，-1：已删除，0：已禁用，1：已启用（默认值）。如果提供该参数时可查询该状态的所有工位信息。
     * @param parentId 上级工位ID，与上级工位编号相同。如果提供该参数时可查询所有子工位信息。
     * @param topStationNo 顶级工位编号 如果提供该参数时可查询所有子级工位信息
     * @param stationLevel 工位级别。如果提供该参数时可查询该级别的所有工位信息。
     * @param stationTypeL2 所属二级工位类型限制要求 默认值为0，表示不包含“2301：识别钢板位置工位”、“2302：识别工件位置工位”类型的二级工位或其子工位。
     *                      -1，表示包含“2301：识别钢板位置工位”、“2302：识别工件位置工位”类型的二级工位或其子工位。非零值表示只能为该二级工位类型或其子工位
     * @return
     */
    public List<Station> cloudStations(Integer status, String parentId, String topStationNo,Integer stationLevel,Integer stationTypeL2) {
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        List<Station> stations =  new ArrayList<>();
        String portUrl = getParam("monitor_center_url")+"/iicp/cloud/stations";
        JSONObject json = new JSONObject();
        if(status != null){
            json.put("status",status); //工位状态 -3：仅已启用和已禁用，-2：全部状态，-1：已删除，0：已禁用，1：已启用（默认值）。如果提供该参数时可查询该状态的所有工位信息。
        }
        if(StringUtils.isNotEmpty(parentId)){
            json.put("parentId",parentId);
        }
        if(StringUtils.isNotEmpty(topStationNo)){
            json.put("topStationNo",topStationNo);
        }
        if(stationLevel != null ){
            json.put("stationLevel",stationLevel);
        }
        if(stationTypeL2 != null ){
            json.put("stationTypeL2",stationTypeL2);
        }
        JSONObject respnseObject = null;
        RedisService redisService = BeanUtil.getBean(RedisService.class);
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            String code = respnseObject.getString("code");
            if("0".equals(code)){
                stations = JSON.parseArray(respnseObject.getString("data"),Station.class);
            }else{
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+ respnseObject.getString("message"));
                logger.warn(logService.formatMap("调用【返回所有工位配置参数】数据接口出现问题", logStation, JSON.toJSONString(json)+JSON.toJSONString(respnseObject),keyFieldsMap));
                return stations;
            }
            synchronized(this){
                Object inflectionLogFlag = redisService.get(Global.redis_inflectionLogFlag_cloudStations);
                if( inflectionLogFlag!=null ){
                    keyFieldsMap.put("detail","拐点日志开始时间为"+inflectionLogFlag.toString());
                    logger.debug(logService.formatMap("调用【返回所有工位配置参数】数据接口异常(拐点日志结束)", logStation, JSON.toJSONString(json) + JSON.toJSONString(respnseObject), keyFieldsMap));
                    redisService.del(Global.redis_inflectionLogFlag_cloudStations);
                }
            }
        } catch (Exception e) {
            synchronized(this){
                if(!redisService.hasKey(Global.redis_inflectionLogFlag_cloudStations)){
                    keyFieldsMap.put("ERROR",e.getMessage());
                    logger.error(logService.formatMap("调用【返回所有工位配置参数】数据接口异常(拐点日志开始)",logStation,JSON.toJSONString(json)+JSON.toJSONString(respnseObject),keyFieldsMap));
                    redisService.set(Global.redis_inflectionLogFlag_cloudStations,StringUtils.getDateStr("yyyy-MM-dd HH:mm:ss.SSS",0));
                }
            }
        }
        return stations;
    }
    /**
     *  根据工位编号获取该工位数据
     * @param stationNo 工位编号
     * @param flags 缺省参数 1.是否记录日志:-1不记录,其他记录  2.待扩充
     * @return
     */
    public Station getStationByNo(String stationNo, String... flags){
        boolean autoStatus = true;
        if(flags.length>0)
            autoStatus = !"-1".equals(flags[0]);
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        if (StringUtils.isEmpty(stationNo)){
            return null;
        }
        Station station =  null;
        String portUrl = getParam("monitor_center_url")+"/iicp/cloud/station";
        JSONObject json = new JSONObject();
        json.put("stationNo",stationNo);
        json.put("status",-3);
        JSONObject respnseObject = null;
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            String code = respnseObject.getString("code");
            if("0".equals(code)){
                station = JSONObject.toJavaObject(respnseObject.getJSONObject("data"), Station.class);
            }else{
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+ respnseObject.getString("message"));
                if(autoStatus)
                    logger.warn(logService.formatMap("调用【根据工位编号获取该工位数据】数据接口出现问题", logStation, JSON.toJSONString(json)+JSON.toJSONString(respnseObject),keyFieldsMap));
            }
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",e.getMessage());
            logger.error(logService.formatMap("调用【根据工位编号获取该工位数据】数据接口异常",logStation,JSON.toJSONString(json)+JSON.toJSONString(respnseObject),keyFieldsMap));
        }
        return station;
    }

    public String getParam(String param){
        RedisService redisService = BeanUtil.getBean(RedisService.class);
        return StringUtils.getStringValue(redisService.get(Global.redis_params + param)) ;
    }

    /**
     * 获取整条接口信息
     */
    public String getInterfaceData(String id){
        DataInterfaceParam dataInterfaceParam = DataInterfaceParamService.data.get(id);
        if (dataInterfaceParam!=null){
            return JSONUtil.getJson(dataInterfaceParam);
        }else {
            return "";
        }
    }

    /**
     *  获取开发/生产环境的接口Url
     *  主要用于与大、小中控交互
     * @param id
     * @param flags 缺省参数 1.logStationNo  2.是否记录日志
     * @return
     */
    public String getInterfaceUrl(String id, Object... flags){
        String logStationNo = "XTJK";
        boolean flag = false;
        if(flags.length>0)
            logStationNo = (String) flags[0];
        if(flags.length>1)
            flag = (boolean) flags[1];
        String url = null;
        DataInterfaceParam dataInterfaceParam = DataInterfaceParamService.data.get(id);
        if (dataInterfaceParam!=null){
            String production_environment = getParam("production_environment") ;
          //  String productionEnvironment = CcsParamManage.getProductionEnvironment().get(3);//0否，1是
            url = "1".equals(production_environment) ? dataInterfaceParam.getProdUrl() : dataInterfaceParam.getDevUrl();
            if(flag && (dataInterfaceParam.getStatus()==0 || StringUtils.isEmpty(url))){
                String interfaceName = dataInterfaceParam.getInterfaceName();
                LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                keyFieldsMap.put("DETAIL","【"+interfaceName+"】接口已禁用或者URL未配置");
                logger.error(logService.formatMap("向中控子系统发送【"+interfaceName+"】不调用数据接口", logStationNo, "", keyFieldsMap));
                return "";
            }else{
                if(dataInterfaceParam.getStatus()==0){
                    return "";
                }
            }
            return url;
        }else {
            return "";
        }
    }

    /**
     *  获取扩展开发/生产环境的接口Url
     *  主要用于与大、小中控交互
     * @param id
     * @return
     */
    public String getExtendInterfaceUrl(String id){
        String url = null;
        DataInterfaceParam dataInterfaceParam = DataInterfaceParamService.data.get(id);
        if (dataInterfaceParam!=null){
            String production_environment = getParam("production_environment") ;
            return production_environment.equals("1")?dataInterfaceParam.getExtProdUrl():dataInterfaceParam.getExtDevUrl();
        }else {
            return "";
        }

    }

    /**
     * 返回工件占用网格、周围安全距离、端拾器占用网格情况
     * @param partModel 工件型号
     * @param safeDistanceGrids 安全距离网格数 实际托盘为1，虚拟托盘为2
     * @param includeSuckerPK 获取使用端拾器的组合主键 如果不需要包含端拾器占用网格情况则无需该字段
     *                          如果使用分拣端拾器，需要提供主键格式为：[套料图型号],[工件顺序号],[一级分拣工位编号]
     *                          如果使用码盘端拾器，需要提供主键格式为：[一级码盘工位编号]
     * @return
     */
    public JSONObject getPartGridData(String partModel,Integer safeDistanceGrids,String includeSuckerPK,Integer suckerSafeDistanceGrids,String log_station) {
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        if (StringUtils.isEmpty(log_station)){
            log_station = logStation;
        }
        JSONObject obj = new JSONObject();
        String portUrl = getParam("monitor_center_url")+"/iicp/pallet/partGridData";
        JSONObject json = new JSONObject();
        if(StringUtils.isNotEmpty(partModel)){
            json.put("partModel",partModel);
        }
        if(safeDistanceGrids != null )
            json.put("safeDistanceGrids",safeDistanceGrids);
        if(StringUtils.isNotEmpty(includeSuckerPK)){
            json.put("includeSuckerPK",includeSuckerPK);
        }
        if(suckerSafeDistanceGrids != null )
            json.put("suckerSafeDistanceGrids",suckerSafeDistanceGrids);

        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            JSONObject respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            String code = respnseObject.getString("code");
            String logMessage = JSON.toJSONString(json, SerializerFeature.WriteMapNullValue);
            keyFieldsMap.put("URL",portUrl);
            logger.debug(logService.formatMap("已成功调用设备面板缓存方法-返回工件占用网格、周围安全距离、端拾器占用网格情况",log_station,logMessage+JSON.toJSONString(respnseObject, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            if("0".equals(code)){
                return respnseObject;
            }else{
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+ respnseObject.getString("message"));
                logger.warn(logService.formatMap("调用【返回工件占用网格、周围安全距离、端拾器占用网格情况】数据接口出现问题", log_station, logMessage,keyFieldsMap));
                return respnseObject;
            }
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",e.getStackTrace());
            logger.error(logService.formatMap("调用【返回工件占用网格、周围安全距离、端拾器占用网格情况】数据接口异常",log_station,keyFieldsMap));
        }
        return obj;
    }

    /**
     * 返回多工件多次抓取多次码放的工件信息
     * 工位编号：入参“三级工位实体”的“一级工位编号”
     * 套料图型号：“三级工位待抓取的工件列表”第一条数据的“套料图型号”
     * 可码放工件列表：“可抓取码放工件列表”
     * */


    public JSONObject multiGrabMultiPutPartInfos(String stationNo, String casingModel, List<MultiGrabPart> multiGrabParts , String log_station) {
        LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
        if (StringUtils.isEmpty(log_station)){
            log_station = logStation;
        }
        JSONObject obj = new JSONObject();
        String portUrl = getParam("monitor_center_url")+"/iicp/multiPart/multiGrabMultiPut/partInfos";
        JSONObject json = new JSONObject();
        if(StringUtils.isNotEmpty(stationNo)){
            json.put("stationNo",stationNo);
        }
        if(StringUtils.isNotEmpty(casingModel)){
            json.put("casingModel",casingModel);
        }
        if(multiGrabParts != null )
            json.put("parts",multiGrabParts);

        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            JSONObject respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            String code = respnseObject.getString("code");
            String logMessage = JSON.toJSONString(json, SerializerFeature.WriteMapNullValue);
            keyFieldsMap.put("URL",portUrl);
            logger.debug(logService.formatMap("已成功调用监控中心的【返回多工件多次抓取多次码放的工件信息】接口",log_station,logMessage+JSON.toJSONString(respnseObject, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            if("0".equals(code)){
                return respnseObject;
            }else{
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+ respnseObject.getString("message"));
                logger.error(logService.formatMap("调用监控中心的【返回多工件多次抓取多次码放的工件信息】接口出现问题", log_station, logMessage,keyFieldsMap));
                return respnseObject;
            }
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",e.getStackTrace());
            logger.error(logService.formatMap("调用监控中心的【返回多工件多次抓取多次码放的工件信息】接口异常",log_station,keyFieldsMap));
        }
        return obj;
    }

    /**
     * 返回托盘的网格占用情况
     * @param palletNo 托盘编号
     * @return
     */
    public JSONObject getPalletGridData(String palletNo,String log_station) {
        return getPalletGridData(palletNo,null,log_station);
    }
    public JSONObject getPalletGridData(String palletNo,String tierNo,String log_station) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        if (StringUtils.isEmpty(log_station)){
            log_station = logStation;
        }
        JSONObject obj = new JSONObject();
        String portUrl = getParam("monitor_center_url")+"/iicp/pallet/palletGridData";
        JSONObject json = new JSONObject();
        if(StringUtils.isNotEmpty(palletNo)){
            json.put("palletNo",palletNo);
            json.put("tierNo",tierNo);
        }
        JSONObject respnseObject = null;
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            if("0".equals(respnseObject.getString("code"))){
                return respnseObject;
            }else{
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+respnseObject.getString("message"));
                logger.warn(logService.formatMap("调用【返回托盘的网格占用情况】数据接口出现问题",log_station,JSON.toJSONString(json),keyFieldsMap));
                return null;
            }
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",e.getMessage());
            logger.error(logService.formatMap("调用【返回托盘的网格占用情况】数据接口异常",log_station,JSON.toJSONString(json),keyFieldsMap));
        }
        return obj;
    }


    /**
     * 在托盘中分配工件占用网格
     * @param palletNo 托盘编号
     * @param partPositionNo 工件位置号
     * @param firstGridRow 工件第一个网格行号
     * @param firstGridColumn 工件第一个网格列号
     * @param partModel 放置工件型号
     * @param placeAngle 放置工件角度
     * @return
     */
    public JSONObject assignPartGridDataInPallet(String palletNo,Integer partPositionNo,Integer firstGridRow,Integer firstGridColumn,String partModel,Double placeAngle,String log_station ) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        if (StringUtils.isEmpty(log_station)){
            log_station = logStation;
        }
        String portUrl = getParam("monitor_center_url")+"/iicp/pallet/assignPartGridDataInPallet";
        JSONObject json = new JSONObject();
        if(StringUtils.isNotEmpty(palletNo)){
            json.put("palletNo",palletNo);
            keyFieldsMap.put("pallet_no",palletNo);
        }
        if( partPositionNo != null  ){
            json.put("partPositionNo",partPositionNo);
        }
        json.put("firstGridRow",firstGridRow);
        json.put("firstGridColumn",firstGridColumn);
        json.put("partModel",partModel);
        json.put("placeAngle",placeAngle);
        keyFieldsMap.put("part_model",partModel);


        JSONObject respnseObject = null;
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            String code = respnseObject.getString("code");
            if(!"0".equals(code)){
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+respnseObject.getString("message"));
                logger.warn(logService.formatMap("调用【在托盘中分配工件占用网格】数据接口出现问题",log_station,JSON.toJSONString(json),keyFieldsMap));
            }
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",e.getMessage());
            logger.error(logService.formatMap("调用【在托盘中分配工件占用网格】数据接口异常",log_station,JSON.toJSONString(json),keyFieldsMap));
        }
        return respnseObject;
    }

    /**
     *  在托盘中取消工件占用网格
     * @param palletNo 托盘编号
     * @param partPositionNo 工件位置号
     * @return
     */
    public JSONObject cancelPartGridDataInPallet(String palletNo,Integer partPositionNo,String log_station) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        if (StringUtils.isEmpty(log_station)){
            log_station = logStation;
        }
        String portUrl = getParam("monitor_center_url")+"/iicp/pallet/cancelPartGridDataInPallet";
        JSONObject json = new JSONObject();
        if(StringUtils.isNotEmpty(palletNo)){
            json.put("palletNo",palletNo);
        }
        if( partPositionNo != null  )
            json.put("partPositionNo",partPositionNo);
        JSONObject respnseObject = null;
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            String code = respnseObject.getString("code");
            if(!"0".equals(code)){
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+respnseObject.getString("message"));
                logger.debug(logService.formatMap("调用【在托盘中取消工件占用网格】数据接口出现问题",log_station,JSON.toJSONString(json),keyFieldsMap));
            }
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",e.getMessage());
            logger.error(logService.formatMap("调用【在托盘中取消工件占用网格】数据接口异常",log_station,JSON.toJSONString(json),keyFieldsMap));
        }
        return respnseObject;
    }

    /**
     * 清空托盘网格
     * @param palletNo 托盘编号
     * @return
     */
    public void clearPalletGridData(String palletNo,String log_station) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        if (StringUtils.isEmpty(log_station)){
            log_station = logStation;
        }
        JSONObject obj = new JSONObject();
        String portUrl = getParam("monitor_center_url")+"/iicp/pallet/clearPalletGridData";
        JSONObject json = new JSONObject();
        if(StringUtils.isNotEmpty(palletNo)){
            json.put("palletNo",palletNo);
        }
        JSONObject respnseObject = null;
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            String code = respnseObject.getString("code");
            String logMessage = JSON.toJSONString(json, SerializerFeature.WriteMapNullValue);
            logger.debug(logService.format("已成功调用设备面板缓存方法--清空托盘网格",log_station,logMessage));
            if(!"0".equals(code)){
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+respnseObject.getString("message"));
                logger.warn(logService.formatMap("调用【清空托盘网格】数据接口出现问题",log_station,JSON.toJSONString(json),keyFieldsMap));
            }
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",e.getMessage());
            logger.error(logService.formatMap("调用【清空托盘网格】数据接口异常",log_station,JSON.toJSONString(json),keyFieldsMap));
        }
    }

    /**
     * 返回所有工件尺寸类型配置参数
     * @return
     */
    public List<JSONObject> getPartSizeTypes() {
        List<JSONObject> partSizeTypes =  new ArrayList<>();
        String portUrl = getParam("monitor_center_url")+"/iicp/cloud/partSizeTypes";
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl,"");
            JSONObject respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            String code = respnseObject.getString("code");
            if("0".equals(code)){
                partSizeTypes = (List<JSONObject>) respnseObject.get("data");
            }else{
                logger.warn(logService.formatDetail("调用【返回所有工件尺寸类型配置参数】数据接口出现问题",logStation,"设备面板","IICP服务返回异常信息："+respnseObject.getString("message")));
                return null;
            }
        } catch (Exception e) {
            logger.error(logService.formatDetail("调用【返回所有工件尺寸类型配置参数】数据接口异常",logStation,"设备面板","异常信息："+e.getMessage()));
        }
        return partSizeTypes;
    }

    /**
     * 返回工位下的托盘位置信息
     * @param stationNo
     * @param stationStatus 工位状态 -3：仅已启用和已禁用，-2：全部状态，-1：已删除，0：已禁用，1：已启用（默认值）。如果提供该参数时可查询包含该工位状态工位下的托盘位置信息。
     * @param palletPositionStatus  托盘位置状态 -2：全部状态，0：已禁用，1：已启用（默认值）。如果提供该参数时可查询该状态的所有托盘位置信息。
     * @param includeSubPallet 是否包括子托盘 true：是，false：否（默认值）
     * @param includeStandbyStation 是否包括备用工位记录 true：是，false：否（默认值）
     * @param palletTypeNo 托盘类型编号
     * @return
     */
    public JSONArray getPalletPositionNos(String stationNo, Integer stationStatus, Integer palletPositionStatus, Boolean includeSubPallet, Boolean includeStandbyStation,String palletTypeNo,Boolean returnPalletInfo) {

      return this.getPalletPositionNos(stationNo, stationStatus, null, palletPositionStatus, includeSubPallet, includeStandbyStation, palletTypeNo, returnPalletInfo);
    }
    /**
     * 返回工位下的托盘位置信息
     * @param stationNo
     * @param stationStatus 工位状态 -3：仅已启用和已禁用，-2：全部状态，-1：已删除，0：已禁用，1：已启用（默认值）。如果提供该参数时可查询包含该工位状态工位下的托盘位置信息。
     * @param palletPositionNo
     * @param palletPositionStatus  托盘位置状态 -2：全部状态，0：已禁用，1：已启用（默认值）。如果提供该参数时可查询该状态的所有托盘位置信息。
     * @param includeSubPallet 是否包括子托盘 true：是，false：否（默认值）
     * @param includeStandbyStation 是否包括备用工位记录 true：是，false：否（默认值）
     * @param palletTypeNo 托盘类型编号
     * @return
     */
    public JSONArray getPalletPositionNos(String stationNo, Integer stationStatus, String palletPositionNo,Integer palletPositionStatus, Boolean includeSubPallet, Boolean includeStandbyStation,String palletTypeNo,Boolean returnPalletInfo) {

        JSONArray returnStr = new JSONArray();
        String portUrl = getParam("monitor_center_url")+"/iicp/pallet/palletPositionsByStationNo";
        JSONObject json = new JSONObject();
        String logStation = "XTJK";
        if (stationNo != null){
            Station stationByNo = getStationByNo(stationNo);
            logStation = stationByNo.getStationNoL1();
            json.put("stationNo",stationNo);
        }


        if (palletPositionNo != null){
            json.put("palletPositionNo",palletPositionNo);
        }

        if(stationStatus != null){
            json.put("stationStatus",stationStatus);
        }else {
            json.put("stationStatus",1);
        }
        if(palletPositionStatus != null){
            json.put("palletPositionStatus",palletPositionStatus);
        }else {
            json.put("palletPositionStatus",1);
        }
        if(includeSubPallet != null ){
            json.put("includeSubPallet",includeSubPallet);
        }else {
            json.put("includeSubPallet",false);
        }
        if(includeStandbyStation != null ){
            json.put("includeStandbyStation",includeStandbyStation);
        }else {
            json.put("includeStandbyStation",false);
        }
        if(palletTypeNo != null ){
            json.put("palletTypeNo",palletTypeNo);
        }else {
            json.put("palletTypeNo","");
        }
        if(returnPalletInfo != null ){
            json.put("returnPalletInfo",returnPalletInfo);
        }else {
            json.put("returnPalletInfo",false);
        }
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            JSONObject respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            String code = respnseObject.getString("code");
            if("0".equals(code)){
                returnStr =  JSON.parseArray(JSON.toJSONString(respnseObject.get("data")));
            }else{
                LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+ respnseObject.getString("message"));
                logger.warn(logService.formatMap("调用【返回工位下的托盘位置信息】数据接口出现问题", logStation, JSON.toJSONString(json)+JSON.toJSONString(respnseObject),keyFieldsMap));
                return returnStr;
            }
        } catch (Exception e) {
            logger.error(logService.formatDetail("调用【返回工位下的托盘位置信息】数据接口异常",logStation,"设备面板","异常信息："+e.getMessage()));
        }
        return returnStr;
    }

    //4.2.通知端拾器配置表数据更新
    public JSONObject notifySuckerTableDataChanged() {
        int code = 0;//接口成功执行标记
        String portUrl = getParam("monitor_center_url")+"/iicp/drawing/legacy/notifySuckerTableDataChanged";
        JSONObject json = new JSONObject();
        JSONObject respnseObject = null;
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            code = StringUtils.getIntegerValue(respnseObject.getString("code"));
            if(code != 0 ){
                LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+ respnseObject.getString("message"));
                logger.warn(logService.formatMap("调用【通知端拾器配置表数据更新】数据接口出现问题", logStation, JSON.toJSONString(json)+JSON.toJSONString(respnseObject),keyFieldsMap));
            }
        } catch (Exception e) {
            logger.error(logService.formatDetail("调用【通知端拾器配置表数据更新】数据接口异常",logStation,"设备面板","异常信息："+e.getMessage()));
        }
        return respnseObject;
    }

    /**
     *9.1.检查工件型号中的所有相似工件
     * @param partModels
     * {
     *  "partModels": ["111111", "2222", "3333", "4444", "5555"]
     * }
     * @return
     */
    public JSONObject checkSimilarParts(Map<String,Object> partModels) {
        int code = 0;//接口成功执行标记
        String portUrl = getParam("monitor_center_url")+"/iicp/drawing/checkSimilarParts";
        JSONObject respnseObject = null;
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, JSON.toJSONString(partModels));
            respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            code = StringUtils.getIntegerValue(respnseObject.getString("code"));
            if(code != 0 ){
                LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+ respnseObject.getString("message"));
                logger.warn(logService.formatMap("调用【检查工件型号中的所有相似工件】数据接口出现问题", logStation, JSON.toJSONString(partModels)+JSON.toJSONString(respnseObject),keyFieldsMap));
            }
        } catch (Exception e) {
            logger.error(logService.formatDetail("调用【检查工件型号中的所有相似工件】数据接口异常",logStation,"设备面板","异常信息："+e.getMessage()));
        }
        return respnseObject;
    }

    /**
     * 9.2.返回工件边缘打磨数据
     * @param partModel
     * @return
     */
    public JSONObject partEdgePolishData(String partModel) {
        int code = 0;//接口成功执行标记
        String portUrl = getParam("monitor_center_url")+"/iicp/drawing/partEdgePolishData";
        Map<String,Object> partModels = new HashMap<>();
        partModels.put("partModel",partModel);
        JSONObject respnseObject = null;
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, JSON.toJSONString(partModels));
            respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            code = StringUtils.getIntegerValue(respnseObject.getString("code"));
            if(code != 0 ){
                LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
                keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+ respnseObject.getString("message"));
                logger.warn(logService.formatMap("调用【返回工件边缘打磨数据】数据接口出现问题", logStation, JSON.toJSONString(partModels)+JSON.toJSONString(respnseObject),keyFieldsMap));
            }
        } catch (Exception e) {
            logger.error(logService.formatDetail("调用【返回工件边缘打磨数据】数据接口异常",logStation,"设备面板","异常信息："+e.getMessage()));
        }
        return respnseObject;
    }



    public String getSystemParams(String key){
        String portUrl = getParam("monitor_center_url")+"/iicp/cloud/systemParams";
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, "");
            if(returnMap.get("response") != null){
                JSONObject respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
                if(respnseObject.getString("code").equals("0")){
                   return respnseObject.getJSONObject("data").getString(key);
                }else{
                    LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
                    keyFieldsMap.put("DETAIL","IICP服务返回异常信息："+ respnseObject.getString("message"));
                    logger.warn(logService.formatMap("调用【返回系统配置参数】数据接口出现问题", logStation, null,keyFieldsMap));
                    return null;
                }
            }
        }catch (Exception e){
            logger.error(logService.formatDetail("调用【返回系统配置参数】数据接口异常",logStation,"设备面板","异常信息："+e.getMessage()));
        }
        return null;
    }



    public void logException(String log_station, Exception e, String logMsg, Map<String, Object> log_map, String requestLogString) {
        String message = e.getMessage();
        log_map.put("ERROR",message);
        if(com.tjpd.platform.util.StringUtils.isEmpty(message)){
            log_map.put("ERROR",e.toString());
        }
        logger.error(logService.formatMap(logMsg, log_station, requestLogString, log_map));
    }

    /**
     * 8.1.返回模块权限信息
     * @return{
            "iicpDrawing": true,
            "iicpSorting": true,
            "iicpCoding": true,
            "iicpMatching": true,
            "iicpCcs": true,
            "sorting": true,
            "coding": true,
            "matching": true,
            "ccs": true,
            "sortingWorkstation": false
     * }
     */
    public JSONObject getPermissions() {
        if(permissions == null){
            String portUrl = getParam("monitor_center_url")+"/iicp/cloud/permissions";
            try {
                Map<String,Object> returnMap = PostUtil.sendPost("",portUrl,"");
                JSONObject respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
                String code = respnseObject.getString("code");
                if("0".equals(code)){
                    permissions = (JSONObject) respnseObject.get("data");
                }else{
                    logger.warn(logService.formatDetail("调用【返回模块权限信息】数据接口",logStation,"设备面板","IICP服务返回异常信息："+respnseObject.getString("message")));
                    return StringUtils.getPermissionsError();
                }
            } catch (Exception e) {
                logger.error(logService.formatDetail("调用【返回模块权限信息】数据接口",logStation,"设备面板","异常信息："+e.getMessage()));
                return StringUtils.getPermissionsError();
            }
        }
        return permissions;
    }
    public void writeLogInfo(String logMsg,String log_station,String request,IicpResponseBody iicpResponseBody,Map<String, Object> keyFieldsMap,int level,Long times,Exception e){
       if (e!=null){
           keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
       }
        writeLogInfo(logMsg,log_station,request,iicpResponseBody,keyFieldsMap,level,times);

    }

    public void writeLogInfo(String logMsg,String log_station,String request,String iicpResponseBody,Map<String, Object> keyFieldsMap,int level,Long times,Exception e){
        if (e!=null){
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
        }
        writeLogInfo(logMsg,log_station,request,iicpResponseBody,keyFieldsMap,level,times);

    }
    /**
     *
     * @param logMsg 日志描述新
     * @param log_station 日志工位
     * @param request 请求信息
     * @param iicpResponseBody 响应信息
     * @param keyFieldsMap 关键字
     * @param level 日志级别 0 info 1 warn 2 error 其他debug
     * @param times 是否延时记录 毫秒级别 ，不延时传null
     */
    public void writeLogInfo(String logMsg,String log_station,String request,IicpResponseBody iicpResponseBody,Map<String, Object> keyFieldsMap,int level,Long times){
        String response = ("404".equals(iicpResponseBody.getResponse_result())? (String) iicpResponseBody.getResponse_data() :JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue));
        String responseStr = (response==null||"null".equals(response))?"":response;
        if (0==level){
            new Thread(new Runnable() {
                @Override
                public void run() {
                    if (times!=null){
                        try {
                            Thread.sleep(times);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                    }

                    logger.info(logService.formatMap(logMsg, log_station,
                            request + responseStr, keyFieldsMap));
                }
            }).start();
        }else if (1==level){
            new Thread(new Runnable() {
                @Override
                public void run() {
                    if (times!=null){
                        try {
                            Thread.sleep(times);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                    }

                    logger.warn(logService.formatMap(logMsg, log_station,
                            request + responseStr, keyFieldsMap));
                }
            }).start();
        }else if (2==level){
            new Thread(new Runnable() {
                @Override
                public void run() {
                    if (times!=null){
                        try {
                            Thread.sleep(times);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                    }

                    logger.error(logService.formatMap(logMsg, log_station,
                            request + responseStr, keyFieldsMap));
                }
            }).start();
        }else {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    if (times!=null){
                        try {
                            Thread.sleep(times);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                    }

                    logger.debug(logService.formatMap(logMsg, log_station,
                            request + responseStr, keyFieldsMap));
                }
            }).start();
        }

    }

    public void writeLogInfo(String logMsg,String log_station,String request,String iicpResponseBody,Map<String, Object> keyFieldsMap,int level,Long times){
        if (0==level){
            new Thread(new Runnable() {
                @Override
                public void run() {
                    if (times!=null){
                        try {
                            Thread.sleep(times);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                    }

                    logger.info(logService.formatMap(logMsg, log_station,
                            request + iicpResponseBody, keyFieldsMap));
                }
            }).start();
        }else if (1==level){
            new Thread(new Runnable() {
                @Override
                public void run() {
                    if (times!=null){
                        try {
                            Thread.sleep(times);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                    }

                    logger.warn(logService.formatMap(logMsg, log_station,
                            request + iicpResponseBody, keyFieldsMap));
                }
            }).start();
        }else if (2==level){
            new Thread(new Runnable() {
                @Override
                public void run() {
                    if (times!=null){
                        try {
                            Thread.sleep(times);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                    }

                    logger.error(logService.formatMap(logMsg, log_station,
                            request + iicpResponseBody, keyFieldsMap));
                }
            }).start();
        }else {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    if (times!=null){
                        try {
                            Thread.sleep(times);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                    }

                    logger.debug(logService.formatMap(logMsg, log_station,
                            request +iicpResponseBody, keyFieldsMap));
                }
            }).start();
        }

    }

    /**
     * 采用HTTP协议与中控交互的工具类
     * @param portUrl
     * @param sanyRequestBody
     * @param interfaceId
     * @return
     */
    public IicpResponseBody sendMESReportPost(String portUrl, IicpRequestBody sanyRequestBody, String interfaceId) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody srb = StringUtils.getIicpResponseBody(sanyRequestBody.getRequest_code(),sanyRequestBody.getStationNo1());
        Map<String, Object> returnMap = new HashMap<String, Object>();
        sanyRequestBody.setInterface_no(interfaceId);
        String sanyRequestBodyStr = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue);
        try {
            returnMap = PostUtil.sendPost(interfaceId,portUrl, sanyRequestBodyStr);
        } catch (Exception e) {
            srb.setResponse_time(sdf.format(new Date()));
            srb.setResponse_result(404);
            srb.setResponse_data("_");
        }

        if (returnMap.get("response") != null) {
            try{
                JSONObject response = JSON.parseObject(returnMap.get("response").toString());
                String requestStr = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue);
                Integer status  = response.getInteger("response_result");
                if(status == null){
                    String returnStr = JSON.toJSONString(response, SerializerFeature.WriteMapNullValue);
                    srb.setResponse_data("中控系统返回报文内容错误。请中控系统排查反馈报文内容。"+returnStr);
                    logger.error(logService.formatMap("调用中控接口【"+portUrl+"】异常，报文中缺失response_result或者值为空。", StringUtils.isEmpty(sanyRequestBody.getStationNo1())?"XTJK":sanyRequestBody.getStationNo1(),requestStr + returnStr ,null));
                }else{
                    srb.setResponse_result(status);
                    if(status==0){
                        srb.setResponse_data(response.get("response_data"));
                    }else {
                        String responseData = response.getString("response_data");
                        if(responseData.indexOf("中控系统返回异常信息：")!=-1){
                            srb.setResponse_data(responseData);
                        }else {
                            srb.setResponse_data("中控系统返回异常信息："+responseData);
                        }

                    }
                    srb.setResponse_time(response.getString("response_time"));
                }
            }catch (Exception e){
                srb.setResponse_data("中控系统（请求网址为"+portUrl+"）返回报文内容错误。请中控系统排查反馈报文内容。"+StringUtils.getStringValue(returnMap.get("response")));
                logger.error(logService.formatMap("调用中控接口【"+portUrl+"】异常", StringUtils.isEmpty(sanyRequestBody.getStationNo1())?"XTJK":sanyRequestBody.getStationNo1(),StringUtils.getStringValue(returnMap.get("response")),null));
            }
        }
        return srb;
    }



}

