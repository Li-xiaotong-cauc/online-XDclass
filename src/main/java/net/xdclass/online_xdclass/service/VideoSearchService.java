package net.xdclass.online_xdclass.service;

import net.xdclass.online_xdclass.model.es.VideoCourseES;
import net.xdclass.online_xdclass.model.request.VideoSearchRequest;

import java.util.List;
import java.util.Map;

public interface VideoSearchService {

    Map<String,Object> videoSearch(VideoSearchRequest request);

}
