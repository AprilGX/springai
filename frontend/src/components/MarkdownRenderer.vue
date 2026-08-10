<template>
  <div class="md-body" v-html="renderedHtml"></div>
</template>

<script setup>
import { computed } from 'vue'
import { marked } from 'marked'

marked.setOptions({
  breaks: true,
  gfm: true,
  headerIds: false,
  mangle: false
})

const props = defineProps({
  content: { type: String, required: true }
})

const renderedHtml = computed(() => {
  if (!props.content) return ''
  try {
    let md = props.content.replace(/\n{3,}/g, '\n\n')
    let html = marked.parse(md)
    return html
  } catch {
    return props.content.replace(/</g, '&lt;')
  }
})
</script>

<style>
.md-body {
  font-size: 0.95em;
  line-height: 1.55;
  word-break: break-word;
}

.md-body h1 { font-size: 1.2em; margin: 0.6em 0 0.2em; padding-bottom: 0.15em; border-bottom: 1px solid rgba(128,128,128,0.25); }
.md-body h2 { font-size: 1.1em; margin: 0.5em 0 0.15em; padding-bottom: 0.15em; border-bottom: 1px solid rgba(128,128,128,0.2); }
.md-body h3 { font-size: 1.02em; margin: 0.4em 0 0.1em; }

.md-body p { margin: 0.25em 0; }
.md-body p:first-child { margin-top: 0; }
.md-body p:last-child { margin-bottom: 0; }

.md-body ul, .md-body ol { padding-left: 1.6em; margin: 0.2em 0; }
.md-body li { margin: 0.1em 0; }
.md-body li > p { margin: 0; }

.md-body strong { font-weight: 600; }

.md-body code {
  background: rgba(128,128,128,0.12);
  padding: 0.12em 0.35em;
  border-radius: 3px;
  font-size: 0.88em;
  font-family: 'SF Mono', 'Fira Code', 'Cascadia Code', 'Consolas', monospace;
}

.md-body pre {
  background: #1e1e1e;
  color: #d4d4d4;
  padding: 0.6em 0.8em;
  border-radius: 6px;
  overflow-x: auto;
  margin: 0.3em 0;
  font-size: 0.85em;
  line-height: 1.45;
}
.md-body pre code { background: none; padding: 0; font-size: 1em; color: inherit; }

.md-body blockquote {
  border-left: 3px solid var(--primary, #0066cc);
  margin: 0.3em 0;
  padding: 0.15em 0.8em;
  color: inherit;
  opacity: 0.82;
}
.md-body blockquote > :first-child { margin-top: 0; }
.md-body blockquote > :last-child { margin-bottom: 0; }

.md-body table {
  border-collapse: collapse;
  margin: 0.3em 0;
  font-size: 0.9em;
}
.md-body th, .md-body td {
  border: 1px solid rgba(128,128,128,0.2);
  padding: 0.25em 0.6em;
  text-align: left;
}
.md-body th { background: rgba(128,128,128,0.06); font-weight: 600; }
.md-body tr:nth-child(even) { background: rgba(128,128,128,0.03); }

.md-body a { color: var(--primary, #0066cc); }
.md-body hr { border: none; border-top: 1px solid rgba(128,128,128,0.2); margin: 0.5em 0; }

.md-body img { max-width: 100%; display: block; margin: 0.3em 0; }
</style>
