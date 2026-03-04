package com.tjpd.sortingMatching.sortingResults.controller;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.servlet.http.HttpServletResponse;

@Controller
@RequestMapping("/stat/sortingResultParts")
public class SortingResultPartsController extends BaseController<SortingResultParts> {

    @Autowired
    private SortingResultPartsService sortingResultPartsService;

    @Override
    public BaseService<SortingResultParts> getService() {
        return sortingResultPartsService;
    }

    @RequestMapping(value = "/export.do")
    public void exportCode(@RequestBody QueryCondition queryCondition, HttpServletResponse response) {
        sortingResultPartsService.exportManufactureResult(queryCondition, response);
    }
}
