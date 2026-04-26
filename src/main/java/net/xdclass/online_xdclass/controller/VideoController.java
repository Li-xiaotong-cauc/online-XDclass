package net.xdclass.online_xdclass.controller;


import net.xdclass.online_xdclass.model.entity.Video;
import net.xdclass.online_xdclass.exception.XDException;
import net.xdclass.online_xdclass.service.VideoService;
import net.xdclass.online_xdclass.util.JsonData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/v1/pub/video")
public class VideoController {

    @Autowired
    private VideoService videoService;

    @RequestMapping("list")
    public JsonData listVideo(){


        return JsonData.transferDTO(videoService.listVideo(),"视频列表返回成功");

    }

    @RequestMapping("list_banner")
    public JsonData videoBanner(){

        return JsonData.transferDTO(videoService.videoBanner(),"轮播图列表返回成功");
    }

    @RequestMapping("find_detail_by_id")
    public JsonData findVideoDetailById(@RequestParam(value="video_id", required = true ) int videoId){

        if(videoId <= 0) throw new XDException(500,"不合法的视频ID，老弟直接坐下");

        Video video = videoService.findVideoDetail(videoId);

        if(video == null) throw new XDException(500,"未能找到此ID的视频");

        return JsonData.transferDTO(video,"视频详情查找成功");
    }

}
