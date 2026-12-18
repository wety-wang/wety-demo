# PageContainer 页面容器

全站业务页面的标准外层容器，负责渲染路由面包屑、页面标题、页头扩展区域，以及适配全宽（`Fluid`）/定宽（`Fixed`）与一屏弹性容器模式。

## 组件定位
- 自动读取当前路由对应的菜单层级与标题，渲染面包屑与页头
- 默认保留完整页头；当页面下方已有卡片标题时，可显式传 `:compact="true"` 节省垂直空间
- 列表页统一推荐开启 `full-height`，配合 `SuperTableCard` / `ProTableCard` 的 `autoScrollY` 实现一屏内部滚动

## 快速开始
```vue
<template>
  <!-- 列表页推荐用法：开启 full-height 一屏布局 -->
  <page-container full-height>
    <SuperTableCard title="用户管理" :columns="columns" :form-schema="formSchema" :query-api="queryApi" />
  </page-container>

  <!-- 精简头部用法：仅保留面包屑，隐藏重复大标题 -->
  <page-container compact full-height>
    <SuperTableCard title="操作日志" :columns="columns" :form-schema="formSchema" :query-api="queryApi" />
  </page-container>
</template>
```

## Props
| 参数 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| `title` | 自定义页面标题（不传则读取当前路由菜单标题） | `string` | `undefined` |
| `showHeader` | 是否显示顶部页头区域 | `boolean` | `true` |
| `compact` | 精简模式（隐藏大标题与内容描述区，仅保留面包屑） | `boolean` | `false` |
| `fullHeight` | 是否开启弹性一屏布局（为子组件提供 `flex-1 min-h-0` 约束） | `boolean` | `false` |

## 插槽
| 插槽名 | 说明 |
| :--- | :--- |
| `default` | 页面主体内容区域 |
| `title` | 自定义标题内容 |
| `extra` | 页头右侧操作区（`compact` 模式下位于面包屑右侧） |
| `content` | 页头底部左侧补充描述区域 |
| `extraContent` | 页头底部右侧补充信息区域 |
| `footer` | 页头底部通栏扩展区域（常用于嵌套页签） |
