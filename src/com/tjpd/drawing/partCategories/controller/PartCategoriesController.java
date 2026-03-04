package com.tjpd.drawing.partCategories.controller;

import com.tjpd.drawing.partCategories.domain.PartCategories;
import com.tjpd.drawing.partCategories.servicce.PartCategoriesService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.station.service.StationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
@RequestMapping("/partCategories")
public class PartCategoriesController extends BaseController<PartCategories> {

    @Autowired
    private PartCategoriesService partCategoriesService;
    @Autowired
    private StationService stationService;

    @Override
    public BaseService<PartCategories> getService() {
        return partCategoriesService;
    }

    @RequestMapping("/delete.do")
    @ResponseBody
    public String delete(@RequestBody String ids) {
        if (ids.contains(",")){
            String[] split = ids.split(",");
            for (String id : split) {
                super.delete(id);
            }
        }else{
            super.delete(ids);
        }
        stationService.notifyConfigTableDataChanged();
        return "";
    }

    @RequestMapping("/verifyId.do")
    @ResponseBody
    public String verifyId(@RequestBody String id) {
        return JSONUtil.getJson(partCategoriesService.verifyId(id));
    }

    @RequestMapping("/save.do")
    @ResponseBody
    public String save(@RequestBody PartCategories entity) {
        partCategoriesService.save(entity);
        stationService.notifyConfigTableDataChanged();
        return "1";
    }
}
