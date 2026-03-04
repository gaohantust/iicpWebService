package com.tjpd.drawing.casingPart.service;


import com.tjpd.drawing.casingPart.dao.CasingPartDao;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;


@Service
public class CasingPartService extends BaseService<CasingPart> {

    @Autowired
    private CasingPartDao casingPartDao;

    @Override
    public BaseDao<CasingPart> getDao() {
        return casingPartDao;
    }

    @Override
    public String findPage(QueryCondition condition) {
        Page<Map<String, Object>> page = casingPartDao.findPage(condition);

    /*    List<Map<String, Object>> pageData = page.getData();
        pageData.forEach(map -> {
            //单位都是毫米 长宽转为m保留2位小数 厚度不变
            Double part_length = StringUtils.getDoubleValue(map.get("part_length"));
            Double part_width = StringUtils.getDoubleValue(map.get("part_width"));

            String part_size =String.format("%.2f",part_length)+"mmX"+String.format("%.2f",part_width)+"mm";
            map.put("part_size",part_size);
        });
        Page<Map<String, Object>> casingsPage = new Page<>(pageData,page.getTotal(),condition);*/
        return page.toJson();
    }
    public List<CasingPart> findByPartSizeTypeId(String partSizeTypeId) {
        return casingPartDao.findByPartSizeTypeId(partSizeTypeId);
    }

    public List<CasingPart> findByCasingId(String casingId) {
        return casingPartDao.findByCasingId(casingId);
    }

    public List<Map<String,Object>> findByCasingsMap(String casingId) {
        return casingPartDao.findByCasingsMap(casingId);
    }

    public CasingPart getByCasingIdAndSortNumber(String casingId,int sortNumber){
        return casingPartDao.getByCasingIdAndSortNumber(casingId,sortNumber);
    }

    public List<Map<String,Object>> getByCasintModelAndSortNumber(String casingModel,Integer sortNumber){
        return casingPartDao.getByCasintModelAndSortNumber(casingModel,sortNumber);
    }

    public List<CasingPart> getByCasingIDAndPartSizeTypeNos(String casing_model, String partSizeTypeNos) {
        return casingPartDao.getByCasingIDAndPartSizeTypeNos(casing_model,partSizeTypeNos);
    }
    /**
     * @author maohaiyang
     * @date 2023/10/24
     */
    public List<Map<String, Object>> findByStructureModel(String structure_model) {
        return casingPartDao.findByStructureModel(structure_model);
    }

    public List<Map<String, Object>> getCasingPartInfo(String casing_model,String stationL1) {
        return casingPartDao.getCasingPartInfo(casing_model,stationL1);
    }
    public List<Map<String, Object>> getCasingPartInfo2(String casing_model ,String task_no) {
        return casingPartDao.getCasingPartInfo2(casing_model, task_no);
    }

    public List<CasingPart> getByCasingIDAndGarbType(String casingModel, int grabType) {

        return casingPartDao.getByCasingIDAndGarbType(casingModel,grabType);

    }

    public List<CasingPart> findByCasingIdAndPartModel(String casingsId, String part_model) {
        return casingPartDao.findByCasingIdAndPartModel(casingsId,part_model);
    }
}
