import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { reveal } from './directives/reveal'
import { glint } from './directives/glint'
import './styles.css'
import './reading.css'
import '@fontsource/noto-sans-sc/400.css'
import '@fontsource/noto-sans-sc/500.css'
import '@fontsource/noto-sans-sc/700.css'

createApp(App).directive('reveal', reveal).directive('glint', glint).use(router).mount('#app')
