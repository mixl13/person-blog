/**
 * 纯文本 → 富文本渲染工具
 *
 * 用户在编辑器输入普通文本，渲染时自动优化排版，支持轻量 Markdown：
 *  - # / ## / ###      → 标题（h2/h3/h4）
 *  - 空行分段           → 段落（段内单换行 → <br>）
 *  - - 或 * 开头连续行   → 无序列表
 *  - 1. 开头连续行       → 有序列表
 *  - > 开头连续行        → 引用块
 *  - ``` 围栏           → 代码块
 *  - `行内`             → 行内代码
 *  - **加粗**           → 粗体
 *
 * 兼容：内容本身已是 HTML（旧数据）时原样返回。
 */

/** HTML 转义（防 XSS） */
function escapeHtml(s) {
  return s
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

/** 是否已是 HTML 内容（旧数据兼容） */
function looksLikeHtml(text) {
  if (!text) return false
  return /<(p|h[1-6]|ul|ol|blockquote|pre|table|div|article)\b/i.test(text)
}

/** 行内格式（输入已转义） */
function inlineFormat(escaped) {
  return escaped
    .replace(/`([^`]+)`/g, '<code>$1</code>')
    .replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
}

/** 纯文本 → HTML */
export function renderRichText(text) {
  if (!text) return ''
  // 旧数据是 HTML：原样输出
  if (looksLikeHtml(text)) return text

  const src = text.replace(/\r\n/g, '\n')
  const lines = src.split('\n')
  const html = []
  let i = 0

  while (i < lines.length) {
    const line = lines[i]

    // 围栏代码块 ```
    if (/^```/.test(line)) {
      const buf = []
      i++
      while (i < lines.length && !/^```/.test(lines[i])) {
        buf.push(lines[i])
        i++
      }
      i++ // 跳过收尾 ```
      html.push(`<pre><code>${escapeHtml(buf.join('\n'))}</code></pre>`)
      continue
    }

    // 标题 # ## ###
    const h = line.match(/^(#{1,3})\s+(.*)$/)
    if (h) {
      const level = h[1].length + 1 // # → h2
      html.push(`<h${level}>${inlineFormat(escapeHtml(h[2]))}</h${level}>`)
      i++
      continue
    }

    // 引用 >（连续行合并）
    if (/^>\s?/.test(line)) {
      const buf = []
      while (i < lines.length && /^>\s?/.test(lines[i])) {
        buf.push(lines[i].replace(/^>\s?/, ''))
        i++
      }
      html.push(`<blockquote><p>${inlineFormat(escapeHtml(buf.join(' ')))}</p></blockquote>`)
      continue
    }

    // 无序列表 - / *
    if (/^[-*]\s+/.test(line)) {
      const items = []
      while (i < lines.length && /^[-*]\s+/.test(lines[i])) {
        items.push(`<li>${inlineFormat(escapeHtml(lines[i].replace(/^[-*]\s+/, '')))}</li>`)
        i++
      }
      html.push(`<ul>${items.join('')}</ul>`)
      continue
    }

    // 有序列表 1.
    if (/^\d+\.\s+/.test(line)) {
      const items = []
      while (i < lines.length && /^\d+\.\s+/.test(lines[i])) {
        items.push(`<li>${inlineFormat(escapeHtml(lines[i].replace(/^\d+\.\s+/, '')))}</li>`)
        i++
      }
      html.push(`<ol>${items.join('')}</ol>`)
      continue
    }

    // 空行：跳过
    if (line.trim() === '') {
      i++
      continue
    }

    // 段落：连续非空行合并，段内单换行 → <br>
    const buf = []
    while (
      i < lines.length &&
      lines[i].trim() !== '' &&
      !/^(#{1,3}\s|[-*]\s|\d+\.\s|>|```)/.test(lines[i])
    ) {
      buf.push(lines[i])
      i++
    }
    const para = escapeHtml(buf.join('\n')).replace(/\n/g, '<br>')
    html.push(`<p>${inlineFormat(para)}</p>`)
  }

  return html.join('\n')
}
