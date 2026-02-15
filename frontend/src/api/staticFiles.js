/**
 * 静态资源文件列表 API（与后端 /api/static-files 对接）
 * 参考小诺框架：api 按模块划分，导出函数供页面调用，避免写死资源列表
 */
import api from './client'

/**
 * 获取指定静态目录下的文件名列表
 * @param {string} dir - 目录名：'models' | 'images' | 'videos'
 * @returns {Promise<string[]>} 文件名数组
 */
export function getStaticFileList(dir = 'models') {
  return api.get('/api/static-files', { params: { dir } }).then((res) => res.data || [])
}
