package qut.behindend; // 保持和原类同包，方便访问

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Rollback;
import org.springframework.transaction.annotation.Transactional;
import qut.behindend.serve.Task.InventoryTask;

// 1. 必须加此注解，启动Spring容器
@SpringBootTest
// 2. (可选) 开启事务，测试完自动回滚，防止脏数据
/*@Transactional
@Rollback*/
class InventoryTaskTest {

    // 3. 直接注入你要测试的定时任务类
    @Autowired
    private InventoryTask inventoryTask;

    @Test
    void testTask() {
        System.out.println("========== 开始手动执行定时任务测试 ==========");

        // 4. 直接调用方法（@Scheduled只是让Spring定时调，它本身就是个普通public方法）
        inventoryTask.task();

        System.out.println("========== 定时任务执行完成 ==========");

        // 5. 这里可以打个断点，或者去数据库查看 statistics 表是否有数据生成
    }
}