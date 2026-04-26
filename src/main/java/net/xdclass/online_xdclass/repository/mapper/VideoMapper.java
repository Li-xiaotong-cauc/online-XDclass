package net.xdclass.online_xdclass.repository.mapper;

import net.xdclass.online_xdclass.model.entity.Video;
import net.xdclass.online_xdclass.model.entity.VideoBanner;
import net.xdclass.online_xdclass.model.es.VideoCourseES;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VideoMapper {

     List<Video> listVideo();

     List<VideoBanner> videoBanner();

     Video findVideoDetail(@Param("video_id") int videoId);

     Video findVideoById(@Param("video_id") int videoId);

     List<VideoCourseES> selectVideoPage(@Param("last_id") Integer lastId, @Param("page_size") Integer pageSize);

     List<Integer> selectIdsBatch(@Param("last_id") Integer lastId,@Param("batch_size")  Integer batchSize);

}
