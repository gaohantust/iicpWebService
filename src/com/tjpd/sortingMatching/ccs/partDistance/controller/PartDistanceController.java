package com.tjpd.sortingMatching.ccs.partDistance.controller;

import com.tjpd.sortingMatching.ccs.partDistance.service.PartDistanceService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("partDistance")
public class PartDistanceController {
    private PartDistanceService partDistanceService;

    @RequestMapping("sorting/receiveEncoderValue.do")
    public long receiveReadPartRealtimePosition() {

       return partDistanceService.dataProcessing();
    }
}
