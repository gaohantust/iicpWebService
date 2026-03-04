package com.tjpd.setting.partSizeType.controller;

import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;

import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.partSizeSucker.service.PartSizeSuckerService;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Controller
@RequestMapping("/partSizeType")
public class PartSizeTypeController extends BaseController<PartSizeType> {
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private PartSizeSuckerService partSizeSuckerService;

    @Override
    public BaseService<PartSizeType> getService() {
        return partSizeTypeService;
    }

    @RequestMapping("/getPartSizeType.do")
    @ResponseBody
    public String getPartSizeType(@RequestBody int status) {
        List<PartSizeType> partSizeTypeList = partSizeTypeService.getPartSizeTypeByStatus(status);

        return JSONUtil.getJson(partSizeTypeList);
    }

    @RequestMapping("/getDistinctPartSizeType.do")
    @ResponseBody
    public String getDistinctPartSizeType(@RequestBody int status) {
        return JSONUtil.getJson(partSizeTypeService.getPartSizeType(status));
    }

    //新增工件尺寸类型
    @RequestMapping("/insertPartSizeType.do")
    @ResponseBody
    public void insertPartSizeType(@RequestBody PartSizeType partSizeType) {
        List<PartSizeType> all = partSizeTypeService.findAll();
        AtomicInteger sortNo = new AtomicInteger();
        all.forEach(PartSizeType -> {
            int sort_number = PartSizeType.getSortNumber();
            if (sortNo.get() < sort_number) {
                sortNo.set(sort_number);
            }
        });
        partSizeType.setSortNumber(sortNo.get() + 10);
//        partSizeType.setId(StringUtils.getStringValue(partSizeType.getSizeTypeNo()));
        Date now = new Date();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        String timestamp = sdf.format(now);
        partSizeType.setId(timestamp);
        partSizeTypeService.save(partSizeType);
        //新增后调用“6.6.2.通知图纸解析配置表数据更新”接口
        String monitor_center_url = partSizeTypeService.getParam("monitor_center_url");
        try {
            PostUtil.sendPost("",monitor_center_url + "/iicp/drawing/legacy/notifyConfigTableDataChanged", "");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    //删除工件尺寸类型
    @RequestMapping("/deleteData.do")
    @ResponseBody
    public void deleteData(@RequestBody Map<String, Object> mapInfo) {
        String partSizeTypeId = StringUtils.getStringValue(mapInfo.get("size_type_id"));
        Integer size_type_no = StringUtils.getIntegerValue(mapInfo.get("size_type_no"));
        // 验证“套料图工件表”、“分拣/码盘结果工件记录表”和“工件尺寸类型与端拾器关系表”中是否存在该工件尺寸类型，
        // 如果存在提示“该工件尺寸类型已使用，不能删除。”
        List<CasingPart> casingPartList = casingPartService.findByPartSizeTypeId(partSizeTypeId);
        List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findByPartSizeTypeId(partSizeTypeId);
        List<PartSizeSucker> partSizeSuckerList = partSizeSuckerService.findByPartSizeTypeId(size_type_no);
        if (casingPartList.size() > 0 || sortingResultPartsList.size() > 0 || partSizeSuckerList.size() > 0) {
            throw new BusinessException("msg", "该工件尺寸类型已使用，不能删除。");
        }
        partSizeTypeService.delete(partSizeTypeId);
        //删除后调用“6.6.2.通知图纸解析配置表数据更新”接口
        String monitor_center_url = partSizeTypeService.getParam("monitor_center_url");
        try {
            PostUtil.sendPost("",monitor_center_url + "/iicp/drawing/legacy/notifyConfigTableDataChanged", "");
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    //查询是否存在启用状态的该尺寸类型编号的工件尺寸类型
    @RequestMapping("/findByPartSizeTypeNo.do")
    @ResponseBody
    public int findByPartSizeTypeNo(@RequestBody Integer size_type_no) {
        return partSizeTypeService.findByPartSizeTypeNo(size_type_no);
    }

    //获取系统已启动的数量
    @RequestMapping("/findAllEnable.do")
    @ResponseBody
    public int findAllEnable(@RequestBody String id) {
        String sql = "select 1 from PART_SIZE_TYPES where status = 1 and id != '"+id+"'";
        return partSizeTypeService.findListBySql(sql,null).size();
    }

    //启用
    @RequestMapping("/enable.do")
    @ResponseBody
    public void enable(@RequestBody String size_type_id) {
        PartSizeType partSizeType = partSizeTypeService.findByID(size_type_id);
        partSizeType.setStatus(1);
        partSizeTypeService.save(partSizeType);
        //启用调用“6.6.2.通知图纸解析配置表数据更新”接口
        String monitor_center_url = partSizeTypeService.getParam("monitor_center_url");
        try {
            PostUtil.sendPost("",monitor_center_url + "/iicp/drawing/legacy/notifyConfigTableDataChanged", "");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    //禁用
    @RequestMapping("/disable.do")
    @ResponseBody
    public void disable(@RequestBody String size_type_id) {
        PartSizeType partSizeType = partSizeTypeService.findByID(size_type_id);
        partSizeType.setStatus(0);
        partSizeTypeService.save(partSizeType);
        //禁用调用“6.6.2.通知图纸解析配置表数据更新”接口
        String monitor_center_url = partSizeTypeService.getParam("monitor_center_url");
        try {
            PostUtil.sendPost("",monitor_center_url + "/iicp/drawing/legacy/notifyConfigTableDataChanged", "");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    //根据工件尺寸编号查工件尺寸名称
    @RequestMapping(value = "/getSizeTypeName.do",produces = "application/json;charset=UTF-8",method = RequestMethod.POST)
    @ResponseBody
    public String getSizeTypeName(@RequestBody String size_type_nos) {
        List<Map<String, Object>> sizeTypeNames = partSizeTypeService.findByPartSizeTypeNos(size_type_nos);
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> sizeTypeName : sizeTypeNames) {
            sb.append(StringUtils.getStringValue(sizeTypeName.get("size_type_name"))).append(",");
        }
        if (sb.length()>0){
            return sb.substring(0,sb.length()-1);
        }
        return "";
    }

}
