package net.xdclass.online_xdclass.model.es;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@Document(indexName = "video_courses")
public class VideoCourseES {

    //主键Id，整型
    @Id
    private Integer id;

    //视频标题
    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String title;

    //视频封面，这是一串url字符串，通过网络获取到封面图片，这个字段不应该被用来作搜索作用，仅作展示
    @Field(type = FieldType.Keyword, index = false)
    private String coverImg;

    //整型的视频价格
    @Field(type = FieldType.Integer)
    private Integer price;

    //视频评分，Double类型
    @Field(type = FieldType.Double)
    private Double point;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCoverImg() {
        return coverImg;
    }

    public void setCoverImg(String coverImg) {
        this.coverImg = coverImg;
    }

    public Integer getPrice() {
        return price;
    }

    public void setPrice(Integer price) {
        this.price = price;
    }

    public Double getPoint() {
        return point;
    }

    public void setPoint(Double point) {
        this.point = point;
    }
}
