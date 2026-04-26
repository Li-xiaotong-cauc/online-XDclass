package net.xdclass.online_xdclass.service.impl;

import net.xdclass.online_xdclass.model.entity.*;
import net.xdclass.online_xdclass.repository.mapper.*;
import net.xdclass.online_xdclass.service.VideoOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class VideoOrderServiceImpl implements VideoOrderService {

    @Autowired
    private VideoOrderMapper videoOrderMapper;

    @Autowired
    private VideoMapper videoMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private EpisodeMapper episodeMapper;

    @Autowired
    private PlayRecordMapper playRecordMapper;

    @Transactional
    @Override
    public int save(int userId, int videoId) {
        //查询该用户是否已经购买过此商品
        VideoOrder videoOrder = videoOrderMapper.findByUserIdAndVideoIdAndState(userId,videoId,1);
        //如果有订单信息说明已购买过，返回0
        if(videoOrder != null) return 0;

        //如果没有相关订单信息，说明未下单，在此封装一个VideoOrder对象以供插入数据库
        User user = userMapper.findUserById(userId);
        Video video = videoMapper.findVideoById(videoId);

        VideoOrder newVideoOrder = new VideoOrder();
        newVideoOrder.setVideoId(video.getId());
        newVideoOrder.setUserId(user.getId());
        newVideoOrder.setVideoImg(video.getCoverImg());
        newVideoOrder.setVideoTitle(video.getTitle());
        newVideoOrder.setTotalFee(video.getPrice());
        newVideoOrder.setCreateTime(new Date());
        newVideoOrder.setOutTradeNo(UUID.randomUUID().toString());
        newVideoOrder.setState(1);


        int rows = videoOrderMapper.saveOrder(newVideoOrder);

        if(rows == 1){
            //下单成功，将会为用户自动创建一个播放记录
            //默认进度为0
            Episode firstEpisode = episodeMapper.findFirstEpisodeByVideoId(videoId);

            PlayRecord playRecord = new PlayRecord();

            playRecord.setCreateTime(new Date());
            playRecord.setVideoId(videoId);
            playRecord.setUserId(userId);
            playRecord.setCurrentNum(firstEpisode.getNum());
            playRecord.setEpisodeId(firstEpisode.getId());

            //保存播放记录
            playRecordMapper.saveRecord(playRecord);

        }

        return rows;
    }

    @Override
    public List<VideoOrder> list(int userId) {

        return videoOrderMapper.list(userId);
    }
}
