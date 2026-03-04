package com.tjpd.drawing.casing.service;

import com.tjpd.drawing.casing.dao.CasingsDao;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.Global;
import com.tjpd.setting.station.domain.Station;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class CasingService extends BaseService<Casings> {

    @Autowired
    private CasingsDao casingsDao;

    @Override
    public BaseDao<Casings> getDao() {
        return casingsDao;
    }

    @Override
    public String findPage(QueryCondition condition) {
        Page<Map<String, Object>> page = casingsDao.findPage(condition);
      /*  List<Map<String, Object>> pageData = page.getData();
        pageData.forEach(map -> {
            //单位都是毫米 长宽转为m保留2位小数 厚度不变
            Double steel_length = StringUtils.getDoubleValue(map.get("steel_length"));
            Double steel_width = StringUtils.getDoubleValue(map.get("steel_width"));
            Double steel_thickness = StringUtils.getDoubleValue(map.get("steel_thickness"));
            String steel_size = String.format("%.2f",steel_length/1000)+"m*"+
                                String.format("%.2f",steel_width/1000)+"m*"+
                                steel_thickness+"mm";
            map.put("steel_size",steel_size);
        });
        Page<Map<String, Object>> casingsPage = new Page<>(pageData,page.getTotal(),condition);*/
        return page.toJson();
    }

    public List<Map<String, Object>> casingNeedPrePartInfo(String casing_model, String task_no,String stationNoL1) {
        Station stationByNo = getStationByNo(stationNoL1);
        if (stationByNo.getStationTypeL1() == Global.stationType_1701){
            return casingsDao.getCasingNeedPrePartInfo(casing_model,task_no,null);
        }else {
            return casingsDao.getCasingNeedPrePartInfo(casing_model,task_no,stationNoL1);
        }

    }
    /**
     * @author maohaiyang
     * @date 2023/10/23
     */
    public List<Map<String, Object>> findListByCasingModels(String casingModels) {
        return casingsDao.findListByCasingModels(casingModels);
    }

    public List<Map<String, Object>> findSizeTypeNoByCasingModel(String casing_model) {
        return casingsDao.findSizeTypeNoByCasingModel(casing_model);
    }

    public void updateQty(String casingId, int new_sort_number) {
        casingsDao.updateQty(casingId,new_sort_number);
    }
}
