package com.tjpd.setting.partSizeSucker.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.partSizeSucker.dao.PartSizeSuckerDao;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.station.domain.Station;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PartSizeSuckerService extends BaseService<PartSizeSucker> {

    @Autowired
    private PartSizeSuckerDao partSizeSuckerDao;
    @Override
    public BaseDao<PartSizeSucker> getDao() {
        return partSizeSuckerDao;
    }

    public List<PartSizeSucker> findByPartSizeTypeId(Integer size_type_no) {
        return partSizeSuckerDao.findByPartSizeTypeId(size_type_no);
    }

    //获取 工位管理  “配置工件尺寸与端拾器页面”数据.
    public String getPartConfigSucker(String station_no,String sizeType) {
        JSONObject returnObj = new JSONObject();
//        Map<String,Object> returnObj = new LinkedHashMap<>();
        String partSizeTypesql = "select DISTINCT size_type_no,size_type_name," +
                "'' AS station_name,'' AS station_no,'' AS sucker_name,'' AS sucker_id,'' as sucker_type_name,'' as sucker_type,'1' as flag,'1' as allow_exceed,'1' as status from PART_SIZE_TYPES where 1=1 ";
        partSizeTypesql += " order by sort_number";
        returnObj.put("partSizeTypes",findListBySql(partSizeTypesql, null));//所有工件尺寸类型
        JSONArray jsonArray = (JSONArray) JSONArray.toJSON(getFirstStations());
        returnObj.put("stations1",jsonArray);//已启用的一级工位

        String sql = " select id,sucker_name from suckers where status = 1";
        List<Map<String, Object>> partSizes =  findListBySql(sql, null);
        returnObj.put("partSizes",partSizes);
        sql = " SELECT DISTINCT\n" +
                "\tpzs.id,\n" +
                "\tpzs.size_type_no,\n" +
                "\tpzt.size_type_name,\n" +
                "\tpzs.station_no,\n" +
                "\ts.station_name,\n" +
                "\tpzs.sucker_id,\n" +
                "\tsu.sucker_name,\n" +
                "\tpzs.sucker_type,\n" +
                "\t(select name from pl_dictionary where code=pzs.sucker_type and parent=(select id from pl_dictionary where code='sucker_type')) as sucker_type_name,\n" +
                "\tpzs.allow_exceed,\n" +
                "\tpzs.min_cylinder_num,\n" +
                "\tpzs.min_suction_factor,\n" +
                "\tpzs.max_suction_factor,\n" +
                "\tpzs.sucker_max_load,\n" +
                "\tpzs.grab_put_type,\n" +
                "\tpzs.joint_grab_model_type,\n" +
                "\tpzs.joint_grab_view_length,\n" +
                "\tpzs.joint_grab_view_width,\n" +
                "\tpzs.joint_grab_orientation,\n" +
                "\tpzs.coding_failed_demand,\n" +
                "\tpzs.STATUS \n" +
                "FROM\n" +
                "\tPART_SIZE_SUCKER pzs\n" +
                "\tINNER JOIN STATIONS s ON pzs.station_no = s.station_no\n" +
                "\tINNER JOIN PART_SIZE_TYPES pzt ON pzs.size_type_no = pzt.size_type_no \n" +
                "\tINNER JOIN SUCKERS su ON su.id = pzs.sucker_id \n" +
                "WHERE 1 = 1 AND s.STATUS = 1 ";//AND pzs.STATUS = 1
        if(StringUtils.isNotEmpty(station_no)){
            sql += " and pzs.station_no='"+station_no+"'";
        }
        if(StringUtils.isNotEmpty(sizeType)){
            sql += " and pzs.size_type_no="+sizeType;
        }
        sql += "  ORDER BY s.sort_number,CAST( pzs.size_type_no AS SIGNED )";
        List<Map<String, Object>> configs =  findListBySql(sql, null);
        returnObj.put("configs",configs);
        return JSONUtil.getJson(returnObj);
    }

    //保存 工位管理 “配置工件尺寸与端拾器页面”数据
    public String savePartConfigSucker(String station,List<Map<String,Object>> configs) {
        for (Map<String,Object> map : configs){
            String id = StringUtils.getStringValue(map.get("id"));
            String sucker_id = StringUtils.getStringValue(map.get("sucker_id"));
            if(StringUtils.isEmpty(id)){
                String sql = "delete from part_size_sucker where id = '"+id+"'";
                batchUpdate(sql,null);
            }
            if(StringUtils.isEmpty(sucker_id)){
                String sql = "delete from part_size_sucker where id = '"+id+"'";
                batchUpdate(sql,null);
                continue;
            }
            int size_type_no = StringUtils.getIntegerValue(map.get("size_type_no"));
            int min_cylinder_num = StringUtils.getIntegerValue(map.get("min_cylinder_num"));
            double min_suction_factor = StringUtils.getDoubleValue(map.get("min_suction_factor"));
            double max_suction_factor = StringUtils.getDoubleValue(map.get("max_suction_factor"));
            double sucker_max_load = StringUtils.getDoubleValue(map.get("sucker_max_load"));//端拾器最大负载
            int grab_put_type = StringUtils.getIntegerValue(map.get("grab_put_type"));//抓取码放类型
            int joint_grab_model_type = StringUtils.getIntegerValue(map.get("joint_grab_model_type"));//联抓型号类型
            int joint_grab_view_length = StringUtils.getIntegerValue(map.get("joint_grab_view_length"));//联抓窗口长度
            int joint_grab_view_width = StringUtils.getIntegerValue(map.get("joint_grab_view_width"));//联抓窗口宽度
            int joint_grab_orientation = StringUtils.getIntegerValue(map.get("joint_grab_orientation"));//联抓工件朝向
            int coding_failed_demand = StringUtils.getIntegerValue(map.get("coding_failed_demand"));
            int status = StringUtils.getIntegerValue(map.get("status"));
            int allow_exceed = StringUtils.getIntegerValue(map.get("allow_exceed"));
            PartSizeSucker partSizeSucker = new PartSizeSucker();
            if(StringUtils.isNotEmpty(id)){
                partSizeSucker = findByID(id);
            }
            if(StringUtils.isNotEmpty(StringUtils.getStringValue(map.get("station_no")))){
                partSizeSucker.setStation_no(StringUtils.getStringValue(map.get("station_no")));
            }else{
                partSizeSucker.setStation_no(station);
            }
            partSizeSucker.setSize_type_no(size_type_no);
            partSizeSucker.setSucker_id(sucker_id);
            List<Map<String, Object>> suckersList = findListBySql("select sucker_type from SUCKERS where id = '" + sucker_id + "'", null);
            if(suckersList.size()>0){
                partSizeSucker.setSucker_type(StringUtils.getIntegerValue(suckersList.get(0).get("sucker_type")));
            }
            partSizeSucker.setMin_cylinder_num(min_cylinder_num);
            partSizeSucker.setMin_suction_factor(min_suction_factor);
            partSizeSucker.setMax_suction_factor(max_suction_factor);
            partSizeSucker.setSucker_max_load(sucker_max_load);
            partSizeSucker.setGrab_put_type(grab_put_type);
            partSizeSucker.setJoint_grab_model_type(joint_grab_model_type);
            partSizeSucker.setJoint_grab_view_length(joint_grab_view_length);
            partSizeSucker.setJoint_grab_view_width(joint_grab_view_width);
            partSizeSucker.setJoint_grab_orientation(joint_grab_orientation);
            partSizeSucker.setCoding_failed_demand(coding_failed_demand);
            partSizeSucker.setAllow_exceed(allow_exceed);
            partSizeSucker.setStatus(status);
            save(partSizeSucker);
        }
        return "";
    }

    public PartSizeSucker getBySizeTypeNoAndStationNo(int sizeTypeNo,String stationNo){
        return partSizeSuckerDao.getBySizeTypeNoAndStationNo(sizeTypeNo,stationNo);
    }
}
