<template>
  <!-- 未登录：登录 / 注册视图 -->
  <div v-if="!user" class="auth-wrap">
    <div class="auth-card">
      <h1>工业设备智能运维与工单管理系统</h1>
      <p class="sub">温州理工学院《工业互联网应用系统后端技术》课程设计 (Vue 3 + Spring Boot 3)</p>

      <div class="tabs">
        <button class="tab-btn" :class="{ active: authMode === 'login' }" @click="authMode = 'login'">登录</button>
        <button class="tab-btn" :class="{ active: authMode === 'register' }" @click="authMode = 'register'">注册新账号</button>
      </div>

      <div v-if="notice.text" class="status-banner" :class="notice.ok ? 'ok' : 'err'">
        <span>{{ notice.text }}</span>
      </div>

      <form v-if="authMode === 'login'" @submit.prevent="handleLogin">
        <div class="field">
          <label>用户名</label>
          <input v-model="loginForm.username" placeholder="请输入用户名" required />
        </div>
        <div class="field">
          <label>密码</label>
          <input v-model="loginForm.password" type="password" placeholder="请输入密码" required />
        </div>
        <button class="btn" style="width:100%" type="submit">登录系统</button>
      </form>

      <form v-else @submit.prevent="handleRegister">
        <div class="field">
          <label>用户名（唯一）</label>
          <input v-model="regForm.username" placeholder="3~32 位字符" required />
        </div>
        <div class="field">
          <label>密码（≥6位且含字母和数字）</label>
          <input v-model="regForm.password" type="password" placeholder="例如 Pass1234" required />
        </div>
        <div class="field">
          <label>昵称</label>
          <input v-model="regForm.nickname" placeholder="可选" />
        </div>
        <div class="field">
          <label>邮箱</label>
          <input v-model="regForm.email" type="email" placeholder="可选" />
        </div>
        <button class="btn success" style="width:100%" type="submit">注册（默认分配 OPERATOR 角色）</button>
      </form>

      <div class="demo-box">
        <div style="font-size:12px;color:#64748b;font-weight:600">演示账号一键填入：</div>
        <div class="demo-grid">
          <button class="btn secondary sm" @click="fillDemo('admin', 'Admin123')">超级管理员 admin</button>
          <button class="btn secondary sm" @click="fillDemo('engineer1', 'Eng12345')">运维工程师 engineer1</button>
          <button class="btn secondary sm" @click="fillDemo('operator1', 'Oper1234')">操作员 operator1</button>
          <button class="btn secondary sm" @click="fillDemo('operator2', 'Oper1234')">操作员 operator2</button>
        </div>
        <div v-if="lastRevokedToken" style="margin-top:10px">
          <button class="btn warn sm" style="width:100%" @click="testRevokedToken">
            验证退出后旧 Token 调用接口返回 401
          </button>
        </div>
      </div>
    </div>
  </div>

  <!-- 已登录：主工作台 -->
  <div v-else>
    <div class="topbar">
      <div class="topbar-title">工业设备智能运维与工单管理系统</div>
      <div class="topbar-right">
        <span>当前用户：<b>{{ user.username }}</b> ({{ user.nickname }})</span>
        <span v-for="r in user.roles" :key="r" class="badge">{{ r }}</span>
        <button class="btn secondary sm" @click="refreshMe">刷新当前权限 ({{ user.permissions.length }})</button>
        <a href="http://localhost:8080/swagger-ui.html" target="_blank" class="btn secondary sm" style="text-decoration:none">Swagger 文档</a>
        <button class="btn danger sm" @click="handleLogout">退出登录</button>
      </div>
    </div>

    <div class="layout">
      <div v-if="notice.text" class="status-banner" :class="notice.ok ? 'ok' : 'err'">
        <span>{{ notice.text }}</span>
        <button class="btn secondary sm" @click="notice.text = ''">关闭</button>
      </div>

      <div class="nav-tabs">
        <button class="nav-tab" :class="{ active: activeTab === 'devices' }" @click="switchTab('devices')">工业设备台账</button>
        <button class="nav-tab" :class="{ active: activeTab === 'orders' }" @click="switchTab('orders')">运维工单与状态流转</button>
        <button class="nav-tab" :class="{ active: activeTab === 'inspections' }" @click="switchTab('inspections')">设备点检记录</button>
        <button class="nav-tab" :class="{ active: activeTab === 'users' }" @click="switchTab('users')">RBAC 用户管理</button>
        <button class="nav-tab" :class="{ active: activeTab === 'roles' }" @click="switchTab('roles')">RBAC 角色与权限</button>
        <button class="nav-tab" :class="{ active: activeTab === 'profile' }" @click="switchTab('profile')">我的角色与权限</button>
      </div>

      <!-- 1. 工业设备台账 -->
      <div v-if="activeTab === 'devices'" class="card">
        <div class="toolbar">
          <input v-model="deviceQuery.keyword" placeholder="搜索设备编号/名称/车间" />
          <select v-model="deviceQuery.status">
            <option value="">全部状态</option>
            <option value="RUNNING">RUNNING</option>
            <option value="FAULT">FAULT</option>
            <option value="MAINTENANCE">MAINTENANCE</option>
            <option value="OFFLINE">OFFLINE</option>
          </select>
          <button class="btn" @click="deviceQuery.page = 1; loadDevices()">搜索</button>
        </div>

        <div class="form-grid">
          <input v-model="deviceForm.deviceCode" placeholder="设备编号 (如 DEV-006)" />
          <input v-model="deviceForm.deviceName" placeholder="设备名称" />
          <input v-model="deviceForm.model" placeholder="型号" />
          <input v-model="deviceForm.workshop" placeholder="所属车间" />
          <select v-model="deviceForm.status">
            <option value="RUNNING">RUNNING</option>
            <option value="FAULT">FAULT</option>
            <option value="MAINTENANCE">MAINTENANCE</option>
            <option value="OFFLINE">OFFLINE</option>
          </select>
          <button class="btn success" @click="createDevice">新增设备 (device:create)</button>
        </div>

        <table>
          <thead>
            <tr>
              <th>ID</th><th>设备编号</th><th>设备名称</th><th>型号</th><th>车间</th><th>状态</th><th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="d in devices.records" :key="d.id">
              <td>{{ d.id }}</td>
              <td>{{ d.deviceCode }}</td>
              <td>{{ d.deviceName }}</td>
              <td>{{ d.model }}</td>
              <td>{{ d.workshop }}</td>
              <td><span class="badge" :class="statusColor(d.status)">{{ d.status }}</span></td>
              <td class="actions">
                <button class="btn warn sm" @click="toggleDeviceStatus(d)">切换状态</button>
                <button class="btn danger sm" @click="deleteDevice(d.id)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
        <div class="pager">
          <span>共 {{ devices.total }} 条，第 {{ deviceQuery.page }} 页</span>
          <button class="btn secondary sm" :disabled="deviceQuery.page <= 1" @click="deviceQuery.page--; loadDevices()">上一页</button>
          <button class="btn secondary sm" :disabled="deviceQuery.page * deviceQuery.size >= devices.total" @click="deviceQuery.page++; loadDevices()">下一页</button>
        </div>
      </div>

      <!-- 2. 运维工单与状态流转 -->
      <div v-if="activeTab === 'orders'" class="card">
        <div class="toolbar">
          <input v-model="orderQuery.keyword" placeholder="搜索工单号/标题/设备名" />
          <select v-model="orderQuery.status">
            <option value="">全部状态</option>
            <option value="PENDING">PENDING (待接单)</option>
            <option value="IN_PROGRESS">IN_PROGRESS (处理中)</option>
            <option value="COMPLETED">COMPLETED (已完成)</option>
            <option value="REJECTED">REJECTED (已驳回)</option>
          </select>
          <button class="btn" @click="orderQuery.page = 1; loadOrders()">筛选</button>
        </div>

        <div class="form-grid">
          <select v-model.number="orderForm.deviceId">
            <option v-for="d in allDevices" :key="d.id" :value="d.id">{{ d.deviceCode }} - {{ d.deviceName }}</option>
          </select>
          <input v-model="orderForm.title" placeholder="故障报修标题" />
          <input v-model="orderForm.faultDesc" placeholder="故障现象描述" />
          <select v-model="orderForm.priority">
            <option value="LOW">LOW</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="HIGH">HIGH</option>
            <option value="URGENT">URGENT</option>
          </select>
          <button class="btn success" @click="createOrder">提交报修工单 (order:create)</button>
        </div>

        <table>
          <thead>
            <tr>
              <th>工单号</th><th>关联设备</th><th>标题</th><th>优先级</th><th>状态</th><th>报修人</th><th>处理人</th><th>跨角色流转 / 越权演示</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="o in orders.records" :key="o.id">
              <td>{{ o.orderNo }}</td>
              <td>{{ o.deviceCode }} {{ o.deviceName }}</td>
              <td>{{ o.title }}<div style="color:#64748b;font-size:12px">{{ o.handleRemark }}</div></td>
              <td>{{ o.priority }}</td>
              <td><span class="badge" :class="statusColor(o.status)">{{ o.status }}</span></td>
              <td>{{ o.creatorName }}</td>
              <td>{{ o.assigneeName || '-' }}</td>
              <td class="actions">
                <button class="btn warn sm" @click="orderAction(o.id, 'accept')">接单</button>
                <button class="btn success sm" @click="orderAction(o.id, 'complete')">完工</button>
                <button class="btn secondary sm" @click="orderAction(o.id, 'reject')">驳回</button>
                <button class="btn danger sm" @click="deleteOrder(o.id)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
        <div class="pager">
          <span>共 {{ orders.total }} 条，第 {{ orderQuery.page }} 页</span>
          <button class="btn secondary sm" :disabled="orderQuery.page <= 1" @click="orderQuery.page--; loadOrders()">上一页</button>
          <button class="btn secondary sm" :disabled="orderQuery.page * orderQuery.size >= orders.total" @click="orderQuery.page++; loadOrders()">下一页</button>
        </div>
      </div>

      <!-- 3. 设备点检记录 -->
      <div v-if="activeTab === 'inspections'" class="card">
        <div class="form-grid">
          <select v-model.number="inspForm.deviceId">
            <option v-for="d in allDevices" :key="d.id" :value="d.id">{{ d.deviceCode }} - {{ d.deviceName }}</option>
          </select>
          <select v-model="inspForm.result">
            <option value="NORMAL">NORMAL (正常)</option>
            <option value="ABNORMAL">ABNORMAL (异常)</option>
          </select>
          <input v-model.number="inspForm.temperature" type="number" step="0.1" placeholder="设备温度(℃)" />
          <input v-model="inspForm.detail" placeholder="点检详情记录" />
          <button class="btn success" @click="createInspection">录入点检 (inspection:create)</button>
        </div>

        <table>
          <thead>
            <tr><th>ID</th><th>设备</th><th>结果</th><th>温度(℃)</th><th>点检人</th><th>详情</th><th>时间</th><th>操作</th></tr>
          </thead>
          <tbody>
            <tr v-for="i in inspections.records" :key="i.id">
              <td>{{ i.id }}</td>
              <td>{{ i.deviceCode }} {{ i.deviceName }}</td>
              <td><span class="badge" :class="i.result === 'NORMAL' ? 'green' : 'red'">{{ i.result }}</span></td>
              <td>{{ i.temperature ?? '-' }}</td>
              <td>{{ i.inspectorName }}</td>
              <td>{{ i.detail }}</td>
              <td>{{ i.createdAt }}</td>
              <td><button class="btn danger sm" @click="deleteInspection(i.id)">删除</button></td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- 4. RBAC 用户管理 -->
      <div v-if="activeTab === 'users'" class="card">
        <div class="form-grid">
          <input v-model="userForm.username" placeholder="新用户名" />
          <input v-model="userForm.password" placeholder="初始密码 (如 User123)" />
          <input v-model="userForm.nickname" placeholder="昵称" />
          <button class="btn success" @click="createUser">新增用户 (user:manage)</button>
        </div>
        <table>
          <thead>
            <tr><th>ID</th><th>用户名</th><th>昵称</th><th>状态</th><th>当前角色（支持多角色）</th><th>操作</th></tr>
          </thead>
          <tbody>
            <tr v-for="u in users.records" :key="u.id">
              <td>{{ u.id }}</td>
              <td>{{ u.username }}</td>
              <td>{{ u.nickname }}</td>
              <td><span class="badge" :class="u.status === 1 ? 'green' : 'red'">{{ u.status === 1 ? '启用' : '禁用' }}</span></td>
              <td>
                <span v-for="r in u.roles" :key="r.id" class="badge" style="margin-right:4px">{{ r.roleCode }}</span>
              </td>
              <td class="actions">
                <button class="btn warn sm" @click="toggleUserStatus(u)">{{ u.status === 1 ? '禁用' : '启用' }}</button>
                <button class="btn sm" @click="quickAssignRoles(u)">分配角色</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- 5. RBAC 角色与权限 -->
      <div v-if="activeTab === 'roles'" class="card">
        <div v-for="r in roles" :key="r.id" style="border:1px solid #e2e8f0;border-radius:10px;padding:14px;margin-bottom:14px">
          <div style="display:flex;justify-content:space-between;align-items:center">
            <div><b>{{ r.roleName }}</b> <span class="badge">{{ r.roleCode }}</span> — <span style="color:#64748b;font-size:13px">{{ r.description }}</span></div>
            <button class="btn success sm" @click="saveRolePermissions(r)">保存权限（即时生效）</button>
          </div>
          <div class="perm-grid">
            <label v-for="p in allPermissions" :key="p.id" class="perm-item">
              <input type="checkbox" :value="p.id" v-model="rolePermMap[r.id]" />
              <span><b>{{ p.permCode }}</b> {{ p.permName }}</span>
            </label>
          </div>
        </div>
      </div>

      <!-- 6. 我的权限 -->
      <div v-if="activeTab === 'profile'" class="card">
        <h3>当前登录用户信息（GET /api/auth/me）</h3>
        <p>用户名：<b>{{ user.username }}</b> | 昵称：{{ user.nickname }} | 角色：{{ user.roles.join(', ') }}</p>
        <div style="display:flex;gap:6px;flex-wrap:wrap">
          <span v-for="p in user.permissions" :key="p" class="badge green">{{ p }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import api from './api/client'

const authMode = ref('login')
const user = ref(null)
const activeTab = ref('devices')
const lastRevokedToken = ref('')
const notice = reactive({ ok: true, text: '' })

const loginForm = reactive({ username: '', password: '' })
const regForm = reactive({ username: '', password: '', nickname: '', email: '' })

const deviceQuery = reactive({ keyword: '', status: '', page: 1, size: 10 })
const devices = reactive({ records: [], total: 0 })
const allDevices = ref([])
const deviceForm = reactive({ deviceCode: '', deviceName: '', model: '', workshop: '', status: 'RUNNING' })

const orderQuery = reactive({ keyword: '', status: '', page: 1, size: 10 })
const orders = reactive({ records: [], total: 0 })
const orderForm = reactive({ deviceId: 1, title: '', faultDesc: '', priority: 'HIGH' })

const inspections = reactive({ records: [], total: 0 })
const inspForm = reactive({ deviceId: 1, result: 'NORMAL', temperature: 45.0, detail: '' })

const users = reactive({ records: [], total: 0 })
const userForm = reactive({ username: '', password: '', nickname: '' })

const roles = ref([])
const allPermissions = ref([])
const rolePermMap = reactive({})

function showNotice(ok, text) {
  notice.ok = ok
  notice.text = text
}

function handleErr(err) {
  const status = err?.response?.status
  const msg = err?.response?.data?.message || err.message || '请求失败'
  showNotice(false, `[HTTP ${status || 'ERR'}] ${msg}`)
}

function fillDemo(u, p) {
  authMode.value = 'login'
  loginForm.username = u
  loginForm.password = p
}

function statusColor(s) {
  if (s === 'RUNNING' || s === 'COMPLETED') return 'green'
  if (s === 'FAULT' || s === 'REJECTED') return 'red'
  if (s === 'IN_PROGRESS' || s === 'MAINTENANCE') return 'orange'
  return 'gray'
}

async function handleLogin() {
  try {
    const { data } = await api.post('/auth/login', loginForm)
    localStorage.setItem('iiot_token', data.data.token)
    user.value = data.data.user
    showNotice(true, `[HTTP 200] 登录成功：${user.value.username} (${user.value.roles.join(', ')})`)
    await loadAllInitial()
  } catch (e) {
    handleErr(e)
  }
}

async function handleRegister() {
  try {
    const { data } = await api.post('/auth/register', regForm)
    showNotice(true, `[HTTP 200] 注册成功：${data.data.username}，默认角色：${data.data.roles.join(', ')}，请登录`)
    loginForm.username = regForm.username
    loginForm.password = regForm.password
    authMode.value = 'login'
  } catch (e) {
    handleErr(e)
  }
}

async function handleLogout() {
  const oldToken = localStorage.getItem('iiot_token') || ''
  try {
    await api.post('/auth/logout')
  } catch (_) {}
  localStorage.removeItem('iiot_token')
  lastRevokedToken.value = oldToken
  user.value = null
  showNotice(true, '已退出登录，服务端已将旧 Token 加入黑名单并递增版本号')
}

async function testRevokedToken() {
  try {
    await api.get('/devices', { headers: { Authorization: `Bearer ${lastRevokedToken.value}` } })
    showNotice(false, '异常：旧 Token 仍被放行')
  } catch (e) {
    handleErr(e)
  }
}

async function refreshMe() {
  try {
    const { data } = await api.get('/auth/me')
    user.value = data.data
    showNotice(true, `[HTTP 200] 已实时刷新权限列表，共 ${user.value.permissions.length} 项权限`)
  } catch (e) {
    handleErr(e)
  }
}

async function loadDevices() {
  try {
    const { data } = await api.get('/devices', { params: deviceQuery })
    devices.records = data.data.records
    devices.total = data.data.total
    if (deviceQuery.page === 1 && !deviceQuery.keyword && !deviceQuery.status) {
      allDevices.value = data.data.records
      if (allDevices.value.length && !orderForm.deviceId) {
        orderForm.deviceId = allDevices.value[0].id
        inspForm.deviceId = allDevices.value[0].id
      }
    }
  } catch (e) {
    handleErr(e)
  }
}

async function createDevice() {
  try {
    await api.post('/devices', deviceForm)
    showNotice(true, '[HTTP 200] 设备新增成功')
    deviceForm.deviceCode = ''
    deviceForm.deviceName = ''
    await loadDevices()
  } catch (e) {
    handleErr(e)
  }
}

async function toggleDeviceStatus(d) {
  const next = d.status === 'RUNNING' ? 'MAINTENANCE' : 'RUNNING'
  try {
    await api.put(`/devices/${d.id}`, { ...d, status: next })
    showNotice(true, `[HTTP 200] 设备状态已更新为 ${next}`)
    await loadDevices()
  } catch (e) {
    handleErr(e)
  }
}

async function deleteDevice(id) {
  try {
    await api.delete(`/devices/${id}`)
    showNotice(true, '[HTTP 200] 设备删除成功')
    await loadDevices()
  } catch (e) {
    handleErr(e)
  }
}

async function loadOrders() {
  try {
    const { data } = await api.get('/work-orders', { params: orderQuery })
    orders.records = data.data.records
    orders.total = data.data.total
  } catch (e) {
    handleErr(e)
  }
}

async function createOrder() {
  try {
    await api.post('/work-orders', orderForm)
    showNotice(true, '[HTTP 200] 报修工单已提交 (PENDING)')
    orderForm.title = ''
    orderForm.faultDesc = ''
    await loadOrders()
  } catch (e) {
    handleErr(e)
  }
}

async function orderAction(id, action) {
  const remark = window.prompt(`请输入 ${action} 操作备注（可选）：`, '')
  if (remark === null) return
  try {
    const { data } = await api.patch(`/work-orders/${id}/${action}`, { handleRemark: remark })
    showNotice(true, `[HTTP 200] ${data.message} -> 当前状态：${data.data.status}`)
    await loadOrders()
    await loadDevices()
  } catch (e) {
    handleErr(e)
  }
}

async function deleteOrder(id) {
  try {
    await api.delete(`/work-orders/${id}`)
    showNotice(true, '[HTTP 200] 工单删除成功')
    await loadOrders()
  } catch (e) {
    handleErr(e)
  }
}

async function loadInspections() {
  try {
    const { data } = await api.get('/inspections', { params: { page: 1, size: 20 } })
    inspections.records = data.data.records
    inspections.total = data.data.total
  } catch (e) {
    handleErr(e)
  }
}

async function createInspection() {
  try {
    await api.post('/inspections', inspForm)
    showNotice(true, '[HTTP 200] 点检记录录入成功')
    inspForm.detail = ''
    await loadInspections()
  } catch (e) {
    handleErr(e)
  }
}

async function deleteInspection(id) {
  try {
    await api.delete(`/inspections/${id}`)
    showNotice(true, '[HTTP 200] 点检记录已删除')
    await loadInspections()
  } catch (e) {
    handleErr(e)
  }
}

async function loadUsers() {
  try {
    const { data } = await api.get('/users', { params: { page: 1, size: 50 } })
    users.records = data.data.records
    users.total = data.data.total
  } catch (e) {
    handleErr(e)
  }
}

async function createUser() {
  try {
    await api.post('/users', userForm)
    showNotice(true, '[HTTP 200] 用户创建成功')
    userForm.username = ''
    userForm.password = ''
    userForm.nickname = ''
    await loadUsers()
  } catch (e) {
    handleErr(e)
  }
}

async function toggleUserStatus(u) {
  try {
    await api.patch(`/users/${u.id}/status`, { status: u.status === 1 ? 0 : 1 })
    showNotice(true, '[HTTP 200] 用户状态已更新')
    await loadUsers()
  } catch (e) {
    handleErr(e)
  }
}

async function quickAssignRoles(u) {
  const input = window.prompt('请输入角色 ID 列表（逗号分隔，1=ADMIN, 2=ENGINEER, 3=OPERATOR）：', u.roles.map(r => r.id).join(','))
  if (!input) return
  const roleIds = input.split(',').map(s => Number(s.trim())).filter(Boolean)
  try {
    await api.put(`/users/${u.id}/roles`, { roleIds })
    showNotice(true, '[HTTP 200] 角色分配成功')
    await loadUsers()
  } catch (e) {
    handleErr(e)
  }
}

async function loadRoles() {
  try {
    const [rRes, pRes] = await Promise.all([api.get('/roles'), api.get('/permissions')])
    roles.value = rRes.data.data
    allPermissions.value = pRes.data.data
    roles.value.forEach((r) => {
      rolePermMap[r.id] = r.permissions.map(p => p.id)
    })
  } catch (e) {
    handleErr(e)
  }
}

async function saveRolePermissions(r) {
  try {
    await api.put(`/roles/${r.id}/permissions`, { permissionIds: rolePermMap[r.id] || [] })
    showNotice(true, `[HTTP 200] 角色 ${r.roleCode} 权限已更新并即时生效`)
    await loadRoles()
  } catch (e) {
    handleErr(e)
  }
}

async function switchTab(tab) {
  activeTab.value = tab
  if (tab === 'devices') await loadDevices()
  if (tab === 'orders') await loadOrders()
  if (tab === 'inspections') await loadInspections()
  if (tab === 'users') await loadUsers()
  if (tab === 'roles') await loadRoles()
}

async function loadAllInitial() {
  await loadDevices()
  await loadOrders()
}

onMounted(async () => {
  if (localStorage.getItem('iiot_token')) {
    try {
      const { data } = await api.get('/auth/me')
      user.value = data.data
      await loadAllInitial()
    } catch (_) {
      localStorage.removeItem('iiot_token')
    }
  }
})
</script>
