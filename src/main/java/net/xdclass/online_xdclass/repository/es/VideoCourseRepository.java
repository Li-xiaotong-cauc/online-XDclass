package net.xdclass.online_xdclass.repository.es;

import net.xdclass.online_xdclass.model.es.VideoCourseES;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

/**
 * 泛型一：你要操作的实体类 (VideoCourseES)
 * 泛型二：主键的类型 (Integer)
 */
@Repository
public interface VideoCourseRepository extends ElasticsearchRepository<VideoCourseES, Integer> {

}
