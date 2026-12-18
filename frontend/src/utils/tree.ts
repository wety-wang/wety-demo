interface Tree {
  children?: Tree[]
}

/**
 * 递归查找树节点
 * @param pred 查找条件函数
 * @returns 树节点
 */
export function deepFind(pred: (o: any) => boolean) {
  return ([x, ...xs] = [] as Tree[]): Tree =>
    x && (pred(x) ? x : deepFind(pred)(x.children) || deepFind(pred)(xs))
}

/**
 * 按条件过滤树节点，保留命中节点及其祖先节点
 */
export function filterTree<T extends { children?: T[] }>(
  nodes: T[] | undefined,
  predicate: (node: T) => boolean,
): T[] {
  if (!nodes?.length)
    return []
  const result: T[] = []
  for (const node of nodes) {
    const children = node.children?.length ? filterTree(node.children, predicate) : []
    if (predicate(node) || children.length > 0) {
      result.push({
        ...node,
        children: children.length ? children : undefined,
      })
    }
  }
  return result
}

/**
 * 收集树中所有节点的键值
 */
export function collectTreeKeys<T extends { children?: T[] }>(
  nodes: T[] | undefined,
  keyGetter: (node: T) => string | number,
): Array<string | number> {
  const keys: Array<string | number> = []
  for (const node of nodes || []) {
    keys.push(keyGetter(node))
    if (node.children?.length)
      keys.push(...collectTreeKeys(node.children, keyGetter))
  }
  return keys
}

/**
 * 映射转换树形结构节点
 */
export type MappedTreeNode<M> = M & { children?: MappedTreeNode<M>[] }

export function mapTree<T extends { children?: T[] }, M extends Record<string, any>>(
  nodes: T[] | undefined,
  mapper: (node: T) => M,
): MappedTreeNode<M>[] {
  return (nodes || []).map((node) => {
    const mapped = { ...mapper(node) } as MappedTreeNode<M>
    mapped.children = node.children?.length ? mapTree(node.children, mapper) : undefined
    return mapped
  })
}
