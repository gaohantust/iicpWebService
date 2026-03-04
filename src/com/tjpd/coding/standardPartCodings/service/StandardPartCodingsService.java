package com.tjpd.coding.standardPartCodings.service;

import com.tjpd.coding.standardPartCodings.dao.StandardPartCodingsDao;
import com.tjpd.coding.standardPartCodings.domain.StandardPartCodings;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class StandardPartCodingsService extends BaseService<StandardPartCodings> {
    @Autowired
    private StandardPartCodingsDao standardPartCodingsDao;
    @Override
    public BaseDao<StandardPartCodings> getDao() {
        return standardPartCodingsDao;
    }

    public boolean deleteByStandardPartIds(List<String> standardPartIdList){
        List<StandardPartCodings> codingsList = standardPartCodingsDao.selectByStandardPartIds(standardPartIdList);
        if(codingsList != null && codingsList.size() > 0){
            return standardPartCodingsDao.deleteByStandardPartIds(standardPartIdList);
        }
        return true;
    }

    public  List<StandardPartCodings> getByStandardPartIds(List<String> standardPartIdList){
        return standardPartCodingsDao.selectByStandardPartIds(standardPartIdList);
    }

    public List<StandardPartCodings> initStandardPartCodingData(String standard_part_id){
        List<StandardPartCodings> standard_part_id1 = super.findListByField("standard_part_id", standard_part_id);
        return super.findListByField("standard_part_id", standard_part_id);
    }

    public List<StandardPartCodings> getStandardPartCodingTemplateInfo(String standardPartsId) {

        return standardPartCodingsDao.getStandardPartCodingTemplateInfo(standardPartsId);
    }

    public List<Map<String,Object>> getByVirtualPalletIdAndSortNumber(String virtualPalletId, int sortNumber) {
        return standardPartCodingsDao.getByVirtualPalletIdAndSortNumber(virtualPalletId,sortNumber);
    }
    public List<Map<String,Object>> getByCasingModelAndSortNumber(String partModel,int sortNumber,String task_no) {
        return standardPartCodingsDao.getByCasingModelAndSortNumber(partModel,sortNumber,task_no);
    }
}
