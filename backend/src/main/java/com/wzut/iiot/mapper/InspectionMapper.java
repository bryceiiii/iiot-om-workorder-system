package com.wzut.iiot.mapper;

import com.wzut.iiot.entity.BizInspectionLog;
import com.wzut.iiot.vo.ViewObjects.InspectionVO;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface InspectionMapper {

    @Select("SELECT * FROM biz_inspection_log WHERE id = #{id}")
    BizInspectionLog findById(Long id);

    @Select("""
            SELECT i.id, i.device_id, d.device_code, d.device_name,
                   i.inspector_id, u.username AS inspector_name,
                   i.result, i.temperature, i.detail, i.created_at, i.updated_at
            FROM biz_inspection_log i
            INNER JOIN biz_device d ON i.device_id = d.id
            INNER JOIN sys_user u ON i.inspector_id = u.id
            WHERE i.id = #{id}
            """)
    InspectionVO findVoById(Long id);

    @Select("""
            <script>
            SELECT i.id, i.device_id, d.device_code, d.device_name,
                   i.inspector_id, u.username AS inspector_name,
                   i.result, i.temperature, i.detail, i.created_at, i.updated_at
            FROM biz_inspection_log i
            INNER JOIN biz_device d ON i.device_id = d.id
            INNER JOIN sys_user u ON i.inspector_id = u.id
            <where>
                <if test="deviceId != null">
                    AND i.device_id = #{deviceId}
                </if>
                <if test="result != null and result != ''">
                    AND i.result = #{result}
                </if>
            </where>
            ORDER BY i.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<InspectionVO> findVoPage(@Param("deviceId") Long deviceId,
                                  @Param("result") String result,
                                  @Param("limit") int limit,
                                  @Param("offset") int offset);

    @Select("""
            <script>
            SELECT COUNT(*) FROM biz_inspection_log i
            <where>
                <if test="deviceId != null">
                    AND i.device_id = #{deviceId}
                </if>
                <if test="result != null and result != ''">
                    AND i.result = #{result}
                </if>
            </where>
            </script>
            """)
    long countPage(@Param("deviceId") Long deviceId, @Param("result") String result);

    @Insert("""
            INSERT INTO biz_inspection_log(device_id, inspector_id, result, temperature, detail)
            VALUES(#{deviceId}, #{inspectorId}, #{result}, #{temperature}, #{detail})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(BizInspectionLog log);

    @Delete("DELETE FROM biz_inspection_log WHERE id = #{id}")
    int deleteById(Long id);
}
