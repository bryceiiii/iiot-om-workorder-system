package com.wzut.iiot.mapper;

import com.wzut.iiot.entity.BizDevice;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface DeviceMapper {

    @Select("SELECT * FROM biz_device WHERE id = #{id}")
    BizDevice findById(Long id);

    @Select("SELECT * FROM biz_device WHERE device_code = #{deviceCode}")
    BizDevice findByCode(String deviceCode);

    @Select("""
            <script>
            SELECT * FROM biz_device
            <where>
                <if test="keyword != null and keyword != ''">
                    AND (device_code LIKE '%' || #{keyword} || '%'
                         OR device_name LIKE '%' || #{keyword} || '%'
                         OR workshop LIKE '%' || #{keyword} || '%')
                </if>
                <if test="status != null and status != ''">
                    AND status = #{status}
                </if>
            </where>
            ORDER BY id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<BizDevice> findPage(@Param("keyword") String keyword,
                             @Param("status") String status,
                             @Param("limit") int limit,
                             @Param("offset") int offset);

    @Select("""
            <script>
            SELECT COUNT(*) FROM biz_device
            <where>
                <if test="keyword != null and keyword != ''">
                    AND (device_code LIKE '%' || #{keyword} || '%'
                         OR device_name LIKE '%' || #{keyword} || '%'
                         OR workshop LIKE '%' || #{keyword} || '%')
                </if>
                <if test="status != null and status != ''">
                    AND status = #{status}
                </if>
            </where>
            </script>
            """)
    long countPage(@Param("keyword") String keyword, @Param("status") String status);

    @Insert("""
            INSERT INTO biz_device(device_code, device_name, model, workshop, status)
            VALUES(#{deviceCode}, #{deviceName}, #{model}, #{workshop}, #{status})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(BizDevice device);

    @Update("""
            UPDATE biz_device
            SET device_code = #{deviceCode}, device_name = #{deviceName}, model = #{model},
                workshop = #{workshop}, status = #{status},
                updated_at = datetime('now', 'localtime')
            WHERE id = #{id}
            """)
    int update(BizDevice device);

    @Update("UPDATE biz_device SET status = #{status}, updated_at = datetime('now', 'localtime') WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") String status);

    @Delete("DELETE FROM biz_device WHERE id = #{id}")
    int deleteById(Long id);
}
