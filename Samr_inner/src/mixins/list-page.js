/**
 * 通用列表页 mixin
 *
 * 统一封装列表页常用状态与方法：搜索栏显隐、查询、重置、分页参数。
 * 新增列表页时引入此 mixin 可避免重复样板代码。
 *
 * 约定：
 *   - 列表数据放在 this.list（数组）
 *   - 总条数放在 this.total（数字）
 *   - 查询参数放在 this.queryParams（对象，含 pageNum/pageNum/pageSize）
 *   - 日期范围放在 this.dateRange（数组，可为空）
 *   - 列表查询方法命名为 this.getList()
 *
 * 用法：
 *   import listPageMixin from '@/mixins/list-page'
 *   export default { mixins: [listPageMixin], methods: { getList() { ... } } }
 *
 * 注意：若页面已有 showSearch/handleQuery/resetQuery 实现，本地实现会覆盖 mixin，
 * 需要先移除本地实现才能让 mixin 生效。
 */
export default {
  data() {
    return {
      // 搜索栏显隐开关
      showSearch: true,
      // 列表加载状态
      loading: false,
      // 列表数据
      list: [],
      // 总条数
      total: 0,
      // 日期范围（与 queryParams 配合使用，配合 addDateRange 工具方法）
      dateRange: []
    }
  },
  methods: {
    /** 切换搜索栏显隐 */
    toggleSearch() {
      this.showSearch = !this.showSearch
    },
    /** 查询：重置到第一页后调用 getList */
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    /** 重置查询条件后重新查询 */
    resetQuery() {
      this.dateRange = []
      this.resetForm('queryForm')
      this.handleQuery()
    }
  }
}
