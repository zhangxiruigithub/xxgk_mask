/**
 * 生产模式打包启动器
 *
 * 解决的问题：
 *   `vue-cli-service build --mode test` 会把 NODE_ENV 设成 'test'（见
 *   @vue/cli-service/lib/Service.js），而：
 *     1. config/prod.js 只在 NODE_ENV === 'production' 时才把 webpack 切到 production，
 *        否则停在 development（不压缩、不代码分割、devtool=eval）；
 *     2. @vue/babel-preset-app 会把 NODE_ENV === 'test' 当成 Jest/Mocha 单测环境，
 *        强制 modules: 'commonjs' 并注入 babel-plugin-dynamic-import-node。
 *   两者叠加后 `import(`@/views/${view}`)` 被编译成 require(变量)，webpack 只能挂到空
 *   上下文，运行期报 `Cannot find module '@/views/xxx'`，所有后端菜单路由全部打不开。
 *
 * 本脚本的做法：
 *   --mode 只用来决定读哪个 .env 文件（publicPath / API 前缀），
 *   编译本身强制 NODE_ENV=production + BABEL_ENV=production。
 *
 * 另外处理两件事：
 *   - Node 17+ 的 OpenSSL 3 不再内置 md4，webpack4 与 compression-webpack-plugin 会报
 *     error:0308010C:digital envelope routines::unsupported，这里自动补 legacy provider。
 *   - vue-cli 构建不会清理输出目录，旧的 app.js（无 hash 的开发产物）会残留并混进部署包，
 *     这里先清空 dist。
 *
 * 用法：
 *   node build/build-mode.js test          # 等价 npm run build:test  （/ysqgkConsole/）
 *   node build/build-mode.js production    # 等价 npm run build:prod  （/zfxxgkConsole/）
 *   node build/build-mode.js staging       # 等价 npm run build:stage
 */
'use strict'

const { spawnSync } = require('child_process')
const fs = require('fs')
const path = require('path')

const mode = process.argv[2]
const extraArgs = process.argv.slice(3)

if (!mode || ['production', 'staging', 'test'].indexOf(mode) < 0) {
  console.error('[build] 用法: node build/build-mode.js <production|staging|test> [--dest <dir>]')
  process.exit(1)
}

const cli = require.resolve('@vue/cli-service/bin/vue-cli-service.js')

// Node 17+ 需要 --openssl-legacy-provider 才能用 md4
const nodeMajor = parseInt(process.versions.node.split('.')[0], 10)
const nodeArgs = nodeMajor >= 17 ? ['--openssl-legacy-provider', cli] : [cli]

// 先清空输出目录（vue.config.js 中 outputDir 为 'dist'）
// vue-cli 构建不会清理输出目录，旧的无 hash 开发产物（app.js）会残留并混进部署包
const outputDir = path.resolve(__dirname, '..', 'dist')
const rmrf = dir => {
  if (typeof fs.rmSync === 'function') {
    fs.rmSync(dir, { recursive: true, force: true })
  } else {
    fs.rmdirSync(dir, { recursive: true })
  }
}

if (fs.existsSync(outputDir)) {
  try {
    rmrf(outputDir)
    console.log('[build] 已清空输出目录 ' + outputDir)
  } catch (err) {
    // 删除失败（文件被占用 / 权限 / 杀软拦截）时退化为改名，保证不带着旧产物继续构建
    const backup = outputDir + '.bak-' + Date.now()
    try {
      fs.renameSync(outputDir, backup)
      console.warn('[build] 删除 dist 失败（' + err.message + '），已改名为 ' + path.basename(backup) + '，请稍后手动删除')
    } catch (err2) {
      // 改名也失败：只要目录已经是空的，旧产物就不会混进新包，可以继续
      if (fs.readdirSync(outputDir).length === 0) {
        console.warn('[build] dist 无法删除但已是空目录，继续构建（' + err2.message + '）')
      } else {
        console.error('[build] 无法清理输出目录，请手动删除 ' + outputDir + ' 后重试：' + err2.message)
        process.exit(1)
      }
    }
  }
}

console.log('[build] mode=' + mode + '  NODE_ENV=production  BABEL_ENV=production  node=' + process.version)

const result = spawnSync(
  process.execPath,
  nodeArgs.concat(['build', '--mode', mode], extraArgs),
  {
    stdio: 'inherit',
    env: Object.assign({}, process.env, {
      NODE_ENV: 'production',
      BABEL_ENV: 'production'
    })
  }
)

if (result.error) {
  console.error('[build] 启动失败: ' + result.error.message)
  process.exit(1)
}

process.exit(result.status === null ? 1 : result.status)
