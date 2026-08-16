<template>
  <router-view v-if="$route.path === '/login'" />
  <el-container v-else class="admin-shell">
    <el-aside width="252px" class="sidebar">
      <div class="brand"><span class="brand-mark">K</span><div><strong>知域</strong><small>KNOWLEDGE ADMIN</small></div></div>
      <p class="menu-caption">工作台</p>
      <el-menu router :default-active="$route.path" class="side-menu">
        <el-menu-item index="/"><span class="menu-icon">▦</span><span>知识概览</span></el-menu-item><el-menu-item index="/users"><span class="menu-icon">♙</span><span>用户管理</span></el-menu-item><el-menu-item index="/roles"><span class="menu-icon">◇</span><span>角色权限</span></el-menu-item><el-menu-item index="/documents"><span class="menu-icon">▤</span><span>文档管理</span></el-menu-item><el-menu-item index="/chat"><span class="menu-icon">◌</span><span>智能问答</span></el-menu-item>
      </el-menu>
      <div class="sidebar-tip"><span>✦</span><div><b>知识库运行中</b><small>智能检索服务正常</small></div></div>
    </el-aside>
    <el-container><el-header class="topbar"><el-breadcrumb separator="/"><el-breadcrumb-item>管理控制台</el-breadcrumb-item><el-breadcrumb-item>知识库</el-breadcrumb-item></el-breadcrumb><div class="admin-account"><span class="avatar">{{accountAvatar}}</span><span>{{accountName}}</span><el-button link type="primary" @click="logout">退出</el-button></div></el-header><el-main class="main-content"><router-view/></el-main></el-container>
  </el-container>
</template>
<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import {ElMessage,ElMessageBox} from 'element-plus'
import {api,User} from '@knowledge/shared'
const r=useRouter()
const route=useRoute()
const currentUser=ref<User>()
const accountName=computed(()=>currentUser.value?.displayName?.trim()||currentUser.value?.username||'')
const accountAvatar=computed(()=>currentUser.value?.avatar?.trim()||accountName.value.slice(0,1).toUpperCase())
watch(()=>route.path,async path=>{if(path!=='/login'&&localStorage.getItem('accessToken'))currentUser.value=await api<User>('/me')},{immediate:true})
async function logout(){try{await ElMessageBox.confirm('退出后需要重新登录才能进入管理控制台。','确认退出登录',{confirmButtonText:'退出登录',cancelButtonText:'取消',type:'warning'});localStorage.clear();currentUser.value=undefined;await r.replace('/login')}catch(e){if(e!=='cancel'&&e!=='close')ElMessage.error('退出登录失败')}}
</script>
<style scoped>
.admin-shell{min-height:100vh}.sidebar{position:relative;padding:26px 14px;background:linear-gradient(180deg,#0d3d8d,#082863);color:#dceaff}.brand{display:flex;align-items:center;gap:11px;padding:0 12px 32px}.brand-mark{display:grid;place-items:center;width:34px;height:34px;border-radius:10px;background:linear-gradient(145deg,#5eb4ff,#1c69df);color:white;font-weight:700;font-size:19px;box-shadow:0 6px 16px #061f55}.brand strong,.brand small{display:block}.brand strong{color:#fff;font-size:18px;letter-spacing:1px}.brand small{font-size:8px;letter-spacing:1.2px;opacity:.65;margin-top:3px}.menu-caption{font-size:11px;margin:0 12px 9px;color:#87abeb;letter-spacing:1.5px}.side-menu{border:0;background:transparent}.side-menu :deep(.el-menu-item){height:48px;margin:5px 0;border-radius:9px;color:#bfd3f7;background:transparent}.side-menu :deep(.el-menu-item:hover),.side-menu :deep(.el-menu-item.is-active){color:#fff;background:rgba(123,181,255,.18)}.side-menu :deep(.el-menu-item.is-active){box-shadow:inset 3px 0 #6db7ff}.menu-icon{width:29px;color:#92c9ff;font-size:20px}.sidebar-tip{position:absolute;display:flex;gap:8px;left:20px;right:20px;bottom:24px;padding:12px;border:1px solid rgba(142,193,255,.18);border-radius:10px;background:rgba(255,255,255,.07);font-size:15px}.sidebar-tip b,.sidebar-tip small{display:block}.sidebar-tip b{font-size:11px;color:#fff}.sidebar-tip small{font-size:10px;color:#a9c7f3;margin-top:3px}.topbar{display:flex;align-items:center;justify-content:space-between;height:70px;background:#fff;border-bottom:1px solid #edf1f6;padding:0 34px}.admin-account{display:flex;align-items:center;gap:10px;color:#556277;font-size:14px}.avatar{display:grid;place-items:center;width:31px;height:31px;border-radius:50%;background:#e4f0ff;color:#1769e0;font-weight:700}.main-content{padding:30px 34px}
</style>
