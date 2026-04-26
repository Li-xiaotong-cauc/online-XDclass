package net.xdclass.online_xdclass.controller;

import net.xdclass.online_xdclass.model.es.VideoCourseES;
import net.xdclass.online_xdclass.model.request.VideoSearchRequest;
import net.xdclass.online_xdclass.service.VideoSearchService;
import net.xdclass.online_xdclass.util.JsonData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("api/v1/pub/search/video")
public class VideoSearchController {

    @Autowired
    private VideoSearchService videoSearchService;

    @RequestMapping("search_with_keyword")
    public JsonData videoSearch(@RequestBody VideoSearchRequest request){

        Map<String, Object> videoSearchResult = videoSearchService.videoSearch(request);

        return JsonData.buildSuccess(videoSearchResult,"查找完成");
    }

}
