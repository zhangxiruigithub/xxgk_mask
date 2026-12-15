// 业务模块接口（示例：用户管理）
import Mock from 'mockjs'

Mock.mock('/dev-api/system/user/list', 'get', {
  code: 200,
  msg: '查询成功',
  rows: [
    { userId: 1, userName: 'zhangsan', nickName: '张三', status: '0', createTime: '2026-01-01' },
    { userId: 2, userName: 'lisi', nickName: '李四', status: '0', createTime: '2026-01-02' }
  ],
  total: 2
})

// 新增/删除/修改接口同理，按后端约定格式返回即可