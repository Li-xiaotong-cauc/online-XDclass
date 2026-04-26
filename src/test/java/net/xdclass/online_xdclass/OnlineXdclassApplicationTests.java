package net.xdclass.online_xdclass;

import net.xdclass.online_xdclass.model.es.VideoCourseES;
import net.xdclass.online_xdclass.repository.es.VideoCourseRepository;
import net.xdclass.online_xdclass.repository.mapper.VideoMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
class OnlineXdclassApplicationTests {

	@Autowired
	private VideoMapper videoMapper;

	@Autowired
	private VideoCourseRepository esRepository;

	@Test
	void contextLoads() {
	}

	@Test
	void syncDataWithCursor() {
		Integer lastId = 0; // 初始游标
		int pageSize = 500; // 每批 500 条，兼顾内存和速度
		int totalCount = 0;

		while (true) {
			// 调用 mapper 接口
			List<VideoCourseES> batchList = videoMapper.selectVideoPage(lastId, pageSize);

			if (batchList == null || batchList.isEmpty()) {
				break; // 没数据了
			}

			// 批量推送 ES
			esRepository.saveAll(batchList);

			// 更新游标：取这批数据里最后一条的 ID
			lastId = batchList.get(batchList.size() - 1).getId();

			totalCount += batchList.size();
			System.out.println("已成功搬运 " + totalCount + " 条视频，当前游标 ID: " + lastId);
		}
		System.out.println("全量同步完成！");
	}

}
