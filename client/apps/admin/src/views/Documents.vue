<template>
  <section>
    <h1 class="page-title">文档管理</h1><p class="page-subtitle">集中维护企业知识文件，上传后将自动完成向量化处理。</p>
    <el-card class="content-card" shadow="never">
      <div class="table-tools"><div><b>知识文档</b><span>共 {{docs.length}} 个文件</span></div><div class="upload-actions"><el-select v-model="categoryId" clearable placeholder="选择知识分类"><el-option v-for="item in enabledCategories" :key="item.id" :label="item.name" :value="item.id"/></el-select><el-upload multiple accept=".pdf,.doc,.docx,.ppt,.pptx,.txt,.md,.markdown,.xlsx" :auto-upload="false" :on-change="upload" :show-file-list="false"><el-button type="primary" :loading="activeUploads>0">＋ 选择多个文档</el-button></el-upload></div></div>
      <div class="upload-hint">支持 PDF、Word、PPT、TXT、Markdown、Excel；修改分类后会自动重新生成向量数据。</div>
      <div v-if="uploadTasks.length" class="upload-panel"><div class="upload-panel-head"><b>上传队列</b><span>{{activeUploads?`正在上传 ${activeUploads} 个文件`:'本批次上传已结束'}}</span><el-button v-if="!activeUploads" link type="primary" @click="clearUploadTasks">清除记录</el-button></div><div v-for="task in uploadTasks" :key="task.id" class="upload-task"><div class="upload-task-meta"><span class="upload-file-name">{{task.name}}</span><small>{{formatSize(task.size)}} · {{uploadStatusName(task)}}</small></div><el-progress :percentage="task.progress" :status="task.status==='failed'?'exception':task.status==='success'?'success':undefined"/><p v-if="task.error">{{task.error}}</p></div></div>
      <el-table v-loading="loading" :data="docs" empty-text="暂未上传任何文档">
        <el-table-column prop="filename" label="文件名称" min-width="240" show-overflow-tooltip/>
        <el-table-column label="分类" width="150"><template #default="{row}"><el-tag effect="plain" type="info">{{categoryName(row.categoryId)}}</el-tag></template></el-table-column>
        <el-table-column prop="size" label="文件大小" width="120"><template #default="{row}">{{formatSize(row.size)}}</template></el-table-column>
        <el-table-column prop="status" label="处理状态" width="130"><template #default="{row}"><el-tag :type="statusType(row.status)">{{statusName(row.status)}}</el-tag></template></el-table-column>
        <el-table-column prop="errorMessage" label="处理信息" min-width="150" show-overflow-tooltip><template #default="{row}">{{row.errorMessage||'—'}}</template></el-table-column>
        <el-table-column label="操作" width="170" fixed="right"><template #default="{row}"><el-button link type="primary" :disabled="busyId===row.id" @click="openCategory(row)">修改分类</el-button><el-button link type="danger" :loading="busyId===row.id" @click="remove(row)">删除</el-button></template></el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="categoryDialog" title="修改文档分类" width="430px" destroy-on-close>
      <p class="dialog-file">{{editing?.filename}}</p>
      <el-form label-position="top"><el-form-item label="知识分类"><el-select v-model="editingCategoryId" clearable placeholder="未分类" style="width:100%"><el-option v-for="item in enabledCategories" :key="item.id" :label="item.name" :value="item.id"/></el-select></el-form-item></el-form>
      <div class="change-hint">保存后将清理旧向量，并基于新分类重新生成向量数据。</div>
      <template #footer><el-button @click="categoryDialog=false">取消</el-button><el-button type="primary" :loading="savingCategory" @click="saveCategory">保存并重新处理</el-button></template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import {computed,onMounted,ref} from 'vue'
import {api,API_BASE,KnowledgeCategory,KnowledgeDocument} from '@knowledge/shared'
import {ElMessage,ElMessageBox} from 'element-plus'

const docs=ref<KnowledgeDocument[]>([]),categories=ref<KnowledgeCategory[]>([]),categoryId=ref<number>()
type UploadTask={id:string;name:string;size:number;progress:number;status:'uploading'|'success'|'failed';error?:string}
const loading=ref(false),busyId=ref<number>(),categoryDialog=ref(false),editing=ref<KnowledgeDocument>(),editingCategoryId=ref<number>(),savingCategory=ref(false),activeUploads=ref(0),uploadTasks=ref<UploadTask[]>([])
const enabledCategories=computed(()=>categories.value.filter(x=>x.enabled))
async function load(){loading.value=true;try{[docs.value,categories.value]=await Promise.all([api<KnowledgeDocument[]>('/admin/documents'),api<KnowledgeCategory[]>('/knowledge/categories')]);if(categoryId.value===undefined)categoryId.value=categories.value.find(x=>x.code==='GENERAL'&&x.enabled)?.id}catch(e){ElMessage.error(message(e))}finally{loading.value=false}}
function categoryName(id?:number){return categories.value.find(x=>x.id===id)?.name??'未分类'}
function message(e:unknown){return e instanceof Error?e.message:String(e)}
function formatSize(size:number){if(size<1024)return `${size} B`;if(size<1024*1024)return `${(size/1024).toFixed(1)} KB`;return `${(size/1024/1024).toFixed(1)} MB`}
function statusName(status:string){return ({COMPLETED:'已完成',PENDING:'待处理',PARSING:'解析中',VECTORIZING:'向量化中',FAILED:'处理失败'} as Record<string,string>)[status]??status}
function statusType(status:string){return status==='COMPLETED'?'success':status==='FAILED'?'danger':'warning'}
function uploadStatusName(task:UploadTask){if(task.status==='success')return '上传完成，正在处理';if(task.status==='failed')return '上传失败';return task.progress>=99?'服务器处理中':'上传中'}
function clearUploadTasks(){uploadTasks.value=[]}
function uploadRequest(file:File,selectedCategoryId:number|undefined,onProgress:(value:number)=>void){return new Promise<void>((resolve,reject)=>{const xhr=new XMLHttpRequest(),body=new FormData();body.append('file',file);if(selectedCategoryId!==undefined)body.append('categoryId',String(selectedCategoryId));xhr.open('POST',`${API_BASE}/admin/documents`);const token=localStorage.getItem('accessToken');if(token)xhr.setRequestHeader('Authorization',`Bearer ${token}`);xhr.upload.onprogress=event=>{if(event.lengthComputable)onProgress(Math.min(99,Math.round(event.loaded/event.total*100)))};xhr.onerror=()=>reject(new Error('网络连接异常'));xhr.onload=()=>{if(xhr.status===401){localStorage.removeItem('accessToken');location.assign('/login');return reject(new Error('登录已失效，请重新登录'))}try{const result=JSON.parse(xhr.responseText);if(xhr.status>=200&&xhr.status<300&&result.success){onProgress(100);resolve()}else reject(new Error(result.message||`上传失败（${xhr.status}）`))}catch{reject(new Error(`上传失败（${xhr.status}）`))}};xhr.send(body)})}
async function upload(file:any){if(!file.raw)return;const task:UploadTask={id:String(file.uid),name:file.name,size:file.size,progress:0,status:'uploading'};uploadTasks.value.unshift(task);activeUploads.value++;try{await uploadRequest(file.raw,categoryId.value,value=>task.progress=value);task.status='success'}catch(e){task.status='failed';task.error=message(e)}finally{activeUploads.value--;if(activeUploads.value===0){const failed=uploadTasks.value.filter(x=>x.status==='failed').length;await load();failed?ElMessage.warning(`上传结束，${failed} 个文件失败`):ElMessage.success('全部文件上传完成，正在生成向量数据')}}}
function openCategory(row:KnowledgeDocument){editing.value=row;editingCategoryId.value=row.categoryId;categoryDialog.value=true}
async function saveCategory(){if(!editing.value)return;savingCategory.value=true;busyId.value=editing.value.id;try{await api(`/admin/documents/${editing.value.id}/category`,{method:'PUT',body:JSON.stringify({categoryId:editingCategoryId.value??null})});ElMessage.success('分类已更新，向量数据已重新生成');categoryDialog.value=false;await load()}catch(e){ElMessage.error(message(e))}finally{savingCategory.value=false;busyId.value=undefined}}
async function remove(row:KnowledgeDocument){try{await ElMessageBox.confirm(`确定删除“${row.filename}”吗？该操作将同时清理向量数据库、MinIO 文件和文档记录，且不可恢复。`,'彻底删除文档',{type:'warning',confirmButtonText:'彻底删除',cancelButtonText:'取消',confirmButtonClass:'el-button--danger'});busyId.value=row.id;await api(`/admin/documents/${row.id}`,{method:'DELETE'});docs.value=docs.value.filter(x=>x.id!==row.id);ElMessage.success('文档及关联数据已全部删除')}catch(e){if(e!=='cancel'&&e!=='close')ElMessage.error(message(e))}finally{busyId.value=undefined}}
onMounted(load)
</script>

<style scoped>
.table-tools{display:flex;justify-content:space-between;align-items:center;padding:14px 14px 12px}.table-tools b{font-size:16px}.table-tools span{margin-left:12px;color:#92a0b4;font-size:12px}.upload-actions{display:flex;gap:10px}.upload-actions .el-select{width:160px}.upload-hint,.change-hint{margin:0 14px 15px;padding:10px 12px;border-radius:8px;background:#f3f8ff;color:#7090bb;font-size:12px}.upload-panel{margin:0 14px 16px;padding:13px 14px;border:1px solid #e0eaf7;border-radius:10px;background:#fbfdff}.upload-panel-head{display:flex;align-items:center;margin-bottom:9px}.upload-panel-head b{color:#40526d;font-size:13px}.upload-panel-head span{margin-left:9px;color:#8b99ac;font-size:11px}.upload-panel-head .el-button{margin-left:auto}.upload-task{padding:10px 0;border-top:1px solid #edf2f8}.upload-task:first-of-type{border-top:0}.upload-task-meta{display:flex;justify-content:space-between;gap:20px;margin-bottom:6px}.upload-file-name{min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;color:#43536b;font-size:12px}.upload-task-meta small{flex:none;color:#8b99ac;font-size:10px}.upload-task p{margin:5px 0 0;color:#d85050;font-size:11px}.dialog-file{margin:-5px 0 20px;padding:10px 12px;border-radius:8px;background:#f7f9fc;color:#526176;font-size:13px;word-break:break-all}.change-hint{margin:0;background:#fff8eb;color:#a9792f}
</style>
