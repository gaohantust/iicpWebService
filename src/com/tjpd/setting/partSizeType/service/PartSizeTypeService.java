package com.tjpd.setting.partSizeType.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.partSizeType.dao.PartSizeTypeDao;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PartSizeTypeService extends BaseService<PartSizeType> {

    @Autowired
    private PartSizeTypeDao partSizeTypeDao;

    @Override
    public BaseDao<PartSizeType> getDao() {
        return partSizeTypeDao;
    }

    public List<PartSizeType> getPartSizeTypeByStatus(int status){
        List<PartSizeType> partSizeTypeList = partSizeTypeDao.selectPartSizeTypeByStatus(status);
        return partSizeTypeList;
    }
    /**
     * 获取去重后的工件尺寸类型
     * @param status
     * @return
     */
    public List<Map<String,Object>> getPartSizeType(int status){
        return partSizeTypeDao.getPartSizeType(status);
    }

    public int findByPartSizeTypeNo(Integer size_type_no) {
        return partSizeTypeDao.findByPartSizeTypeNo(size_type_no);
    }

    public List<Map<String, Object>> findByPartSizeTypeNos(String size_type_nos) {
        if (StringUtils.isEmpty(size_type_nos))return new ArrayList<>();
        return partSizeTypeDao.findByPartSizeTypeNos(size_type_nos);
    }

    public List<PartSizeType> getPartSizeTypeNos(String size_type_nos) {
        return partSizeTypeDao.getByPartSizeTypeNos(size_type_nos);
    }

    public PartSizeType findBySizetTypeNoAndStatus(int sizeTypeNo, int status) {
        return partSizeTypeDao.findBySizetTypeNoAndStatus(sizeTypeNo,status);
    }
}
