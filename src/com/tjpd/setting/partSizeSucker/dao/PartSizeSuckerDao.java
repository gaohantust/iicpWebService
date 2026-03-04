package com.tjpd.setting.partSizeSucker.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class PartSizeSuckerDao extends BaseDao<PartSizeSucker> {

    public List<PartSizeSucker> findByPartSizeTypeId(Integer size_type_no) {
        Map<String, Object> paramMap = new HashMap<String, Object>();
        paramMap.put("size_type_no", size_type_no);
        String hql = "from PartSizeSucker where size_type_no=:size_type_no";
        return findAll(hql,paramMap);
    }

    public PartSizeSucker getBySizeTypeNoAndStationNo(int sizeTypeNo,String stationNo){
        Map<String, Object> paramMap = new HashMap<String, Object>();
        paramMap.put("size_type_no", sizeTypeNo);
        paramMap.put("station_no", stationNo);
        String hql = "from PartSizeSucker where size_type_no=:size_type_no and station_no=:station_no";
        return find(hql,paramMap);
    }
}
