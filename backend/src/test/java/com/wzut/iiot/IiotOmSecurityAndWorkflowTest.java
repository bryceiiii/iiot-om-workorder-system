package com.wzut.iiot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 端到端集成测试：验证认证/401/403/权限实时生效/防水平越权/跨角色工单状态流转
 */
@SpringBootTest
@AutoConfigureMockMvc
class IiotOmSecurityAndWorkflowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = """
                {"username":"%s","password":"%s"}
                """.formatted(username, password);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.passwordHash").doesNotExist())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("token").asText();
    }

    @Test
    void testAuthRegisterLogoutAndUniformLoginError() throws Exception {
        // 1. 注册弱密码被后端校验拒绝 (400)
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"weakuser\",\"password\":\"123456\"}"))
                .andExpect(status().isBadRequest());

        // 2. 合规注册成功并默认分配 OPERATOR 角色
        String uname = "newop_" + System.currentTimeMillis();
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + uname + "\",\"password\":\"Pass1234\",\"nickname\":\"测试操作员\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles[0]").value("OPERATOR"));

        // 3. 登录失败统一提示（不区分用户不存在与密码错误）
        MvcResult r1 = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"no_such_user\",\"password\":\"Admin123\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn();
        MvcResult r2 = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"WrongPass9\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn();
        assertThat(r1.getResponse().getContentAsString()).isEqualTo(r2.getResponse().getContentAsString());

        // 4. 登录 -> 退出 -> 使用旧 Token 访问接口必须返回 401
        String token = loginAndGetToken(uname, "Pass1234");
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/devices").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testRbacForbiddenAndRealTimePermissionUpdate() throws Exception {
        String opToken = loginAndGetToken("operator1", "Oper1234");
        String adminToken = loginAndGetToken("admin", "Admin123");

        // 1. 操作员直接调用新增设备接口 -> 后端强制返回 403
        String newDev = """
                {"deviceCode":"DEV-TEST-999","deviceName":"测试设备","model":"M1","workshop":"一车间","status":"RUNNING"}
                """;
        mockMvc.perform(post("/api/devices")
                        .header("Authorization", "Bearer " + opToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newDev))
                .andExpect(status().isForbidden());

        // 2. 管理员为 OPERATOR(id=3) 临时增加 device:create(id=6) 权限 -> 即时生效
        mockMvc.perform(put("/api/roles/3/permissions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionIds\":[5,6,9,10,11,12,16]}"))
                .andExpect(status().isOk());

        // 3. 同一 opToken 无需重启立即拥有 device:create 权限
        MvcResult created = mockMvc.perform(post("/api/devices")
                        .header("Authorization", "Bearer " + opToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deviceCode\":\"DEV-RT-" + System.currentTimeMillis() + "\",\"deviceName\":\"实时验权设备\",\"model\":\"M1\",\"workshop\":\"一车间\",\"status\":\"RUNNING\"}"))
                .andExpect(status().isOk())
                .andReturn();
        long createdDevId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 4. 清理测试设备并恢复 OPERATOR 原有权限
        mockMvc.perform(delete("/api/devices/" + createdDevId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/roles/3/permissions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionIds\":[5,9,10,11,12,16]}"))
                .andExpect(status().isOk());
    }

    @Test
    void testHorizontalPrivilegeEscalationAndWorkOrderWorkflow() throws Exception {
        String op1Token = loginAndGetToken("operator1", "Oper1234");
        String op2Token = loginAndGetToken("operator2", "Oper1234");
        String engToken = loginAndGetToken("engineer1", "Eng12345");

        // 1. operator1 创建工单 (PENDING)
        MvcResult createRes = mockMvc.perform(post("/api/work-orders")
                        .header("Authorization", "Bearer " + op1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deviceId\":1,\"title\":\"测试主轴异响\",\"faultDesc\":\"高速运转时有轻微金属摩擦声\",\"priority\":\"HIGH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn();
        long orderId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 2. 防水平越权：operator2 尝试篡改 ID 修改或删除 operator1 的工单 -> 返回 403
        mockMvc.perform(put("/api/work-orders/" + orderId)
                        .header("Authorization", "Bearer " + op2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"恶意篡改\",\"faultDesc\":\"越权测试\",\"priority\":\"LOW\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/work-orders/" + orderId)
                        .header("Authorization", "Bearer " + op2Token))
                .andExpect(status().isForbidden());

        // 3. 非法状态跳转：PENDING 状态下工程师直接调用完工接口 -> 后端拒绝返回 400
        mockMvc.perform(patch("/api/work-orders/" + orderId + "/complete")
                        .header("Authorization", "Bearer " + engToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"handleRemark\":\"跳过接单直接完成\"}"))
                .andExpect(status().isBadRequest());

        // 4. 合法跨角色状态流转：操作员不可接单(403) -> 工程师接单(IN_PROGRESS) -> 工程师完工(COMPLETED)
        mockMvc.perform(patch("/api/work-orders/" + orderId + "/accept")
                        .header("Authorization", "Bearer " + op1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/work-orders/" + orderId + "/accept")
                        .header("Authorization", "Bearer " + engToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"handleRemark\":\"已到达现场排查\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        mockMvc.perform(patch("/api/work-orders/" + orderId + "/complete")
                        .header("Authorization", "Bearer " + engToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"handleRemark\":\"更换轴承并试机正常\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // 5. 终态工单禁止再次驳回 -> 返回 400
        mockMvc.perform(patch("/api/work-orders/" + orderId + "/reject")
                        .header("Authorization", "Bearer " + engToken))
                .andExpect(status().isBadRequest());
    }
}
