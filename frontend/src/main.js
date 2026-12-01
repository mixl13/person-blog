import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './styles/index.css'
import '@fontsource/noto-sans-sc/400.css'
import '@fontsource/noto-sans-sc/500.css'
import '@fontsource/noto-sans-sc/700.css'

createApp(App).use(router).mount('#app')
