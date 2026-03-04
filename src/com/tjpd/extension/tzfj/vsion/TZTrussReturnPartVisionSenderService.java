package com.tjpd.extension.tzfj.vsion;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.sortingMatching.vision.ReturnPartVisionSenderService;
import org.springframework.stereotype.Service;

/**
 * 9.29.8.3.太重桁架分拣/码盘发送分拣系统返回钢板的工件信息的数据发送器实现类
 * */
@Service
public class TZTrussReturnPartVisionSenderService extends ReturnPartVisionSenderService {
    /**
     * 覆写“convertJsonContent”方法。
     * */
    @Override
    public JSONObject convertJsonContent(JSONObject jsonContent) {
        return jsonContent;
    }
}
