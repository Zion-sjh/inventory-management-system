import { createRouter, createWebHistory } from 'vue-router'
import Welcome from '../views/Welcome.vue'
export default createRouter({history:createWebHistory(),routes:[{path:'/',component:Welcome}]})
