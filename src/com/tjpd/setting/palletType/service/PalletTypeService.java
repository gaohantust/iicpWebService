package com.tjpd.setting.palletType.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.palletType.dao.PalletTypeDao;
import com.tjpd.setting.palletType.domain.PalletType;

import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.palletBasic.dao.PalletBasicDao;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PalletTypeService extends BaseService<PalletType> {
    private final static org.slf4j.Logger logger = LoggerFactory.getLogger(PalletTypeService.class);
    private LogService logService = new LogService();

    @Autowired
    private PalletTypeDao palletTypeDao;
    @Autowired
    private PalletBasicDao palletBasicDao;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;

    @Override
    public BaseDao<PalletType> getDao() {
        return palletTypeDao;
    }

    public Page<Map<String, Object>> loadPage(QueryCondition condition) {
        Page<Map<String, Object>> page = palletTypeDao.findPage(condition);
        return page;
    }

    //取托盘类型下拉数据
    public List<Map<String,Object>> getPalletTypes(boolean createAndUpdateSubPallet){
      String sql = "select is_virtual,id,concat(size_type_name,'（',size_type_no,'）') name,height from pallet_types" +
              //新增子托盘默认都为虚拟托盘
              " where 1=1 " +(createAndUpdateSubPallet?" and is_virtual = 1 ":"")+ " order by size_type_name";
      return findListBySql(sql, null);
    }

    //查询该托盘类型是否存在对应的托盘状态为已启用或者已码放过工件的托盘
    public List<Map<String, Object>> findStatus(String palletTypeId) {
        return palletTypeDao.findStatus(palletTypeId);
    }

    public List<Map<String, Object>> getByVirtualPallets(String virtualPalletNo){
        return palletTypeDao.getByVirtualPallets(virtualPalletNo);
    }

    public String savePalletType(PalletType palletType) {
        List<PalletType> other = null;



        if (palletType.isNew()) {
            other = findAll("from PalletType where size_type_no='"+palletType.getSize_type_no()+"'");
        } else {
            //编辑时，查询该托盘类型是否存在对应的托盘状态为已启用或者已码放过工件的托盘
            List<Map<String, Object>> statusList = findStatus(palletType.getSize_type_no());
            if(statusList.size()>0){
                throw new BusinessException("code", "该托盘类型对应的托盘状态（或者父托盘状态）配置为已启用或者已预码放过工件，不能进行修改操作。");
            }
            other = findAll("from PalletType where id!='"+palletType.getId()+"' and size_type_no='"+palletType.getSize_type_no()+"'");
        }
        if (other.size()>0) {
            throw new BusinessException("code", "托盘类型编号重复，请重新填写。");
        }

        if (palletType.isNew()) {
            palletType.setId(palletType.getSize_type_no());
            create(palletType);
        } else {
            String sql = "select pallet_position_no from pallet_positions where pallet_type_id = '"+palletType.getId()+"' and  put_part_type = 1 and sucker_fixed_height <= "+palletType.getHeight();
            List<Map<String, Object>> mapList =  findListBySql(sql, null);
            if(mapList.size()>0){
                String str = "";
                for(Map<String,Object> map:mapList){
                    str+=map.get("pallet_position_no").toString()+"、";
                }
                str = str.substring(0,str.length()-1);
                throw new BusinessException("code","托盘位置"+ str+",设置的端拾器固定释放高度低于托盘边框高度，请先修改“端拾器固定释放高度”。");
            }
            String logStation = "XTJK";
            PalletType palletTypeOld = findByID(palletType.getId());
            //托盘类型名称
            if(!palletTypeOld.getSize_type_name().equals(palletType.getSize_type_name())) {
                logger.warn(logService.formatDetail("修改托盘类型编号" + palletTypeOld.getSize_type_no() + "数据", logStation, "托盘类型管理",
                        "参数名称（托盘类型名称）原值为【" + StringUtils.getNotNullValue(palletTypeOld.getSize_type_name()) + "】，修改为【" + StringUtils.getNotNullValue(palletType.getSize_type_name()) + "】"));
            }
            //托盘长度
            if(!palletTypeOld.getLength().equals(palletType.getLength())) {
                logger.warn(logService.formatDetail("修改托盘类型编号" + palletTypeOld.getSize_type_no() + "数据", logStation, "托盘类型管理",
                        "参数名称（托盘长度）原值为【" + StringUtils.getNotNullValue(palletTypeOld.getLength()) + "】，修改为【" + StringUtils.getNotNullValue(palletType.getLength()) + "】"));
            }
            //托盘宽度
            if(!palletTypeOld.getWidth().equals(palletType.getWidth())) {
                logger.warn(logService.formatDetail("修改托盘类型编号" + palletTypeOld.getSize_type_no() + "数据", logStation, "托盘类型管理",
                        "参数名称（托盘宽度）原值为【" + StringUtils.getNotNullValue(palletTypeOld.getWidth() )+ "】，修改为【" + StringUtils.getNotNullValue(palletType.getWidth() )+ "】"));
            }
            //托盘边框高度
            if((palletTypeOld.getHeight()!=null && !palletTypeOld.getHeight().equals(palletType.getHeight()))
            ||(palletTypeOld.getHeight()==null && palletType.getHeight()!=null)){
                logger.warn(logService.formatDetail("修改托盘类型编号" + palletTypeOld.getSize_type_no() + "数据", logStation, "托盘类型管理",
                        "参数名称（托盘边框高度）原值为【" + StringUtils.getNotNullValue(palletTypeOld.getHeight() )+ "】，修改为【" + StringUtils.getNotNullValue(palletType.getHeight()) + "】"));
            }
            //最大码放高度
            if((palletTypeOld.getMax_height()!=null &&!palletTypeOld.getMax_height().equals(palletType.getMax_height()))
                    ||(palletTypeOld.getMax_height()==null && palletType.getMax_height()!=null)){
                logger.warn(logService.formatDetail("修改托盘类型编号" + palletTypeOld.getSize_type_no() + "数据", logStation, "托盘类型管理",
                        "参数名称（最大码放高度）原值为【" + StringUtils.getNotNullValue(palletTypeOld.getMax_height()) + "】，修改为【" + StringUtils.getNotNullValue(palletType.getMax_height()) + "】"));
            }
            //最大码放数量
            if((palletTypeOld.getMax_qty()!=null &&!palletTypeOld.getMax_qty().equals(palletType.getMax_qty()))
                    ||(palletTypeOld.getMax_qty()==null && palletType.getMax_qty()!=null)){
                logger.warn(logService.formatDetail("修改托盘类型编号" + palletTypeOld.getSize_type_no() + "数据", logStation, "托盘类型管理",
                        "参数名称（最大码放数量）原值为【" + StringUtils.getNotNullValue(palletTypeOld.getMax_qty()) + "】，修改为【" + StringUtils.getNotNullValue(palletType.getMax_qty()) + "】"));
            }
            //最大码放重量
            if((palletTypeOld.getMax_weight()!=null &&!palletTypeOld.getMax_weight().equals(palletType.getMax_weight()))
                    ||(palletTypeOld.getMax_weight()==null && palletType.getMax_weight()!=null)){
                logger.warn(logService.formatDetail("修改托盘类型编号" + palletTypeOld.getSize_type_no() + "数据", logStation, "托盘类型管理",
                        "参数名称（最大码放重量）原值为【" + StringUtils.getNotNullValue(palletTypeOld.getMax_weight()) + "】，修改为【" + StringUtils.getNotNullValue(palletType.getMax_weight() )+ "】"));
            }
            // 是否虚拟托盘
            if(!palletTypeOld.getIs_virtual().equals( palletType.getIs_virtual())) {
                logger.warn(logService.formatDetail("修改托盘类型编号" + palletTypeOld.getSize_type_no() + "数据", logStation, "托盘类型管理",
                        "参数名称（是否虚拟托盘）原值为【" + (palletTypeOld.getIs_virtual()==1?"是":"否") + "】，修改为【" + (palletType.getIs_virtual()==1?"是":"否") + "】"));
            }
            //可放置工件尺寸类型
            if((palletTypeOld.getPart_types()!=null && !palletTypeOld.getPart_types().equals(palletType.getPart_types()))
                    || (palletTypeOld.getPart_types()==null && StringUtils.isNotEmpty(palletType.getPart_types()))) {
                List<PartSizeType> partSizeTypeList = partSizeTypeService.getPartSizeTypeByStatus(1);
                Map<String, String> partSizeTypeMap = new HashMap<>();
                for(PartSizeType p : partSizeTypeList){
                    partSizeTypeMap.put(String.valueOf(p.getSizeTypeNo()),p.getSizeTypeName());
                }
                logger.warn(logService.formatDetail("修改托盘类型编号" + palletTypeOld.getSize_type_no() + "数据", logStation, "托盘类型管理",
                        "参数名称（可放置工件尺寸类型）原值为【" + StringUtils.getNotNullValue(getStrByPartTypes(partSizeTypeMap,palletTypeOld.getPart_types())) + "】，修改为【" + StringUtils.getNotNullValue(getStrByPartTypes(partSizeTypeMap,palletType.getPart_types()) )+ "】"));
            }

            //最大码放高度
            if((palletTypeOld.getEmpty_grid_rate()!=null &&!palletTypeOld.getEmpty_grid_rate().equals(palletType.getEmpty_grid_rate()))
                    ||(palletTypeOld.getEmpty_grid_rate()==null && palletType.getEmpty_grid_rate()!=null)){
                logger.warn(logService.formatDetail("修改托盘类型编号" + palletTypeOld.getSize_type_no() + "数据", logStation, "托盘类型管理",
                        "参数名称（满盘空网格最大占比）原值为【" + StringUtils.getNotNullValue(palletTypeOld.getEmpty_grid_rate()) + "】，修改为【" + StringUtils.getNotNullValue(palletType.getEmpty_grid_rate()) + "】"));
            }

            update(palletType);
            //刷新相关托盘基础信息表数据
            List<PalletBasic> all = palletBasicDao.findAll("from PalletBasic where pallet_type_id = '" + palletType.getId() + "'", null);
            int partInterval = Integer.valueOf(getParam("part_interval"));
            double vpIntervalMultiple = Double.valueOf(getParam("vp_interval_multiple"));
            for(PalletBasic palletBasic:all){
                Integer isVirtual = palletType.getIs_virtual();
                if(isVirtual==1){
                    //倍数*参数
                    palletBasic.setPart_interval((int) Math.ceil(partInterval*vpIntervalMultiple));
                }else{
                    palletBasic.setPart_interval(partInterval);
                }
                palletBasic.setPallet_grid_columns((int) Math.ceil(palletType.getLength()/partInterval));
                palletBasic.setPallet_grid_rows((int) Math.ceil(palletType.getWidth()/partInterval));
                if (StringUtils.isEmpty(palletType.getPart_types())){
                    String part_types = "";
                    List<Map<String, Object>> stationByPallePositionId = stationPalletRelationService.findStationByPallePositionId(palletBasic.getPallet_position_id());
                    for (int j = 0; j < stationByPallePositionId.size(); j++) {
                        Map<String, Object> map = stationByPallePositionId.get(j);
                        String station_id = map.get("station_id").toString();
                        Station stationByNo = stationPalletRelationService.getStationByNo(station_id);
                        String[] split = stationByNo.getPartSizeTypeNos().split(",");
                        for (int k = 0; k < split.length; k++) {
                            String s = split[k];
                            if (!part_types.contains(s)) {
                                part_types += s + ",";
                            }
                        }

                    }
                    if (!StringUtils.isEmpty(part_types)) {
                        part_types = part_types.substring(0, part_types.length() - 1);
                    }
                    palletBasic.setPart_types(part_types);
                }else {
                    palletBasic.setPart_types(palletType.getPart_types());
                }

                palletBasicDao.update(palletBasic);
            }
        }
        Map<String, Object> map = new HashMap<String, Object>();
        map.put("id", palletType.getSize_type_no());
        return JSONUtil.getJson(map);
    }

    private String getStrByPartTypes( Map<String, String> partSizeTypeMap,String part_types){
        if (StringUtils.isEmpty(part_types))return null;
        String strs[] = part_types.split(",");
        String returnSts[] =  new String[strs.length];
        int i = 0;
        for(String s: strs){
            returnSts[i] = partSizeTypeMap.get(s);
            i++;
        }
        return String.join(",",returnSts);
    }

    public List<PalletType> getSizeTypeNoList() {
        return palletTypeDao.getSizeTypeNoList();
    }

    /**
     * 8.1.26.同步托盘类型配置数据
     * @param palletType 托盘类型实体
     * @param flag 1:新增，2：修改，3：删除
     */
    public void syncToCCS(PalletType palletType, int flag) {
        String logStationNo = "XTJK";
        Map<String, Object> keyFieldsMap = new HashMap<>();

        keyFieldsMap.put("SIZE_TYPE_NO",palletType.getSize_type_name()+"（"+palletType.getSize_type_no()+"）");
        //(1)获取发送URL、数据接口名称、分组编号、重试周期和重试次数。
        // 传入“1127”接口id，调用“调取缓存数据通用方法”获取URL、数据接口名称、分组编号、重试周期和重试次数。
        // 如果没有接口URL地址无需发送，结束处理。
        String url =getInterfaceUrl("1127");
        if(StringUtils.isEmpty(url)){
            return;
        }
        //(2)组织报文并发送。
        String request_code = UUIDGenerator.getUUID();
        String request_name = "同步托盘类型配置数据";
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String clearurl = "http://" + localIPAndPort + "/clearResendRecord.do?id=" + request_code;

        IicpRequestBody iicpRequestBody = new IicpRequestBody();

        iicpRequestBody.setFactoryId(null);
        iicpRequestBody.setStationNo1(null);
        iicpRequestBody.setCLEAR_URL(clearurl);
        iicpRequestBody.setRESEND_URL(url);
        iicpRequestBody.setRequest_code(request_code);
        iicpRequestBody.setRequest_name(request_name);
        iicpRequestBody.setRequest_time(StringUtils.getDateTimeString());

        Map<String, Object> requestDataMap = new LinkedHashMap<>();
        requestDataMap.put("syn_flag",flag);
        requestDataMap.put("size_type_no",palletType.getSize_type_no());
        requestDataMap.put("size_type_name",palletType.getSize_type_name());
        requestDataMap.put("length",palletType.getLength());
        requestDataMap.put("width",palletType.getWidth());
        requestDataMap.put("height",palletType.getHeight());

        iicpRequestBody.setRequest_data(requestDataMap);

        keyFieldsMap.put("REQUEST_ID",request_code);
        String requestJsonObject = JSON.toJSONString(iicpRequestBody, SerializerFeature.WriteMapNullValue);
        try {

            IicpResponseBody iicpResponseBody = sendMESReportPost(url, iicpRequestBody,"1127");

            String response_result = iicpResponseBody.getResponse_result();
            String responseData = JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue);


            if ("0".equals(response_result)) {
                keyFieldsMap.put("MODULE","托盘记录");
                logger.info(logService.formatMap("向中控发送【同步托盘类型配置数据】发送成功", logStationNo, requestJsonObject + responseData, keyFieldsMap));
            } else {
                keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody,url));
                logger.error(logService.formatMap("向中控发送【同步托盘类型配置数据】发送失败", logStationNo, requestJsonObject +("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
                if("404".equals(iicpResponseBody.getResponse_result())) {
                    SendFailureMessages sendFailureMessages = new SendFailureMessages();
                    sendFailureMessages.setId(request_code);
                    sendFailureMessages.setSend_to_system(11);
                    sendFailureMessages.setInterface_id("1127");
                    sendFailureMessages.setBusiness_key(request_code);
                    sendFailureMessages.setPending_content(requestJsonObject);
                    sendFailureMessages.setPending_url(url);
                    sendFailureMessages.setNeed_send(1);
                    sendFailureMessages.setFirst_sent_time(new Date());
                    sendFailureMessages.setSent_times(0);
                    sendFailureMessages.setLast_sent_time(new Date());
                    sendFailureMessages.setStation_no1(logStationNo);
                    keyFieldsMap.remove("ERROR");
                    sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                    sendFailureMessagesService.save(sendFailureMessages);
                }
            }

        } catch (Exception e) {
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            logger.error(logService.formatMap("向中控发送【同步托盘类型配置数据】出现问题", logStationNo, null, keyFieldsMap));
        }
    }

    /**
     * 获取停靠位下所有托盘去重后的尺寸类型
     * @param stations
     * @return
     */
    public List<Map<String,Object>> getPalletTypes(List<Station> stations){
        String str = "";
        for(Station station : stations){
            str += "'"+station.getStationNo()+"',";
        }
        str = str.substring(0,str.length()-1);
        if(StringUtils.isEmpty(str)){
            return null;
        }
        return palletTypeDao.getPalletTypes(str);
    }
}
