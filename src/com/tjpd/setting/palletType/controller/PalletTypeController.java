package com.tjpd.setting.palletType.controller;

import com.alibaba.fastjson.JSON;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/palletType")
public class PalletTypeController extends BaseController<PalletType> {

    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;

    @Override
    public BaseService<PalletType> getService() {
        return palletTypeService;
    }

    //分页查询
    @RequestMapping("/loadData.do")
    @ResponseBody
    public String loadData(@RequestBody QueryCondition condition) {
        Page<Map<String, Object>> page = palletTypeService.loadPage(condition);
        String size_type_nos;
        List<Map<String, Object>> sizeTypeNames;

        StringBuilder sb;
        for (Map<String, Object> map : page.getData()) {
            size_type_nos = StringUtils.getStringValue(map.get("part_types"));
            if(StringUtils.isEmpty(size_type_nos))continue;

            sizeTypeNames = partSizeTypeService.findByPartSizeTypeNos(size_type_nos);
            sb = new StringBuilder();
            for (Map<String, Object> sizeTypeName : sizeTypeNames) {
                sb.append(StringUtils.getStringValue(sizeTypeName.get("size_type_name"))).append(",");
            }
            if (sb.length() > 0) {
                map.put("partTypes", sb.substring(0, sb.length() - 1));
            }
        }
        return page.toJson();
    }

    //新增托盘类型
    @RequestMapping("/savePalletType.do")
    @ResponseBody
    public String savePalletType(@RequestBody PalletType palletType) {
        //同步托盘类型配置数据----start
        boolean isNew = palletType.isNew();
        String result = palletTypeService.savePalletType(palletType);
        if(0 == palletType.getIs_virtual()){
            palletTypeService.syncToCCS(palletType,isNew?1:2);
        }
        return result;
        //同步托盘类型配置数据----end
    }

/*    //修改后保存托盘类型
    @RequestMapping("/editPalletType.do")
    @ResponseBody
    public void editPalletType(@RequestBody PalletType palletType) {
        palletTypeService.save(palletType);
    }*/

    //删除托盘类型
    @RequestMapping("/deletePalletType.do")
    @ResponseBody
    public void deletePalletType(@RequestBody String palletTypeId) {
        //同步托盘类型配置数据----start
        PalletType palletType = palletTypeService.findByID(palletTypeId);
        if(palletType != null && palletType.getIs_virtual() == 0){
            palletTypeService.syncToCCS(palletType,3);
        }
        //同步托盘类型配置数据----end
        palletTypeService.delete(palletTypeId);
    }

    //根据托盘id查询托盘类型
    @RequestMapping("/findById.do")
    @ResponseBody
    public String findById(@RequestBody String palletTypeId) {
        return JSONUtil.getJson(palletTypeService.findByID(palletTypeId));
    }

    /*
     * 查询该托盘类型是否存在对应的托盘状态为已启用或者已码放过工件的托盘
     */
    @RequestMapping("/findStatus.do")
    @ResponseBody
    public String findStatus(@RequestBody String palletTypeId) {
        return JSONUtil.getJson(palletTypeService.findStatus(palletTypeId));
    }
}
