package com.wzut.iiot.mapper;

import com.wzut.iiot.entity.BizWorkOrder;
import com.wzut.iiot.vo.ViewObjects.WorkOrderVO;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface WorkOrderMapper {

    @Select("SELECT * FROM biz_work_order WHERE id = #{id}")
    BizWorkOrder findById(Long id);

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

    @Insert("""
            INSERT INTO biz_work_order(order_no, device_id, title, fault_desc, priority, status, creator_id, handle_remark)
            VALUES(#{orderNo}, #{deviceId}, #{title}, #{faultDesc}, #{priority}, #{status}, #{creatorId}, #{handleRemark})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(BizWorkOrder order);

    @Update("""
            UPDATE biz_work_order
            SET title = #{title}, fault_desc = #{faultDesc}, priority = #{priority},
                updated_at = datetime('now', 'localtime')
            WHERE id = #{id}
            """)
    int updateContent(BizWorkOrder order);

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
