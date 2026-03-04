package com.tjpd.sorting.common;

import org.springframework.stereotype.Service;

@Service
public class SortingTransceiverService {
    /**
     * 3.1.获取需要转换的数据接口编号
     * 方法名称：getDataInterfaceNo
     * 输入参数：
     * String url //数据接口接收URL
     * 返回值：
     * String dataInterfaceNo //数据接口编号
     */
    public String getDataInterfaceNo(String url) {
        /**
         * (1)如果入参“数据接口接收URL”为“sortingMatching/ccs/receiveTask/service.do”，则返回“1101”，表示为“下发图纸任务”接口。
         */
        if (url.equals("/sortingMatching/ccs/receiveTask/service.do")) {
            return "1101";
        }
        /**
         * (2)如果入参“数据接口接收URL”为“sortingMatching/ccs/receiveSteelReady/service.do”，则返回“1104”，表示为“接收钢板就位”接口。
         */
        if (url.equals("/sortingMatching/ccs/receiveSteelReady/service.do")) {
            return "1104";
        }
        /**
         * (3)如果入参“数据接口接收URL”为“sortingMatching/ccs/palletReady/service.do”，则返回“1107”，表示为“接收托盘就绪”接口。
         */
        if (url.equals("/sortingMatching/ccs/palletReady/service.do")) {
            return "1107";
        }
        /**
         * (4)否则返回null。
         */
        return null;
    }
}
