package net.xdclass.online_xdclass.service.impl;

import net.xdclass.online_xdclass.enums.BizCodeEnum;
import net.xdclass.online_xdclass.exception.BizException;
import net.xdclass.online_xdclass.model.es.VideoCourseES;
import net.xdclass.online_xdclass.model.request.VideoSearchRequest;
import net.xdclass.online_xdclass.service.VideoSearchService;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightBuilder;
import org.elasticsearch.search.sort.SortBuilders;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ElasticsearchRestTemplate;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class VideoSearchServiceImpl implements VideoSearchService {

    @Autowired
    private ElasticsearchRestTemplate elasticsearchRestTemplate;  //RESTful 的请求是通过此模板发出的

    public Map<String,Object> videoSearch(VideoSearchRequest request) {

        //先拆箱做请求合法性验证，此方法检查到非法的请求参数会直接抛出异常
        this.isIllegal(request);

        NativeSearchQueryBuilder queryBuilder = new NativeSearchQueryBuilder();

        //装配分页 (Spring Data 的页码从 0 开始，所以前台传来的 page 要减 1)
        queryBuilder.withPageable(PageRequest.of(request.getPage() - 1, request.getPageSize()));

        //装配 Bool 核心查询
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();

        if (StringUtils.hasText(request.getKeyword())) {

            // 对标题进行全文检索
            boolQuery.must(QueryBuilders.matchQuery("title", request.getKeyword()));

            //开启高亮显示，HTML标签将会把匹配到的Token夹起来
            HighlightBuilder highlightBuilder = new HighlightBuilder();
            highlightBuilder.field("title"); // 指定对 title 字段高亮
            highlightBuilder.preTags("<em style='color:red'>"); // 前缀 HTML
            highlightBuilder.postTags("</em>"); // 后缀 HTML
            queryBuilder.withHighlightBuilder(highlightBuilder);
        }

        queryBuilder.withQuery(boolQuery);

        //装配排序
        if (StringUtils.hasText(request.getSortBy())) {

            // 根据前端传的 desc 还是 asc 决定排序方向
            SortOrder order = "asc".equalsIgnoreCase(request.getSortOrder()) ? SortOrder.ASC : SortOrder.DESC;
            // 按照指定的字段（比如 price 或 point）进行排序
            queryBuilder.withSorts(SortBuilders.fieldSort(request.getSortBy()).order(order));
        }

        //封箱
        NativeSearchQuery query = queryBuilder.build();

        //使用模板发往 ES，拿回结果
        SearchHits<VideoCourseES> searchHits = elasticsearchRestTemplate.search(query, VideoCourseES.class);

        //手动拼装高亮数据
        List<VideoCourseES> resultList = new ArrayList<>();
        for (SearchHit<VideoCourseES> hit : searchHits.getSearchHits()) {
            // content 就是原本存在 ES 里的干干净净的实体对象（不带 HTML 标签）
            VideoCourseES course = hit.getContent();

            // 取出附带的高亮片段集合
            Map<String, List<String>> highlightFields = hit.getHighlightFields();
            if (highlightFields.containsKey("title")) {
                // 拿到被染红的标题片段，例如： "<em style='color:red'>Java</em>进阶"
                String highlightTitle = highlightFields.get("title").get(0);

                //用染红的标题覆盖掉原始普通标题
                course.setTitle(highlightTitle);
            }
            resultList.add(course);
        }

        long totalHit = searchHits.getTotalHits();
        Map<String,Object> resultMap = new HashMap<>();
        resultMap.put("total",totalHit);
        resultMap.put("list",resultList);

        return resultMap;
    }

    private void isIllegal(VideoSearchRequest request){

        boolean isIllegal = false;

        String keyword = request.getKeyword();
        if(keyword == null || keyword.isEmpty()) isIllegal = true;


        String sortBy = request.getSortBy();
        if(sortBy == null || sortBy.isEmpty()) isIllegal = true;
        else{
            if(!"point".equalsIgnoreCase(sortBy) && !"price".equalsIgnoreCase(sortBy)) isIllegal = true;
        }


        String sortOrder = request.getSortOrder();
        if(sortOrder == null || sortOrder.isEmpty()) isIllegal = true;
        else{
            if(!"asc".equalsIgnoreCase(sortOrder) && !"desc".equalsIgnoreCase(sortOrder)) isIllegal = true;
        }


        Integer page = request.getPage();
        if(page < 1) isIllegal = true;


        Integer pageSize = request.getPageSize();
        if(pageSize < 1) isIllegal = true;

        if(isIllegal) throw new BizException(BizCodeEnum.ILLEGAL_VIDEO_SEARCH_REQ);

    }

}
