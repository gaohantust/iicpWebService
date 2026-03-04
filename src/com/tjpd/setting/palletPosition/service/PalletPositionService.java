package com.tjpd.setting.palletPosition.service;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.extension.plugin.palletizerStrategy.FindPalletPositionResultEnum;
import com.tjpd.extension.plugin.sortingStrategy.bean.MultiGrabPart;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.service.DictionaryCacheService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.dao.PalletPositionDao;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.dao.StationPalletRelationDao;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PalletPositionService extends BaseService<PalletPosition> {
    private final static org.slf4j.Logger logger = LoggerFactory.getLogger(PalletPositionService.class);
    private LogService logService = new LogService();

    @Autowired
    private PalletPositionDao palletPositionDao;
    @Autowired
    private StationPalletRelationDao stationPalletRelationDao;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;

    @Override
    public BaseDao<PalletPosition> getDao() {
        return palletPositionDao;
    }

    public Page<Map<String, Object>> loadPage(QueryCondition condition) {
        return palletPositionDao.findPage(condition);
    }


    public List<Map<String, Object>> getPalletMapList(Object o, String paramStr, Object o1) {
        return null;
    }

    public List<Map<String, Object>> getPalletMapListByOneParam(Object o, String s, Object o1) {
        return null;
    }

    public List<Map<String, Object>> getPalletDetails(String rfid, Object o, Object o1, String robotStationNo, Object o2, boolean isContainBox, boolean isOnlyQueryReadyState, int is_mixed) {
        return null;
    }

    public List<Map<String, Object>> getPartDetails(String rfid, Object o, Object o1, String robotStationNo, Object o2, boolean isContainBox, boolean isOnlyQueryReadyState, int is_mixed) {
        return null;
    }

    public List<PalletPosition> findByPalletTypeId(String palletTypeId) {
        return palletPositionDao.findListByField("pallet_type_id",palletTypeId);
    }

    //工位管理  “配置托盘位置” 界面获取数据
    public List<Map<String, Object>> getPalletPositionsByStationId(String station_id,String parent_position_id,String pallet_type_id,Integer is_sub_pallet,Object is_standby_station,String ready_status,String pallet_state){
        int stationLevel = -1;
        if(StringUtils.isNotEmpty(station_id)){
            Station station = getStationByNo(station_id);
            stationLevel = station.getStationLevel();
        }

        String sql = "SELECT DISTINCT " +
                " pp.id, " +
                " pp.parent_position_id, " +
                " pp.pallet_usage, " +
                " (select name from pl_dictionary where parent = (select id from pl_dictionary where code = 'pallet_usage') and code = pp.pallet_usage) as pallet_usage_str, " +
                " pp.pallet_position_no, " +
                " pp.pallet_short_name, " +
                " spr.sort_number, " +
                " spr.is_sub_pallet, " +
                " spr.is_standby_station, " +
                " spr.station_id, " +
                " concat( pt.size_type_name, '（', pt.size_type_no, '）' ) size_type_name2, " +
                " pp2.pallet_position_no pallet_position_no2, " +
                " pt.is_virtual, " +
                " IF(pp2.id is null,pp.pallet_state,0) pallet_state, " + //子托盘的状态默认成0 便于前端验证
                " ifnull(pp2.pallet_state,0) parent_pallet_state, " +
                " pb.pre_qty, " +
                " -1 parent_status, " +
                " ( SELECT NAME FROM pl_dictionary WHERE parent = 'd09c7e080fec4c6f89f2fac4b3d463cd' AND CODE = ifnull( pb.STATUS, 0 ) LIMIT 1 ) ready_status_str, " +
                " ifnull( pb.STATUS, 0 ) ready_status,( " +
                " CASE WHEN pt.is_virtual = 0 or spr.is_sub_pallet = 1 THEN  0 ELSE IFNULL( pb.palletized_qty, 0 ) = IFNULL(( SELECT sum( pre_palletized_qty ) pre_palletized_qty " +
                " FROM pallet_post_stack_part WHERE pallet_basic_id = pb.id ), 0 )   END) flag  " +
                " FROM " +
                "  pallet_positions pp " +
                "  LEFT JOIN station_pallet_relations spr ON spr.pallet_position_id = pp.id " +
                "  LEFT JOIN pallet_basic pb ON pp.id = pb.pallet_position_id " +
                " LEFT JOIN pallet_types pt ON pp.pallet_type_id = pt.id " +
                " LEFT JOIN pallet_positions pp2 ON pp.parent_position_id = pp2.id";
            if(stationLevel == 1){
                sql += " left join stations s3 on spr.station_id = s3.station_no left join stations s2 on s3.parent_id = s2.station_no left join stations s1 on s2.parent_id = s1.station_no where s1.station_no = '"+station_id+"'";
            }else if(stationLevel == 2){
                sql += " left join stations s3 on spr.station_id = s3.station_no left join stations s2 on s3.parent_id = s2.station_no where s2.station_no = '"+station_id+"'";
            }else if(stationLevel == 3){
                sql += " where spr.station_id = '"+station_id+"'";
            }else{
                sql += " where 1=1 ";
            }
            if(StringUtils.isNotEmpty(parent_position_id)){
                sql+=" and pp.parent_position_id = '"+parent_position_id+"'";
            }else{
                sql+=" and (pp.parent_position_id is null or pp.parent_position_id='') ";
            }
            if(StringUtils.isNotEmpty(pallet_type_id)){
                sql+=" and pt.id = '"+pallet_type_id+"' ";
            }
        if(is_sub_pallet != null){
            sql+=" and spr.is_sub_pallet = "+is_sub_pallet+" ";
        }
        if(is_standby_station != null && is_standby_station != ""){
            sql+=" and spr.is_standby_station = "+StringUtils.getIntegerValue(is_standby_station)+" ";
        }
        if(StringUtils.isNotEmpty(ready_status)){
            sql+=" and ifnull( pb.STATUS, 0 ) = "+ready_status+" ";
        }
        if(StringUtils.isNotEmpty(pallet_state)){
            sql+=" and pp.pallet_state = "+pallet_state+" ";
        }
        sql += " order by spr.station_id,spr.sort_number ";
        return findListBySql(sql, null);
    }

    //保存 工位管理  “配置托盘位置”数据
    public void savePalletPosition(String station_id,PalletPosition palletPosition) {
        List<PalletPosition> other = null;
        String parent_position_id = palletPosition.getParent_position_id();
        int sort_number = palletPosition.getSort_number();
        int is_sub_pallet = StringUtils.isNotEmpty(parent_position_id)?1:0;
        String  hql = "";
        if (palletPosition.isNew()) {
            if(palletPosition.getPallet_usage() == null){
                palletPosition.setPallet_usage(-1);
            }
            hql = "from PalletPosition where id='"+palletPosition.getPallet_position_no()+"'";
        } else {
            hql = "from PalletPosition where id!='"+palletPosition.getId()+"' and pallet_position_no='"+palletPosition.getPallet_position_no()+"'";
        }
        other = findAll(hql);
        if (other.size()>0) {
            throw new BusinessException("code", "托盘位置编号已存在。");
        }
        String pallet_position_id = palletPosition.getPallet_position_no();
        //验证顺序号是否重复
        if (palletPosition.isNew()) {
            hql = "from StationPalletRelation where stationId='"+station_id+"' and is_sub_pallet = "+ is_sub_pallet+" and sortNumber = "+ sort_number;
        } else {
            //由于子托盘的位置状态默认为1不可修改且不需要验证，存在父托盘时验证托盘位置状态只需验证父托盘的
            if(StringUtils.isNotEmpty(parent_position_id)){
                PalletPosition parentPalletPosition = findByID(parent_position_id);
                if(parentPalletPosition!=null && parentPalletPosition.getPallet_state() == 1){
                    throw new BusinessException("code", "父托盘位置没有禁用，不能进行修改操作。");
                }
            }else if(palletPosition.getPallet_state() == 1){ //不存在父托盘时需要验证当前托盘的位置状态
                    throw new BusinessException("code", "当前托盘位置没有禁用，不能进行修改操作。");
            }
            hql = "from StationPalletRelation where palletPositionId !='"+pallet_position_id+"' and stationId='"+station_id+"' and is_sub_pallet = "+ is_sub_pallet+" and sortNumber = "+ sort_number;
        }
        if(is_sub_pallet==1){
            hql += " and parentPalletPositionId = '"+parent_position_id+"'";
        }
        List<StationPalletRelation> all = stationPalletRelationService.findAll(hql);
        if (all.size()>0) {
            String msg = "同一工位下的父托盘的顺序号已存在。";
            if(is_sub_pallet==1){
                msg = "同一父托盘下的子托盘顺序号已存在。";
            }
            throw new BusinessException("code", msg);
        }
        PalletType palletType = palletTypeService.findByID(palletPosition.getPallet_type_id());
        Integer is_virtual = palletType.getIs_virtual();
        if (is_virtual==1){
            palletPosition.setPhoto_point_x1(0.0);
            palletPosition.setPhoto_point_x2(0.0);
            palletPosition.setPhoto_point_y1(0.0);
            palletPosition.setPhoto_point_y2(0.0);
        }
        if (palletPosition.getPhoto_point_x1()==null)palletPosition.setPhoto_point_x1(0.0);
        if (palletPosition.getPhoto_point_x2()==null)palletPosition.setPhoto_point_x2(0.0);
        if (palletPosition.getPhoto_point_y1()==null)palletPosition.setPhoto_point_y1(0.0);
        if (palletPosition.getPhoto_point_y2()==null)palletPosition.setPhoto_point_y2(0.0);
        PalletBasic palletBasic = null;
        int flag = 1;
        if(palletPosition.isNew()){
            palletPosition.setId(pallet_position_id);
            create(palletPosition);
        }else{
            flag = 2;
            palletBasic = palletBasicService.findByField("pallet_position_id", palletPosition.getId());
            if(palletBasic != null){
                if (palletBasic.getPre_qty()>0)
                throw new BusinessException("code", "当前位置托盘已预码放过工件，不能进行修改操作。");
            }
            String logStation = "XTJK";
            PalletPosition palletPositionOld = findByID(palletPosition.getId());
            //柔性托盘位置编号
            if((palletPositionOld.getFlexible_position_group()!=null && !palletPositionOld.getFlexible_position_group().equals(palletPosition.getFlexible_position_group()))
                    || (palletPositionOld.getFlexible_position_group()==null && StringUtils.isNotEmpty(palletPosition.getFlexible_position_group()))) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（柔性托盘位置编号）原值为【" + StringUtils.getNotNullValue(palletPositionOld.getFlexible_position_group() )+ "】，修改为【" +StringUtils.getNotNullValue( palletPosition.getFlexible_position_group())+ "】"));
            }
            //托盘位置简称
            if(!palletPositionOld.getPallet_short_name().equals(palletPosition.getPallet_short_name())) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（托盘位置简称）原值为【" + StringUtils.getNotNullValue(palletPositionOld.getPallet_short_name()) + "】，修改为【" +StringUtils.getNotNullValue( palletPosition.getPallet_short_name()) + "】"));
            }
            //托盘状态
            if(palletPositionOld.getPallet_state()!=palletPosition.getPallet_state()) {
                Map<String, String> map = DictionaryCacheService.getMapByGroup("standard_status");
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（托盘状态）原值为【" + StringUtils.getNotNullValue(map.get(String.valueOf(palletPositionOld.getPallet_state()))) + "】，修改为【" +  StringUtils.getNotNullValue(map.get(String.valueOf(palletPosition.getPallet_state()))) + "】"));
            }
            //托盘旋转角度
            if((palletPositionOld.getRotation_angle()!=null && !palletPositionOld.getRotation_angle().equals(palletPosition.getRotation_angle()))
                    || (palletPositionOld.getRotation_angle()==null && palletPosition.getRotation_angle()!=null)) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（托盘旋转角度）原值为【" + StringUtils.getNotNullValue(palletPositionOld.getRotation_angle()) + "】，修改为【" +StringUtils.getNotNullValue( palletPosition.getRotation_angle()) + "】"));
            }
            //托盘坐标原点位置
            if(palletPositionOld.getOrigin_position()!=palletPosition.getOrigin_position()) {
                Map<String, String> map = DictionaryCacheService.getMapByGroup("origin_position");
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（托盘坐标原点位置）原值为【" + StringUtils.getNotNullValue(map.get(String.valueOf(palletPositionOld.getOrigin_position()))) + "】，修改为【" +StringUtils.getNotNullValue(map.get(String.valueOf(palletPosition.getOrigin_position())))+ "】"));
            }
            //码盘策略
            if(palletPositionOld.getPallet_strategy() != palletPosition.getPallet_strategy()) {
                Map<String, String> map = DictionaryCacheService.getMapByGroup("pallet_strategy");
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（码盘策略）原值为【" + StringUtils.getNotNullValue(map.get(String.valueOf(palletPositionOld.getPallet_strategy()))) + "】，修改为【" +StringUtils.getNotNullValue( map.get(String.valueOf(palletPosition.getPallet_strategy()))) + "】"));
            }
            //是否凌空放置
            if(!palletPosition.getPut_part_type().equals(palletPositionOld.getPut_part_type())) {
                Map<String, String> map = DictionaryCacheService.getMapByGroup("put_part_type");
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（是否凌空放置）原值为【" + StringUtils.getNotNullValue( map.get(String.valueOf(palletPositionOld.getPut_part_type())))  + "】，修改为【" + StringUtils.getNotNullValue(map.get(String.valueOf(palletPosition.getPut_part_type()))) + "】"));
            }
            //工件流向
            if((palletPositionOld.getPart_flow()!=null && !palletPositionOld.getPart_flow().equals(palletPosition.getPart_flow()))
                    || (palletPositionOld.getPart_flow()==null &&  StringUtils.isNotEmpty(palletPosition.getPart_flow()))) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（工件流向）原值为【" + StringUtils.getNotNullValue(palletPositionOld.getPart_flow()) + "】，修改为【" + StringUtils.getNotNullValue(palletPosition.getPart_flow()) + "】"));
            }

            //端拾器固定释放高度
            if(!palletPositionOld.getSucker_fixed_height().equals(palletPosition.getSucker_fixed_height())) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（端拾器固定释放高度）原值为【" + StringUtils.getNotNullValue(palletPositionOld.getSucker_fixed_height()) + "】，修改为【" + StringUtils.getNotNullValue(palletPosition.getSucker_fixed_height()) + "】"));
            }
            //端拾器动态最大释放高度
            if(!palletPositionOld.getSucker_max_height().equals(palletPosition.getSucker_max_height())) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（端拾器动态最大释放高度）原值为【" + StringUtils.getNotNullValue(palletPositionOld.getSucker_max_height()) + "】，修改为【" + StringUtils.getNotNullValue(palletPosition.getSucker_max_height()) + "】"));
            }
            //拉回托盘策略
            if(palletPositionOld.getBack_strategy() != palletPosition.getBack_strategy()) {
                Map<String, String> map = DictionaryCacheService.getMapByGroup("back_strategy");
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（拉回托盘策略）原值为【" + StringUtils.getNotNullValue(map.get(String.valueOf(palletPositionOld.getBack_strategy()))) + "】，修改为【" + StringUtils.getNotNullValue( map.get(String.valueOf(palletPosition.getBack_strategy())))+ "】"));
            }
            //是否混码
            if(palletPositionOld.getIs_mixed()!=palletPosition.getIs_mixed()) {
                Map<String, String> map = DictionaryCacheService.getMapByGroup("yes_or_no");
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（是否混码）原值为【" +StringUtils.getNotNullValue(map.get(String.valueOf(palletPositionOld.getIs_mixed())) )+ "】，修改为【" +StringUtils.getNotNullValue(map.get(String.valueOf(palletPosition.getIs_mixed()))) + "】"));
            }
            //端拾器边缘可达左侧x坐标
            if(palletPositionOld.getEdge_reach_left() != palletPosition.getEdge_reach_left()) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（端拾器边缘可达左侧x坐标）原值为【" + StringUtils.getNotNullValue(palletPositionOld.getEdge_reach_left()) + "】，修改为【" + StringUtils.getNotNullValue(palletPosition.getEdge_reach_left() )+ "】"));
            }
            //端拾器边缘可达右侧x坐标
            if(palletPositionOld.getEdge_reach_right() != palletPosition.getEdge_reach_right()) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（端拾器边缘可达右侧x坐标）原值为【" +StringUtils.getNotNullValue( palletPositionOld.getEdge_reach_right()) + "】，修改为【" + StringUtils.getNotNullValue(palletPosition.getEdge_reach_right()) + "】"));
            }
            //端拾器边缘可达上方y坐标
            if(palletPositionOld.getEdge_reach_top() != palletPosition.getEdge_reach_top()) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（端拾器边缘可达上方y坐标）原值为【" + StringUtils.getNotNullValue(palletPositionOld.getEdge_reach_top()) + "】，修改为【" + StringUtils.getNotNullValue(palletPosition.getEdge_reach_top()) + "】"));
            }
            //端拾器边缘可达下方y坐标
            if(palletPositionOld.getEdge_reach_bottom() != palletPosition.getEdge_reach_bottom()) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（端拾器边缘可达下方y坐标）原值为【" + StringUtils.getNotNullValue(palletPositionOld.getEdge_reach_bottom()) + "】，修改为【" + StringUtils.getNotNullValue(palletPosition.getEdge_reach_bottom()) + "】"));
            }

            //托盘定位拍照点1的X坐标
            if(palletPositionOld.getPhoto_point_x1() != palletPosition.getPhoto_point_x1()) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（托盘定位拍照点1的X坐标）原值为【" + StringUtils.getNotNullValue(palletPositionOld.getEdge_reach_left()) + "】，修改为【" + StringUtils.getNotNullValue(palletPosition.getEdge_reach_left() )+ "】"));
            }
            //托盘定位拍照点2的X坐标
            if(palletPositionOld.getPhoto_point_x2() != palletPosition.getPhoto_point_x2()) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（托盘定位拍照点2的X坐标）原值为【" +StringUtils.getNotNullValue( palletPositionOld.getEdge_reach_right()) + "】，修改为【" + StringUtils.getNotNullValue(palletPosition.getEdge_reach_right()) + "】"));
            }
            //托盘定位拍照点1的Y坐标
            if(palletPositionOld.getPhoto_point_y1() != palletPosition.getPhoto_point_y1()) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（托盘定位拍照点1的Y坐标）原值为【" + StringUtils.getNotNullValue(palletPositionOld.getEdge_reach_top()) + "】，修改为【" + StringUtils.getNotNullValue(palletPosition.getEdge_reach_top()) + "】"));
            }
            //托盘定位拍照点2的Y坐标
            if(palletPositionOld.getPhoto_point_y2() != palletPosition.getPhoto_point_y2()) {
                logger. warn(logService.formatDetail("修改托盘位置编号" + palletPositionOld.getPallet_position_no() + "数据", logStation, "配置托盘位置",
                        "参数名称（托盘定位拍照点2的Y坐标）原值为【" + StringUtils.getNotNullValue(palletPositionOld.getEdge_reach_bottom()) + "】，修改为【" + StringUtils.getNotNullValue(palletPosition.getEdge_reach_bottom()) + "】"));
            }
            update(palletPosition);
        }
        //删除当前托盘位置中当前工位、主托盘的关系数据
        String delSql = "delete from station_pallet_relations where pallet_position_id = '"+pallet_position_id+"' and station_id = '"+station_id+"' and is_sub_pallet = "+ is_sub_pallet;
        stationPalletRelationDao.execteSql(delSql,null);
        //在工位托盘关系表中默认添加一条记录
        StationPalletRelation stationPalletRelation = new StationPalletRelation();
        stationPalletRelation.setStationId(station_id);
        stationPalletRelation.setPalletPositionId(pallet_position_id);
        stationPalletRelation.setParentPalletPositionId(is_sub_pallet == 1?parent_position_id:pallet_position_id);
          /*  int sort_number = 1;
            String sql = "select ifnull(MAX(sort_number),0) sort_number_max from station_pallet_relations where station_id = '"+station_id+"' and is_sub_pallet =  "+ is_sub_pallet;
            if(is_sub_pallet == 1){
                sql += " and parent_pallet_position_id = '"+parent_position_id+"'";
            }
            List<Map<String, Object>> mapList =  findListBySql(sql, null);
            if(!mapList.isEmpty()){
                sort_number = StringUtils.getIntegerValue(mapList.get(0).get("sort_number_max"));
            }*/
        stationPalletRelation.setSortNumber(sort_number);
        stationPalletRelation.setIs_sub_pallet(is_sub_pallet);
        stationPalletRelation.setIs_standby_station(0);
        stationPalletRelation.setPalletState(palletPosition.getPallet_state());
        stationPalletRelationDao.create(stationPalletRelation);

        //如果托盘就绪，修改托盘基础信息表中托盘类型ID为当前托盘类型ID，可放置工件尺寸类型为修改后可放置工件尺寸类型，工件间安全距离为新工件件安全距离，托盘网格行数为新托盘网格行数，托盘网格列数为新托盘网格列数
        if (palletBasic!= null){
            String part_types = palletType.getPart_types();
            if (StringUtils.isEmpty(part_types)) {
                List<Map<String, Object>> stationByPallePositionId = stationPalletRelationService.findStationByPallePositionId(palletBasic.getPallet_position_id());
                for (int j = 0; j < stationByPallePositionId.size(); j++) {
                    Map<String, Object> map = stationByPallePositionId.get(j);
                    String stationNo3 = map.get("station_id").toString();
                    Station stationByNo = stationPalletRelationService.getStationByNo(stationNo3);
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
            }



            Double length = palletType.getLength();
            Double width = palletType.getWidth();
            Integer partInterval = StringUtils.getIntegerValue(getParam("part_interval"));
            int columns = (int) Math.ceil(length / partInterval);
            int rows = (int) Math.ceil(width / partInterval);
            palletBasic.setPallet_type_id(palletType.getId());
            palletBasic.setPart_types(part_types);
            palletBasic.setPallet_grid_rows(rows);
            palletBasic.setPallet_grid_columns(columns);
            palletBasic.setPart_interval(partInterval);
            palletBasic.setPallet_strategy(palletPosition.getPallet_strategy());
            palletBasic.setPut_part_type(palletPosition.getPut_part_type());
            if (palletPosition.getPut_part_type() == 1){
                palletBasic.setSucker_fixed_height(palletPosition.getSucker_fixed_height());
                palletBasic.setSucker_max_height(0);
            }else if (palletPosition.getPut_part_type() == 2){
                palletBasic.setSucker_fixed_height(0);
                palletBasic.setSucker_max_height(palletPosition.getSucker_max_height());
            }else {
                palletBasic.setSucker_fixed_height(0);
                palletBasic.setSucker_max_height(0);
            }
            palletBasic.setIs_mixed(palletPosition.getIs_mixed());
            palletBasic.setPart_flow(palletPosition.getPart_flow());
            palletBasicService.save(palletBasic);
        }

     //   updatePalletPositionLocksLocks();
        //通知中控重新加载“托盘类型配置表（PALLET_TYPES）”、“托盘位置配置表（PALLET_POSITIONS）”或“工位托盘关系表（STATION_PALLET_RELATIONS）”
        notifyPalletTableDataChanged();
        ArrayList<PalletPosition> list = new ArrayList<>();
        list.add(palletPosition);
        syncToCCS(list,flag);
    }

    /**
     * 工位管理  “配置托盘位置” 共用托盘 保存
     * @param list  包含工位ID station_id、是否备用工位 is_standby_station、共用子托盘列表 subList
     * @param pallet_position_id 父托盘ID
     * @param pallet_position_state 父托盘状态
     */
    public void savePalletPositionShare(List<Map> list,String pallet_position_id,int pallet_position_state) {
        //删除非子托盘的、当前托盘位置的关系数据
        String delSql = "delete from station_pallet_relations where parent_pallet_position_id = '"+pallet_position_id+"' " ;
        stationPalletRelationDao.execteSql(delSql,null);
        for(Map data : list){
            //保存主托盘记录
            String station_id = StringUtils.getStringValue(data.get("station_id"));
            int is_standby_station = StringUtils.getIntegerValue(data.get("is_standby_station"));
            List<Map<String,Object>> subList = (List<Map<String, Object>>) data.get("subList");
            StationPalletRelation stationPalletRelation = new StationPalletRelation();
            stationPalletRelation.setStationId(station_id);
            stationPalletRelation.setPalletPositionId(pallet_position_id);
            stationPalletRelation.setParentPalletPositionId(pallet_position_id);
            stationPalletRelation.setSortNumber(1);
            stationPalletRelation.setIs_sub_pallet(0);
            stationPalletRelation.setIs_standby_station(is_standby_station);
            stationPalletRelation.setPalletState(pallet_position_state);
            stationPalletRelationDao.create(stationPalletRelation);
            //保存子托盘记录
            int temp = 0;
            for (int i=0;i<subList.size();i++) {
                Map<String,Object> item = subList.get(i);
                String sel = item.get("sel").toString();
                String pallet_position_no = item.get("pallet_position_no").toString();
                if("1".equals(sel)){
                    int sub_sort_number = item.get("sort_number")==null?++temp:Integer.valueOf(item.get("sort_number").toString());
                    StationPalletRelation subStationPalletRelation = new StationPalletRelation();
                    subStationPalletRelation.setStationId(station_id);
                    subStationPalletRelation.setPalletPositionId(pallet_position_no);
                    subStationPalletRelation.setParentPalletPositionId(pallet_position_id);
                    subStationPalletRelation.setSortNumber(sub_sort_number);
                    subStationPalletRelation.setIs_sub_pallet(1);
                    subStationPalletRelation.setIs_standby_station(is_standby_station);
                    subStationPalletRelation.setPalletState(pallet_position_state);
                    stationPalletRelationDao.create(subStationPalletRelation);
                    temp = temp > sub_sort_number?temp:sub_sort_number;
                }
            }
        }
        stationPalletRelationDao.flush();
        //从托盘位置表中删除在工位托盘关系表中不存在的子托盘数据
        String sql = "delete from pallet_positions where parent_position_id is not null and parent_position_id !='' and id not in (select pallet_position_id from station_pallet_relations r where is_sub_pallet = 1)";
        stationPalletRelationDao.execteSql(sql,null);
    }

    public List<Map<String,Object>> getPalletPositions(){
        String sql = "select id,pallet_position_no AS name from pallet_positions order by pallet_position_no";
        return findListBySql(sql, null);
    }

    public List<Map<String,Object>> getPalletPositions(String pallet_position_id){
        String sql = "select a.id,a.station_id,a.is_standby_station,0 is_sub_pallet,b.station_name from station_pallet_relations" +
                " a left join stations b on a.station_id = b.id where  a.pallet_position_id = '"+pallet_position_id+"'   ORDER BY a.station_id,a.sort_number ";
        return findListBySql(sql, null);
    }

    public List<Map<String,Object>> getStationByPalletPositionId(String pallet_position_id){
        String sql = "SELECT" +
                " s1.id," +
                " s1.station_no AS layer_one_no," +
                " s1.station_type," +
                " s2.station_no" +
                " FROM" +
                " stations s1" +
                " LEFT JOIN stations s2 ON s1.id = s2.parent_id" +
                " LEFT JOIN stations s3 ON s2.id = s3.parent_id" +
                " LEFT JOIN station_pallet_relations spr ON spr.station_id = s3.id" +
                " WHERE spr.pallet_position_id = '" + pallet_position_id + "' ";

        return findListBySql(sql, null);
    }

    /**
     *  获取状态为“已就绪”、托盘码盘策略不为2，3的托盘下所有工件流向列表。
     * @return
     */
    public List<Map<String,Object>> workpieceFlowInfo(){
        return palletPositionDao.workpieceFlowInfo();
    }

    /**
     * 获取状态为“已就绪”、托盘码盘策略为2，3的托盘下托盘下所有型号列表。
     * @return
     */
    public List<Map<String,Object>> workpieceInfo(){
        return palletPositionDao.workpieceInfo();
    }

    public List<Map<String, Object>> findByThirdStation(String thirdStationNo) {
        return palletPositionDao.findByThirdStation(thirdStationNo);
    }

    //通知中控重新加载“托盘类型配置表（PALLET_TYPES）”、“托盘位置配置表（PALLET_POSITIONS）”或“工位托盘关系表（STATION_PALLET_RELATIONS）”
    public JSONObject notifyPalletTableDataChanged() {
        int code = 0;//接口成功执行标记
        String portUrl = getParam("monitor_center_url")+"/iicp/drawing/legacy/notifyPalletTableDataChanged";
        JSONObject json = new JSONObject();
        JSONObject respnseObject = null;
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            code = StringUtils.getIntegerValue(respnseObject.getString("code"));
            if(code == 0 ){
                //更新“系统锁”集合
               // updatePalletPositionLocksLocks();
            }else{
                logger.warn(respnseObject.getString("message"));
            }
        } catch (Exception e) {
            logger.error(e.getMessage());
        }
        return respnseObject;
    }

    public void updatePalletPositionLocksLocks() {
      /*  GlobalLock.palletPositionLocks = new ConcurrentHashMap<>();
        //初始化“托盘位置锁集合”。一个托盘位置编号对应一把锁lock，不论该托盘位置是否启用
        List<PalletPosition> palletPositions = findAll();
        for(PalletPosition palletPosition : palletPositions){
            GlobalLock.palletPositionLocks.put(palletPosition.getPallet_position_no(),new ReentrantLock());
        }*/
    }

    public String[] getPalletDetail(String palletPositionNo, String stationNoL3,Map<String, FindPalletPositionResultEnum> findResultMap){
        List<String> returnList = new ArrayList<>();
        if(StringUtils.isNotEmpty(palletPositionNo)){
            String palletDetail = getPalletDetail(palletPositionNo, findResultMap);
            returnList.add(palletDetail);
        }else if(StringUtils.isNotEmpty(stationNoL3)){
            List<StationPalletRelation> stationPalletRelationList = stationPalletRelationDao.findByStationNo(stationNoL3);
            if(stationPalletRelationList != null && stationPalletRelationList.size() > 0){
                for(StationPalletRelation spr : stationPalletRelationList){
                    // int isSubPallet = spr.getIs_sub_pallet();
                    // //如果是子托盘不处理
                    // if(1 == isSubPallet){
                    //     continue;
                    // }
                    String palletDetail = getPalletDetail(spr.getPalletPositionId(), findResultMap);
                    returnList.add(palletDetail);
                }
            }
        }
        return returnList.toArray(new String[returnList.size()]);
    }

    private String getPalletDetail(String palletPositionNo,Map<String, FindPalletPositionResultEnum> findResultMap){
        String returnStr = "";
//        PalletPosition palletPosition = findByField("pallet_position_no",palletPositionNo);
        PalletPosition palletPosition = findByID(palletPositionNo);
        if(palletPosition!=null){
            //如果有父托盘显示父托盘信息，不显示子托盘信息
            // String parentPalletPositionId = palletPosition.getParent_position_id();
            // if(StringUtils.isNotEmpty(parentPalletPositionId)){
            //     palletPosition = findByID(parentPalletPositionId);;
            // }

            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id",palletPosition.getId());
            List<PalletPostStackPart> palletPreStackPartList = null;
            if (palletBasic != null) {
                palletPreStackPartList = palletPostStackPartService.findListByField("pallet_basic_id", palletBasic.getId());
            }
            int palletState = palletPosition.getPallet_state();
            int palletStrategy = palletPosition.getPallet_strategy();
            int status = palletBasic == null?0:palletBasic.getStatus();
            double empty_grid_rate = palletBasic== null?1:palletBasic.getEmpty_grid_rate() == null?0:palletBasic.getEmpty_grid_rate();
            int stackStatus = 0;
            if (palletPreStackPartList != null){
                for (PalletPostStackPart ppsp : palletPreStackPartList) {
                    if (ppsp.getStatus() != 0) {
                        stackStatus = ppsp.getStatus();
                        break;
                    }
                }
            }
            String palletStateStr = dictionaryService.replace("standard_status",palletState+"");
            String statusStr = dictionaryService.replace("pallet_state",status+"");
            String stackStatusStr = dictionaryService.replace("palletized_status",stackStatus+"");
            String partFlowStr = palletPosition.getPart_flow()==null?"":palletPosition.getPart_flow();
            String palletStrategyStr = dictionaryService.replace("pallet_strategy",palletStrategy+"");
            //获取 可放置工件尺寸类型
            String size_type_name = "";
            PalletType palletType = palletTypeService.findByID(palletPosition.getPallet_type_id());
            if(null != palletType){
                List<Map<String, Object>> sizeTypeNames = partSizeTypeService.findByPartSizeTypeNos(palletType.getPart_types());
                if (null == sizeTypeNames || sizeTypeNames.size() == 0){
                    if (null != palletBasic){
                        sizeTypeNames = partSizeTypeService.findByPartSizeTypeNos(palletBasic.getPart_types());
                    }
                }
                for (Map<String, Object> sizeTypeName : sizeTypeNames) {
                    size_type_name += sizeTypeName.get("size_type_name")+",";
                }
                if (size_type_name.length()>0){
                    size_type_name = size_type_name.substring(0, size_type_name.length() - 1);
                }
            }
            //托盘位置编号[AP01], 状态[启用], 就绪状态[未就绪], 码放状态[未码放]，托盘剩余空间[15]%
            returnStr = "托盘位置编号[" + palletPositionNo + "], 托盘位置简称["+palletPosition.getPallet_short_name()+"], 状态[" + palletStateStr + "], 就绪状态[" + statusStr +
                    "], 码放状态[" + stackStatusStr + "], 码盘策略[" + palletStrategyStr  + "], 可放置工件[" + size_type_name + "]";

            String monitorCenterUrl = getParam("monitor_center_url");
            String palletUrl = monitorCenterUrl + "/iicp/pallet/palletGridData";
            Map<String, Object> palletMap = new HashMap<>();
            // palletMap.put("palletPositionNo", palletBasic.getPallet_position_id());
            palletMap.put("palletPositionNo", palletPositionNo);
            try {
                // Map<String, Object> returnPalletMap = PostUtil.sendPost(palletUrl, JSONUtil.getJson(palletMap));
                // if(returnPalletMap != null){
                //     if(returnPalletMap.containsKey("emptyGridRate")){
                if (palletBasic!= null) {
                    returnStr += ", 工件流向[" + palletBasic.getPart_flow() + "], 已码放数量["+palletBasic.getPalletized_qty()+"个]，已码放重量["+palletBasic.getPalletized_weight()+"kg]";
                    // double emptyGridRate = StringUtils.getDoubleValue(returnPalletMap.get("emptyGridRate"));
                    String emptyGridRateStr = String.format("%.2f", empty_grid_rate * 100);
                    returnStr += ", 托盘剩余空间[" + emptyGridRateStr + "]%";
                }else{
                    returnStr += ", 工件流向[" + partFlowStr + "]";
                }

                if (findResultMap!=null&& findResultMap.size()>0 && palletPosition.getPallet_state() == 1){
                    Iterator<Map.Entry<String, FindPalletPositionResultEnum>> iterator = findResultMap.entrySet().iterator();
                    while (iterator.hasNext()){
                        Map.Entry<String, FindPalletPositionResultEnum> entry = iterator.next();
                        int weight = entry.getValue().getWeight();
                        if (entry.getKey().equals(palletPositionNo) && weight >= 0){
                            returnStr += ", 原因["+entry.getValue().getDescription()+"]";
                        }
                        if (entry.getKey().equals("special_treatment")){
                            returnStr += ", 原因["+entry.getValue().getDescription()+"]";
                        }
                    }
                }
                //     }
                // }
            } catch (Exception e) {
                //TODO 异常处理
            }
        }else {
            if (findResultMap!=null&& findResultMap.size()>0){
                Iterator<Map.Entry<String, FindPalletPositionResultEnum>> iterator = findResultMap.entrySet().iterator();
                while (iterator.hasNext()){
                    Map.Entry<String, FindPalletPositionResultEnum> entry = iterator.next();
                    if (entry.getKey().equals("special_treatment")){
                        returnStr = "原因["+entry.getValue().getDescription()+"]";
                    }
                }
            }
        }
        return returnStr;
    }

    public List<Map<String, Object>> getInitPalletInfo(String pallet_id) {
        return palletPositionDao.getInitPalletInfo(pallet_id);
    }

    public List<Map<String, Object>> getInitPalletInfo2(String pallet_id) {
        return palletPositionDao.getInitPalletInfo2(pallet_id);
    }

    /**
     * 获取托盘长宽
     * @param id
     * @return
     */
    public List<Map<String, Object>> findPalletById(String id) {
        return palletPositionDao.findPalletById(id);
    }

    /**
     * 根据入参三级工位实体中的ID从“托盘位置配置表”、“工位托盘关系表”中获取“父托盘位置ID”为入参托盘基础信息实体中托盘位置ID的数据
     * @param stationId
     * @param pallet_position_id
     * @return
     */
    public List<Map<String, Object>> findSonPalletByParentPalletAndStation(String stationId, String pallet_position_id) {
        return palletPositionDao.findSonPalletByParentPalletAndStation(stationId,pallet_position_id);
    }
    public List<Map<String, Object>> findSonPalletByStation(String stationId,String parentPalletPositionId) {
        return palletPositionDao.findSonPalletByStation(stationId,parentPalletPositionId);
    }


    public List<Map<String, Object>> findParentPalletByStation(String stationId,String palletPositionId) {
        return palletPositionDao.findParentPalletByStation(stationId,palletPositionId);
    }

    public List<String> getPalletTypeByPalletPositionNos(List<String> palletPositionNoList){
        List<Map<String, Object>> palletTypeList =  palletPositionDao.getPalletTypeByPalletPositionNos(palletPositionNoList);
        Set<String> palletTypeNoSet = new HashSet<>();
        if(palletTypeList != null && palletTypeList.size() > 0){
            for(Map<String, Object> map : palletTypeList){
                String palletTypeNo = StringUtils.getStringValue(map.get("pallet_type_id"));
                palletTypeNoSet.add(palletTypeNo);
            }
        }
        return new ArrayList<>(palletTypeNoSet);
    }

    /**
     * “托盘记录”模块的日志中的"托盘信息PALLET_DETAIL"
     * @param pallet_position_id  托盘位置ID
     * @param keyFieldsMap  日志关键字
     * @param preDetail    托盘就绪前状态的相关描述
     * @return
     */
    public String getPalletDetail2(String pallet_position_id,Map<String, Object> keyFieldsMap,String preDetail){
        if(StringUtils.isEmpty(pallet_position_id)){
            return "";
        }
        StringBuilder detail = new StringBuilder();
        PalletPosition palletPosition = findByField("pallet_position_no",pallet_position_id);
        int mixed = 0; //是否混码 0否，1是
        if (palletPosition != null) {
            mixed = palletPosition.getIs_mixed();
            PalletType palletType = palletTypeService.findByID(palletPosition.getPallet_type_id());
            int pallet_state = palletPosition.getPallet_state();
            String standard_status = dictionaryService.replace("standard_status", pallet_state + "");
            String palletStatus = "未就绪";
            String partFlow = "" ;
            int palletGridRows = 0;
            int palletGridColumns = 0;
            String emptyGridRate = "0";
            String pre_weight = "0";
            String palletized_weight = "0";
            int pre_qty = 0;
            int palletized_qty = 0;
            int part_interval = 0;
            String is_full = "否";
            String sql = "select pallet_no,status,is_full,empty_grid_rate,pallet_grid_rows,pallet_grid_columns,pre_weight," +
                    "pre_qty,palletized_weight,palletized_qty,part_flow from pallet_basic " +
                    "where pallet_position_id = '"+pallet_position_id+"'";
            List<Map<String, Object>> mapList =  findListBySql(sql, null);
            if (!mapList.isEmpty()) {
                Map<String, Object> map = mapList.get(0);
                keyFieldsMap.put("PALLET_NO",map.get("pallet_no"));
                palletStatus = dictionaryService.replace("pallet_state", map.get("status") + "");
                is_full = dictionaryService.replace("yes_or_no", map.get("is_full") + "");
                emptyGridRate = StringUtils.roundAndConvertToString(StringUtils.getDoubleValue(map.get("empty_grid_rate")) * 100,1);
                palletGridRows = StringUtils.getIntegerValue(map.get("pallet_grid_rows"));
                palletGridColumns = StringUtils.getIntegerValue(map.get("pallet_grid_columns"));
                pre_weight = StringUtils.roundAndConvertToString(StringUtils.getDoubleValue(map.get("pre_weight")),2);
                pre_qty =  StringUtils.getIntegerValue(map.get("pre_qty"));
                palletized_weight = StringUtils.roundAndConvertToString(StringUtils.getDoubleValue(map.get("palletized_weight")),2);
                palletized_qty = StringUtils.getIntegerValue(map.get("palletized_qty"));
                partFlow = map.get("part_flow")==null?"":StringUtils.getStringValue(map.get("part_flow"));
            }
            detail.append("状态["+standard_status+"], 就绪状态["+palletStatus+"], 工件流向["+partFlow+"], 预码放重量["+pre_weight+"]KG, 预码放数量["+pre_qty+"]个, 已码放重量["+palletized_weight+"]KG," +
                    " 已码放数量["+palletized_qty+"]个, 是否已满["+is_full+"], 托盘剩余空间["+emptyGridRate+"]%");
            if(StringUtils.isNotEmpty(preDetail)){
                detail.append("," + preDetail +" 托盘类型名称["+palletType.getSize_type_name()+"], 托盘长度["+palletType.getLength()+"]mm, 托盘宽度["+palletType.getWidth()+"]mm," +
                        " 网格行数["+palletGridRows+"], 网格列数["+palletGridColumns+"], 单网格长度["+ getParam("part_interval")+"]mm, 混码["+ ("1".equals(mixed)?"是":"否")+"]");
                Integer findPositionType = palletPosition.getFind_position_type();
                String  addDetail = ",查找码放位置方式[0随形码放]";
                if(findPositionType == 1){
                    addDetail = ",查找码放位置方式[1按区域居中码放], 总区域行数["+palletPosition.getArea_rows()+"], 总区域列数["+palletPosition.getArea_columns()+"]";
                }
                detail.append(addDetail);
            }
        }
        return detail.toString();
    }


    public String getPalletDetailForMultiGrabPart(PalletPosition palletPosition,PalletBasic palletBasic,Map<String, Object> keyFieldsMap,String preDetail){
        if(palletPosition == null || palletBasic == null){
            return "";
        }
        StringBuilder detail = new StringBuilder();
        int mixed = 0; //是否混码 0否，1是
        if (palletPosition != null) {
            mixed = palletPosition.getIs_mixed();
            PalletType palletType = palletTypeService.findByID(palletPosition.getPallet_type_id());
            int pallet_state = palletPosition.getPallet_state();
            String standard_status = dictionaryService.replace("standard_status", pallet_state + "");
            String palletStatus = "未就绪";
            String partFlow = "" ;
            int palletGridRows = 0;
            int palletGridColumns = 0;
            String emptyGridRate = "0";
            String pre_weight = "0";
            String palletized_weight = "0";
            int pre_qty = 0;
            int palletized_qty = 0;
            int part_interval = 0;
            String is_full = "否";

            keyFieldsMap.put("PALLET_NO",palletBasic.getPallet_no());
            palletStatus = dictionaryService.replace("pallet_state", palletBasic.getStatus() + "");
            is_full = dictionaryService.replace("yes_or_no", palletBasic.getIs_full()+ "");
            emptyGridRate = StringUtils.roundAndConvertToString(StringUtils.getDoubleValue(palletBasic.getEmpty_grid_rate()) * 100,1);
            palletGridRows = StringUtils.getIntegerValue(palletBasic.getPallet_grid_rows());
            palletGridColumns = StringUtils.getIntegerValue(palletBasic.getPallet_grid_columns());
            pre_weight = StringUtils.roundAndConvertToString(StringUtils.getDoubleValue(palletBasic.getPre_weight()),2);
            pre_qty =  StringUtils.getIntegerValue(palletBasic.getPre_qty());
            palletized_weight = StringUtils.roundAndConvertToString(StringUtils.getDoubleValue(palletBasic.getPalletized_weight()),2);
            palletized_qty = StringUtils.getIntegerValue(palletBasic.getPalletized_qty());
            partFlow = palletBasic.getPart_flow()==null?"":StringUtils.getStringValue(palletBasic.getPart_flow());

            detail.append("状态["+standard_status+"], 就绪状态["+palletStatus+"], 工件流向["+partFlow+"], 预码放重量["+pre_weight+"]KG, 预码放数量["+pre_qty+"]个, 已码放重量["+palletized_weight+"]KG," +
                    " 已码放数量["+palletized_qty+"]个, 是否已满["+is_full+"], 托盘剩余空间["+emptyGridRate+"]%");
            if(StringUtils.isNotEmpty(preDetail)){
                detail.append("," + preDetail +" 托盘类型名称["+palletType.getSize_type_name()+"], 托盘长度["+palletType.getLength()+"]mm, 托盘宽度["+palletType.getWidth()+"]mm," +
                        " 网格行数["+palletGridRows+"], 网格列数["+palletGridColumns+"], 单网格长度["+ getParam("part_interval")+"]mm, 混码["+ ("1".equals(mixed)?"是":"否")+"]");
                Integer findPositionType = palletPosition.getFind_position_type();
                String  addDetail = ",查找码放位置方式[0随形码放]";
                if(findPositionType == 1){
                    addDetail = ",查找码放位置方式[1按区域居中码放], 总区域行数["+palletPosition.getArea_rows()+"], 总区域列数["+palletPosition.getArea_columns()+"]";
                }
                detail.append(addDetail);
            }
        }
        return detail.toString();
    }

    /**
     *  “托盘记录”模块的日志中的"托盘信息PALLET_PART"
     * @param pallet_position_id
     * @param part_position_no
     * @param request_id
     * @param pre_offset
     * @return
     */
    public String getPalletPart(String pallet_position_id,String part_position_no,String request_id,int pre_offset) {
        List<String> returnList = new ArrayList<>();
        if (StringUtils.isEmpty(pallet_position_id)){
            return "";
        }
        PalletPosition palletPosition = findByID(pallet_position_id);
        String returnStr = "";
        String addDeatail = ",放置区域范围[]";
        if (palletPosition != null) {
            //如果有父托盘显示父托盘信息，不显示子托盘信息
            String parentPalletPositionId = palletPosition.getParent_position_id();
            if (StringUtils.isNotEmpty(parentPalletPositionId)) {
                palletPosition = findByID(parentPalletPositionId);
            }

            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPosition.getId());
            List<Map<String, Object>> palletPart = null;
            if (palletBasic != null) {
                palletPart = palletPostStackPartService.getPalletPart(palletBasic.getId(),part_position_no);
            }
            if (palletPart == null || palletPart.size() == 0) {
                if (pre_offset==-1){
                    returnStr = "报文编号["+request_id+"],区域编号[], 位置号[" + part_position_no + "], 网格行号[], 网格列号[], 放置角度[], 预码放高度[0]mm" +
                            ", 预码放数量[0]个, 已码放高度[0]mm, 已码放数量[0]个" + ", 预码满[否], 已码满[否], 工件左上角坐标[]," + " 工件放置点1坐标[], 工件放置点2坐标[]";
                    return returnStr;
                }else {
                    return "";
                }
            }

            PalletType palletType = palletTypeService.findByID(palletPosition.getPallet_type_id());
            Double maxHeight = palletType.getMax_height();
            Integer maxQty = palletType.getMax_qty();
            Double maxWeight = palletType.getMax_weight();
            Map<String, Object> map = palletPart.get(0);
            String area_no = StringUtils.getStringValue(map.get("area_no"));
            if(StringUtils.isEmpty(area_no)){
                area_no = "";
            }
            Integer findPositionType = palletPosition.getFind_position_type();
            if(findPositionType == 1){
                addDeatail = ",放置区域范围["+area_no+"]";
            }
            //按区域找位置时，日志中工件信息“区域编号”显示为空
            if(findPositionType == 1){
                area_no = "";
            }
            part_position_no = StringUtils.getStringValue(map.get("part_position_no"));
            String first_grid_row = StringUtils.getStringValue(map.get("first_grid_row"));
            String first_grid_column = StringUtils.getStringValue(map.get("first_grid_column"));
            String place_angle_str = StringUtils.roundAndConvertToString(StringUtils.getDoubleValue(map.get("place_angle")),2);
            int pre_palletized_qty = StringUtils.getIntegerValue(map.get("pre_palletized_qty"))+pre_offset;
            int palletized_qty = StringUtils.getIntegerValue(map.get("palletized_qty"));
            double thickness = StringUtils.getDoubleValue(map.get("thickness"));
            double pre_palletized_height0 = StringUtils.getDoubleValue(map.get("pre_palletized_height"))+pre_offset*thickness;
            String pre_palletized_height = StringUtils.roundAndConvertToString(pre_palletized_height0,2);
            String palletized_height = StringUtils.roundAndConvertToString(StringUtils.getDoubleValue(map.get("palletized_height")),2);
            String is_pre_full = StringUtils.getStringValue(map.get("is_pre_full"));
            if(pre_offset == -1){
                if( pre_palletized_height0+thickness > maxHeight  ){
                    is_pre_full = "1";
                }else{
                    is_pre_full = "-1";
                }
            }
            String is_full = StringUtils.getStringValue(map.get("is_full"));
            String left_top_x = StringUtils.getStringValue(map.get("left_top_x"));
            String left_top_y = StringUtils.getStringValue(map.get("left_top_y"));
            String put_x = StringUtils.getStringValue(map.get("put_x"));
            String put_y = StringUtils.getStringValue(map.get("put_y"));
            String put_x2 = StringUtils.getStringValue(map.get("put_x2"));
            String put_y2 = StringUtils.getStringValue(map.get("put_y2"));

            //托盘位置编号[AP01], 状态[启用], 就绪状态[未就绪], 码放状态[未码放]，托盘剩余空间[15]%
            returnStr = "报文编号["+request_id+"],区域编号[" + area_no + "], 位置号[" + part_position_no + "], 网格行号[" + (pre_offset==-1?"":first_grid_row) +
                    "], 网格列号[" + (pre_offset==-1?"":first_grid_column) + "]"+addDeatail+", 放置角度[" + (pre_offset==-1?"":place_angle_str) + "], 预码放高度[" + pre_palletized_height + "]mm" +
                    ", 预码放数量[" + pre_palletized_qty + "]个, 已码放高度[" + palletized_height + "]mm, 已码放数量[" + palletized_qty + "]个" +
                    ", 预码满[" + ("1".equals(is_pre_full)?"是":"否") + "], 已码满[" + ("1".equals(is_full)?"是":"否") + "], 工件左上角坐标[" + (pre_offset==-1?"":(left_top_x + "," + left_top_y)) + "]," +
                    " 工件放置点1坐标[" + (pre_offset==-1?"":(put_x + "," + put_y)) + "]";
            //桁架双抓工件，日志上多记录了一个放置坐标
            if(StringUtils.isNotEmpty(put_x2) ||  StringUtils.isNotEmpty(put_y2)){
                returnStr += ", 工件放置点2坐标[" + (pre_offset==-1?"":(put_x2 + ", " + put_y2)) + "]";
            }
            return returnStr;
        } else if (pre_offset==-1){
            returnStr = "报文编号["+request_id+"],区域编号[], 位置号[" + part_position_no + "], 网格行号[], 网格列号[]"+addDeatail+", 放置角度[], 预码放高度[0]mm" +
                    ", 预码放数量[0]个, 已码放高度[0]mm, 已码放数量[0]个" + ", 预码满[否], 已码满[否], 工件左上角坐标[]," + " 工件放置点1坐标[], 工件放置点2坐标[]";
            return returnStr;
        }
        return "";
    }

    public String getPalletPartForMultiGrabPart(PalletPosition palletPosition, PalletPostStackPart palletPostStackPart,MultiGrabPart multiGrabPart,
                                                 String request_id, int pre_offset) {
        List<String> returnList = new ArrayList<>();
        if (multiGrabPart == null){
            return "";
        }
        if(palletPosition == null){
            palletPosition = findByID(multiGrabPart.getPalletPositionNo());
        }
        if(palletPostStackPart == null){
            palletPostStackPart = palletPostStackPartService.findByID(multiGrabPart.getPalletPostStackPartId());
        }
        String returnStr = "";
        String addDeatail = ",放置区域范围[]";
        if (palletPosition != null) {
            //如果有父托盘显示父托盘信息，不显示子托盘信息
            String parentPalletPositionId = palletPosition.getParent_position_id();
            if (StringUtils.isNotEmpty(parentPalletPositionId)) {
                palletPosition = findByID(parentPalletPositionId);
            }
            if (palletPostStackPart == null) {
                if (pre_offset==-1){
                    returnStr = "报文编号["+request_id+"],区域编号[], 位置号[-1], 网格行号[], 网格列号[], 放置角度[], 预码放高度[0]mm" +
                            ", 预码放数量[0]个, 已码放高度[0]mm, 已码放数量[0]个" + ", 预码满[否], 已码满[否], 工件左上角坐标[]," + " 工件放置点1坐标[], 工件放置点2坐标[]";
                    return returnStr;
                }else {
                    return "";
                }
            }

            PalletType palletType = palletTypeService.findByID(palletPosition.getPallet_type_id());
            Double maxHeight = palletType.getMax_height();
            Integer maxQty = palletType.getMax_qty();
            Double maxWeight = palletType.getMax_weight();
            String area_no = StringUtils.getStringValue(palletPostStackPart.getArea_no());
            if(StringUtils.isEmpty(area_no)){
                area_no = "";
            }
            Integer findPositionType = palletPosition.getFind_position_type();
            if(findPositionType == 1){
                addDeatail = ",放置区域范围["+area_no+"]";
            }
            //按区域找位置时，日志中工件信息“区域编号”显示为空
            if(findPositionType == 1){
                area_no = "";
            }
            String first_grid_row = StringUtils.getStringValue(palletPostStackPart.getFirst_grid_row());
            String first_grid_column = StringUtils.getStringValue(palletPostStackPart.getFirst_grid_column());
            String place_angle_str = StringUtils.roundAndConvertToString(StringUtils.getDoubleValue(palletPostStackPart.getPlace_angle()),2);
            int pre_palletized_qty = StringUtils.getIntegerValue(palletPostStackPart.getPre_palletized_qty())+pre_offset;
            int palletized_qty = StringUtils.getIntegerValue(palletPostStackPart.getPalletized_qty());
            double thickness = StringUtils.getDoubleValue(palletPostStackPart.getThickness());
            double pre_palletized_height0 = StringUtils.getDoubleValue(palletPostStackPart.getPre_palletized_height())+pre_offset*thickness;
            String pre_palletized_height = StringUtils.roundAndConvertToString(pre_palletized_height0,2);
            String palletized_height = StringUtils.roundAndConvertToString(StringUtils.getDoubleValue(palletPostStackPart.getPalletized_height()),2);
            String is_pre_full = StringUtils.getStringValue(palletPostStackPart.getIs_pre_full());
            if(pre_offset == -1){
                if( pre_palletized_height0+thickness > maxHeight  ){
                    is_pre_full = "1";
                }else{
                    is_pre_full = "-1";
                }
            }
            String is_full = StringUtils.getStringValue(palletPostStackPart.getIs_full());
            String left_top_x = StringUtils.getStringValue(multiGrabPart.getLeftTopX());
            String left_top_y = StringUtils.getStringValue(multiGrabPart.getLeftTopY());
            String put_x = StringUtils.getStringValue(multiGrabPart.getPalletPutX());
            String put_y = StringUtils.getStringValue(multiGrabPart.getPalletPutY());
            String put_x2 = "";
            String put_y2 = "";

            //托盘位置编号[AP01], 状态[启用], 就绪状态[未就绪], 码放状态[未码放]，托盘剩余空间[15]%
            returnStr = "报文编号["+request_id+"],区域编号[" + area_no + "], 位置号[" + palletPostStackPart.getPart_position_no() + "], 网格行号[" + (pre_offset==-1?"":first_grid_row) +
                    "], 网格列号[" + (pre_offset==-1?"":first_grid_column) + "]"+addDeatail+", 放置角度[" + (pre_offset==-1?"":place_angle_str) + "], 预码放高度[" + pre_palletized_height + "]mm" +
                    ", 预码放数量[" + pre_palletized_qty + "]个, 已码放高度[" + palletized_height + "]mm, 已码放数量[" + palletized_qty + "]个" +
                    ", 预码满[" + ("1".equals(is_pre_full)?"是":"否") + "], 已码满[" + ("1".equals(is_full)?"是":"否") + "], 工件左上角坐标[" + (pre_offset==-1?"":(left_top_x + "," + left_top_y)) + "]," +
                    " 工件放置点1坐标[" + (pre_offset==-1?"":(put_x + "," + put_y)) + "]";
            //桁架双抓工件，日志上多记录了一个放置坐标
            if(StringUtils.isNotEmpty(put_x2) ||  StringUtils.isNotEmpty(put_y2)){
                returnStr += ", 工件放置点2坐标[" + (pre_offset==-1?"":(put_x2 + ", " + put_y2)) + "]";
            }
            return returnStr;
        } else if (pre_offset==-1){
            returnStr = "报文编号["+request_id+"],区域编号[], 位置号[" + palletPostStackPart.getPart_position_no() + "], 网格行号[], 网格列号[]"+addDeatail+", 放置角度[], 预码放高度[0]mm" +
                    ", 预码放数量[0]个, 已码放高度[0]mm, 已码放数量[0]个" + ", 预码满[否], 已码满[否], 工件左上角坐标[]," + " 工件放置点1坐标[], 工件放置点2坐标[]";
            return returnStr;
        }
        return "";
    }

    /**
     *  “托盘记录”模块的日志中的"托盘就绪前的状态"
     * @param pallet_position_id 托盘位置配置表的ID
     * @return
     */
    public String getPalletDetailPre(String pallet_position_id){
        String detail = "";
        PalletPosition palletPosition = findByField("pallet_position_no", pallet_position_id);
        if (palletPosition != null) {
            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_id);
            int pallet_state = palletPosition.getPallet_state();
            String standard_status = dictionaryService.replace("standard_status", pallet_state + "");
            if (palletBasic != null) {
                String palletStatus = dictionaryService.replace("pallet_state", palletBasic.getStatus() + "");
                detail = "托盘就绪前的状态[" + standard_status + "],托盘就绪前的就绪状态[" + palletStatus + "],";
            } else {
                detail = "托盘就绪前的状态[" + standard_status + "],托盘就绪前的就绪状态[未就绪],";
            }
        }
        return detail;
    }

    public String getPalletDetailPreForMultiGrabPart(PalletPosition palletPosition, PalletBasic palletBasic){
        String detail = "";
        if (palletPosition != null) {
            int pallet_state = palletPosition.getPallet_state();
            String standard_status = dictionaryService.replace("standard_status", pallet_state + "");
            if (palletBasic != null) {
                String palletStatus = dictionaryService.replace("pallet_state", palletBasic.getStatus() + "");
                detail = "托盘就绪前的状态[" + standard_status + "],托盘就绪前的就绪状态[" + palletStatus + "],";
            } else {
                detail = "托盘就绪前的状态[" + standard_status + "],托盘就绪前的就绪状态[未就绪],";
            }
        }
        return detail;
    }

    public void updatePalletStrategy(String palletPositionNo, Integer palletStrategy) {
        palletPositionDao.updatePalletStrategy(palletPositionNo,palletStrategy);
    }

    public void updatePalletStatuById(String palletPositionId, int statu) {
        palletPositionDao.updatePalletStatuById(palletPositionId,statu);
    }

    public List<Map<String, Object>> getCallingBoxInfo(String palletSizeTypeNo,String stationL3s) {
        return palletPositionDao.getCallingBoxInfo(palletSizeTypeNo,stationL3s);
    }

    public List<Map<String, Object>> findPalletByPalletGroupAndPalletPositionNo(String flexiblePositionGroup, String pallet_position_id) {
        return palletPositionDao.findPalletByPalletGroupAndPalletPositionNo(flexiblePositionGroup,pallet_position_id);
    }

    public List<Map<String, Object>> findPalletPositionByPalletGroup(String flexiblePositionGroup, String partSzieType, String pallet_order) {
        return palletPositionDao.findPalletPositionByPalletGroup(flexiblePositionGroup,partSzieType,pallet_order);
    }

    /**
     * 8.1.27.同步托盘位置配置数据
     * （1）PalletPositionService中业务处理方法名：
     * syncToCCS(List<PalletPositions> list,int flag)
     * 入参：list 托盘位置实体列表,flag 1:新增，2：修改，3：删除。
     * 返回值：无。
     */
    public void syncToCCS(List<PalletPosition> list, int flag) {
        //(1)获取发送URL、数据接口名称、分组编号、重试周期和重试次数
        // 。传入“1128”接口id，
        // 调用“调取缓存数据通用方法”获取URL、数据接口名称、分组编号、重试周期和重试次数。如果没有接口URL地址无需发送，结束处理。
        String url =getInterfaceUrl("1128");
        if(!StringUtils.isEmpty(url)){
            //(2)组织报文并发送。
            //①　根据入参的托盘位置实体列表和入参同步标志，组装报文。
            //②　发送报文。根据上面获取的地址和报文内容，发送中控。注：报文内容参考接口文档。
            //文档内容如下:3.18同步托盘位置配置数据
            //分拣系统通过该接口向中控系统同步实物托盘的托盘位置配置数据。
            //注：分拣系统中实物托盘的托盘位置配置数据新增、修改或删除时调用该接口。
            //提供方	中控系统
            //调用方	分拣系统
            //地址	中控系统提供
            //类型	参数名	数据类型	可空？	描述
            //请求	request_code	String		请求码
            //	request_name	String	N	请求名称
            //	request_time	DateTime		请求时间戳
            //	request_data	JSON Object		请求数据
            //		pallet_positions	JSON Array	Y	需要同步的托盘位置列表
            //			syn_flag	int		同步标记。1:新增 2:修改 3:删除
            //			pallet_position_no	String		托盘位置编号，即主键
            //			pallet_short_name	String	Y	托盘位置简称
            //			pallet_type_no	String	Y	托盘类型编号。
            //			pallet_state	int	Y	托盘状态。0已禁用，1已启用。
            //			photo_point_x1	Double	Y	托盘定位拍照点1的X坐标
            //			photo_point_y1	Double	Y	托盘定位拍照点1的Y坐标
            //			photo_point_x2	Double	Y	托盘定位拍照点2的X坐标
            //			photo_point_y2	Double	Y	托盘定位拍照点2的Y坐标
            //应答	request_code	String		同请求中的“request_code”
            //	response_time	DateTime		应答时间戳
            //	response_result	String		0：正常，其它：异常码
            //	response_data	String	Y	应答数据
            String request_code = UUIDGenerator.getUUID();
            String request_name = "同步托盘位置配置数据";
            IicpRequestBody iicpRequestBody = new IicpRequestBody();
            //组织pallet_positions数据
            List<Map<String, Object>> pallet_positions = new ArrayList<Map<String, Object>>();
            Map<String,Object> key = new LinkedHashMap<>();
            key.put("REQUEST_ID",request_code);
            key.put("MODULE","托盘记录");
            String localIPAndPort = PostUtil.getLocalIPAndPort();
            String clearurl = "http://" + localIPAndPort + "/clearResendRecord.do?id=" + request_code;
            for (PalletPosition palletPosition : list) {
                Map<String, Object> pallet_position = new LinkedHashMap<>();
                String parentPositionId = palletPosition.getParent_position_id();
                String palletTypeId = palletPosition.getPallet_type_id();
                palletTypeService.flush();
                PalletType palletType = palletTypeService.findByID(palletTypeId);
                Integer isVirtual = palletType.getIs_virtual();
                if (!StringUtils.isEmpty(parentPositionId) || isVirtual == 1){
                    //如果不是父托盘继续下一个托盘
                    continue;
                }

                pallet_position.put("syn_flag",flag);
                pallet_position.put("pallet_position_no",palletPosition.getPallet_position_no());
                pallet_position.put("pallet_short_name",palletPosition.getPallet_short_name());
                pallet_position.put("pallet_type_no",palletPosition.getPallet_type_id());
                pallet_position.put("pallet_state",palletPosition.getPallet_state());
                pallet_position.put("photo_point_x1",palletPosition.getPhoto_point_x1());
                pallet_position.put("photo_point_y1",palletPosition.getPhoto_point_y1());
                pallet_position.put("photo_point_x2",palletPosition.getPhoto_point_x2());
                pallet_position.put("photo_point_y2",palletPosition.getPhoto_point_y2());
                key.put("PALLET_POSITION_NO",palletPosition.getPallet_position_no()+","+palletPosition.getPallet_short_name());
                pallet_positions.add(pallet_position);
            }
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("pallet_positions",pallet_positions);
            iicpRequestBody.setRequest_data(jsonObject);
            iicpRequestBody.setCLEAR_URL(clearurl);
            iicpRequestBody.setRESEND_URL(url);
            iicpRequestBody.setFactoryId("");
            iicpRequestBody.setRequest_code(request_code);
            iicpRequestBody.setRequest_name(request_name);
            iicpRequestBody.setRequest_time(StringUtils.getDateTimeString());
            String json = JSONObject.toJSONString(iicpRequestBody);
            Station stationByNo = null;
            stationPalletRelationService.flush();
            if (list.size()>0&&pallet_positions.size()>0){
                List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findByPallePositionId(pallet_positions.get(0).get("pallet_position_no").toString());
                if(stationPalletRelations.size()>0){
                    String stationId = stationPalletRelations.get(0).getStationId();
                    stationByNo = getStationByNo(stationId);
                }
                StringBuilder str = new StringBuilder();
                for (int i = 0; i < stationPalletRelations.size(); i++) {
                    StationPalletRelation stationPalletRelation = stationPalletRelations.get(i);
                    String stationId = stationPalletRelation.getStationId();
                    Station station = getStationByNo(stationId);
                    //str 追加
                    if(i==0){
                        str = new StringBuilder(stationByNo.getStationNo() + "," + station.getStationShortName());
                    }else {

                        str.append(" ").append(stationByNo.getStationNo()).append(",").append(station.getStationShortName());
                    }
                    key.put("STATION_NO3",str);
                }
            }
            String logStation = "XTJK";

            iicpRequestBody.setStationNo1(logStation);

            if(stationByNo!=null){
                logStation = stationByNo.getStationNoL1();

            }
            if(StringUtils.isNotEmpty(json)&&pallet_positions.size()>0){
                IicpResponseBody iicpResponseBody = sendMESReportPost(url, iicpRequestBody, "1128");
                if(iicpResponseBody!=null){
                    if(iicpResponseBody.getResponse_result().equals("0")){
                        logger.info(logService.formatMap("向中控发送【同步托盘位置配置数据】发送成功", logStation, JSON.toJSONString(iicpRequestBody)+JSON.toJSONString(iicpResponseBody), key));
                    }else {
                        key.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody,url));
                        logger.error(logService.formatMap("向中控发送【同步托盘位置配置数据】发送失败", logStation, JSON.toJSONString(iicpRequestBody)+("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), key));
                        if("404".equals(iicpResponseBody.getResponse_result())) {
                            SendFailureMessages sendFailureMessages = new SendFailureMessages();
                            sendFailureMessages.setId(request_code);
                            sendFailureMessages.setInterface_id("1128");
                            sendFailureMessages.setBusiness_key(request_code);
                            sendFailureMessages.setPending_url(url);
                            sendFailureMessages.setPending_content(json);
                            sendFailureMessages.setNeed_send(1);
                            sendFailureMessages.setSend_to_system(11);
                            sendFailureMessages.setKey_fields(JSON.toJSONString(key));
                            sendFailureMessages.setStation_no1(logStation);
                            sendFailureMessages.setLast_sent_time(new Date());
                            sendFailureMessagesService.save(sendFailureMessages);
                        }

                    }
                }
            }
        }
    }

    public List<Map<String,Object>> getTargetPalletPositionBySationNo3(String stationNo3){
        return palletPositionDao.getTargetPalletPositionBySationNo3(stationNo3);
    }

    public List<Map<String, Object>> findPalletStrategy(String sortingStationNo3) {
        return palletPositionDao.findPalletStrategy(sortingStationNo3);
    }

    public List<PalletPosition> getPalletPositionListByStationNo(String stationNo) {
        return palletPositionDao.getPalletPositionListByStationNo(stationNo);
    }

    public List<String> findByStationNo(String stationNo) {
        List<String> existPalletTypeIdList = new ArrayList<>();
        List<Map<String, Object>> list = palletPositionDao.findByStationNo(stationNo);
        for (Map<String, Object> map : list) {
            String palletTypeId = StringUtils.getStringValue(map.get("pallet_type_id"));
            existPalletTypeIdList.add(palletTypeId);
        }

        return existPalletTypeIdList;
    }

    /**
     * 从参数表获取工艺路线配置
     * @return
     */
    public List<Map<String, Object>> getProcessRouteParams(){
        String sql="select process_route,process_route_name from process_route_params where 1=1 ORDER BY sort_number";
        return findListBySql(sql, null);
    }
}
