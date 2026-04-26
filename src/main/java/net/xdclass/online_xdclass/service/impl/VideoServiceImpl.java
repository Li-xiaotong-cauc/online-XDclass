package net.xdclass.online_xdclass.service.impl;

import net.xdclass.online_xdclass.annotations.MyCacheGuard;
import net.xdclass.online_xdclass.model.entity.Video;
import net.xdclass.online_xdclass.model.entity.VideoBanner;
import net.xdclass.online_xdclass.repository.mapper.VideoMapper;
import net.xdclass.online_xdclass.service.VideoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VideoServiceImpl implements VideoService {

    @Autowired
    private VideoMapper videoMapper;

//    @Autowired
//    private BaseCache baseCache;

    @Override
    @MyCacheGuard(cacheKey = "video:list",ttl = 600,enableL1Cache = true)
    public List<Video> listVideo() {

        List<Video> videoList = videoMapper.listVideo();
        System.out.println("缓存未命中，已从数据库中获取数据");
        return videoList;
    }

    @Override
    @MyCacheGuard(cacheKey = "video:banner",ttl = 3600,enableL1Cache = true)
    public List<VideoBanner> videoBanner() {

        List<VideoBanner> videoBannerList = videoMapper.videoBanner();
        System.out.println("缓存未命中，已从数据库中获取数据");
        return videoBannerList;
    }

    //视频详情查询，mybatis三表级联查询
    @Override
    @MyCacheGuard(cacheKey = "video:detail:#{#videoId}",enableL1Cache = true,
            bloomName = "filter:bloom:video",bloomValue = "#{#videoId}")
    public Video findVideoDetail(int videoId) {

        Video video = videoMapper.findVideoDetail(videoId);
        System.out.println("缓存未命中，已从数据库中获取数据");
        return video;
    }
}
