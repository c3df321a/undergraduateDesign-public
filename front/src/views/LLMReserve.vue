<template>
  <div class="chat-container">
    <header class="chat-header">
      <div class="header-left">
        <span class="header-icon">🤖</span>
        <span class="header-title">通义千问 AI 质检助手</span>
        <el-tag v-if="streaming" type="warning" size="small">生成中...</el-tag>
      </div>
      <el-button type="danger" text @click="clearChatHistory" :disabled="chatHistory.length === 0">
        清空对话
      </el-button>
    </header>

    <div class="chat-messages" ref="messagesContainer">
      <el-empty v-if="chatHistory.length === 0" description="有什么想问的，尽管说吧~" :image-size="120" class="empty-chat" />

      <div v-for="(msg, index) in chatHistory" :key="index" class="message-item"
           :class="msg.role === 'user' ? 'message-user' : 'message-assistant'">
        <div class="message-avatar" :class="msg.role === 'user' ? 'avatar-user' : 'avatar-assistant'">
          {{ msg.role === 'user' ? '你' : 'AI' }}
        </div>
        <div class="message-bubble">
          <div v-if="msg.loading && !msg.content" class="loading-dots">
            <span></span><span></span><span></span>
          </div>
          <div v-else class="message-content" v-html="renderMarkdown(msg.content)"></div>
          <div v-if="msg.role === 'assistant' && streaming && index === chatHistory.length - 1" class="cursor-blink">|</div>
        </div>
      </div>
    </div>

    <div class="chat-input-wrapper">
      <div class="input-extra">
        <el-input v-model="chatForm.detectRecordId" placeholder="检测记录ID（可选）"
                  style="width: 220px" size="large" type="number" />
      </div>
      <div class="input-main">
        <el-input v-model="chatForm.userQuestion" type="textarea" :rows="3"
                  placeholder="请输入您的问题，Enter发送，Shift+Enter换行..."
                  :disabled="loading" @keydown="handleKeyDown" resize="none" />
        <el-button type="primary" size="large" :loading="loading"
                   @click="sendMessage" :disabled="!chatForm.userQuestion.trim()">
          发送
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, onUpdated } from 'vue'
import { ElMessage } from 'element-plus'
import { chatWithQwenStream } from '../api/aiApi'
import { marked } from 'marked'

marked.setOptions({ breaks: true, gfm: true })

const chatForm = ref({ detectRecordId: null, userQuestion: '' })
const chatHistory = ref([])
const loading = ref(false)
const streaming = ref(false)
const messagesContainer = ref(null)

// Markdown 渲染
const renderMarkdown = (text) => {
  if (!text) return ''
  try { return marked.parse(text) } catch { return text }
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

const handleKeyDown = (e) => {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    sendMessage()
  }
}

const sendMessage = async () => {
  const question = chatForm.value.userQuestion.trim()
  if (!question) return

  chatHistory.value.push({ role: 'user', content: question, loading: false })

  const aiIndex = chatHistory.value.length
  chatHistory.value.push({ role: 'assistant', content: '', loading: true })

  chatForm.value.userQuestion = ''
  loading.value = true
  streaming.value = true
  scrollToBottom()

  try {
    const stream = chatWithQwenStream({
      detectRecordId: chatForm.value.detectRecordId,
      userQuestion: question
    })

    chatHistory.value[aiIndex].loading = false

    for await (const token of stream) {
      chatHistory.value[aiIndex].content += token
      scrollToBottom()
    }
  } catch (e) {
    if (!chatHistory.value[aiIndex].content) {
      chatHistory.value[aiIndex].content = `❌ 请求出错：${e.message || '网络异常'}`
      chatHistory.value[aiIndex].loading = false
    }
    ElMessage.error('对话请求失败')
  } finally {
    loading.value = false
    streaming.value = false
    scrollToBottom()
  }
}

const clearChatHistory = () => {
  chatHistory.value = []
  ElMessage.success('对话历史已清空')
}

onUpdated(() => scrollToBottom())
</script>

<style scoped>
.chat-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #f5f7fa 0%, #eef1f5 100%);
  overflow: hidden;
  font-family: 'SimSun', '宋体', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
}
.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 24px;
  background: #fff;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  z-index: 10;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}
.header-icon { font-size: 24px; }
.header-title { font-size: 18pt; font-weight: 600; color: #303133; }

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
  max-width: 1000px;
  width: 100%;
  margin: 0 auto;
  box-sizing: border-box;
}
.chat-messages::-webkit-scrollbar { width: 6px; }
.chat-messages::-webkit-scrollbar-track { background: transparent; }
.chat-messages::-webkit-scrollbar-thumb { background: #dcdfe6; border-radius: 3px; }
.empty-chat { margin-top: 120px; }

.message-item {
  display: flex;
  margin-bottom: 24px;
  gap: 12px;
  width: 100%;
}
.message-user { flex-direction: row-reverse; }
.message-avatar {
  width: 40px; height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center; justify-content: center;
  font-size: 14pt; font-weight: 600;
  color: #fff;
  flex-shrink: 0;
}
.avatar-user { background: linear-gradient(135deg, #409eff 0%, #66b1ff 100%); }
.avatar-assistant { background: linear-gradient(135deg, #67c23a 0%, #85ce61 100%); }

.message-bubble {
  max-width: 75%;
  padding: 14px 18px;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.08);
  word-break: break-word;
}
.message-user .message-bubble {
  background: linear-gradient(135deg, #409eff 0%, #66b1ff 100%);
  color: #fff;
  border-top-right-radius: 2px;
}
.message-assistant .message-bubble {
  background: #fff;
  color: #303133;
  border-top-left-radius: 2px;
  line-height: 1.8;
  max-width: 85%;      /* AI 回复更宽，容纳表格 */
}
/* Markdown 内部样式 */
.message-content :deep(h1), .message-content :deep(h2), .message-content :deep(h3), .message-content :deep(h4) {
  margin: 16px 0 8px;
  font-weight: 600;
}
.message-content :deep(h1) { font-size: 1.3em; border-bottom: 1px solid #eee; padding-bottom: 6px; }
.message-content :deep(h2) { font-size: 1.15em; }
.message-content :deep(h3) { font-size: 1.05em; color: #409eff; }
.message-content :deep(h4) { font-size: 1em; color: #67c23a; }
.message-content :deep(hr) {
  border: none;
  border-top: 1px solid #ebeef5;
  margin: 16px 0;
}
.message-content :deep(ul), .message-content :deep(ol) {
  padding-left: 20px;
  margin: 8px 0;
}
.message-content :deep(code) {
  background: rgba(0,0,0,0.06);
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 0.9em;
}
.message-content :deep(pre) {
  background: #f6f8fa;
  padding: 12px;
  border-radius: 8px;
  overflow-x: auto;
  font-size: 0.85em;
  line-height: 1.5;
}
.message-content :deep(pre code) {
  background: none;
  padding: 0;
}
.message-content :deep(table) {
  border-collapse: collapse;
  width: 100%;
  margin: 12px 0;
  font-size: 0.92em;
}
.message-content :deep(thead) {
  background: #f0f2f5;
}
.message-content :deep(th) {
  background: #e8edf2;
  font-weight: 600;
  border: 1px solid #dcdfe6;
  padding: 8px 12px;
  text-align: left;
  white-space: nowrap;
}
.message-content :deep(td) {
  border: 1px solid #ebeef5;
  padding: 8px 12px;
  text-align: left;
}
.message-content :deep(tbody tr:nth-child(even)) {
  background: #fafbfc;
}
.message-content :deep(tbody tr:hover) {
  background: #ecf5ff;
}
.message-content :deep(blockquote) {
  border-left: 4px solid #409eff;
  padding: 8px 14px;
  margin: 10px 0;
  color: #606266;
  background: #f5f7fa;
  border-radius: 0 6px 6px 0;
}
.message-content :deep(strong) { font-weight: 600; color: #303133; }
.message-content :deep(p) { margin: 6px 0; }
.message-content :deep(em) { font-style: italic; color: #909399; }

.cursor-blink {
  display: inline-block;
  animation: blink 0.6s infinite;
  color: #67c23a;
  font-weight: bold;
}
@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0; }
}

.loading-dots {
  display: flex;
  gap: 4px;
  padding: 4px 0;
}
.loading-dots span {
  width: 8px; height: 8px;
  border-radius: 50%;
  background: #909399;
  animation: dotLoading 1.4s infinite ease-in-out both;
}
.loading-dots span:nth-child(1) { animation-delay: -0.32s; }
.loading-dots span:nth-child(2) { animation-delay: -0.16s; }
@keyframes dotLoading {
  0%, 80%, 100% { transform: scale(0); opacity: 0.6; }
  40% { transform: scale(1); opacity: 1; }
}

.chat-input-wrapper {
  background: #fff;
  padding: 16px 24px 24px;
  box-shadow: 0 -2px 12px rgba(0,0,0,0.06);
  max-width: 1000px;
  width: 100%;
  margin: 0 auto;
  box-sizing: border-box;
  border-radius: 12px 12px 0 0;
}
.input-extra { margin-bottom: 12px; }
.input-main {
  display: flex;
  gap: 12px;
  align-items: flex-end;
}
.input-main :deep(.el-textarea) { flex: 1; }
.input-main :deep(.el-textarea__inner) {
  border-radius: 8px;
  font-size: 14pt;
  line-height: 1.6;
}
</style>
