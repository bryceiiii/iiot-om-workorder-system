package com.wzut.iiot.mapper;

import com.wzut.iiot.entity.BizWorkOrder;
import com.wzut.iiot.vo.ViewObjects.WorkOrderVO;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 运维工单表 (biz_work_order) 数据访问接口
 *
 * 从数据库角度看，本 Mapper 展示了两个常见 SQL 技巧：
 * 1. 多表联查组装 VO：把 biz_work_order 与 biz_device（查设备名）、sys_user 联表两次
 *    （u1 查报修人用户名，LEFT JOIN u2 查接单工程师用户名——因为待接单时 assignee_id 为 NULL，必须用 LEFT JOIN）；
 * 2. 动态条件筛选 + 服务端物理分页：用 MyBatis <where>/<if> 拼接可选的 keyword/status/deviceId 条件，
 *    配合 LIMIT #{limit} OFFSET #{offset} 实现数据库层分页。
 */
@Mapper
public interface WorkOrderMapper {

    /** 按主键查原始工单实体（用于 Service 层做状态机校验和 creator_id 归属校验） */
    @Select("SELECT * FROM biz_work_order WHERE id = #{id}")
    BizWorkOrder findById(Long id);

    /** 按主键联表查工单详情 VO（带出设备名称、报修人、接单人，直接返回给前端展示） */
    @Select("""
            SELECT w.id, w.order_no, w.device_id, d.device_code, d.device_name,
                   w.title, w.fault_desc, w.priority, w.status,
                   w.creator_id, u1.username AS creator_name,
                   w.assignee_id, u2.username AS assignee_name,
                   w.handle_remark, w.created_at, w.updated_at
            FROM biz_work_order w
            INNER JOIN biz_device d ON w.device_id = d.id
            INNER JOIN sys_user u1 ON w.creator_id = u1.id
            LEFT JOIN sys_user u2 ON w.assignee_id = u2.id
            WHERE w.id = #{id}
            """)
    WorkOrderVO findVoById(Long id);

    /** 动态多条件筛选 + 服务端分页查询工单列表 */
    @Select("""
            <script>
            SELECT w.id, w.order_no, w.device_id, d.device_code, d.device_name,
                   w.title, w.fault_desc, w.priority, w.status,
                   w.creator_id, u1.username AS creator_name,
                   w.assignee_id, u2.username AS assignee_name,
                   w.handle_remark, w.created_at, w.updated_at
            FROM biz_work_order w
            INNER JOIN biz_device d ON w.device_id = d.id
            INNER JOIN sys_user u1 ON w.creator_id = u1.id
            LEFT JOIN sys_user u2 ON w.assignee_id = u2.id
            <where>
                <if test="keyword != null and keyword != ''">
                    AND (w.order_no LIKE '%' || #{keyword} || '%'
                         OR w.title LIKE '%' || #{keyword} || '%'
                         OR d.device_name LIKE '%' || #{keyword} || '%')
                </if>
                <if test="status != null and status != ''">
                    AND w.status = #{status}
                </if>
                <if test="deviceId != null">
                    AND w.device_id = #{deviceId}
                </if>
            </where>
            ORDER BY w.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<WorkOrderVO> findVoPage(@Param("keyword") String keyword,
                                 @Param("status") String status,
                                 @Param("deviceId") Long deviceId,
                                 @Param("limit") int limit,
                                 @Param("offset") int offset);

    /** 配合 findVoPage 统计符合筛选条件的总记录数 total，用于前端计算总页数 */
    @Select("""
            <script>
            SELECT COUNT(*)
            FROM biz_work_order w
            INNER JOIN biz_device d ON w.device_id = d.id
            <where>
                <if test="keyword != null and keyword != ''">
                    AND (w.order_no LIKE '%' || #{keyword} || '%'
                         OR w.title LIKE '%' || #{keyword} || '%'
                         OR d.device_name LIKE '%' || #{keyword} || '%')
                </if>
                <if test="status != null and status != ''">
                    AND w.status = #{status}
                </if>
                <if test="deviceId != null">
                    AND w.device_id = #{deviceId}
                </if>
            </where>
            </script>
            """)
    long countPage(@Param("keyword") String keyword,
                   @Param("status") String status,
                   @Param("deviceId") Long deviceId);

    /** 插入新工单，@Options 会把 SQLite 自增生成的主键 id 回填到 order 对象上 */
    @Insert("""
            INSERT INTO biz_work_order(order_no, device_id, title, fault_desc, priority, status, creator_id, handle_remark)
            VALUES(#{orderNo}, #{deviceId}, #{title}, #{faultDesc}, #{priority}, #{status}, #{creatorId}, #{handleRemark})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(BizWorkOrder order);

    /** 修改待接单工单的标题、故障描述和优先级，并自动刷新 updated_at 时间戳 */
    @Update("""
            UPDATE biz_work_order
            SET title = #{title}, fault_desc = #{faultDesc}, priority = #{priority},
                updated_at = datetime('now', 'localtime')
            WHERE id = #{id}
            """)
    int updateContent(BizWorkOrder order);

    /** 推进工单状态流转（更新 status、接单人 assignee_id、处理备注 handle_remark 与 updated_at） */
    @Update("""
            UPDATE biz_work_order
            SET status = #{status}, assignee_id = #{assigneeId}, handle_remark = #{handleRemark},
                updated_at = datetime('now', 'localtime')
            WHERE id = #{id}
            """)
    int updateWorkflow(@Param("id") Long id,
                       @Param("status") String status,
                       @Param("assigneeId") Long assigneeId,
                       @Param("handleRemark") String handleRemark);

    @Delete("DELETE FROM biz_work_order WHERE id = #{id}")
    int deleteById(Long id);
}
