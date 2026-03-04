package com.tjpd.matching.sourcepalletpreplan.service;

import com.tjpd.matching.sourcepalletpreplan.dao.SourcePalletPreplanDao;
import com.tjpd.matching.sourcepalletpreplan.domain.SourcePalletPreplan;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Service
public class SourcePalletPreplanService extends BaseService<SourcePalletPreplan> {

    @Autowired
    private SourcePalletPreplanDao sourcePalletPreplanDao;

    public List<SourcePalletPreplan> queryListByTaskNo(String task_no) {
        List<SourcePalletPreplan> sourcePalletPreplanList = sourcePalletPreplanDao.queryListByTaskNo(task_no);
        return sourcePalletPreplanList;
    }


    @Override
    public BaseDao<SourcePalletPreplan> getDao() {
        return sourcePalletPreplanDao;
    }

    public void deleteByTaskNo(String task_no) {
        sourcePalletPreplanDao.deleteByTaskNo(task_no);
    }

    public List<String> getPartTypeByTaskNo(String taskNo){
        List<Map<String,Object>> partSizeList = sourcePalletPreplanDao.getPartTypeByTaskNo(taskNo);
        List<String> result = new ArrayList<>();
        if(partSizeList != null && partSizeList.size() > 0){
            for(Map<String,Object> map : partSizeList){
                result.add(StringUtils.getStringValue(map.get("size_type_no")));
            }
        }
        return result;
    }
}
