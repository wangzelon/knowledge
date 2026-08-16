<template>
  <section v-loading="loading">
    <div class="page-heading">
      <div><h1 class="page-title">知识数据中心</h1><p class="page-subtitle">洞察知识资产沉淀、使用趋势与高价值内容。</p></div>
      <el-button plain :loading="loading" @click="load">↻ 刷新数据</el-button>
    </div>
    <el-row :gutter="18" class="metric-grid"><el-col v-for="(item,index) in metrics" :key="item.key" :span="6"><el-card class="metric-card" shadow="never"><div class="metric-top"><span>{{item.label}}</span><i :class="`tone-${index}`">{{item.icon}}</i></div><strong>{{formatNumber(statistics.summary[item.key])}}</strong><small>{{item.note}}</small></el-card></el-col></el-row>
    <div class="chart-grid primary-grid">
      <el-card class="chart-card" shadow="never"><header><div><b>近 7 日知识活跃度</b><span>文档沉淀与问答使用趋势</span></div><em>最近 7 天</em></header><div ref="trendEl" class="chart"></div></el-card>
      <el-card class="chart-card" shadow="never"><header><div><b>文档分类分布</b><span>各知识领域资产占比</span></div></header><div ref="categoryEl" class="chart"></div></el-card>
    </div>
    <div class="chart-grid insight-grid">
      <el-card class="chart-card" shadow="never"><header><div><b>问答热词</b><span>近期用户最关注的知识主题</span></div></header><div v-if="statistics.hotWords.length" class="word-cloud"><span v-for="(word,index) in statistics.hotWords" :key="word.name" :style="wordStyle(word.value,index)">{{word.name}}<small>{{word.value}}</small></span></div><el-empty v-else description="暂无问答热词" :image-size="72"/></el-card>
      <el-card class="chart-card rank-card" shadow="never"><header><div><b>文档引用排名</b><span>智能回答中被引用最多的文档</span></div><em>TOP 8</em></header><div ref="rankingEl" class="chart"></div></el-card>
      <el-card class="chart-card" shadow="never"><header><div><b>处理状态</b><span>知识文档向量化进度</span></div></header><div ref="statusEl" class="chart"></div></el-card>
    </div>
  </section>
</template>

<script setup lang="ts">
import {computed,nextTick,onBeforeUnmount,onMounted,ref} from 'vue'
import * as echarts from 'echarts/core'
import {BarChart,LineChart,PieChart} from 'echarts/charts'
import {GridComponent,LegendComponent,TooltipComponent} from 'echarts/components'
import {CanvasRenderer} from 'echarts/renderers'
import {api,DashboardStatistics} from '@knowledge/shared'
import {ElMessage} from 'element-plus'

echarts.use([BarChart,LineChart,PieChart,GridComponent,LegendComponent,TooltipComponent,CanvasRenderer])
type SummaryKey=keyof DashboardStatistics['summary']
const emptyData:DashboardStatistics={summary:{users:0,documents:0,completedDocuments:0,questions:0},activityTrend:[],categoryDistribution:[],statusDistribution:[],hotWords:[],citationRanking:[]}
const statistics=ref<DashboardStatistics>(emptyData),loading=ref(false)
const trendEl=ref<HTMLElement>(),categoryEl=ref<HTMLElement>(),rankingEl=ref<HTMLElement>(),statusEl=ref<HTMLElement>()
const charts:echarts.ECharts[]=[]
const metrics:{key:SummaryKey,label:string,icon:string,note:string}[]=[{key:'users',label:'授权用户',icon:'♙',note:'可访问知识库的团队成员'},{key:'documents',label:'知识文档',icon:'▤',note:'已归档的企业知识文件'},{key:'completedDocuments',label:'可检索文档',icon:'✦',note:'已完成向量化处理'},{key:'questions',label:'累计问答',icon:'◌',note:'知识助手服务请求数'}]
const maxWord=computed(()=>Math.max(...statistics.value.hotWords.map(x=>x.value),1)),colors=['#1769e0','#7654d9','#0d9b83','#e58b22','#e0527d','#338eb8']
const formatNumber=(value:number)=>new Intl.NumberFormat('zh-CN').format(value||0)
const wordStyle=(value:number,index:number)=>({fontSize:`${14+Math.round(value/maxWord.value*16)}px`,color:colors[index%colors.length],background:`${colors[index%colors.length]}12`})
const axisTooltip={trigger:'axis' as const,backgroundColor:'#17233b',borderWidth:0,textStyle:{color:'#fff'}}
function chart(el:HTMLElement|undefined,option:echarts.EChartsCoreOption){if(!el)return;const instance=echarts.init(el);instance.setOption(option);charts.push(instance)}
function renderCharts(){charts.splice(0).forEach(x=>x.dispose());const s=statistics.value
  chart(trendEl.value,{color:['#1769e0','#22b79a'],tooltip:axisTooltip,legend:{right:6,top:2,itemWidth:10,itemHeight:10,textStyle:{color:'#748197'}},grid:{left:45,right:18,top:48,bottom:28},xAxis:{type:'category',boundaryGap:false,data:s.activityTrend.map(x=>x.date),axisLine:{lineStyle:{color:'#e5ebf3'}},axisLabel:{color:'#8a97aa'}},yAxis:{type:'value',minInterval:1,splitLine:{lineStyle:{color:'#edf1f7'}},axisLabel:{color:'#8a97aa'}},series:[{name:'新增文档',type:'line',smooth:true,symbolSize:7,data:s.activityTrend.map(x=>x.documents),areaStyle:{color:'rgba(23,105,224,.08)'}},{name:'用户提问',type:'line',smooth:true,symbolSize:7,data:s.activityTrend.map(x=>x.questions)}]})
  chart(categoryEl.value,{color:colors,tooltip:{trigger:'item'},legend:{bottom:0,type:'scroll',itemWidth:9,itemHeight:9,textStyle:{color:'#748197'}},series:[{type:'pie',radius:['47%','70%'],center:['50%','44%'],label:{formatter:'{b}\n{d}%',color:'#617087'},data:s.categoryDistribution.length?s.categoryDistribution:[{name:'暂无文档',value:1,itemStyle:{color:'#edf1f7'}}]}]})
  const ranks=[...s.citationRanking].reverse();chart(rankingEl.value,{color:'#7654d9',tooltip:axisTooltip,grid:{left:115,right:25,top:12,bottom:25},xAxis:{type:'value',minInterval:1,splitLine:{lineStyle:{color:'#edf1f7'}},axisLabel:{color:'#8a97aa'}},yAxis:{type:'category',data:ranks.map(x=>x.name),axisLabel:{color:'#617087',width:100,overflow:'truncate'},axisLine:{show:false},axisTick:{show:false}},series:[{type:'bar',barWidth:12,data:ranks.map(x=>x.value),itemStyle:{borderRadius:[0,7,7,0]}}]})
  chart(statusEl.value,{color:['#22b79a','#f0aa42','#e15f6f','#7d8da6'],tooltip:{trigger:'item'},legend:{bottom:0,itemWidth:9,itemHeight:9,textStyle:{color:'#748197'},formatter:(name:string)=>({COMPLETED:'已完成',PROCESSING:'处理中',FAILED:'失败',PENDING:'待处理'}[name]||name)},series:[{type:'pie',radius:['52%','73%'],center:['50%','43%'],label:{show:false},data:s.statusDistribution.length?s.statusDistribution:[{name:'暂无数据',value:1,itemStyle:{color:'#edf1f7'}}]}]})
}
async function load(){loading.value=true;try{statistics.value=await api<DashboardStatistics>('/admin/dashboard');await nextTick();renderCharts()}catch(e){ElMessage.error(e instanceof Error?e.message:'统计数据加载失败')}finally{loading.value=false}}
const resize=()=>charts.forEach(x=>x.resize())
onMounted(()=>{load();window.addEventListener('resize',resize)});onBeforeUnmount(()=>{window.removeEventListener('resize',resize);charts.forEach(x=>x.dispose())})
</script>

<style scoped>
.page-heading{display:flex;align-items:flex-start;justify-content:space-between}.metric-grid{margin-bottom:18px}.metric-card{min-height:142px}.metric-top{display:flex;align-items:center;justify-content:space-between;color:#718098;font-size:14px}.metric-top i{display:grid;place-items:center;width:36px;height:36px;border-radius:11px;font-style:normal;font-size:18px}.tone-0{background:#e6f1ff;color:#1769e0}.tone-1{background:#e8f8f5;color:#0d9b83}.tone-2{background:#f0ebff;color:#7654d9}.tone-3{background:#fff3e2;color:#e58b22}.metric-card strong{display:block;margin-top:13px;color:#1d2b43;font-size:30px;letter-spacing:-1px}.metric-card small{display:block;margin-top:7px;color:#a0adbf;font-size:12px}.chart-grid{display:grid;gap:18px;margin-bottom:18px}.primary-grid{grid-template-columns:1.7fr 1fr}.insight-grid{grid-template-columns:1fr 1.35fr 1fr}.chart-card{min-width:0}.chart-card :deep(.el-card__body){padding:20px}.chart-card header{display:flex;align-items:flex-start;justify-content:space-between}.chart-card header b,.chart-card header span{display:block}.chart-card header b{font-size:15px;color:#24324a}.chart-card header span{margin-top:5px;color:#96a2b4;font-size:11px}.chart-card header em{padding:5px 9px;border-radius:6px;background:#f1f6fd;color:#6682a8;font-size:10px;font-style:normal}.chart{height:250px}.insight-grid .chart{height:270px}.word-cloud{display:flex;align-content:center;align-items:center;justify-content:center;flex-wrap:wrap;gap:10px;height:270px;padding:20px 3px}.word-cloud>span{padding:7px 10px;border-radius:9px;font-weight:600;line-height:1}.word-cloud small{margin-left:5px;font-size:9px;opacity:.58}.rank-card .chart{height:270px}@media(max-width:1250px){.insight-grid{grid-template-columns:1fr 1fr}.rank-card{grid-column:span 2}}
</style>
